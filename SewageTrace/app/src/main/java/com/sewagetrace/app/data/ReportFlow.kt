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
 *   校验（登录 / 日限 / 去重 / 置信度）→ 存档 → 分级路由 → 建单 → 提级
 *
 * 客户端只负责"提交"；是否建单、是否提级由服务端判定（演示版由 TicketService 扮演服务端）。
 * 所有面向用户的原因都返回资源 id，切换语言后历史记录同步变化。
 */
object ReportFlow {

    private const val DAY = 86_400_000L
    private const val DAILY_LIMIT = 5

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

        // 1) 低置信度 / 非污水：阻止上报，只保留本地结论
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

        // 2) 防滥用：日限 5 次
        val today = DemoRepo.reports.count {
            it.userId == user.id && it.status != ReportStatus.DRAFT &&
                now - it.createdAt < DAY && it.createdAt <= now
        }
        if (today >= DAILY_LIMIT) {
            return SubmitOutcome.Failed(R.string.err_daily_limit, listOf(DAILY_LIMIT))
        }

        // 3) 分级路由：人工等级只能上调，取更严重的一档（见改动说明 §2.3）
        val effective = SeverityLevel.moreSevere(analysis.level, manualLevel)
        val autoAllowed = effective.rank >= SeverityLevel.R2.rank

        if (!autoAllowed) {
            DemoRepo.saveReport(
                draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.DRAFT, precision)
            )
            return SubmitOutcome.DraftOnly(R.string.outcome_draft)
        }
        if (!autoReport) {
            DemoRepo.saveReport(
                draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.DRAFT, precision)
            )
            return SubmitOutcome.DraftOnly(R.string.outcome_draft)
        }

        // 4) 近 24h 同点重复：不建单，但计入"多人印证"
        val dup = DemoRepo.reports.firstOrNull {
            it.userId == user.id && it.status != ReportStatus.DRAFT && it.status != ReportStatus.REJECTED &&
                now - it.createdAt <= DAY && TicketService.distMeters(it.lat, it.lng, latC, lngC) <= 200
        }
        if (dup != null) {
            return SubmitOutcome.Failed(R.string.err_duplicate, listOf(dup.waterbodyName))
        }

        val report = draftOf(user.id, analysis, photoPath, waterbody, latC, lngC, note, manualLevel, now, ReportStatus.REPORTED, precision)

        // 5) 建单（服务端）
        val ticket = TicketService.createTicket(report, user, now)
        DemoRepo.saveReport(report.copy(status = ReportStatus.IN_TICKET, ticketId = ticket.id))
        val reported = TicketService.markReportLinked(report.id)

        // 6) 多人印证提级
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
        val r = DemoRepo.reports.firstOrNull { it.id == reportId }
            ?: return SubmitOutcome.Failed(R.string.err_record_missing)
        if (r.status != ReportStatus.DRAFT) return SubmitOutcome.Failed(R.string.err_already_reported)
        if (r.confidence == Confidence.LOW) return SubmitOutcome.Blocked(R.string.blocked_low_conf)
        // 人工等级只能上调：这里用 effectiveLevel 而不是 r.level
        if (r.effectiveLevel.rank < SeverityLevel.R2.rank) {
            val updated = r.copy(status = ReportStatus.REPORTED, createdAt = now)
            DemoRepo.updateReport(updated)
            return SubmitOutcome.Reported(updated, null, autoReported = false, escalated = false)
        }
        val ticket = TicketService.createTicket(r, user, now)
        val updated = r.copy(status = ReportStatus.IN_TICKET, ticketId = ticket.id)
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
