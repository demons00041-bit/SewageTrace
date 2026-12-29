"""Fetch the rainy-city AI evaluation image set from the Openverse API.

Openverse (https://api.openverse.org/v1/images/) indexes CC-licensed photos from
Flickr, Wikimedia Commons and others and exposes the licence, creator and source page
for each image, which is what we need for the credits.

Groups (curated category labels for this evaluation):
  flood      -> expected P4   (standing floodwater on a street / road)
  heavy_rain -> expected P2   (rain visibly falling on a street)
  wet_road   -> expected P2   (wet / puddled road surface)
  dry        -> expected P0   (dry road surface)
  night      -> expected LOW  (night street in rain -> low confidence / blocked)
  non_road   -> expected blocked (not an outdoor path/road image)

Writes:
  UM-RainPath/app/src/androidTest/assets/eval/*.jpg
  .../eval/manifest.json, .../eval/CREDITS.md, fetch.log
"""
import json
import os
import re
import time
import urllib.parse
import urllib.request

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(BASE, "UM-RainPath", "app", "src", "androidTest", "assets", "eval")
LOG = os.path.join(BASE, "fetch.log")
UA = "UMRainPath-Eval/1.0 (WIA2007 course project)"

# (openverse query, photoClass, expectedClass, how many to keep)
GROUPS = [
    ("flooded street cars water", "flood", "P4", 10),
    ("flash flood road", "flood", "P4", 6),
    ("heavy rain street", "heavy_rain", "P2", 8),
    ("rain falling city street", "heavy_rain", "P2", 6),
    ("wet road puddles", "wet_road", "P2", 8),
    ("puddle asphalt road", "wet_road", "P2", 6),
    ("dry asphalt road", "dry", "P0", 10),
    ("empty road sunny", "dry", "P0", 8),
    ("rain street night", "night", "low_confidence", 10),
    ("night city street lights", "night", "low_confidence", 4),
    ("blurry street photo", "non_road", "blocked", 6),
    ("indoor room window", "non_road", "blocked", 4),
]

ALLOWED_LICENSE = {"cc0", "by", "by-sa", "pdm"}


def log(msg):
    line = "%s %s" % (time.strftime("%H:%M:%S"), msg)
    print(line, flush=True)
    with open(LOG, "a", encoding="utf-8") as f:
        f.write(line + "\n")


def search(query, page_size=20):
    url = "https://api.openverse.org/v1/images/?" + urllib.parse.urlencode({
        "q": query, "page_size": page_size, "license_type": "all",
    })
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=45) as r:
                return json.load(r).get("results", [])
        except Exception as e:
            log("search retry %d %s" % (attempt, str(e)[:80]))
            time.sleep(5 * (attempt + 1))
    return []


def fetch(url):
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read()
        except Exception as e:
            log("img retry %d %s" % (attempt, str(e)[:80]))
            time.sleep(5 * (attempt + 1))
    return None


def clean(s, limit=180):
    t = re.sub(r"<[^>]+>", "", s or "")
    t = re.sub(r"\s+", " ", t)
    return t.strip().replace(",", " ")[:limit]


def main():
    os.makedirs(OUT, exist_ok=True)
    man_path = os.path.join(OUT, "manifest.json")
    if os.path.exists(man_path):
        man = json.load(open(man_path, encoding="utf-8"))
    else:
        man = {
            "generated": "Openverse / CC-licensed photos, fetched 2026-12-28",
            "note": "photoClass/expectedClass are curated category labels for this evaluation; "
                    "night/non_road expect a LOW-confidence block rather than a P-grade. "
                    "Not a blind-rated ground truth of UM campus paths.",
            "samples": [],
        }
    seen_urls = {s["sourceUrl"] for s in man["samples"] if s.get("sourceUrl")}
    next_id = max([s["id"] for s in man["samples"]] or [0]) + 1

    for query, group, expected, want in GROUPS:
        got = sum(1 for s in man["samples"] if s["photoClass"] == group)
        if got >= want:
            log("skip group %s (has %d)" % (group, got))
            continue
        log("search '%s' for %s (have %d/%d)" % (query, group, got, want))
        res = search(query, 20)
        for it in res:
            if got >= want:
                break
            lic = (it.get("license") or "").lower()
            if lic not in ALLOWED_LICENSE:
                continue
            url = it.get("url") or ""
            if not url or url in seen_urls:
                continue
            w, h = it.get("width") or 0, it.get("height") or 0
            if w < 600 or h < 400:
                continue
            data = fetch(url)
            if not data or len(data) < 15000 or len(data) > 4_000_000:
                log("bytes skip %s %s" % (url[:60], len(data or b"")))
                continue
            fname = "eval_%03d.jpg" % next_id
            with open(os.path.join(OUT, fname), "wb") as f:
                f.write(data)
            man["samples"].append({
                "id": next_id, "file": "eval/" + fname,
                "title": clean(it.get("title") or ""),
                "caption": clean(it.get("title") or "") + ((" - " + clean(it.get("description") or "")) if it.get("description") else ""),
                "author": clean(it.get("creator") or "", 100),
                "license": it.get("license_version") and ("CC " + (it.get("license") or "").upper() + " " + str(it.get("license_version"))) or ("CC0" if lic == "cc0" else lic.upper()),
                "licenseUrl": it.get("license_url") or "",
                "pageUrl": it.get("foreign_landing_url") or "",
                "sourceUrl": url,
                "source": it.get("source") or "",
                "width": w, "height": h,
                "photoClass": group, "expectedClass": expected,
            })
            seen_urls.add(url)
            next_id += 1
            got += 1
            log("saved %s %s %s" % (fname, group, clean(it.get("title") or "")[:60]))
            json.dump(man, open(man_path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
            time.sleep(0.3)
        time.sleep(0.5)

    with open(os.path.join(OUT, "CREDITS.md"), "w", encoding="utf-8") as f:
        f.write("# Evaluation image credits\n\n")
        f.write("CC-licensed photos fetched through the Openverse API for the WIA2007 AI evaluation.\n")
        f.write("Author, licence and source page are recorded per file below and in `manifest.json`.\n\n")
        f.write("| file | title | author | licence | source page |\n|---|---|---|---|---|\n")
        for s in man["samples"]:
            f.write("| %s | %s | %s | %s | %s |\n" % (
                s["file"].split("/")[-1], s.get("title", ""), s.get("author", ""),
                s.get("license", ""), s.get("pageUrl", "")))

    by = {}
    for s in man["samples"]:
        by[s["photoClass"]] = by.get(s["photoClass"], 0) + 1
    log("DONE total=%d %s" % (len(man["samples"]), by))


if __name__ == "__main__":
    main()
