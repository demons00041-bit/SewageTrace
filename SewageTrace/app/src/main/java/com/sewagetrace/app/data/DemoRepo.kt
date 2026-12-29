package com.sewagetrace.app.data

import android.content.Context
import com.sewagetrace.app.R
import com.sewagetrace.app.data.db.PersistentList
import com.sewagetrace.app.data.db.Store
import com.sewagetrace.app.model.Agency
import com.sewagetrace.app.model.AgencyType
import com.sewagetrace.app.model.Booking
import com.sewagetrace.app.model.Confidence
import com.sewagetrace.app.model.Evidence
import com.sewagetrace.app.model.EvidenceDim
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.SuspectedType
import com.sewagetrace.app.model.Ticket
import com.sewagetrace.app.model.TicketLog
import com.sewagetrace.app.model.TicketStage
import com.sewagetrace.app.model.User
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** UM 邮箱域校验（覆盖学生 @siswa.um.edu.my 与教职工 @um.edu.my）及本地密码哈希 */
object UmAuth {
    private val ALLOWED_DOMAINS = listOf("@siswa.um.edu.my", "@um.edu.my")

    fun isValidEmailFormat(email: String): Boolean {
        val t = email.trim()
        val at = t.indexOf('@')
        return at > 0 && at == t.lastIndexOf('@') && !t.any { it.isWhitespace() } && at < t.lastIndex
    }

    fun isAllowedUmDomain(email: String): Boolean {
        val t = email.trim().lowercase(Locale.ROOT)
        return isValidEmailFormat(t) && ALLOWED_DOMAINS.any { t.endsWith(it) }
    }

    fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

/**
 * 本地数据仓库（演示版，单机）。
 *
 * 两层场景：UM 校园（主场景，校内部门先受理）+ 吉隆坡外部机构（校外上报 / 校内移交协办）。
 * 规则见 [Campus]。机构、工单、用户全部为演示数据；外部机构名称为虚构，
 * 校内部门名称参照 UM 实际设置但电话、坐标均为占位值。
 * 真实部署时这一层替换为 Firestore/Cloud Functions，UI 与 ViewModel 无需改动。
 */
object DemoRepo {

    private const val PREF = "sewagetrace_demo_v2"

    private val prefs by lazy { AppContextHolder.ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE) }

    // 这五个列表任何写操作都会自动落库（见 PersistentList / Store），调用方不用关心持久化
    val users = PersistentList<User> { Store.markDirty(Store.Table.USERS) }
    val reports = PersistentList<Report> { Store.markDirty(Store.Table.REPORTS) }
    val tickets = PersistentList<Ticket> { Store.markDirty(Store.Table.TICKETS) }
    val ticketLogs = PersistentList<TicketLog> { Store.markDirty(Store.Table.LOGS) }
    val bookings = PersistentList<Booking> { Store.markDirty(Store.Table.BOOKINGS) }

    /** 机构是静态配置：每次启动从代码种子加载，不落库 */
    val agencies = mutableListOf<Agency>()

    var currentUserId: String? = null
        private set

    fun currentUser(): User? = users.firstOrNull { it.id == currentUserId }

    fun ticketOf(ticketId: String): Ticket? = tickets.firstOrNull { it.id == ticketId }

    fun logsOf(ticketId: String): List<TicketLog> =
        ticketLogs.filter { it.ticketId == ticketId }.sortedBy { it.at }

    fun reportsOf(userId: String): List<Report> =
        reports.filter { it.userId == userId }.sortedByDescending { it.createdAt }

    fun load(ctx: Context) {
        AppContextHolder.ctx = ctx.applicationContext
        if (agencies.isNotEmpty()) return   // 已加载过
        seedAgencies()
        Store.init(ctx, Store.Sources(users, reports, tickets, ticketLogs, bookings))
        if (Store.isEmpty()) {
            // 第一次安装：写入演示数据（写列表即落库）
            seedActivity()
        } else {
            val d = Store.load()
            users.loadSilently(d.users)
            reports.loadSilently(d.reports)
            tickets.loadSilently(d.tickets.sortedByDescending { it.createdAt })
            ticketLogs.loadSilently(d.logs)
            bookings.loadSilently(d.bookings)
        }
        restoreSession()
    }

    /**
     * 重置演示数据：清空上报、工单、预约和注册用户，重新生成种子。
     * 录视频前用：种子里「72 小时内的 Tasik Varsiti 上报」是按重置时刻生成的，
     * 隔几天不重置，多人印证提级就演示不出来。
     */
    fun resetDemo() {
        users.loadSilently(emptyList())
        reports.loadSilently(emptyList())
        tickets.loadSilently(emptyList())
        ticketLogs.loadSilently(emptyList())
        bookings.loadSilently(emptyList())
        seedActivity()
        Store.markAllDirtyAndFlush()
        if (currentUser() == null) logout()
    }

    fun login(userId: String) {
        currentUserId = userId
        prefs.edit().putString("session", userId).apply()
    }

    fun restoreSession() {
        if (currentUserId == null) {
            prefs.getString("session", null)?.let { sid ->
                if (users.any { it.id == sid }) currentUserId = sid
            }
        }
    }

    fun logout() {
        currentUserId = null
        prefs.edit().remove("session").apply()
    }

    fun register(nickname: String, studentEmail: String, city: String, password: String = ""): User {
        val cleanEmail = studentEmail.trim()
        val u = User(
            id = "u-" + System.currentTimeMillis().toString(36),
            nickname = nickname,
            phone = cleanEmail.substringBefore('@'),
            city = city,
            realName = true,
            anonymous = false,
            createdAt = System.currentTimeMillis(),
            studentEmail = cleanEmail,
            passwordHash = if (password.isBlank()) "" else UmAuth.hashPassword(password)
        )
        users.add(u)
        login(u.id)
        return u
    }

    /** 校验校邮箱 + 密码登录 */
    fun authenticate(email: String, password: String): User? {
        val user = findByEmail(email.trim()) ?: return null
        if (user.passwordHash.isBlank()) return null
        return if (user.passwordHash == UmAuth.hashPassword(password)) user else null
    }

    /** 按校邮箱找人；没注册过就返回 null（由调用方决定是否自动注册） */
    fun findByEmail(email: String): User? =
        users.firstOrNull { it.studentEmail.equals(email, ignoreCase = true) }

    fun updateUser(u: User) {
        val i = users.indexOfFirst { it.id == u.id }
        if (i >= 0) users[i] = u
    }

    fun saveReport(r: Report) {
        reports.add(r)
        prefs.edit().putLong("lastReportAt", r.createdAt).apply()
    }

    fun updateReport(r: Report) {
        val i = reports.indexOfFirst { it.id == r.id }
        if (i >= 0) reports[i] = r
    }

    // ---------------------------------------------------------------- 种子数据

    private fun seedActivity() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L

        // 演示用户：UM 师生与雨季互助志愿者（带默认校园常驻区与预设头像）
        users += User(
            "u-demo", "Green Commuter · FSKTM", "012****0001", "Kuala Lumpur",
            true, false, now - 200 * day, isDemoUser = true,
            studentEmail = "s2000001@siswa.um.edu.my",
            avatarPreset = "umbrella", campusZone = "FSKTM", routePreference = "covered"
        )
        users += User(
            "u-lin", "Aisyah R. · KK12", "012****0002", "Kuala Lumpur",
            true, false, now - 180 * day, isDemoUser = true,
            studentEmail = "s2000002@siswa.um.edu.my",
            avatarPreset = "raindrop", campusZone = "KK12", routePreference = "covered"
        )
        users += User(
            "u-wang", "UM Safety Volunteers", "012****0003", "Kuala Lumpur",
            true, false, now - 150 * day, isDemoUser = true,
            studentEmail = "s2000003@siswa.um.edu.my",
            avatarPreset = "shield", campusZone = "SCIENCE", routePreference = "avoid_mud"
        )
        users += User(
            "u-chen", "Tan M. H. · Engineering", "012****0004", "Kuala Lumpur",
            true, true, now - 120 * day, isDemoUser = true,
            studentEmail = "s2000004@siswa.um.edu.my",
            avatarPreset = "leaf", campusZone = "ENGINEERING", routePreference = "balanced"
        )
        users += User(
            "u-zhao", "Faizal A. · KK5", "012****0005", "Petaling Jaya",
            true, false, now - 90 * day, isDemoUser = true,
            studentEmail = "s2000005@siswa.um.edu.my",
            avatarPreset = "shuttle", campusZone = "KK5", routePreference = "covered"
        )

        // ======= 他人上报（地图风险点 + 通行预测因子 + 提级演示）=======
        // 两条 Tasik Varsiti / FSKTM 周边上报在 72 h 内：演示用户再报一次附近积水泥泞 → 3 人印证提级
        val seeds = listOf(
            Seed("u-lin", "Tasik Varsiti · lakeside mud trail", 3.1220, 101.6552, SeverityLevel.R2, 44, SuspectedType.BLACK_ODOROUS, 1, TicketStage.DISPATCHED),
            Seed("u-wang", "FSKTM Slope · north storm drain", 3.1228, 101.6544, SeverityLevel.R3, 62, SuspectedType.DOMESTIC, 2, TicketStage.VERIFIED),
            Seed("u-chen", "Library – Engineering lowland path", 3.1186, 101.6538, SeverityLevel.R3, 58, SuspectedType.CONSTRUCTION, 4, TicketStage.TREATING),
            Seed("u-zhao", "KK5 hillside drain & walkway", 3.1267, 101.6589, SeverityLevel.R2, 38, SuspectedType.DOMESTIC, 6, TicketStage.FILED),
            Seed("u-lin", "KK12 lowland road · muddy verge", 3.1246, 101.6602, SeverityLevel.R3, 54, SuspectedType.DUMPING, 5, TicketStage.VERIFIED),
            Seed("u-wang", "Jalan Universiti · flooded crossing", 3.1225, 101.6380, SeverityLevel.R3, 64, SuspectedType.DOMESTIC, 4, TicketStage.TREATING),
            Seed("u-zhao", "Lembah Pantai · storm drain overflow", 3.1060, 101.6680, SeverityLevel.R4, 76, SuspectedType.INDUSTRIAL, 3, TicketStage.TREATING)
        )
        seeds.forEachIndexed { idx, sd -> seedReport(idx, sd, now) }
    }

    /** UM 校园雨季设施与维护单位 + 外部市政应急（两层受理，规则见 [Campus]） */
    private fun seedAgencies() {
        // ======= 第一层：UM 校内维护与安全单位（校内路况的首个受理方）=======
        agencies += Agency(
            id = "um-jpphb", name = "UM Development & Estate Maintenance (JPPHB)",
            localName = "Jabatan Pembangunan dan Penyelenggaraan Harta Bina",
            type = AgencyType.CAMPUS, address = "Universiti Malaya, Kuala Lumpur",
            phone = "03-7967-3500", hours = "Mon–Fri 08:00–17:00 · storm emergencies 24 h",
            lat = 3.1216, lng = 101.6562, standardRes = R.string.std_drainage
        )
        agencies += Agency(
            id = "um-security", name = "UM Security & Flood Response",
            localName = "Pejabat Keselamatan Universiti Malaya",
            type = AgencyType.CAMPUS, address = "Main Campus Gate, Universiti Malaya",
            phone = "03-7967-7070", hours = "24 h campus emergency hotline",
            lat = 3.1202, lng = 101.6558, standardRes = R.string.std_river
        )
        agencies += Agency(
            id = "um-kk-office", name = "Residential College Management Office",
            localName = "Pejabat Pengurusan Kolej Kediaman",
            type = AgencyType.CAMPUS, address = "Kolej Kediaman 12 & 5, Universiti Malaya",
            phone = "03-7967-3200", hours = "Mon–Fri 08:00–17:00 · college fellow on duty",
            lat = 3.1258, lng = 101.6598, standardRes = R.string.std_drainage
        )

        // ======= 校内雨天出行基础设施：遮雨连廊 / 避雨点 / 校巴站 / 易涝监测点 =======
        agencies += Agency(
            id = "um-shelter-lib", name = "Central Library – Perdanasiswa Covered Hub",
            localName = "Laluan Berbumbung Perpustakaan Utama",
            type = AgencyType.SHELTER, address = "Central Library, Universiti Malaya",
            phone = null, hours = "Open 24 h · dry sheltered transit spine",
            lat = 3.1204, lng = 101.6541, accredited = true,
            tests = listOf("Full roof cover", "Elevated concrete floor", "Dry seating & lighting"),
            materials = listOf("Connects Faculty of Science, DTC & Main Library")
        )
        agencies += Agency(
            id = "um-shelter-fsktm", name = "FSKTM – Science Covered Walkway",
            localName = "Laluan Berbumbung FSKTM – Fakulti Sains",
            type = AgencyType.SHELTER, address = "FSKTM to Faculty of Science, UM",
            phone = null, hours = "Open 24 h · avoids muddy FSKTM west slope",
            lat = 3.1252, lng = 101.6530, accredited = true,
            tests = listOf("Covered walkway", "Non-slip tiles", "Good storm drainage"),
            materials = listOf("Recommended dry detour during heavy rain")
        )
        agencies += Agency(
            id = "um-shelter-kk", name = "KK12 – KK5 Sheltered Arcade",
            localName = "Laluan Berbumbung KK12 – KK5",
            type = AgencyType.SHELTER, address = "Kolej Kediaman 12 & 5, UM",
            phone = null, hours = "Open 24 h · hostel sheltered link",
            lat = 3.1260, lng = 101.6600, accredited = true,
            tests = listOf("Covered path", "Elevated kerb", "Bypasses lowland mud"),
            materials = listOf("Links KK12 hostels to KK5 & Faculty of Science")
        )
        agencies += Agency(
            id = "um-shuttle-central", name = "UM Shuttle Central Stop (DTC / Library)",
            localName = "Hentian Bas Kampus UM (DTC)",
            type = AgencyType.SHUTTLE, address = "Lingkungan Budi, Universiti Malaya",
            phone = null, hours = "Mon–Fri 07:30–21:00 · Routes AB / C / D",
            lat = 3.1215, lng = 101.6566, standardRes = R.string.std_shelter
        )
        agencies += Agency(
            id = "um-shuttle-kk12", name = "KK12 Covered Shuttle Stop",
            localName = "Hentian Bas Kolej Kediaman 12",
            type = AgencyType.SHUTTLE, address = "Kolej Kediaman 12, Universiti Malaya",
            phone = null, hours = "Mon–Fri 07:30–21:00 · sheltered waiting bay",
            lat = 3.1246, lng = 101.6603, standardRes = R.string.std_shelter
        )
        agencies += Agency(
            id = "um-watch-tasik", name = "Tasik Varsiti Flood & Drain Watchpoint",
            localName = "Titik Pantauan Banjir Kilat Tasik Varsiti",
            type = AgencyType.DRAINAGE, address = "Tasik Varsiti Lowland Path, UM",
            phone = null, hours = "24 h storm runoff hotspot",
            lat = Campus.TASIK_LOW_PATH.lat, lng = Campus.TASIK_LOW_PATH.lng, standardRes = R.string.std_river
        )

        // ======= 第二层：外部市政与防涝部门（校外路段直接受理；校内 P4 / 多人印证协办）=======
        agencies += Agency(
            id = "gov-kl-001", name = "DBKL Drainage & Road Engineering",
            localName = "Jabatan Kejuruteraan Awam & Saliran DBKL",
            type = AgencyType.GOVERNMENT, address = "Jalan Raja Laut, Kuala Lumpur",
            phone = "1-800-88-3255", hours = "24 h storm & road hazard hotline",
            lat = 3.1578, lng = 101.6950, standardRes = R.string.std_eqa
        )
        agencies += Agency(
            id = "gov-kl-002", name = "KL Flood & Civil Defence Response",
            localName = "Bilik Gerakan Banjir Kuala Lumpur",
            type = AgencyType.GOVERNMENT, address = "Lembah Pantai / Bangsar, Kuala Lumpur",
            phone = "999", hours = "24 h emergency dispatch",
            lat = 3.1120, lng = 101.6710, standardRes = R.string.std_drainage
        )
    }

    private data class Seed(
        val userId: String,
        val waterbody: String,
        val lat: Double,
        val lng: Double,
        val level: SeverityLevel,
        val index: Int,
        val type: SuspectedType,
        val daysAgo: Int,
        val stage: TicketStage
    )

    /** 一条历史上报 + 对应工单 + 推进到指定阶段为止的日志 */
    private fun seedReport(idx: Int, sd: Seed, now: Long) {
        val day = 86_400_000L
        val hour = 3_600_000L
        val created = now - sd.daysAgo * day - 3 * hour
        val onCampus = Campus.contains(sd.lat, sd.lng)
        val agency = Campus.firstResponder(sd.lat, sd.lng)
        val agencyName = agency?.name ?: "KL City Enforcement Office"

        val r = Report(
            id = "r-demo-$idx", userId = sd.userId, waterbodyName = sd.waterbody,
            lat = sd.lat, lng = sd.lng, precision = 12,
            capturedAt = created, createdAt = created,
            level = sd.level, index = sd.index, confidence = Confidence.HIGH,
            suspectedType = sd.type,
            evidence = listOf(Evidence(EvidenceDim.COLOR_TURBIDITY, sd.index, sampleKey = "ev_heavy_color")),
            note = "", photoPath = "",
            status = ReportStatus.IN_TICKET, ticketId = "t-demo-$idx"
        )
        reports += r

        // 校内最高等级：建单即抄送外部机构（与 TicketService 规则一致）
        val referral = if (onCampus && sd.level == SeverityLevel.R4) Campus.externalReferral(sd.lat, sd.lng)?.name else null
        val order = TicketStage.entries
        val progress = when (sd.stage) {
            TicketStage.TREATING -> TicketService.computeProgress(TicketStage.TREATING, 0.4f)
            else -> TicketService.computeProgress(sd.stage, 1f)
        }
        val t = Ticket(
            id = "t-demo-$idx", reportIds = listOf(r.id), waterbodyName = sd.waterbody,
            region = if (onCampus) Campus.REGION else "Kuala Lumpur",
            agencyId = agency?.id, agencyName = agencyName,
            stage = sd.stage, progress = progress,
            createdAt = created, slaDeadline = created + 30 * day,
            reporterUserId = sd.userId, reportCount = 1,
            referredAgencyName = referral
        )
        tickets += t

        val campusRole = R.string.role_campus_unit
        val steps = listOf(
            Triple(TicketStage.SUBMITTED, 0L, Triple(R.string.role_platform, R.string.log_submitted, emptyList<String>())),
            Triple(TicketStage.POOLED, 2 * hour, Triple(R.string.role_platform, R.string.log_pooled, emptyList())),
            Triple(TicketStage.DISPATCHED, 20 * hour, Triple(R.string.role_platform, R.string.log_dispatched, listOf(agencyName))),
            Triple(TicketStage.VERIFIED, 2 * day, Triple(if (onCampus) campusRole else R.string.role_authority, R.string.log_verified, emptyList())),
            Triple(TicketStage.FILED, 4 * day, Triple(if (onCampus) campusRole else R.string.role_authority, R.string.log_filed, emptyList())),
            Triple(TicketStage.TREATING, 5 * day, Triple(if (onCampus) campusRole else R.string.role_operator, R.string.log_treating, emptyList()))
        )
        steps.filter { order.indexOf(it.first) <= order.indexOf(sd.stage) }.forEach { (stage, offset, n) ->
            // 日志时间不能晚于现在（近期工单的后续阶段时间被压缩）
            val at = minOf(created + offset, now - hour)
            ticketLogs += TicketLog(
                id = "l-${t.id}-${stage.name}", ticketId = t.id, at = at,
                actorRoleRes = n.first, actorName = null,
                stage = stage, progressAfter = TicketService.computeProgress(stage, if (stage == TicketStage.TREATING) 0.4f else 1f),
                textRes = n.second, formatArgs = n.third
            )
        }
        if (referral != null) {
            ticketLogs += TicketLog(
                id = "l-${t.id}-ref", ticketId = t.id, at = created + 1,
                actorRoleRes = campusRole, actorName = null,
                stage = TicketStage.SUBMITTED, progressAfter = 0,
                textRes = R.string.log_referred_severe, formatArgs = listOf(referral)
            )
        }
    }

    fun fmtTime(ms: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm",
            if (Settings.currentLang().startsWith("zh")) Locale.SIMPLIFIED_CHINESE else Locale.ENGLISH)
        return fmt.format(Date(ms))
    }
}
