package com.sewagetrace.app.data

import androidx.annotation.StringRes
import com.sewagetrace.app.R
import com.sewagetrace.app.ai.AnalysisResult
import com.sewagetrace.app.model.Booking
import com.sewagetrace.app.model.BookingStatus
import com.sewagetrace.app.model.Confidence
import com.sewagetrace.app.model.LeaderRow
import com.sewagetrace.app.model.LevelSource
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.TicketLog

/**
 * 上报流程编排（对应文档 FR2.3 / FR2.5）：
 *   校验登录和置信度 → 分级路由 → 存草稿或检查去重和日限 → 建单 → 提级
 *
 * 客户端只负责"提交"；是否建单、是否提级由服务端判定（演示版由 TicketService 扮演服务端）。
 * 所有面向用户的原因都返回资源 id，切换语言后历史记录同步变化。
 */
object ReportFlow {

    private const val DAY = 86_400_000L
    private const val DAILY_LIMIT = 5
    private const val DUPLICATE_RADIUS_M = 200

    /** 拍照上报与手动提交草稿共用。坐标已按用户选择的精度取整。 */
    internal fun checkTicketLimits(userId: String, lat: Double, lng: Double, now: Long): SubmitOutcome? {
        val recent = DemoRepo.reports.filter {
            it.userId == userId && it.status != ReportStatus.DRAFT && now - it.createdAt in 0L..DAY
        }
        // 多条记录都在附近时，最后一条决定何时可以再次提交。
        val duplicate = recent.asSequence()
            .filter { it.status != ReportStatus.REJECTED }
            .filter { TicketService.distMeters(it.lat, it.lng, lat, lng) <= DUPLICATE_RADIUS_M }
            .maxByOrNull { it.createdAt }
        if (duplicate != null) {
            return SubmitOutcome.Duplicate(duplicate, retryAt = duplicate.createdAt + DAY + 1)
        }
        if (recent.count { now - it.createdAt < DAY } >= DAILY_LIMIT) {
            return SubmitOutcome.Failed(R.string.err_daily_limit, listOf(DAILY_LIMIT))
        }
        return null
    }

    fun submit(
        sceneId: String?,
        analysis: AnalysisResult,
        photoPath: String,
        waterbody: String,
        lat: Double,
        lng: Double,
        note: String,
        autoReport: Boolean,
        manualLevel: SeverityLevel? = null,
        locationPrecision: Int = 50,
        now: Long = System.currentTimeMillis()
    ): SubmitOutcome {
        val user = DemoRepo.currentUser() ?: return SubmitOutcome.Failed(R.string.err_not_signed_in)

        // NFR-2：按用户选择的精度（50 m / 500 m / 1 km）在写库前就把坐标吸附到粗网格，
        // 之后存档、去重、建单、派单与地图点位都只拿到模糊后的坐标。
        val coarse = CoarseLocation.round(lat, lng, locationPrecision)
        val latC = coarse.first
        val lngC = coarse.second
        val precision = CoarseLocation.normalizePrecision(locationPrecision)

        // 1) 低置信度 / 非道路画面：阻止上报，只保留本地结论
        if (analysis.confidence == Confidence.LOW) {
            DemoRepo.saveReport(
                draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.DRAFT, precision)
            )
            return SubmitOutcome.Blocked(R.string.blocked_low_conf)
        }
        if (analysis.isNonWater) {
            DemoRepo.saveReport(
                draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.DRAFT, precision)
            )
            return SubmitOutcome.Blocked(R.string.blocked_not_water)
        }

        // 2) 分级路由：人工等级只能上调，取更严重的一档（见改动说明 §2.3）
        val effective = SeverityLevel.moreSevere(analysis.level, manualLevel)
        val autoAllowed = effective.rank >= SeverityLevel.R2.rank

        if (!autoAllowed || !autoReport) {
            DemoRepo.saveReport(
                draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.DRAFT, precision)
            )
            return SubmitOutcome.DraftOnly(R.string.outcome_draft)
        }

        // 3) 仅对实际提交检查重复与日限。重复尝试不会新增记录或参与多人印证。
        checkTicketLimits(user.id, latC, lngC, now)?.let { return it }

        val report = draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.REPORTED, precision)

        // 4) 建单（服务端）
        val ticket = TicketService.createTicket(report, user, now)
        DemoRepo.saveReport(report.copy(status = ReportStatus.IN_TICKET, ticketId = ticket.id))
        val reported = TicketService.markReportLinked(report.id)

        // 5) 多人印证提级
        val escalated = TicketService.escalateIfNeeded(reported, now)

        return SubmitOutcome.Reported(reported, ticket, autoReported = true, escalated = escalated)
    }

    private fun draftOf(
        userId: String,
        a: AnalysisResult,
        photoPath: String,
        waterbody: String,
        lat: Double,
        lng: Double,
        note: String,
        manualLevel: SeverityLevel?,
        now: Long,
        status: ReportStatus,
        precision: Int = 50
    ) = Report(
        id = "r-" + now.toString(36) + "-" + (0..999).random(),
        userId = userId,
        waterbodyName = waterbody,
        lat = lat,
        lng = lng,
        precision = precision,
        capturedAt = now,
        createdAt = now,
        level = a.level,
        index = a.index,
        confidence = a.confidence,
        suspectedType = a.suspectedType,
        evidence = a.evidence,
        note = note,
        photoPath = photoPath,
        status = status,
        ticketId = null,
        engine = a.engine,
        aiIndex = a.index,
        aiLevel = a.level,
        manualLevel = manualLevel,
        levelSource = LevelSource.of(a.level, manualLevel),
        userAdjusted = manualLevel != null && manualLevel != a.level
    )

    /** 详情页"手动上报"：把一条草稿升级为工单 */
    fun submitDraft(reportId: String, now: Long = System.currentTimeMillis()): SubmitOutcome {
        val user = DemoRepo.currentUser() ?: return SubmitOutcome.Failed(R.string.err_not_signed_in)
        val r = DemoRepo.reports.firstOrNull { it.id == reportId && it.userId == user.id }
            ?: return SubmitOutcome.Failed(R.string.err_record_missing)
        if (r.status != ReportStatus.DRAFT) return SubmitOutcome.Failed(R.string.err_already_reported)
        if (r.confidence == Confidence.LOW) return SubmitOutcome.Blocked(R.string.blocked_low_conf)
        checkTicketLimits(user.id, r.lat, r.lng, now)?.let { return it }
        // 人工等级只能上调：这里用 effectiveLevel 而不是 r.level
        if (r.effectiveLevel.rank < SeverityLevel.R2.rank) {
            val updated = r.copy(status = ReportStatus.REPORTED, createdAt = now)
            DemoRepo.updateReport(updated)
            return SubmitOutcome.Reported(updated, null, autoReported = false, escalated = false)
        }
        // capturedAt 保留拍摄时间，24 小时窗口从实际提交时计算。
        val submitted = r.copy(createdAt = now)
        val ticket = TicketService.createTicket(submitted, user, now)
        val updated = submitted.copy(status = ReportStatus.IN_TICKET, ticketId = ticket.id)
        DemoRepo.updateReport(updated)
        return SubmitOutcome.Reported(updated, ticket, autoReported = false, escalated = false)
    }

    fun book(
        userId: String,
        agencyId: String,
        date: String,
        time: String,
        tests: List<String>,
        materials: List<String>,
        now: Long = System.currentTimeMillis()
    ): Booking {
        val agency = DemoRepo.agencies.firstOrNull { it.id == agencyId }
        val code = "SW" + (100000..999999).random()
        val b = Booking(
            id = "b-" + now.toString(36),
            userId = userId,
            agencyId = agencyId,
            agencyName = agency?.name ?: "Water testing lab",
            slotDate = date,
            slotTime = time,
            tests = tests,
            materials = materials,
            status = BookingStatus.BOOKED,
            createdAt = now,
            code = code
        )
        DemoRepo.bookings.add(0, b)
        return b
    }

    fun cancelBooking(id: String): Boolean {
        val i = DemoRepo.bookings.indexOfFirst { it.id == id }
        if (i < 0) return false
        DemoRepo.bookings[i] = DemoRepo.bookings[i].copy(status = BookingStatus.CANCELLED)
        return true
    }

    fun rescheduleBooking(
        id: String,
        date: String,
        time: String,
        tests: List<String>
    ): Booking? {
        val i = DemoRepo.bookings.indexOfFirst { it.id == id }
        if (i < 0) return null
        val cur = DemoRepo.bookings[i]
        if (cur.status != BookingStatus.BOOKED) return null
        val updated = cur.copy(slotDate = date, slotTime = time, tests = tests)
        DemoRepo.bookings[i] = updated
        return updated
    }

    fun rank(scope: String, windowDays: Int): List<LeaderRow> =
        RankService.buildBoard(scope, windowDays, DemoRepo.currentUserId)

    fun logs(ticketId: String): List<TicketLog> = DemoRepo.logsOf(ticketId)
}

/**
 * 引擎回退提示：给 UI 一个资源 id + 可选参数。
 * 语言切换后同一句提示会自动换语言。
 */
data class FallbackNotice(
    @StringRes val textRes: Int,
    val args: List<String> = emptyList()
) {
    companion object {
        fun of(reason: String?): FallbackNotice? = when {
            reason == null -> null
            reason == "no_key" -> FallbackNotice(R.string.fallback_no_key)
            reason == "no_gateway" -> FallbackNotice(R.string.hint_no_gateway)
            reason == "no_network" -> FallbackNotice(R.string.fallback_no_network)
            reason == "forced_local" -> FallbackNotice(R.string.fallback_forced_local)
            reason.startsWith("http_") -> FallbackNotice(R.string.fallback_cloud_failed, listOf(reason.removePrefix("http_")))
            else -> FallbackNotice(R.string.fallback_cloud_failed, listOf(reason))
        }
    }
}
