package com.sewagetrace.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sewagetrace.app.R
import com.sewagetrace.app.ai.AnalysisResult
import com.sewagetrace.app.ai.AutoClassifier
import com.sewagetrace.app.ai.CloudClassifier
import com.sewagetrace.app.ai.CloudException
import com.sewagetrace.app.ai.DemoPhotoFactory
import com.sewagetrace.app.ai.DemoScene
import com.sewagetrace.app.ai.ScenePrior
import com.sewagetrace.app.data.AnalysisMode
import com.sewagetrace.app.data.AppContextHolder
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.data.FallbackNotice
import com.sewagetrace.app.data.OsmRoadService
import com.sewagetrace.app.data.PassabilityEngine
import com.sewagetrace.app.data.ReportFlow
import com.sewagetrace.app.data.Settings
import com.sewagetrace.app.data.StatsService
import com.sewagetrace.app.data.SubmitOutcome
import com.sewagetrace.app.data.TicketService
import com.sewagetrace.app.data.WeatherService
import com.sewagetrace.app.data.defaultSceneForCity
import com.sewagetrace.app.model.Agency
import com.sewagetrace.app.model.AgencyType
import com.sewagetrace.app.model.Booking
import com.sewagetrace.app.model.CampusZone
import com.sewagetrace.app.model.ForecastHorizon
import com.sewagetrace.app.model.GeoPoint
import com.sewagetrace.app.model.LeaderRow
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.RoutePreference
import com.sewagetrace.app.model.RouteRecommendation
import com.sewagetrace.app.model.SegmentForecast
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.Ticket
import com.sewagetrace.app.model.TicketLog
import com.sewagetrace.app.model.TicketStage
import com.sewagetrace.app.model.User
import com.sewagetrace.app.model.WeatherCondition
import com.sewagetrace.app.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 识别页的即时状态机 */
enum class DetectPhase { IDLE, SHOOTING, ANALYZING, DONE, SUBMITTED }

/** API Key 测试状态 */
sealed interface KeyTestState {
    data object Idle : KeyTestState
    data object Running : KeyTestState
    data class Ok(val detail: String) : KeyTestState
    data class Failed(val reason: String) : KeyTestState
}

class AppViewModel : ViewModel() {

    // ------------------------------------------------------------ 路由
    var screen by mutableStateOf<Screen>(Screen.Auth)
        private set
    var stack by mutableStateOf<List<Screen>>(emptyList())
        private set

    var tick by mutableStateOf(0)
        private set

    fun refresh() { tick++ }

    fun go(s: Screen) {
        stack = stack + screen
        screen = s
        tick++
    }

    fun back(): Boolean {
        if (stack.isEmpty()) return false
        screen = stack.last()
        stack = stack.dropLast(1)
        tick++
        return true
    }

    fun home(tab: Tab) {
        stack = emptyList()
        screen = Screen.Home(tab)
        tick++
    }

    // ------------------------------------------------------------ 会话
    val user: User? get() = DemoRepo.currentUser()
    val loggedIn: Boolean get() = user != null

    fun login(userId: String) {
        DemoRepo.login(userId)
        superLoadScene()
        screen = Screen.Home(Tab.MAP)
        stack = emptyList()
        tick++
    }

    fun register(nickname: String, studentEmail: String, city: String, password: String = "") {
        DemoRepo.register(nickname, studentEmail, city, password)
        superLoadScene()
        screen = Screen.Home(Tab.MAP)
        stack = emptyList()
        tick++
    }

    /** 校邮箱 + 密码登录；返回 null 表示成功，否则返回错误文案资源 ID */
    fun loginWithPassword(email: String, password: String): Int? {
        val existing = DemoRepo.findByEmail(email.trim()) ?: return R.string.err_account_not_found
        val authed = DemoRepo.authenticate(existing.studentEmail, password) ?: return R.string.err_wrong_password
        login(authed.id)
        return null
    }

    /** Google 登录成功后的入口：有账号就登进去，没有就用校邮箱建一个 */
    fun signInWithSchoolEmail(email: String, displayName: String) {
        val existing = DemoRepo.findByEmail(email)
        if (existing != null) {
            login(existing.id)
        } else {
            register(displayName.ifBlank { email.substringBefore('@') }, email, "Kuala Lumpur")
        }
    }

    fun logout() {
        DemoRepo.logout()
        viewModelScope.launch {
            com.sewagetrace.app.data.GoogleAuthHelper.clearSession(AppContextHolder.ctx)
        }
        resetDetect()
        resolveResults = emptyMap()
        lastBooking = null
        reschedulingBookingId = null
        screen = Screen.Auth
        stack = emptyList()
        tick++
    }

    fun updateProfile(nickname: String, city: String, anonymous: Boolean) {
        val u = user ?: return
        DemoRepo.updateUser(u.copy(nickname = nickname, city = city, anonymous = anonymous))
        Settings.anonymous = anonymous
        tick++
    }

    fun updateUserAvatar(path: String, preset: String) {
        val u = user ?: return
        DemoRepo.updateUser(u.copy(avatarPath = path, avatarPreset = preset))
        tick++
    }

    fun updateUserNickname(nickname: String) {
        val clean = nickname.trim().take(24)
        if (clean.isBlank()) return
        val u = user ?: return
        DemoRepo.updateUser(u.copy(nickname = clean))
        tick++
    }

    fun updateUserCampusZone(zoneId: String) {
        val u = user ?: return
        val zone = CampusZone.byId(zoneId)
        DemoRepo.updateUser(u.copy(campusZone = zone.id))
        routeFrom = zone
        if (routeTo == zone) {
            routeTo = if (zone == CampusZone.LIBRARY) CampusZone.SCIENCE else CampusZone.LIBRARY
        }
        tick++
    }

    fun updateUserRoutePreference(prefId: String) {
        val u = user ?: return
        val pref = RoutePreference.byId(prefId)
        DemoRepo.updateUser(u.copy(routePreference = pref.id))
        routePreferenceOverride = null
        tick++
    }

    private fun superLoadScene() {
        // 进入首页时按用户配置预选场景与默认出发校片区
        scene = user?.let { defaultSceneForCity(it.city) }
        val homeZone = CampusZone.byId(user?.campusZone)
        routeFrom = homeZone
        if (routeTo == homeZone) {
            routeTo = if (homeZone == CampusZone.LIBRARY) CampusZone.SCIENCE else CampusZone.LIBRARY
        }
        routePreferenceOverride = null
    }

    // ------------------------------------------------------------ 识别
    var phase by mutableStateOf(DetectPhase.IDLE)
        private set
    var scene by mutableStateOf<DemoScene?>(null)
        private set
    var photoPath by mutableStateOf<String?>(null)
        private set
    var analysis by mutableStateOf<AnalysisResult?>(null)
        private set
    var analyzing by mutableStateOf(false)
        private set
    var waterbody by mutableStateOf("")
    var note by mutableStateOf("")

    /** 人工确认的通行阻碍等级；null = 尚未选择，此时不允许提交（需求 CAP-02） */
    var manualLevel by mutableStateOf<SeverityLevel?>(null)

    fun updateManualLevel(level: SeverityLevel?) {
        manualLevel = level
        tick++
    }

    /** 场景描述（= Report.note），上限 500 字符 */
    fun updateNote(v: String) {
        note = v.take(500)
        tick++
    }

    /** 自动上报开关，持久化到 Settings */
    var autoReport by mutableStateOf(Settings.autoReport)
        private set

    /** 位置精度（米），持久化 */
    var locationPrecision by mutableStateOf(Settings.locationPrecision)
        private set

    /** 是否启用设备真实 GPS 定位 */
    var useRealGps by mutableStateOf(Settings.useRealGps)
        private set

    /** 是否开启强降雨道路泥泞预警提醒 */
    var heavyRainAlert by mutableStateOf(Settings.heavyRainAlert)
        private set

    fun updateHeavyRainAlert(v: Boolean) {
        heavyRainAlert = v
        Settings.heavyRainAlert = v
        tick++
    }

    fun updateAutoReport(v: Boolean) {
        autoReport = v
        Settings.autoReport = v
        tick++
    }

    fun updateLocationPrecision(v: Int) {
        locationPrecision = v
        Settings.locationPrecision = v
        tick++
    }

    fun updateUseRealGps(v: Boolean) {
        useRealGps = v
        Settings.useRealGps = v
        tick++
    }

    /** 当前用户坐标：开启真实 GPS 且有定位时返回实测坐标，否则回落 UM 校园示意点位 */
    fun currentCoords(): Pair<Double, Double> =
        com.sewagetrace.app.data.LocationHelper.resolveCoords(
            AppContextHolder.ctx, useRealGps, DEMO_LAT, DEMO_LNG
        )

    var outcome by mutableStateOf<SubmitOutcome?>(null)
        private set
    var analyzingProgress by mutableStateOf(0)
        private set
    var fallback by mutableStateOf<FallbackNotice?>(null)
        private set

    /** 模拟拍摄：生成场景画面 */
    fun shoot(s: DemoScene) {
        analysis = null
        outcome = null
        fallback = null
        analyzingProgress = 0
        analyzing = false
        scene = s
        photoPath = DemoPhotoFactory.ensure(AppContextHolder.ctx, s)
        waterbody = s.waterbody
        // 场景描述跨图片保留（需求 CAP-01d），只重置人工等级
        manualLevel = null
        phase = DetectPhase.SHOOTING
        tick++
        runAnalysis()
    }

    /** 不选场景，随机出一张示例照片（模拟真实快门） */
    fun shootRandom() {
        val path = DemoPhotoFactory.generateRandom(AppContextHolder.ctx)
        val s = DemoPhotoFactory.lastScene
        analysis = null
        outcome = null
        fallback = null
        analyzingProgress = 0
        analyzing = false
        scene = s
        photoPath = path
        waterbody = s.waterbody
        // 场景描述跨图片保留（需求 CAP-01d），只重置人工等级
        manualLevel = null
        phase = DetectPhase.SHOOTING
        tick++
        runAnalysis()
    }

    /**
     * 使用真实相机/相册拿到的照片进入识别。
     *
     * 与演示场景的区别：没有场景先验（scene = null），
     * 本机引擎完全靠图像特征打分，云端引擎直接看这张图。
     */
    fun useRealPhoto(path: String) {
        analysis = null
        outcome = null
        fallback = null
        analyzingProgress = 0
        analyzing = false
        scene = null
        photoPath = path
        waterbody = ""
        manualLevel = null
        phase = DetectPhase.SHOOTING
        tick++
        runAnalysis()
    }

    /**
     * 执行识别。引擎由设置决定（自动 / 仅本机 / 仅云端），
     * 云端失败由 AutoClassifier 回退本机并给出原因。
     */
    fun runAnalysis() {
        val p = photoPath ?: return
        if (analyzing) return
        val prior = scene?.prior ?: ScenePrior.none()
        analyzing = true
        phase = DetectPhase.ANALYZING
        analyzingProgress = 10
        tick++
        viewModelScope.launch {
            val r = runCatching {
                withContext(Dispatchers.IO) { AutoClassifier(prior).run(p) }
            }
            analyzingProgress = 100
            analyzing = false
            r.onSuccess {
                analysis = it.result
                fallback = FallbackNotice.of(it.fallback)
            }.onFailure { err ->
                analysis = null
                val code = (err as? CloudException)?.reason ?: err.message
                fallback = FallbackNotice.of(code)
            }
            phase = DetectPhase.DONE
            tick++
        }
    }

    fun submit() {
        val a = analysis ?: return
        val p = photoPath ?: return
        manualLevel ?: return   // 未选等级不提交（按钮侧已禁用）
        val s = scene
        // 真实照片没有场景默认水体名，留空则用"未命名水体"
        val name = waterbody.ifBlank {
            s?.waterbody ?: AppContextHolder.ctx.getString(R.string.waterbody_unnamed)
        }
        val (userLat, userLng) = currentCoords()
        val res = ReportFlow.submit(
            sceneId = s?.id,
            analysis = a,
            photoPath = p,
            waterbody = name,
            // 演示场景带自己的示意坐标（校内 / 校外）；真实照片优先用真实 GPS（若已开启），否则回落校园点位
            lat = s?.lat ?: userLat,
            lng = s?.lng ?: userLng,
            note = note,
            autoReport = autoReport,
            manualLevel = manualLevel,
            locationPrecision = locationPrecision
        )
        outcome = res
        phase = DetectPhase.SUBMITTED
        if (res is SubmitOutcome.Reported) res.ticket?.let { TicketService.checkUrge(it.id) }
        tick++
    }

    fun resetDetect() {
        phase = DetectPhase.IDLE
        scene = null
        photoPath = null
        analysis = null
        outcome = null
        fallback = null
        waterbody = ""
        note = ""          // 重拍 = 新一轮采集，描述与等级一并清空
        manualLevel = null
        analyzing = false
        analyzingProgress = 0
        tick++
    }

    fun openSubmitted() {
        when (val o = outcome) {
            is SubmitOutcome.Reported -> go(Screen.ReportResult(o.report.id))
            else -> Unit
        }
    }

    fun dismissDuplicate() {
        if (outcome is SubmitOutcome.Duplicate) {
            outcome = null
            phase = DetectPhase.DONE
        }
    }

    /** 识别历史（本机记录） */
    fun history(): List<Report> = user?.let { StatsService.myReports(it.id) } ?: emptyList()

    // ------------------------------------------------------------ 语言
    var language by mutableStateOf(Settings.currentLang())
        private set

    fun updateLanguage(tag: String) {
        Settings.setLanguage(tag)
        language = tag
        tick++
    }

    // ------------------------------------------------------------ AI 引擎设置
    var deepseekKey by mutableStateOf(Settings.apiKey)
        private set

    var gatewayUrl by mutableStateOf(Settings.gatewayUrl)
        private set

    var cloudModel by mutableStateOf(Settings.cloudModel)
        private set

    /** 当前凭据是否是网关令牌（`st:` 前缀） */
    val proxyMode: Boolean get() = deepseekKey.startsWith(Settings.PROXY_PREFIX)

    /** 网关地址是否已填 */
    val gatewayReady: Boolean get() = gatewayUrl.isNotBlank()

    /** 首次进入「我的」页时需要补全凭据（本次会话提醒过就不再弹） */
    var needsCredentialPrompt by mutableStateOf(!Settings.hasApiKey())
        private set

    fun dismissCredentialPrompt() {
        needsCredentialPrompt = false
        tick++
    }

    var mode by mutableStateOf(AnalysisMode.of(Settings.aiMode))
        private set

    /** 供 UI 直接显示的模式名 */
    val modeRes: Int
        @StringRes get() = mode.labelRes

    /** 当前是否具备联网识别条件（网关模式还必须填了网关地址） */
    val cloudReady: Boolean
        get() = Settings.hasApiKey() && (!proxyMode || gatewayReady)

    /** 引擎提示语：告诉用户当前真正会走哪条路 */
    val engineHintRes: Int
        @StringRes get() = when {
            mode == AnalysisMode.LOCAL -> R.string.hint_local_forced
            !cloudReady -> if (proxyMode && !gatewayReady) R.string.hint_no_gateway else R.string.hint_no_key
            else -> R.string.hint_cloud_ready
        }

    var keyTestState by mutableStateOf<KeyTestState>(KeyTestState.Idle)
        private set

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val messages: SharedFlow<Int> = _messages

    fun saveDeepseekKey(key: String) {
        Settings.apiKey = key.trim()
        deepseekKey = Settings.apiKey
        keyTestState = KeyTestState.Idle
        if (deepseekKey.isNotBlank()) needsCredentialPrompt = false
        _messages.tryEmit(if (deepseekKey.isBlank()) R.string.api_key_cleared else R.string.api_key_saved)
        tick++
    }

    fun saveGateway(url: String) {
        Settings.gatewayUrl = url.trim()
        gatewayUrl = Settings.gatewayUrl
        tick++
    }

    fun saveCloudModel(m: String) {
        Settings.cloudModel = m
        cloudModel = Settings.cloudModel
        tick++
    }

    /** 生成新的设备令牌（换设备 / 疑似泄露时用，旧令牌在网关侧可撤销） */
    fun rotateToken() {
        saveDeepseekKey(Settings.rotateDeviceToken())
    }

    fun updateMode(m: AnalysisMode) {
        Settings.aiMode = m.key
        mode = m
        tick++
    }

    /** 校验凭据：直连查 /models，网关查 /v1/ai/health，都不消耗图像 token */
    fun testKey(key: String, gateway: String = gatewayUrl) {
        val k = key.trim()
        val g = gateway.trim().trimEnd('/')
        if (k.isBlank()) {
            keyTestState = KeyTestState.Failed("no_key")
            return
        }
        val proxy = k.startsWith(Settings.PROXY_PREFIX)
        if (proxy && g.isBlank()) {
            keyTestState = KeyTestState.Failed("no_gateway")
            return
        }
        keyTestState = KeyTestState.Running
        viewModelScope.launch {
            keyTestState = try {
                val info = withContext(Dispatchers.IO) {
                    if (proxy) {
                        CloudClassifier(
                            apiKey = k,
                            model = cloudModel,
                            baseUrl = g,
                            proxyMode = true
                        ).ping()
                    } else {
                        CloudClassifier(k).ping()
                    }
                }
                KeyTestState.Ok(info)
            } catch (e: CloudException) {
                KeyTestState.Failed(e.reason)
            } catch (e: Exception) {
                KeyTestState.Failed(e.message ?: e::class.java.simpleName)
            }
        }
    }

    // ------------------------------------------------------------ 天气与通行度预测 / 避泥路线
    /** 默认启用实时联网天气（每 1 分钟自动同步一次 Open-Meteo）；演示需要时可一键切到「暴雨测试」场景 */
    var weather by mutableStateOf(WeatherService.simulated(WeatherCondition.CLEAR))
        private set
    var weatherLoading by mutableStateOf(false)
        private set
    var weatherSyncedOnce by mutableStateOf(false)
        private set
    var weatherSyncFailed by mutableStateOf(false)
        private set
    var weatherLastSyncedTime by mutableStateOf("")
        private set
    var selectedHorizon by mutableStateOf(ForecastHorizon.NOW)
        private set
    var simCondition by mutableStateOf(WeatherCondition.HEAVY_RAIN)
        private set
    var useSimulatedWeather by mutableStateOf(false)
        private set
    var showSegmentsOnMap by mutableStateOf(true)
    var routeFrom by mutableStateOf(CampusZone.FSKTM)
    var routeTo by mutableStateOf(CampusZone.LIBRARY)
    var routePreferenceOverride by mutableStateOf<RoutePreference?>(null)
    var activeRouteSegmentIds by mutableStateOf<Set<String>>(emptySet())
        private set

    /** 联网实时从 OpenStreetMap 步行路网拉取的道路几何（未拉取或离线时平滑回退到 CampusSegment.waypoints） */
    var liveRoadGeometries by mutableStateOf<Map<String, List<GeoPoint>>>(emptyMap())
        private set
    private var liveRoadsRequested = false

    fun ensureLiveOsmRoads() {
        if (liveRoadsRequested) return
        liveRoadsRequested = true
        viewModelScope.launch {
            val fetched = withContext(Dispatchers.IO) {
                OsmRoadService.fetchAllLiveGeometries(PassabilityEngine.segments)
            }
            if (fetched.isNotEmpty()) {
                liveRoadGeometries = fetched
                tick++
            }
        }
    }

    fun selectWeatherScenario(condition: WeatherCondition) {
        useSimulatedWeather = true
        simCondition = condition
        weatherSyncFailed = false
        weather = WeatherService.simulated(condition, selectedHorizon)
        tick++
    }

    /** 一键开关「暴雨演示测试场景」：开启时模拟 32mm/h 暴雨并暂停实时同步，再点切回实时联网 */
    fun toggleHeavyRainTestScenario() {
        if (useSimulatedWeather && simCondition == WeatherCondition.HEAVY_RAIN) {
            enableLiveWeatherMode()
        } else {
            selectWeatherScenario(WeatherCondition.HEAVY_RAIN)
        }
    }

    /** 切换回实时联网模式并立即同步一次 UM 最新天气 */
    fun enableLiveWeatherMode() {
        useSimulatedWeather = false
        weatherSyncFailed = false
        tick++
        refreshLiveWeather(force = true)
    }

    fun selectHorizon(horizon: ForecastHorizon) {
        selectedHorizon = horizon
        if (useSimulatedWeather) {
            weather = WeatherService.simulated(simCondition, horizon)
            tick++
        } else {
            refreshLiveWeather(force = true)
        }
    }

    fun refreshLiveWeather(force: Boolean = false) {
        if (weatherLoading) return
        if (!force && useSimulatedWeather) return
        weatherLoading = true
        tick++
        val targetHorizon = selectedHorizon
        viewModelScope.launch {
            val live = withContext(Dispatchers.IO) { WeatherService.fetchLive(targetHorizon) }
            // 若请求返回前用户已主动切入测试场景，不要覆盖用户的测试状态
            if (force || !useSimulatedWeather) {
                if (live != null) {
                    useSimulatedWeather = false
                    weather = live
                    weatherSyncedOnce = true
                    weatherSyncFailed = false
                    weatherLastSyncedTime = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                        .format(java.util.Date(live.updatedAt))
                } else {
                    weatherSyncFailed = true
                }
            }
            weatherLoading = false
            tick++
        }
    }

    fun effectiveRoutePreference(): RoutePreference =
        routePreferenceOverride ?: RoutePreference.byId(user?.routePreference)

    fun segmentForecasts(): List<SegmentForecast> =
        PassabilityEngine.evaluateAll(weather, DemoRepo.reports)

    fun recommendedRoute(): RouteRecommendation = PassabilityEngine.recommendRoute(
        from = routeFrom,
        to = routeTo,
        preference = effectiveRoutePreference(),
        weather = weather,
        reports = DemoRepo.reports
    )

    fun highlightActiveRoute(rec: RouteRecommendation) {
        activeRouteSegmentIds = rec.recommendedSegments.map { it.segment.id }.toSet()
        showSegmentsOnMap = true
        tick++
    }

    fun clearActiveRoute() {
        activeRouteSegmentIds = emptySet()
        tick++
    }

    // ------------------------------------------------------------ 地图 / 避雨点
    var agencyFilter by mutableStateOf<AgencyType?>(null)
    var selectedAgencyId by mutableStateOf<String?>("um-shelter-fsktm")
    var showReportsOnMap by mutableStateOf(true)

    /** 地图按污染等级筛选（MAP-03b）；null = 全部等级。只作用于上报点位，不影响机构 */
    var levelFilter by mutableStateOf<SeverityLevel?>(null)

    /** 从记录详情跳到地图时要聚焦的记录（MAP-02c），地图消费后清空 */
    var mapFocusReportId by mutableStateOf<String?>(null)

    fun showOnMap(reportId: String) {
        mapFocusReportId = reportId
        home(Tab.MAP)
    }

    /** 重置演示数据（个人页 → 设置）。录视频前用，见 DemoRepo.resetDemo */
    fun resetDemoData() {
        DemoRepo.resetDemo()
        resolveResults = emptyMap()
        lastBooking = null
        reschedulingBookingId = null
        if (DemoRepo.currentUser() == null) screen = Screen.Auth
        tick++
    }

    fun agencies(): List<Pair<Agency, Int>> {
        val (lat, lng) = currentCoords()
        return StatsService.agencies(agencyFilter, lat, lng)
    }

    fun agency(id: String): Agency? = DemoRepo.agencies.firstOrNull { it.id == id }

    var bookingAgencyId by mutableStateOf<String?>(null)
    var bookingDate by mutableStateOf("")
    var bookingTime by mutableStateOf("")
    var bookingTests by mutableStateOf(setOf<String>())
    var lastBooking by mutableStateOf<Booking?>(null)
    var reschedulingBookingId by mutableStateOf<String?>(null)
        private set

    fun startBooking(agencyId: String) {
        reschedulingBookingId = null
        lastBooking = null
        bookingAgencyId = agencyId
        bookingDate = ""
        bookingTime = ""
        bookingTests = agency(agencyId)?.tests?.take(2)?.toSet() ?: emptySet()
        go(Screen.Booking)
    }

    fun startReschedule(bookingId: String) {
        val b = DemoRepo.bookings.firstOrNull { it.id == bookingId } ?: return
        reschedulingBookingId = b.id
        lastBooking = null
        bookingAgencyId = b.agencyId
        bookingDate = b.slotDate
        bookingTime = b.slotTime
        bookingTests = b.tests.toSet()
        go(Screen.Booking)
    }

    fun clearLastBooking() {
        lastBooking = null
        reschedulingBookingId = null
    }

    fun confirmBooking() {
        val u = user ?: return
        val a = bookingAgencyId?.let { agency(it) } ?: return
        if (bookingDate.isBlank() || bookingTime.isBlank() || bookingTests.isEmpty()) return
        val pickedTests = a.tests.filter { bookingTests.contains(it) }
        val rescheduleId = reschedulingBookingId
        lastBooking = if (rescheduleId != null) {
            ReportFlow.rescheduleBooking(rescheduleId, bookingDate, bookingTime, pickedTests)
        } else {
            ReportFlow.book(
                userId = u.id,
                agencyId = a.id,
                date = bookingDate,
                time = bookingTime,
                tests = pickedTests,
                materials = a.materials
            )
        }
        reschedulingBookingId = null
        tick++
    }

    fun cancelBooking(id: String) {
        ReportFlow.cancelBooking(id)
        tick++
    }

    fun myBookings(): List<Booking> = DemoRepo.bookings
        .filter { it.userId == DemoRepo.currentUserId }
        .sortedByDescending { it.createdAt }

    // ------------------------------------------------------------ 排行
    var rankScope by mutableStateOf("city")
    var rankWindow by mutableStateOf(30)

    fun leaderboard(): List<LeaderRow> = ReportFlow.rank(rankScope, rankWindow)

    // ------------------------------------------------------------ 工单
    fun tickets(): List<Ticket> = DemoRepo.tickets
        .filter { it.reporterUserId == DemoRepo.currentUserId }
        .sortedByDescending { it.createdAt }

    fun allTickets(): List<Ticket> = DemoRepo.tickets.sortedByDescending { it.createdAt }

    fun ticket(id: String): Ticket? = DemoRepo.ticketOf(id)

    fun logs(id: String): List<TicketLog> = DemoRepo.logsOf(id)

    fun report(id: String): Report? = DemoRepo.reports.firstOrNull { it.id == id }

    fun myReports(): List<Report> = user?.let { StatsService.myReports(it.id) } ?: emptyList()

    fun stats() = StatsService.summary(user?.id)

    fun globalStats() = StatsService.summary(null)

    fun advanceTicket(id: String) {
        val t = DemoRepo.ticketOf(id) ?: return
        if (t.stage == TicketStage.TREATING && t.progress < 70) {
            TicketService.advanceTreatment(id)
        } else {
            TicketService.advance(id)
        }
        TicketService.checkUrge(id)
        tick++
    }

    fun disputeTicket(id: String, text: String) {
        TicketService.dispute(id, text)
        tick++
    }

    fun thankTicket(id: String) {
        TicketService.thank(id)
        tick++
    }

    fun manualSubmit(reportId: String): SubmitOutcome {
        val result = ReportFlow.submitDraft(reportId)
        tick++
        return result
    }

    companion object {
        /** 演示定位：吉隆坡市政中心附近（真实版本来自 GPS + 逆地理编码） */
        /** 演示用户的当前位置：UM 校园（FSKTM 一带，示意坐标） */
        const val DEMO_LAT = 3.1272
        const val DEMO_LNG = 101.6505
    }

    // ------------------------------------------------------------ 工单视觉复核
    /** 按工单 id 隔离的复核结论，避免工单 A 的结果串台到工单 B */
    var resolveResults by mutableStateOf<Map<String, VerifyResult>>(emptyMap())
        private set

    fun resolveResultOf(ticketId: String): VerifyResult? = resolveResults[ticketId]

    /** 复核是否进行中 */
    var resolving by mutableStateOf(false)
        private set

    /**
     * 视觉复核：判断该工单对应水体是否已恢复洁净。
     * 传入 [photoPath] 时分析真实拍摄的照片；为 null 时使用内置洁净样本供演示。
     */
    fun resolveTicketByPhoto(
        ticketId: String,
        photoPath: String? = null,
        onDone: () -> Unit = {}
    ) {
        if (resolving) return
        resolving = true
        resolveResults = resolveResults - ticketId
        viewModelScope.launch {
            val (path, prior) = if (photoPath != null) {
                photoPath to ScenePrior.none()
            } else {
                val scene = DemoScene.CLEAN
                withContext(Dispatchers.IO) { DemoPhotoFactory.ensure(AppContextHolder.ctx, scene) } to scene.prior
            }
            val r = runCatching { withContext(Dispatchers.IO) { AutoClassifier(prior).run(path) } }
            val outcome = r.fold(
                onSuccess = {
                    val res = it.result
                    val cleared = res.index < 30 && !res.isNonWater
                    if (cleared) TicketService.advanceTreatment(ticketId)
                    VerifyResult(
                        cleared = cleared,
                        index = res.index,
                        grade = res.level.code,
                        confidencePct = res.confidence.weight * 33,
                        engine = res.engine
                    )
                },
                onFailure = {
                    VerifyResult(cleared = false, index = -1, grade = "-", confidencePct = 0, engine = "local")
                }
            )
            resolveResults = resolveResults + (ticketId to outcome)
            resolving = false
            onDone()
            tick++
        }
    }

    /** 示例照片里合成的水质实测值文案（演示用，非真实检测） */
    fun sampleText(key: String): String {
        val prefix = when (key) {
            "ph" -> "pH"
            "cod" -> "COD"
            "nh3n" -> "NH3-N"
            "tp" -> "TP"
            "do" -> "DO"
            else -> return ""
        }
        val v = DemoPhotoFactory.measuredSample(60).firstOrNull { it.first.startsWith(prefix) }?.second
        return if (v == null) "" else "$prefix $v"
    }

    /** 云端引擎显示名 */
    val cloudEngineName: String get() = Settings.MODEL

    /** 本机引擎显示名 */
    val localEngineName: String get() = "rain-rule-2.0.0"

    /** 应用版本名（从 PackageManager 动态读取，与 build.gradle.kts 保持一致） */
    val appVersionName: String
        get() = runCatching {
            val ctx = AppContextHolder.ctx
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "2.0-demo" }

    /** 关于页技术栈一行 */
    val engineLine: String get() = "UM RainPath $appVersionName · " + Settings.MODEL + " / rain-rule-2.0.0"

}
