package com.sewagetrace.app

import com.sewagetrace.app.data.Campus
import com.sewagetrace.app.data.CoarseLocation
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.data.MarkerService
import com.sewagetrace.app.model.Agency
import com.sewagetrace.app.model.AgencyType
import com.sewagetrace.app.model.LevelSource
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.SeverityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 地图标记 CRUD 的业务规则 + 校内/校外两层受理 */
class MarkerAndCampusTest {

    private fun agency(id: String, type: AgencyType, lat: Double, lng: Double) =
        Agency(id, id, id, type, "", null, "", lat, lng)

    @Before fun setUp() {
        DemoRepo.reports.loadSilently(emptyList())
        DemoRepo.tickets.loadSilently(emptyList())
        DemoRepo.agencies.clear()
        DemoRepo.agencies += agency("um-jpphb", AgencyType.CAMPUS, 3.1216, 101.6562)
        DemoRepo.agencies += agency("um-kk-office", AgencyType.CAMPUS, 3.1176, 101.6500)
        DemoRepo.agencies += agency("gov-kl-001", AgencyType.GOVERNMENT, 3.1578, 101.7118)
        DemoRepo.agencies += agency("gov-kl-002", AgencyType.GOVERNMENT, 3.1660, 101.6950)
    }

    // ---------------------------------------------------------------- 校内 / 校外

    @Test fun campusReport_goesToNearestCampusUnit() {
        assertEquals("um-kk-office", Campus.firstResponder(3.1178, 101.6508)?.id)   // 宿舍排水渠
        assertEquals("um-jpphb", Campus.firstResponder(3.1222, 101.6548)?.id)       // Tasik Varsiti
    }

    @Test fun offCampusReport_goesToExternalAuthority() {
        val a = Campus.firstResponder(3.1490, 101.6960)                             // Klang River
        assertEquals(AgencyType.GOVERNMENT, a?.type)
    }

    @Test fun referral_isAlwaysAnExternalAuthority() {
        assertEquals(AgencyType.GOVERNMENT, Campus.externalReferral(3.1222, 101.6548)?.type)
    }

    @Test fun geofence_boundaries() {
        assertTrue(Campus.contains(Campus.LAT, Campus.LNG))
        assertTrue(Campus.contains(3.1272, 101.6505))    // FSKTM 一带（演示用户位置）
        assertFalse(Campus.contains(3.1290, 101.6860))   // Bangsar
    }

    // ---------------------------------------------------------------- 标记 CRUD

    @Test fun create_makesManualDraftWithManualLevel() {
        val r = MarkerService.create("u-me", "  Drain behind KK12  ", SeverityLevel.R3, "oily sheen", 3.118, 101.651, 50, now = 1_000L)
        assertEquals(ReportStatus.DRAFT, r.status)
        assertEquals(Report.ENGINE_MANUAL, r.engine)
        assertEquals("Drain behind KK12", r.waterbodyName)
        assertEquals(SeverityLevel.R3, r.manualLevel)
        assertEquals(SeverityLevel.R3, r.effectiveLevel)
        assertEquals(LevelSource.MANUAL, r.levelSource)
        assertEquals(1, DemoRepo.reports.size)
    }

    @Test fun update_manualMarker_changesLevelItself() {
        val r = MarkerService.create("u-me", "A", SeverityLevel.R1, "", 3.118, 101.651, 50)
        val u = MarkerService.update(r.id, "u-me", "B", SeverityLevel.R4, "worse now")!!
        assertEquals("B", u.waterbodyName)
        assertEquals(SeverityLevel.R4, u.level)
        assertEquals(MarkerService.representativeIndex(SeverityLevel.R4), u.index)
    }

    @Test fun update_photoReport_keepsAiVerdict_andRoutesByMax() {
        val ai = MarkerService.create("u-me", "A", SeverityLevel.R3, "", 3.118, 101.651, 50)
            .copy(engine = Report.ENGINE_LOCAL, manualLevel = null, levelSource = LevelSource.AI)
        DemoRepo.updateReport(ai)
        val u = MarkerService.update(ai.id, "u-me", "A", SeverityLevel.R1, "")!!
        assertEquals(SeverityLevel.R3, u.level)            // AI 结论不变
        assertEquals(SeverityLevel.R1, u.manualLevel)
        assertEquals(SeverityLevel.R3, u.effectiveLevel)   // 人工只能上调，不能下调
        assertEquals(LevelSource.MANUAL, u.levelSource)
    }

    @Test fun othersMarkers_cannotBeTouched() {
        val r = MarkerService.create("u-other", "A", SeverityLevel.R2, "", 3.118, 101.651, 50)
        assertNull(MarkerService.update(r.id, "u-me", "hacked", SeverityLevel.R0, ""))
        assertNull(MarkerService.move(r.id, "u-me", 0.0, 0.0))
        assertFalse(MarkerService.delete(r.id, "u-me"))
        assertFalse(MarkerService.canEdit(r, null))
        assertEquals(1, DemoRepo.reports.size)
    }

    @Test fun move_and_delete_ownDraft() {
        val r = MarkerService.create("u-me", "A", SeverityLevel.R2, "", 3.118, 101.651, 50)
        val m = MarkerService.move(r.id, "u-me", 3.1200, 101.6550)
        assertNotNull(m)
        // NFR-2：移动后的坐标按 50 m 精度吸附到网格中心（误差不超过半格 ≈ 25 m）
        assertEquals(3.1200, DemoRepo.reports.single().lat, 0.00025)
        assertEquals(101.6550, DemoRepo.reports.single().lng, 0.00025)
        assertEquals(50, DemoRepo.reports.single().precision)
        assertTrue(MarkerService.delete(r.id, "u-me"))
        assertTrue(DemoRepo.reports.isEmpty())
    }

    @Test fun reportInTicket_canBeEdited_butNotMovedOrDeleted() {
        val r = MarkerService.create("u-me", "A", SeverityLevel.R3, "", 3.118, 101.651, 50)
        val latSaved = r.lat
        DemoRepo.updateReport(r.copy(status = ReportStatus.IN_TICKET, ticketId = "t-1"))
        assertNotNull(MarkerService.update(r.id, "u-me", "Renamed", SeverityLevel.R3, ""))
        assertNull(MarkerService.move(r.id, "u-me", 3.12, 101.65))
        assertFalse(MarkerService.delete(r.id, "u-me"))
        assertEquals(latSaved, DemoRepo.reports.single().lat, 1e-9)
    }

    @Test fun coarseLocation_snapsToSelectedGrid_regardlessOfRounding() {
        val (lat50, _) = CoarseLocation.round(3.1210, 101.6540, 50)
        val (lat500, _) = CoarseLocation.round(3.1210, 101.6540, 500)
        val (lat1k, _) = CoarseLocation.round(3.1210, 101.6540, 1000)
        // 精度越粗，网格越稀疏：1 km 结果必须落在 0.001° 级别的格点附近
        assertTrue(kotlin.math.abs(lat50 - 3.1210) <= 0.0005)
        assertTrue(kotlin.math.abs(lat500 - 3.1210) <= 0.0045)
        assertTrue(kotlin.math.abs(lat1k - 3.1210) <= 0.0090)
        assertEquals(3.1210, lat50, 0.0005)
        assertEquals(CoarseLocation.round(3.1210, 101.6540, 1000).first, lat1k, 0.0000001)
        // 同一点重复计算必须稳定（幂等）
        assertEquals(lat50, CoarseLocation.round(lat50, 101.6540, 50).first, 0.0000001)
        // 非法精度会被归一到最近允许档位
        assertEquals(50, CoarseLocation.normalizePrecision(12))
        assertEquals(1000, CoarseLocation.normalizePrecision(2000))
    }
}
