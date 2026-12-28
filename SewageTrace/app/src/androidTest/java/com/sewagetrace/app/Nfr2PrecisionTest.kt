package com.sewagetrace.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sewagetrace.app.data.AppContextHolder
import com.sewagetrace.app.data.CoarseLocation
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.data.MarkerService
import com.sewagetrace.app.data.ReportFlow
import com.sewagetrace.app.model.SeverityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

/**
 * NFR-2 实测（位置精度）：在设备上把坐标按 50 m / 500 m / 1 km 三档实际写库，
 * 验证存储坐标确实被吸附到粗网格、且精度档位被规范化。
 *
 * 输出写到 `files/eval/precision_test.csv`（宿主脚本 adb pull），
 * 取代旧证据里「只存 precision 不改坐标」的 draft-precision.csv。
 */
@RunWith(AndroidJUnit4::class)
class Nfr2PrecisionTest {

    private lateinit var ctx: android.content.Context

    @Before fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
        AppContextHolder.init(ctx)
        DemoRepo.reports.loadSilently(emptyList())
        DemoRepo.tickets.loadSilently(emptyList())
    }

    @Test fun storedCoordinates_snappedBySelectedPrecision() {
        val refLat = 3.1209
        val refLng = 101.6538
        val rows = StringBuilder("precision_m,input_lat,input_lon,stored_lat,stored_lon,shift_m\n")

        for (p in listOf(50, 500, 1000)) {
            val r = MarkerService.create(
                userId = "u-prec", name = "precision test $p", level = SeverityLevel.R3,
                note = "", lat = refLat, lng = refLng, precision = p, now = 10_000L + p
            )
            assertEquals("precision stored", p, r.precision)
            assertTrue("latitude must be snapped", abs(r.lat - refLat) > 1e-7 || abs(r.lng - refLng) > 1e-7)
            val shift = Math.hypot(
                (r.lat - refLat) * 111_320.0,
                (r.lng - refLng) * 111_320.0 * Math.cos(Math.toRadians(refLat))
            )
            // 一格对角线的最大位移约为 precision * sqrt(2)；再留 5% 余量
            assertTrue("shift ${shift}m must be < ${p}s grid", shift <= p * Math.sqrt(2.0) * 1.05)
            rows.append("$p,$refLat,$refLng,${r.lat},${r.lng},${"%.1f".format(shift)}\n")
        }

        // 重复同一坐标同一精度必须得到相同结果（幂等，不会逐次漂移）
        val a = CoarseLocation.round(refLat, refLng, 1000)
        val b = CoarseLocation.round(a.first, a.second, 1000)
        assertEquals(a.first, b.first, 1e-12)
        assertEquals(a.second, b.second, 1e-12)

        // 不允许的精度值会被归到最近档位（旧值 12 → 50）
        assertEquals(50, CoarseLocation.normalizePrecision(12))

        val outDir = File(ctx.getExternalFilesDir(null), "eval").apply { mkdirs() }
        File(outDir, "precision_test.csv").writeText(rows.toString())
    }

    @Test fun reportSubmit_usesCoarseCoordinates_and_dedupeStillWorks() {
        DemoRepo.users.loadSilently(listOf(
            com.sewagetrace.app.model.User(
                id = "u-p", nickname = "Prec", phone = "1", city = "Kuala Lumpur",
                realName = true, anonymous = false, createdAt = 1L, isDemoUser = true,
                studentEmail = "p@siswa.um.edu.my"
            )
        ))
        DemoRepo.login("u-p")
        val mk = {
            com.sewagetrace.app.ai.AnalysisResult(
                index = 60, level = SeverityLevel.R3,
                confidence = com.sewagetrace.app.model.Confidence.HIGH,
                suspectedType = com.sewagetrace.app.model.SuspectedType.DOMESTIC,
                evidence = emptyList(), modelVersion = "rain-rule-2.0.0", elapsedMs = 1
            )
        }
        val res = ReportFlow.submit(
            sceneId = null, analysis = mk(), photoPath = "", waterbody = "Prec test",
            lat = 3.1222, lng = 101.6548, note = "", autoReport = true,
            manualLevel = SeverityLevel.R3, locationPrecision = 1000, now = 50_000L
        )
        val reported = (res as? com.sewagetrace.app.data.SubmitOutcome.Reported)?.report
        assertTrue("report should be submitted", reported != null)
        // 存库坐标必须是与 1 km 网格对齐后的值，而不是 3.1222 / 101.6548 原始坐标
        assertFalse(
            "lat stored raw", abs(reported!!.lat - 3.1222) < 1e-9 && abs(reported.lng - 101.6548) < 1e-9
        )
        assertEquals(1000, reported.precision)
    }
}
