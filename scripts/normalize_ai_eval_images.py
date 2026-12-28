"""Normalize the evaluation image set: resize, renumber, rebuild manifest + credits."""
import json
import os
from PIL import Image

BASE = r"d:\Project for Everything\Mobile phone Application\wastewater treatment system\SewageTrace-repo"
D = os.path.join(BASE, "SewageTrace", "app", "src", "androidTest", "assets", "eval")

man = json.load(open(os.path.join(D, "manifest.json"), encoding="utf-8"))
samples = man["samples"]

# 组顺序固定，便于在文档与 CSV 里稳定呈现
ORDER = ["flood", "heavy_rain", "wet_road", "dry", "night", "non_road"]
samples.sort(key=lambda s: (ORDER.index(s["photoClass"]), s["id"]))

new_samples = []
rename = {}
for i, s in enumerate(samples, start=1):
    old = os.path.join(D, s["file"].split("/")[-1])
    newname = "eval_%03d.jpg" % i
    rename[old] = os.path.join(D, newname)
    new_samples.append(s)

# 先把所有文件读进内存再统一写，避免重命名互相覆盖
loaded = {}
for old, new in rename.items():
    loaded[new] = Image.open(old).convert("RGB")

for p in list(rename.keys()) + list(rename.values()):
    if os.path.exists(p):
        os.remove(p)

for i, s in enumerate(new_samples, start=1):
    fname = "eval_%03d.jpg" % i
    im = loaded[os.path.join(D, fname)]
    im.thumbnail((1024, 1024))
    im.save(os.path.join(D, fname), "JPEG", quality=82, optimize=True)
    s["id"] = i
    s["file"] = "eval/" + fname

json.dump(man, open(os.path.join(D, "manifest.json"), "w", encoding="utf-8"),
          ensure_ascii=False, indent=2)

with open(os.path.join(D, "CREDITS.md"), "w", encoding="utf-8") as f:
    f.write("# Evaluation image credits\n\n")
    f.write("CC-licensed photos fetched through the Openverse API for the WIA2007 AI evaluation. "
            "Author, licence and source page are recorded per file below and in `manifest.json`.\n\n")
    f.write("| file | title | author | licence | source page |\n|---|---|---|---|---|\n")
    for s in new_samples:
        f.write("| %s | %s | %s | %s | %s |\n" % (
            s["file"].split("/")[-1], s.get("title", ""), s.get("author", ""),
            s.get("license", ""), s.get("pageUrl", "")))

by = {}
for s in new_samples:
    by[s["photoClass"]] = by.get(s["photoClass"], 0) + 1
print("total", len(new_samples), by)
for s in new_samples:
    print(s["id"], s["photoClass"], s["expectedClass"], "|", s["title"][:60])
