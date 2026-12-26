package com.sewagetrace.app.data

import com.sewagetrace.app.model.CampusSegment
import com.sewagetrace.app.model.GeoPoint
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * 实时 OpenStreetMap 步行路网几何客户端：
 *  - 调用免 API Key 的公开 OSM 步行路由接口（主：routing.openstreetmap.de，备：router.project-osrm.org），
 *    按各路段真实起终点与途径锚点拉取贴合地图道路/步道的 GeoJSON 折线；
 *  - 离线或网络超时时自动回退至同源预提取的 [UmOsmWaypoints]，始终保证道路严丝合缝贴合底图，绝不退化成两点直线。
 */
object OsmRoadService {

    private val ENDPOINTS = listOf(
        "https://routing.openstreetmap.de/routed-foot/route/v1/foot/",
        "https://router.project-osrm.org/route/v1/foot/"
    )

    fun buildRouteUrl(baseUrl: String, anchors: List<GeoPoint>): String {
        val coordStr = anchors.joinToString(";") { pt ->
            String.format(Locale.US, "%.5f,%.5f", pt.lng, pt.lat)
        }
        return "${baseUrl}${coordStr}?overview=simplified&geometries=geojson"
    }

    /** 联网按地图真实路网拉取单条路段的步行折线 */
    fun fetchSegmentGeometry(segment: CampusSegment): List<GeoPoint>? {
        if (segment.routingAnchors.size < 2) return null
        for (base in ENDPOINTS) {
            val url = buildRouteUrl(base, segment.routingAnchors)
            val body = httpGet(url) ?: continue
            val parsed = parseRouteCoordinates(body)
            if (parsed != null && parsed.size >= 2) return parsed
        }
        return null
    }

    /** 联网批量拉取多条校园路段的实时 OSM 道路几何 */
    fun fetchAllLiveGeometries(segments: List<CampusSegment>): Map<String, List<GeoPoint>> {
        val out = LinkedHashMap<String, List<GeoPoint>>()
        for (seg in segments) {
            val pts = fetchSegmentGeometry(seg)
            if (pts != null && pts.size >= 2) {
                out[seg.id] = pts
            }
        }
        return out
    }

    /** 解析 OSRM / OSM 路由返回的 GeoJSON LineString 坐标（纯函数，便于 JVM 单元测试） */
    fun parseRouteCoordinates(json: String): List<GeoPoint>? = runCatching {
        val root = JSONObject(json)
        val routes = root.optJSONArray("routes") ?: return null
        if (routes.length() == 0) return null
        val geom = routes.getJSONObject(0).optJSONObject("geometry") ?: return null
        val coords = geom.optJSONArray("coordinates") ?: return null
        val pts = ArrayList<GeoPoint>(coords.length())
        for (i in 0 until coords.length()) {
            val pair = coords.optJSONArray(i) ?: continue
            if (pair.length() < 2) continue
            val lng = pair.optDouble(0, Double.NaN)
            val lat = pair.optDouble(1, Double.NaN)
            if (!lat.isNaN() && !lng.isNaN()) {
                pts.add(GeoPoint(lat = lat, lng = lng))
            }
        }
        pts.takeIf { it.size >= 2 }
    }.getOrNull()

    private fun httpGet(urlStr: String): String? {
        val conn = runCatching {
            (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 6_000
                setRequestProperty("User-Agent", "UMRainPath/2.0 (Universiti Malaya WIA2007)")
                setRequestProperty("Accept", "application/json")
            }
        }.getOrNull() ?: return null
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
