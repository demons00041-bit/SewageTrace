package com.sewagetrace.app

import com.sewagetrace.app.ai.AnalysisResult
import com.sewagetrace.app.ai.CloudClassifier
import com.sewagetrace.app.ai.EngineOutcome
import com.sewagetrace.app.ai.EvalLogger
import com.sewagetrace.app.ai.ImageFeatures
import com.sewagetrace.app.ai.OnDeviceClassifier
import com.sewagetrace.app.data.AvatarStore
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.data.EvidenceNote
import com.sewagetrace.app.data.FallbackNotice
import com.sewagetrace.app.data.GoogleAuthHelper
import com.sewagetrace.app.data.GoogleSignInResult
import com.sewagetrace.app.data.RankService
import com.sewagetrace.app.data.ReportFlow
import com.sewagetrace.app.data.StatsService
import com.sewagetrace.app.data.UmAuth
import com.sewagetrace.app.data.db.toEntity
import com.sewagetrace.app.data.db.toModel
import com.sewagetrace.app.data.resolveEvidenceNote
import com.sewagetrace.app.model.Agency
import com.sewagetrace.app.model.AgencyType
import com.sewagetrace.app.model.BookingStatus
import com.sewagetrace.app.model.Confidence
import com.sewagetrace.app.model.Evidence
import com.sewagetrace.app.model.EvidenceDim
import com.sewagetrace.app.model.LevelSource
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.SuspectedType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 回归测试：确保已修复的界面与业务缺陷不会回退 */
class BugFixesTest {

    @Test fun evidenceNote_cloudFreeTextWithZeroResId_doesNotReturnZeroRes() {
        val e = Evidence(
            dim = EvidenceDim.COLOR_TURBIDITY,
            weight = 78,
            noteRes = "Dark turbid effluent with persistent surface foam.",
            noteResId = 0
        )
        assertEquals(
            EvidenceNote.Text("Dark turbid effluent with persistent surface foam."),
            resolveEvidenceNote(e)
        )
    }

    @Test fun evidenceNote_cloudFreeTextWithNullResId_returnsText() {
        val e = Evidence(
            dim = EvidenceDim.FOAM_OIL,
            weight = 65,
            noteRes = "Iridescent oil film near drainage pipe.",
            noteResId = null
        )
        assertEquals(
            EvidenceNote.Text("Iridescent oil film near drainage pipe."),
            resolveEvidenceNote(e)
        )
    }

    @Test fun evidenceNote_onDeviceKey_mapsToStringResource() {
        val e = Evidence(
            dim = EvidenceDim.COLOR_TURBIDITY,
            weight = 70,
            noteRes = "color_dark"
        )
        assertEquals(EvidenceNote.Res(R.string.note_color_dark), resolveEvidenceNote(e))
    }

    @Test fun evidenceNote_demoSceneKey_andSeedSampleKey_mapToStringResources() {
        val sceneEv = Evidence(EvidenceDim.COLOR_TURBIDITY, 85, noteRes = "scene_heavy_note")
        val seedEv = Evidence(EvidenceDim.COLOR_TURBIDITY, 55, sampleKey = "ev_heavy_color")
        assertEquals(EvidenceNote.Res(R.string.scene_heavy_note), resolveEvidenceNote(sceneEv))
        assertEquals(EvidenceNote.Res(R.string.ev_heavy_color), resolveEvidenceNote(seedEv))
    }

    @Test fun evidenceNote_explicitPositiveResId_takesPriority() {
        val e = Evidence(
            dim = EvidenceDim.QUALITY,
            weight = 80,
            noteRes = "quality",
            noteResId = R.string.ev_blurred
        )
        assertEquals(EvidenceNote.Res(R.string.ev_blurred), resolveEvidenceNote(e))
    }

    @Test fun booking_reschedule_updatesSlotAndPreservesCode() {
        DemoRepo.bookings.loadSilently(emptyList())
        DemoRepo.agencies.clear()
        DemoRepo.agencies += Agency(
            id = "um-shelter-fsktm", name = "FSKTM – Science Covered Walkway",
            localName = "Laluan Berbumbung FSKTM", type = AgencyType.SHELTER,
            address = "UM", phone = null, hours = "Open 24 h",
            lat = 3.1260, lng = 101.6540,
            tests = listOf("Covered walkway", "Non-slip tiles")
        )
        val first = ReportFlow.book("u-1", "um-shelter-fsktm", "Today", "09:00-10:00", listOf("Covered walkway"), listOf("Student card"), now = 1_000L)
        val updated = ReportFlow.rescheduleBooking(first.id, "Tomorrow", "14:00-15:00", listOf("Covered walkway", "Non-slip tiles"))
        assertNotNull(updated)
        assertEquals(first.id, updated!!.id)
        assertEquals(first.code, updated.code)
        assertEquals("Tomorrow", updated.slotDate)
        assertEquals("14:00-15:00", updated.slotTime)
        assertEquals(listOf("Covered walkway", "Non-slip tiles"), updated.tests)
        assertEquals(1, DemoRepo.bookings.size)

        ReportFlow.cancelBooking(first.id)
        assertEquals(BookingStatus.CANCELLED, DemoRepo.bookings.single().status)
        assertNull(ReportFlow.rescheduleBooking(first.id, "Next Mon", "10:00-11:00", listOf("Covered walkway")))
    }

    @Test fun rankAndStats_respectManualUpgrade_andExcludeDrafts() {
        DemoRepo.reports.loadSilently(emptyList())
        DemoRepo.tickets.loadSilently(emptyList())
        val upgraded = Report(
            id = "r-up", userId = "u-1", waterbodyName = "Tasik Varsiti",
            lat = 3.122, lng = 101.655, precision = 50, capturedAt = 1_000L, createdAt = 1_000L,
            level = SeverityLevel.R1, index = 22, confidence = Confidence.HIGH,
            suspectedType = SuspectedType.DOMESTIC, evidence = emptyList(), note = "",
            photoPath = "", status = ReportStatus.IN_TICKET, ticketId = "t-1",
            userAdjusted = true, aiIndex = 22, aiLevel = SeverityLevel.R1,
            manualLevel = SeverityLevel.R3, levelSource = LevelSource.MANUAL
        )
        val draft = upgraded.copy(id = "r-draft", status = ReportStatus.DRAFT, ticketId = null)
        DemoRepo.reports.loadSilently(listOf(upgraded, draft))

        assertTrue(RankService.countsForRank(upgraded, DemoRepo.reports))
        assertFalse(RankService.countsForRank(draft, DemoRepo.reports))
        assertEquals(1, StatsService.summary("u-1").valid)
    }

    @Test fun umAuth_acceptsStudentAndStaff_andVerifiesPasswordHash() {
        assertTrue(UmAuth.isAllowedUmDomain("24216617@siswa.um.edu.my"))
        assertTrue(UmAuth.isAllowedUmDomain("lecturer@um.edu.my"))
        assertFalse(UmAuth.isAllowedUmDomain("someone@gmail.com"))
        assertFalse(UmAuth.isAllowedUmDomain("fake@notum.edu.my"))
        assertFalse(UmAuth.isAllowedUmDomain("@um.edu.my"))

        DemoRepo.users.loadSilently(emptyList())
        val user = com.sewagetrace.app.model.User(
            id = "u-staff", nickname = "Dr. Lim", phone = "lecturer", city = "Kuala Lumpur",
            realName = true, anonymous = false, createdAt = 100L, isDemoUser = false,
            studentEmail = "lecturer@um.edu.my", passwordHash = UmAuth.hashPassword("secret123")
        )
        DemoRepo.users.loadSilently(listOf(user))
        assertNotNull(DemoRepo.authenticate("LECTURER@UM.EDU.MY", "secret123"))
        assertNull(DemoRepo.authenticate("lecturer@um.edu.my", "wrongpass"))
        assertNull(DemoRepo.authenticate("nobody@um.edu.my", "secret123"))
        assertEquals(user, user.toEntity().toModel())
    }

    @Test fun fallbackNotice_handlesNoGatewayAndStandardReasons() {
        assertEquals(FallbackNotice(R.string.hint_no_gateway), FallbackNotice.of("no_gateway"))
        assertEquals(FallbackNotice(R.string.fallback_no_key), FallbackNotice.of("no_key"))
        assertEquals(FallbackNotice(R.string.fallback_no_network), FallbackNotice.of("no_network"))
        assertEquals(
            FallbackNotice(R.string.fallback_cloud_failed, listOf("401")),
            FallbackNotice.of("http_401")
        )
    }

    @Test fun googleAuthHelper_validatesClientIdAndUmDomain() {
        assertFalse(GoogleAuthHelper.isConfigured(""))
        assertFalse(GoogleAuthHelper.isConfigured("not-a-client-id"))
        assertTrue(GoogleAuthHelper.isConfigured("123456-abc.apps.googleusercontent.com"))

        val student = GoogleAuthHelper.validateGoogleAccount("24216617@siswa.um.edu.my", "Xu Zimao", "tok")
        assertEquals(GoogleSignInResult.Success("24216617@siswa.um.edu.my", "Xu Zimao", "tok"), student)

        val staff = GoogleAuthHelper.validateGoogleAccount("prof@um.edu.my", "", "tok")
        assertEquals(GoogleSignInResult.Success("prof@um.edu.my", "prof", "tok"), staff)

        val external = GoogleAuthHelper.validateGoogleAccount("someone@gmail.com", "External", "tok")
        assertEquals(GoogleSignInResult.RejectedDomain("someone@gmail.com"), external)
    }

    @Test fun passabilityModels_parseCodesAndPersistUserCustomizations() {
        assertEquals("P4", SeverityLevel.R4.code)
        assertEquals("P0", SeverityLevel.R0.code)
        assertEquals(SeverityLevel.R3, SeverityLevel.parseCode("P3"))
        assertEquals(SeverityLevel.R2, SeverityLevel.parseCode("r2"))
        assertNull(SeverityLevel.parseCode("X9"))

        val customized = com.sewagetrace.app.model.User(
            id = "u-custom", nickname = "Zimao", phone = "24216617", city = "Kuala Lumpur",
            realName = true, anonymous = false, createdAt = 200L, isDemoUser = false,
            studentEmail = "24216617@siswa.um.edu.my", passwordHash = "hash",
            avatarPath = "/files/avatars/u-custom.jpg", avatarPreset = "umbrella",
            campusZone = "KK12", routePreference = "avoid_mud"
        )
        assertEquals(customized, customized.toEntity().toModel())
    }

    @Test fun avatarStoreAndProfileCustomizations_workAndPropagateToUser() {
        assertEquals(6, AvatarStore.presets.size)
        assertEquals(6, AvatarStore.presets.map { it.id }.distinct().size)
        assertNotNull(AvatarStore.presetById("umbrella"))
        assertNotNull(AvatarStore.presetById("compass"))
        assertNull(AvatarStore.presetById("nonexistent"))

        val base = com.sewagetrace.app.model.User(
            id = "u-av", nickname = "Commuter", phone = "24216617", city = "Kuala Lumpur",
            realName = true, anonymous = false, createdAt = 500L, isDemoUser = false,
            studentEmail = "24216617@siswa.um.edu.my"
        )
        DemoRepo.users.loadSilently(listOf(base))
        val updated = base.copy(
            nickname = "Xu Zimao",
            avatarPath = "/data/avatars/avatar_u-av.jpg",
            avatarPreset = "",
            campusZone = "SCIENCE",
            routePreference = "avoid_mud"
        )
        DemoRepo.updateUser(updated)
        val stored = DemoRepo.users.single()
        assertEquals("Xu Zimao", stored.nickname)
        assertEquals("/data/avatars/avatar_u-av.jpg", stored.avatarPath)
        assertEquals("SCIENCE", stored.campusZone)
        assertEquals("avoid_mud", stored.routePreference)
        assertEquals(stored, stored.toEntity().toModel())
    }

    @Test fun onDeviceClassifier_blocksRealBlurryDarkAndOverexposedPhotos_andCloudTimeoutUnder20s() {
        val engine = OnDeviceClassifier()
        // 真实失焦模糊照片（低对比度 + 低边缘密度）应判 LOW 阻断上报
        val blurry = ImageFeatures(
            luminance = 0.50, saturation = 0.15, darkRatio = 0.10, greenRatio = 0.10,
            whiteRatio = 0.10, vividRatio = 0.02, detailDensity = 0.01, contrast = 3.2, isValid = true
        )
        assertEquals(Confidence.LOW, engine.classify(blurry, 0L).confidence)

        // 夜间极暗/镜头遮挡照片应判 LOW
        val pitchDark = ImageFeatures(
            luminance = 0.08, saturation = 0.10, darkRatio = 0.90, greenRatio = 0.02,
            whiteRatio = 0.0, vividRatio = 0.0, detailDensity = 0.02, contrast = 6.0, isValid = true
        )
        assertEquals(Confidence.LOW, engine.classify(pitchDark, 0L).confidence)

        // 严重白屏过曝反光照片应判 LOW
        val whiteout = ImageFeatures(
            luminance = 0.95, saturation = 0.03, darkRatio = 0.0, greenRatio = 0.0,
            whiteRatio = 0.85, vividRatio = 0.0, detailDensity = 0.02, contrast = 6.5, isValid = true
        )
        assertEquals(Confidence.LOW, engine.classify(whiteout, 0L).confidence)

        // 清晰有纹理的正常路面照应判 HIGH
        val crispRoad = ImageFeatures(
            luminance = 0.48, saturation = 0.28, darkRatio = 0.25, greenRatio = 0.30,
            whiteRatio = 0.05, vividRatio = 0.08, detailDensity = 0.24, contrast = 22.0, isValid = true
        )
        assertEquals(Confidence.HIGH, engine.classify(crispRoad, 0L).confidence)

        // NFR-1：云端整体截止时间 ≤ 20s（实际预算比 connect + read 之和更紧）
        assertTrue(CloudClassifier.TOTAL_BUDGET_SECONDS <= 20)
        assertTrue(CloudClassifier.TOTAL_BUDGET_MS <= 20_000)
        assertTrue(
            CloudClassifier.CONNECT_TIMEOUT_SECONDS + CloudClassifier.DEFAULT_READ_TIMEOUT_SECONDS <= 20
        )

        // 评估 CSV 格式化
        val sample = AnalysisResult(
            index = 37, level = SeverityLevel.R2, confidence = Confidence.MEDIUM,
            suspectedType = SuspectedType.DOMESTIC, evidence = emptyList(),
            modelVersion = "rain-rule-2.0.0", elapsedMs = 42
        )
        val csv = EvalLogger.formatCsvRow("/tmp/um_path_01.jpg", EngineOutcome(sample, false, "forced_local"), now = 0L)
        assertTrue(csv.contains("um_path_01.jpg,local,rain-rule-2.0.0,37,P2,medium,domestic,42,false,false,forced_local"))
    }

    @Test fun rankService_masksNicknameAndAvatarForAnonymousUsers() {
        val visibleUser = com.sewagetrace.app.model.User(
            id = "u-vis", nickname = "Aisyah", phone = "1", city = "Kuala Lumpur",
            realName = true, anonymous = false, createdAt = 10L, isDemoUser = true,
            studentEmail = "s1@siswa.um.edu.my", avatarPath = "/files/a.jpg", avatarPreset = "umbrella"
        )
        val anonUser = visibleUser.copy(
            id = "u-anon", nickname = "Secret Name", anonymous = true,
            avatarPath = "/files/secret.jpg", avatarPreset = "leaf"
        )
        DemoRepo.users.loadSilently(listOf(visibleUser, anonUser))
        DemoRepo.reports.loadSilently(emptyList())

        val board = RankService.buildBoard(scope = "nation", windowDays = 0, meId = "u-anon")
        val anonRow = board.first { it.isMe }
        val visRow = board.first { !it.isMe }
        assertTrue(anonRow.isAnonymous)
        assertEquals("Anonymous", anonRow.displayName)
        assertEquals("", anonRow.avatarPath)
        assertEquals("", anonRow.avatarPreset)

        assertFalse(visRow.isAnonymous)
        assertEquals("Aisyah", visRow.displayName)
        assertEquals("/files/a.jpg", visRow.avatarPath)
    }
}
