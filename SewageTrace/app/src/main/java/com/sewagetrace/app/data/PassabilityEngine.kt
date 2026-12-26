package com.sewagetrace.app.data

import com.sewagetrace.app.model.CampusSegment
import com.sewagetrace.app.model.CampusZone
import com.sewagetrace.app.model.GeoPoint
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.RoutePreference
import com.sewagetrace.app.model.RouteRecommendation
import com.sewagetrace.app.model.SegmentForecast
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.WeatherSnapshot
import java.util.PriorityQueue
import kotlin.math.roundToInt

/**
 * UM 校园雨季道路通行度预测与避泥/遮雨路线引擎。
 *
 * 融合预测公式（与 README 文档一致）：
 *   通行阻碍预测分 = 40% × 降雨与天气强度因子
 *                  + 35% × 近期众包上报因子（72h 内、320m 内，按时间衰减 + 多人印证加权）
 *                  + 25% × 路段固有易涝/泥泞先验
 *
 * 遮雨连廊（hasCoveredWalkway = true）可显著削弱降雨直击与泥泞风险（降雨因子折减至 30%）。
 * 所有 10 条路段的几何折线均来自 OpenStreetMap 真实校园步行路网（[UmOsmWaypoints] + [OsmRoadService]）。
 */
object PassabilityEngine {

    private const val HOUR_MS = 3_600_000L
    private const val WINDOW_HOURS = 72.0
    private const val NEARBY_RADIUS_M = 320.0

    private fun segment(
        id: String,
        name: String,
        fromZone: CampusZone,
        toZone: CampusZone,
        hasCoveredWalkway: Boolean,
        intrinsicRisk: Int,
        walkMinutes: Int,
        surfaceType: String,
        via: GeoPoint? = null
    ): CampusSegment {
        val anchors = buildList {
            add(GeoPoint(fromZone.lat, fromZone.lng))
            if (via != null) add(via)
            add(GeoPoint(toZone.lat, toZone.lng))
        }
        val pts = UmOsmWaypoints.polylines[id] ?: anchors
        return CampusSegment(
            id = id,
            name = name,
            startLat = fromZone.lat,
            startLng = fromZone.lng,
            endLat = toZone.lat,
            endLng = toZone.lng,
            fromZone = fromZone,
            toZone = toZone,
            hasCoveredWalkway = hasCoveredWalkway,
            intrinsicRisk = intrinsicRisk,
            walkMinutes = walkMinutes,
            surfaceType = surfaceType,
            routingAnchors = anchors,
            waypoints = pts
        )
    }

    /** UM 主校区 10 条真实道路步行网（同时包含易泥泞露天捷径与遮雨连廊替代路线） */
    val segments: List<CampusSegment> = listOf(
        segment(
            id = "seg-fsktm-slope",
            name = "FSKTM West Slope – Lingkungan Budi Path",
            fromZone = CampusZone.FSKTM, toZone = CampusZone.LIBRARY,
            hasCoveredWalkway = false, intrinsicRisk = 78, walkMinutes = 16,
            surfaceType = "Exposed slope & roadside verge",
            via = GeoPoint(3.1236, 101.6508)
        ),
        segment(
            id = "seg-fsktm-covered",
            name = "FSKTM – Faculty of Science Covered Link",
            fromZone = CampusZone.FSKTM, toZone = CampusZone.SCIENCE,
            hasCoveredWalkway = true, intrinsicRisk = 16, walkMinutes = 14,
            surfaceType = "Covered concrete walkway"
        ),
        segment(
            id = "seg-science-lib",
            name = "Faculty of Science – Central Library Spine",
            fromZone = CampusZone.SCIENCE, toZone = CampusZone.LIBRARY,
            hasCoveredWalkway = true, intrinsicRisk = 14, walkMinutes = 5,
            surfaceType = "Covered main walkway"
        ),
        segment(
            id = "seg-tasik-trail",
            name = "Tasik Varsiti Lakeside Trail",
            fromZone = CampusZone.LIBRARY, toZone = CampusZone.TASIK_VARSITI,
            hasCoveredWalkway = false, intrinsicRisk = 84, walkMinutes = 9,
            surfaceType = "Unpaved lakeside footpath",
            via = GeoPoint(3.1195, 101.6568)
        ),
        segment(
            id = "seg-tasik-science",
            name = "DTC – Faculty of Science Paved Link",
            fromZone = CampusZone.TASIK_VARSITI, toZone = CampusZone.SCIENCE,
            hasCoveredWalkway = true, intrinsicRisk = 22, walkMinutes = 8,
            surfaceType = "Sheltered paved path"
        ),
        segment(
            id = "seg-kk12-drain",
            name = "KK12 – Tasik Varsiti Lowland Road",
            fromZone = CampusZone.KK12, toZone = CampusZone.TASIK_VARSITI,
            hasCoveredWalkway = false, intrinsicRisk = 74, walkMinutes = 16,
            surfaceType = "Steep exposed roadside path",
            via = GeoPoint(3.1215, 101.6588)
        ),
        segment(
            id = "seg-kk12-kk5",
            name = "KK12 – KK5 Sheltered Link",
            fromZone = CampusZone.KK12, toZone = CampusZone.KK5,
            hasCoveredWalkway = true, intrinsicRisk = 20, walkMinutes = 5,
            surfaceType = "Covered residential walkway"
        ),
        segment(
            id = "seg-kk5-science",
            name = "KK5 – Faculty of Science Covered Arcade",
            fromZone = CampusZone.KK5, toZone = CampusZone.SCIENCE,
            hasCoveredWalkway = true, intrinsicRisk = 18, walkMinutes = 18,
            surfaceType = "Covered campus walkway"
        ),
        segment(
            id = "seg-lib-eng",
            name = "Library – Engineering West Lowland Path",
            fromZone = CampusZone.LIBRARY, toZone = CampusZone.ENGINEERING,
            hasCoveredWalkway = false, intrinsicRisk = 76, walkMinutes = 11,
            surfaceType = "Low-lying roadside path",
            via = GeoPoint(3.1186, 101.6538)
        ),
        segment(
            id = "seg-tasik-eng",
            name = "DTC – Engineering Elevated Covered Walk",
            fromZone = CampusZone.TASIK_VARSITI, toZone = CampusZone.ENGINEERING,
            hasCoveredWalkway = true, intrinsicRisk = 20, walkMinutes = 6,
            surfaceType = "Elevated covered walkway"
        )
    )

    fun evaluateAll(
        weather: WeatherSnapshot,
        reports: List<Report>,
        now: Long = System.currentTimeMillis()
    ): List<SegmentForecast> = segments.map { evaluate(it, weather, reports, now) }

    fun evaluate(
        segment: CampusSegment,
        weather: WeatherSnapshot,
        reports: List<Report>,
        now: Long = System.currentTimeMillis()
    ): SegmentForecast {
        val rawWeather = weatherFactor(weather)
        val effectiveWeather = if (segment.hasCoveredWalkway) rawWeather * 0.30 else rawWeather

        val nearby = reports.filter { r ->
            r.status != ReportStatus.DRAFT &&
                r.status != ReportStatus.REJECTED &&
                now - r.createdAt in 0L..(WINDOW_HOURS.toLong() * HOUR_MS) &&
                minDistanceToSegment(r.lat, r.lng, segment) <= NEARBY_RADIUS_M
        }
        val reportScore = reportFactor(nearby, now)
        val intrinsic = if (weather.rainMmPerHour < 0.4 && nearby.isEmpty()) {
            segment.intrinsicRisk * 0.25
        } else {
            segment.intrinsicRisk.toDouble()
        }

        val total = (0.40 * effectiveWeather + 0.35 * reportScore + 0.25 * intrinsic)
            .roundToInt()
            .coerceIn(0, 100)
        return SegmentForecast(
            segment = segment,
            index = total,
            level = SeverityLevel.of(total),
            nearbyReportCount = nearby.size
        )
    }

    /** 基于 Dijkstra 规划两点间的避泥/遮雨推荐路线 */
    fun recommendRoute(
        from: CampusZone,
        to: CampusZone,
        preference: RoutePreference,
        weather: WeatherSnapshot,
        reports: List<Report>,
        now: Long = System.currentTimeMillis()
    ): RouteRecommendation {
        val forecasts = evaluateAll(weather, reports, now)
        if (from == to) {
            return RouteRecommendation(
                from = from, to = to, preference = preference,
                recommendedSegments = emptyList(),
                avoidedSegments = forecasts.filter { it.isAvoidRecommended }.sortedByDescending { it.index }.take(3),
                worstLevel = SeverityLevel.R0, totalMinutes = 0, coveredRatioPct = 100
            )
        }

        val adj = mutableMapOf<CampusZone, MutableList<Pair<CampusZone, SegmentForecast>>>()
        forecasts.forEach { sf ->
            adj.getOrPut(sf.segment.fromZone) { mutableListOf() }.add(sf.segment.toZone to sf)
            adj.getOrPut(sf.segment.toZone) { mutableListOf() }.add(sf.segment.fromZone to sf)
        }

        val dist = mutableMapOf<CampusZone, Double>().withDefault { Double.POSITIVE_INFINITY }
        val prev = mutableMapOf<CampusZone, Pair<CampusZone, SegmentForecast>>()
        val pq = PriorityQueue<Pair<CampusZone, Double>>(compareBy { it.second })
        dist[from] = 0.0
        pq.add(from to 0.0)

        while (pq.isNotEmpty()) {
            val (u, d) = pq.poll() ?: break
            if (d > dist.getValue(u)) continue
            if (u == to) break
            adj[u].orEmpty().forEach { (v, sf) ->
                val nd = d + edgeCost(sf, preference)
                if (nd < dist.getValue(v)) {
                    dist[v] = nd
                    prev[v] = u to sf
                    pq.add(v to nd)
                }
            }
        }

        val path = mutableListOf<SegmentForecast>()
        var cur = to
        while (cur != from) {
            val step = prev[cur] ?: break
            path.add(step.second)
            cur = step.first
        }
        path.reverse()

        val chosenIds = path.map { it.segment.id }.toSet()
        val avoided = forecasts.filter { it.segment.id !in chosenIds && it.isAvoidRecommended }
            .sortedByDescending { it.index }
            .take(3)
        val totalMin = path.sumOf { it.segment.walkMinutes }
        val coveredMin = path.filter { it.segment.hasCoveredWalkway }.sumOf { it.segment.walkMinutes }
        val coveredPct = if (totalMin == 0) 100 else ((coveredMin * 100.0) / totalMin).roundToInt()
        val worst = path.maxByOrNull { it.level.rank }?.level ?: SeverityLevel.R0

        return RouteRecommendation(
            from = from,
            to = to,
            preference = preference,
            recommendedSegments = path,
            avoidedSegments = avoided,
            worstLevel = worst,
            totalMinutes = totalMin,
            coveredRatioPct = coveredPct
        )
    }

    private fun weatherFactor(w: WeatherSnapshot): Double {
        val base = w.condition.weatherScore.toDouble()
        val rainBonus = (w.rainMmPerHour * 1.4).coerceAtMost(20.0)
        val probWeight = (w.rainProbabilityPct / 100.0) * 10.0
        return (base * 0.78 + rainBonus + probWeight).coerceIn(0.0, 100.0)
    }

    private fun reportFactor(nearby: List<Report>, now: Long): Double {
        if (nearby.isEmpty()) return 0.0
        val peak = nearby.maxOf { r ->
            val ageHours = ((now - r.createdAt).coerceAtLeast(0L)).toDouble() / HOUR_MS
            val decay = (1.0 - ageHours / WINDOW_HOURS).coerceIn(0.25, 1.0)
            val baseSeverity = maxOf(r.index, MarkerService.representativeIndex(r.effectiveLevel))
            baseSeverity * decay
        }
        val distinctReporters = nearby.map { it.userId }.distinct().size
        val corroborationBoost = ((distinctReporters - 1).coerceAtLeast(0) * 12).toDouble()
        return (peak + corroborationBoost).coerceIn(0.0, 100.0)
    }

    private fun edgeCost(sf: SegmentForecast, pref: RoutePreference): Double {
        val minutes = sf.segment.walkMinutes.toDouble()
        val risk = sf.index.toDouble()
        val uncoveredPenalty = if (sf.segment.hasCoveredWalkway) 0.0 else 1.0
        return when (pref) {
            RoutePreference.COVERED -> minutes + risk * 0.35 + uncoveredPenalty * 16.0
            RoutePreference.AVOID_MUD -> minutes + risk * 0.55 + if (sf.isAvoidRecommended) 30.0 else 0.0
            RoutePreference.BALANCED -> minutes + risk * 0.18 + uncoveredPenalty * 3.0
        }
    }

    /** 计算点到整条真实 OSM 道路折线的最短距离（米） */
    private fun minDistanceToSegment(lat: Double, lng: Double, seg: CampusSegment): Double =
        seg.waypoints.minOfOrNull { pt -> TicketService.distMeters(lat, lng, pt.lat, pt.lng) }
            ?: TicketService.distMeters(lat, lng, seg.midLat, seg.midLng)
}
