package com.sewagetrace.app

import com.sewagetrace.app.data.OsmRoadService
import com.sewagetrace.app.data.PassabilityEngine
import com.sewagetrace.app.data.WeatherService
import com.sewagetrace.app.model.CampusZone
import com.sewagetrace.app.model.Confidence
import com.sewagetrace.app.model.ForecastHorizon
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.RoutePreference
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.SuspectedType
import com.sewagetrace.app.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 天气解析、道路通行度融合预测与避泥/遮雨路线推荐单元测试 */
class PassabilityEngineTest {

    @Test fun openMeteoJson_parsesCurrentAndFutureHorizons() {
        val sampleJson = """
            {
              "current": {"precipitation": 16.4, "rain": 16.4, "temperature_2m": 25.8},
              "hourly": {
                "precipitation": [16.4, 8.2, 2.0, 0.2],
                "precipitation_probability": [95, 82, 45, 15],
                "temperature_2m": [25.8, 26.4, 27.9, 29.1]
              }
            }
        """.trimIndent()

        val nowSnap = WeatherService.parseOpenMeteoJson(sampleJson, ForecastHorizon.NOW, now = 1_000L)
        assertNotNull(nowSnap)
        assertEquals(WeatherCondition.HEAVY_RAIN, nowSnap!!.condition)
        assertEquals(95, nowSnap.rainProbabilityPct)
        assertTrue(nowSnap.isLive)

        val plus1 = WeatherService.parseOpenMeteoJson(sampleJson, ForecastHorizon.PLUS_1H, now = 1_000L)!!
        assertEquals(WeatherCondition.MODERATE_RAIN, plus1.condition)

        val plus3 = WeatherService.parseOpenMeteoJson(sampleJson, ForecastHorizon.PLUS_3H, now = 1_000L)!!
        assertEquals(WeatherCondition.CLEAR, plus3.condition)
    }

    @Test fun heavyRain_degradesExposedMudPath_whileCoveredWalkwayStaysConvenient() {
        val now = 10_000_000L
        val clear = WeatherService.simulated(WeatherCondition.CLEAR, ForecastHorizon.NOW, now)
        val heavy = WeatherService.simulated(WeatherCondition.HEAVY_RAIN, ForecastHorizon.NOW, now)

        val mudTrail = PassabilityEngine.segments.first { it.id == "seg-tasik-trail" }
        val covered = PassabilityEngine.segments.first { it.id == "seg-science-lib" }

        val trailClear = PassabilityEngine.evaluate(mudTrail, clear, emptyList(), now)
        val trailHeavy = PassabilityEngine.evaluate(mudTrail, heavy, emptyList(), now)
        val coveredHeavy = PassabilityEngine.evaluate(covered, heavy, emptyList(), now)

        assertTrue(trailClear.isConvenient)
        assertTrue(trailHeavy.index > trailClear.index + 35)
        assertTrue(trailHeavy.isAvoidRecommended)
        assertTrue(coveredHeavy.isConvenient)
    }

    @Test fun recentNearbyReports_elevatePredictedObstructionScore() {
        val now = 10_000_000L
        val light = WeatherService.simulated(WeatherCondition.LIGHT_RAIN, ForecastHorizon.NOW, now)
        val fsktmSlope = PassabilityEngine.segments.first { it.id == "seg-fsktm-slope" }

        val withoutReports = PassabilityEngine.evaluate(fsktmSlope, light, emptyList(), now)
        val reports = listOf(
            Report(
                id = "r-1", userId = "u-1", waterbodyName = "FSKTM Slope",
                lat = fsktmSlope.midLat, lng = fsktmSlope.midLng, precision = 30,
                capturedAt = now - 3_600_000L, createdAt = now - 3_600_000L,
                level = SeverityLevel.R4, index = 82, confidence = Confidence.HIGH,
                suspectedType = SuspectedType.DOMESTIC, evidence = emptyList(),
                note = "Muddy runoff", photoPath = "", status = ReportStatus.IN_TICKET, ticketId = "t-1"
            ),
            Report(
                id = "r-2", userId = "u-2", waterbodyName = "FSKTM Slope",
                lat = fsktmSlope.midLat, lng = fsktmSlope.midLng, precision = 30,
                capturedAt = now - 1_800_000L, createdAt = now - 1_800_000L,
                level = SeverityLevel.R3, index = 65, confidence = Confidence.HIGH,
                suspectedType = SuspectedType.DOMESTIC, evidence = emptyList(),
                note = "Blocked drain", photoPath = "", status = ReportStatus.IN_TICKET, ticketId = "t-2"
            )
        )
        val withReports = PassabilityEngine.evaluate(fsktmSlope, light, reports, now)

        assertEquals(2, withReports.nearbyReportCount)
        assertTrue(withReports.index > withoutReports.index + 20)
        assertTrue(withReports.isAvoidRecommended)
    }

    @Test fun routeRecommendation_avoidsMuddyShortcutUnderHeavyRain_andChoosesCoveredDetour() {
        val now = 10_000_000L
        val heavy = WeatherService.simulated(WeatherCondition.HEAVY_RAIN, ForecastHorizon.NOW, now)
        val rec = PassabilityEngine.recommendRoute(
            from = CampusZone.FSKTM,
            to = CampusZone.LIBRARY,
            preference = RoutePreference.COVERED,
            weather = heavy,
            reports = emptyList(),
            now = now
        )
        val chosenIds = rec.recommendedSegments.map { it.segment.id }
        assertFalse(chosenIds.contains("seg-fsktm-slope"))
        assertEquals(listOf("seg-fsktm-covered", "seg-science-lib"), chosenIds)
        assertEquals(100, rec.coveredRatioPct)
        assertTrue(rec.isConvenientOverall)
        assertTrue(rec.avoidedSegments.isNotEmpty())
    }

    @Test fun demoModerateScene_isOnCampusWithinCorroborationRadius() {
        val scene = com.sewagetrace.app.ai.DemoScene.MODERATE
        assertTrue(com.sewagetrace.app.data.Campus.contains(scene.lat, scene.lng))
        // 确认落在两个预置 72h 校园泥泞/积水上报 300m 半径内，保证 3 人印证提级演示可触发
        val distToTasik = com.sewagetrace.app.data.TicketService.distMeters(scene.lat, scene.lng, 3.1220, 101.6552)
        val distToFsktm = com.sewagetrace.app.data.TicketService.distMeters(scene.lat, scene.lng, 3.1228, 101.6544)
        assertTrue(distToTasik <= 300.0)
        assertTrue(distToFsktm <= 300.0)
    }

    @Test fun osmRoadService_parsesCurvedGeoJson_andAllSegmentsFollowRealOsmPaths() {
        val sampleOsrm = """
            {
              "code": "Ok",
              "routes": [{
                "distance": 420.5,
                "duration": 310.0,
                "geometry": {
                  "type": "LineString",
                  "coordinates": [
                    [101.6505, 3.1282],
                    [101.6512, 3.1271],
                    [101.6524, 3.1255],
                    [101.6539, 3.1232]
                  ]
                }
              }]
            }
        """.trimIndent()
        val parsed = OsmRoadService.parseRouteCoordinates(sampleOsrm)
        assertNotNull(parsed)
        assertEquals(4, parsed!!.size)
        assertEquals(3.1282, parsed.first().lat, 0.0001)
        assertEquals(101.6539, parsed.last().lng, 0.0001)

        // 所有 10 条 UM 路段均应具备真实多节点 OSM 道路折线（>= 10 个拐点，而非 2 点直线）
        assertEquals(10, PassabilityEngine.segments.size)
        PassabilityEngine.segments.forEach { seg ->
            assertTrue("Segment ${seg.id} should have curved OSM waypoints", seg.waypoints.size >= 10)
        }
    }

    @Test fun heavyRainDemoScenario_flagsExposedPathsAvoidWhileKeepingCoveredPathsPassable() {
        val heavy = WeatherService.simulated(WeatherCondition.HEAVY_RAIN, ForecastHorizon.NOW, now = 10_000_000L)
        assertTrue(heavy.rainMmPerHour >= 30.0)
        assertFalse(heavy.isLive)

        val forecasts = PassabilityEngine.evaluateAll(heavy, emptyList(), now = 10_000_000L)
        val exposedAvoid = forecasts.filter { !it.segment.hasCoveredWalkway && it.isAvoidRecommended }
        val coveredPassable = forecasts.filter { it.segment.hasCoveredWalkway && it.isConvenient }
        assertTrue("Expected >= 3 muddy/flooded open paths under Heavy Rain Test", exposedAvoid.size >= 3)
        assertTrue("Expected >= 5 covered walkways passable under Heavy Rain Test", coveredPassable.size >= 5)
    }
}
