package com.sewagetrace.app

import com.sewagetrace.app.ai.DemoScene
import com.sewagetrace.app.data.Campus
import com.sewagetrace.app.data.CoarseLocation
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.data.RankService
import com.sewagetrace.app.data.ReportFlow
import com.sewagetrace.app.data.SubmitOutcome
import com.sewagetrace.app.data.TicketService
import com.sewagetrace.app.model.Agency
import com.sewagetrace.app.model.AgencyType
import com.sewagetrace.app.model.Confidence
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.SuspectedType
import com.sewagetrace.app.model.User
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportingRulesTest {
    private val day = 86_400_000L
    private val now = 40 * day
    private val users = (1..6).map {
        User("u$it", "User $it", "", if (it == 1) "Petaling Jaya" else "Kuala Lumpur",
            realName = true, anonymous = it == 1, createdAt = it.toLong(), avatarPreset = "leaf")
    }
    private val report = Report(
        id = "a", userId = "u1", waterbodyName = "Tasik Varsiti low path",
        lat = Campus.TASIK_LOW_PATH.lat, lng = Campus.TASIK_LOW_PATH.lng, precision = 50,
        capturedAt = now, createdAt = now, level = SeverityLevel.R4, index = 86,
        confidence = Confidence.HIGH, suspectedType = SuspectedType.UNKNOWN,
        evidence = emptyList(), note = "", photoPath = "", status = ReportStatus.IN_TICKET
    )

    @After fun clearRepo() {
        DemoRepo.users.loadSilently(emptyList())
        DemoRepo.reports.loadSilently(emptyList())
        DemoRepo.tickets.loadSilently(emptyList())
        DemoRepo.ticketLogs.loadSilently(emptyList())
        DemoRepo.agencies.clear()
    }

    @Test fun p4UsesTasikWatchpointAndKeepsCampusPrimaryWithExternalReferral() {
        val scene = DemoScene.HEAVY
        assertEquals(report.waterbodyName, scene.waterbody)
        assertEquals(3.1195, scene.lat, 0.0001)
        assertEquals(101.6568, scene.lng, 0.0001)
        DemoRepo.agencies.clear()
        DemoRepo.agencies += Agency("um", "UM", "", AgencyType.CAMPUS, "", null, "", 3.1202, 101.6558)
        DemoRepo.agencies += Agency("kl", "KL", "", AgencyType.GOVERNMENT, "", null, "", 3.106, 101.668)
        for (precision in CoarseLocation.ALLOWED) {
            val (lat, lng) = CoarseLocation.round(scene.lat, scene.lng, precision)
            val ticket = TicketService.createTicket(report.copy(lat = lat, lng = lng), users.first(), now + precision)
            assertEquals(Campus.REGION, ticket.region)
            assertEquals("um", ticket.agencyId)
            assertEquals("KL", ticket.referredAgencyName)
        }
    }

    @Test fun p3AndP4AllowTwoTicketsButOnlyOnePointAtDefaultPrecision() {
        fun point(scene: DemoScene) = CoarseLocation.round(scene.lat, scene.lng, 50)
        val (lat, lng) = point(DemoScene.HEAVY)
        val (otherLat, otherLng) = point(DemoScene.MODERATE)
        val first = report.copy(lat = lat, lng = lng)
        val second = report.copy(id = "b", lat = otherLat, lng = otherLng, createdAt = now + 1)
        DemoRepo.reports.loadSilently(listOf(first))
        assertNull(ReportFlow.checkTicketLimits("u1", otherLat, otherLng, now + 1))
        assertFalse(RankService.countsForRank(second, listOf(first, second)))
    }

    @Test fun duplicateUsesLatestMatchAndIncludesThe24HourBoundary() {
        val older = report.copy(id = "older", createdAt = now - 1000)
        val existing = listOf(older, report)
        DemoRepo.reports.loadSilently(existing)
        fun check(at: Long) = ReportFlow.checkTicketLimits("u1", report.lat, report.lng, at)
        val duplicate = check(now) as SubmitOutcome.Duplicate
        assertEquals(report, duplicate.existing)
        assertEquals(now + day + 1, duplicate.retryAt)
        assertTrue(check(now + day) is SubmitOutcome.Duplicate)
        assertNull(check(duplicate.retryAt))
        assertEquals(existing, DemoRepo.reports.toList())
    }

    @Test fun ticketLimitUses200MetresAndIgnoresOtherPeopleDraftsAndRejections() {
        DemoRepo.reports.loadSilently(listOf(
            report.copy(userId = "other"), report.copy(id = "draft", status = ReportStatus.DRAFT),
            report.copy(id = "rejected", status = ReportStatus.REJECTED)
        ))
        fun check(metres: Double) = ReportFlow.checkTicketLimits(
            "u1", report.lat + Math.toDegrees(metres / 6_371_000.0), report.lng, now
        )
        assertNull(check(0.0))
        DemoRepo.reports.loadSilently(listOf(report))
        assertTrue(check(199.9) is SubmitOutcome.Duplicate)
        assertNull(check(200.1))
    }

    @Test fun fiveReportsStillLimitNewLocationsForARollingDay() {
        DemoRepo.reports.loadSilently(List(5) { report.copy(id = "r$it", lat = report.lat + (it + 1) * 0.01) })
        val result = ReportFlow.checkTicketLimits("u1", report.lat, report.lng, now) as SubmitOutcome.Failed
        assertEquals(R.string.err_daily_limit, result.reasonRes)
        assertNull(ReportFlow.checkTicketLimits("u1", report.lat, report.lng, now + day))
    }

    @Test fun onlyEligibleReportsFromTheSameUserCanSuppressAPoint() {
        val earlier = report.copy(id = "earlier", createdAt = now - 1)
        val ineligible = listOf(
            earlier.copy(userId = "other"), earlier.copy(level = SeverityLevel.R1),
            earlier.copy(status = ReportStatus.DRAFT), earlier.copy(status = ReportStatus.REJECTED),
            earlier.copy(createdAt = now - day - 1), earlier.copy(lat = report.lat + 0.01)
        )
        assertTrue(RankService.countsForRank(report, ineligible))
        assertFalse(RankService.countsForRank(report, listOf(earlier.copy(createdAt = now - day))))
        val tied = listOf(report, report.copy(id = "b"))
        assertEquals(1, tied.count { RankService.countsForRank(it, tied) })
    }

    @Test fun campusThresholdCountsPeopleWithPointsByReportLocationAndWindow() {
        DemoRepo.users.loadSilently(users)
        val campus = users.take(5).map { report.copy(id = it.id, userId = it.id) }
        val offCampus = report.copy(id = "off", userId = "u6", lat = 3.1060, lng = 101.6680)
        DemoRepo.reports.loadSilently(campus.dropLast(1) + offCampus + campus.last().copy(createdAt = now - 8 * day))
        assertTrue(RankService.buildBoard("city", 7, "u1", now).isEmpty())
        val board = RankService.buildBoard("city", 30, "u1", now)
        assertEquals(5, board.size)
        val me = board.single { it.isMe }
        assertTrue(me.isAnonymous)
        assertEquals("Anonymous", me.displayName)
        assertEquals("", me.avatarPreset)
        assertEquals(1, me.validFindings)
        assertEquals(6, RankService.buildBoard("nation", 0, "u1", now).sumOf { it.validFindings })
    }

    @Test fun changingWindowDoesNotTurnARepeatIntoANewPoint() {
        DemoRepo.users.loadSilently(users.take(1))
        val first = report.copy(createdAt = now - 7 * day - 1)
        val repeat = report.copy(id = "b", createdAt = now - 7 * day)
        DemoRepo.reports.loadSilently(listOf(first, repeat))
        assertEquals(0, RankService.buildBoard("nation", 7, "u1", now).single().validFindings)
        assertEquals(1, RankService.buildBoard("nation", 30, "u1", now).single().validFindings)
    }
}
