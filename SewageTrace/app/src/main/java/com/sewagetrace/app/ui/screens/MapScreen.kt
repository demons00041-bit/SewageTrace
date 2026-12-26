package com.sewagetrace.app.ui.screens

import android.content.Intent
import android.graphics.RectF
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sewagetrace.app.R
import com.sewagetrace.app.data.Campus
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.data.MarkerService
import com.sewagetrace.app.data.StatsService
import com.sewagetrace.app.data.TicketService
import com.sewagetrace.app.map.MapConfig
import com.sewagetrace.app.model.Agency
import com.sewagetrace.app.model.AgencyType
import com.sewagetrace.app.model.CampusZone
import com.sewagetrace.app.model.ForecastHorizon
import com.sewagetrace.app.model.GeoPoint
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.ReportStatus
import com.sewagetrace.app.model.RoutePreference
import com.sewagetrace.app.model.RouteRecommendation
import com.sewagetrace.app.model.SegmentForecast
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.WeatherCondition
import com.sewagetrace.app.model.WeatherSnapshot
import com.sewagetrace.app.ui.AppViewModel
import com.sewagetrace.app.ui.Screen
import com.sewagetrace.app.ui.components.CardBox
import com.sewagetrace.app.ui.components.ManualLevelPicker
import com.sewagetrace.app.ui.components.SceneDescriptionField
import com.sewagetrace.app.ui.components.SeverityChip
import com.sewagetrace.app.ui.components.levelName
import com.sewagetrace.app.ui.theme.Water700
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 地图页：MapLibre 真实矢量地图 + 底部面板（布局参考 Jalan Pulang）。
 *
 * 分工（和 地图模块实现方案.md 的思路一致）：
 *   MapLibre 只负责画 —— 底图、3D 楼块、点位（GeoJSON 图层，不是一个个 Marker 对象）
 *   Compose 负责壳 —— 顶部筛选、右侧控制、底部面板、选中卡片
 *   两边只通过 [MapPin] 和几个 GeoJSON source 同步。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(vm: AppViewModel) {
    vm.tick
    val context = LocalContext.current
    val density = LocalDensity.current

    val (meLat, meLng) = vm.currentCoords()
    val me = LatLng(meLat, meLng)
    val agencies = StatsService.agencies(vm.agencyFilter, me.latitude, me.longitude)
    val myId = vm.user?.id
    // 别人的草稿不公开；自己的草稿/手动标记要显示（可编辑）。等级筛选只作用于上报点位
    val reports = if (vm.showReportsOnMap) DemoRepo.reports.filter {
        (it.status != ReportStatus.DRAFT || it.userId == myId) &&
            (vm.levelFilter == null || it.effectiveLevel == vm.levelFilter)
    } else emptyList()
    val forecasts = vm.segmentForecasts()

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var is3d by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<MapPin?>(null) }
    var didInitialFit by remember { mutableStateOf(false) }
    var showRoutePlanner by remember { mutableStateOf(false) }
    /** 标记编辑表单：null = 关闭 */
    var editor by remember { mutableStateOf<MarkerDraft?>(null) }
    /** 正在移动位置的记录 id（准星模式） */
    var moving by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<String?>(null) }

    val peek = 230.dp
    val peekPx = with(density) { peek.toPx() }.toDouble()
    val sheetState = rememberBottomSheetScaffoldState()

    // ---- 相机操作（都把底部面板高度算进 padding，避免点位被面板挡住）----
    fun flyTo(target: LatLng, zoom: Double, bottomPad: Double = peekPx) {
        val m = map ?: return
        val pos = CameraPosition.Builder()
            .target(target)
            .zoom(zoom)
            .tilt(if (is3d) MapConfig.TILT_3D else 0.0)
            .bearing(if (is3d) MapConfig.BEARING_3D else 0.0)
            .padding(0.0, 0.0, 0.0, bottomPad)
            .build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(pos), MapConfig.ANIM_MS)
    }

    /** campusOnly = 只框校园（首次进入）；否则框全部点位（「全览」按钮，含校外机构） */
    fun fitAll(campusOnly: Boolean = false) {
        val m = map ?: return
        val all = agencies.map { LatLng(it.first.lat, it.first.lng) } +
            reports.map { LatLng(it.lat, it.lng) } + me
        val pts = if (campusOnly) {
            all.filter { Campus.contains(it.latitude, it.longitude) } +
                listOf(LatLng(Campus.LAT - RADIUS_DEG, Campus.LNG - RADIUS_DEG), LatLng(Campus.LAT + RADIUS_DEG, Campus.LNG + RADIUS_DEG))
        } else all
        if (pts.size < 2) { flyTo(me, MapConfig.DEFAULT_ZOOM); return }
        val bounds = LatLngBounds.Builder().includes(pts).build()
        val pad = with(density) { 56.dp.toPx() }.toInt()
        val cam = m.getCameraForLatLngBounds(
            bounds,
            intArrayOf(pad, pad * 2, pad, peekPx.toInt() + pad),
            if (is3d) MapConfig.BEARING_3D else 0.0,
            if (is3d) MapConfig.TILT_3D else 0.0
        ) ?: return
        m.animateCamera(CameraUpdateFactory.newCameraPosition(cam), MapConfig.ANIM_MS)
    }

    fun select(pin: MapPin?) {
        selected = pin
        when (pin) {
            is MapPin.AgencyPin -> DemoRepo.agencies.firstOrNull { it.id == pin.id }
                ?.let { flyTo(LatLng(it.lat, it.lng), MapConfig.FOCUS_ZOOM) }
            is MapPin.ReportPin -> DemoRepo.reports.firstOrNull { it.id == pin.id }
                ?.let { flyTo(LatLng(it.lat, it.lng), MapConfig.FOCUS_ZOOM) }
            null -> Unit
        }
    }

    val onPinClick by rememberUpdatedState<(MapPin?) -> Unit> { if (moving == null) select(it) }
    // 长按新增标记（需要登录；移动模式下不响应）
    val onLongPress by rememberUpdatedState<(LatLng) -> Unit> { p ->
        if (moving == null && myId != null) {
            editor = MarkerDraft(reportId = null, lat = p.latitude, lng = p.longitude, name = "", level = null, note = "", aiLevel = null)
        }
    }

    fun startMove(reportId: String) {
        val r = DemoRepo.reports.firstOrNull { it.id == reportId } ?: return
        moving = reportId
        // 准星在地图正中，所以这里不留底部面板的 padding，相机中心 = 屏幕中心
        flyTo(LatLng(r.lat, r.lng), MapConfig.FOCUS_ZOOM, bottomPad = 0.0)
    }

    // 首次进入地图时联网向 OpenStreetMap 步行路网拉取最新实时道路折线
    LaunchedEffect(Unit) {
        vm.ensureLiveOsmRoads()
    }

    // 实时联网模式：进入地图立即同步 UM 最新气象，并每隔 1 分钟自动刷新；切入测试场景时自动暂停覆盖
    LaunchedEffect(vm.useSimulatedWeather, vm.selectedHorizon) {
        if (!vm.useSimulatedWeather) {
            while (true) {
                vm.refreshLiveWeather()
                kotlinx.coroutines.delay(60_000L)
            }
        }
    }

    // ---- 数据 -> GeoJSON：每次数据变化只 setGeoJson，不重建图层 ----
    LaunchedEffect(
        styleReady, agencies, reports, forecasts, vm.showSegmentsOnMap,
        vm.activeRouteSegmentIds, vm.liveRoadGeometries, vm.locationPrecision, selected
    ) {
        val style = map?.style ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(SRC_SEGMENTS)?.setGeoJson(
            segmentsToGeoJson(if (vm.showSegmentsOnMap) forecasts else emptyList(), vm.liveRoadGeometries)
        )
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE)?.setGeoJson(
            routeToGeoJson(forecasts, vm.activeRouteSegmentIds, vm.liveRoadGeometries)
        )
        style.getSourceAs<GeoJsonSource>(SRC_PINS)?.setGeoJson(pinsToGeoJson(agencies.map { it.first }, reports, myId))
        style.getSourceAs<GeoJsonSource>(SRC_ME)?.setGeoJson(
            FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(Point.fromLngLat(me.longitude, me.latitude))))
        )
        style.getSourceAs<GeoJsonSource>(SRC_CAMPUS)?.setGeoJson(
            Feature.fromGeometry(circlePolygon(LatLng(Campus.LAT, Campus.LNG), Campus.RADIUS_M, 96))
        )
        style.getSourceAs<GeoJsonSource>(SRC_ACCURACY)?.setGeoJson(
            Feature.fromGeometry(circlePolygon(me, vm.locationPrecision.toDouble()))
        )
        val sel = selected?.let { pin -> pinLatLng(pin) }
        style.getSourceAs<GeoJsonSource>(SRC_SELECTED)?.setGeoJson(
            FeatureCollection.fromFeatures(
                listOfNotNull(sel?.let { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) })
            )
        )
        if (!didInitialFit) {
            didInitialFit = true
            // 从记录详情跳过来时由下面的聚焦逻辑接管，不做首次框选
            if (vm.mapFocusReportId == null) fitAll(campusOnly = true)
        }
    }

    // MAP-02c：从记录详情跳转并聚焦（16 级）。临时放开筛选，保证这条记录一定可见
    LaunchedEffect(styleReady, vm.mapFocusReportId) {
        val id = vm.mapFocusReportId ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        vm.showReportsOnMap = true
        vm.levelFilter = null
        select(MapPin.ReportPin(id))
        vm.mapFocusReportId = null
    }

    // 切 2D/3D 时只改倾斜和朝向，保留当前中心与缩放
    LaunchedEffect(is3d) {
        val m = map ?: return@LaunchedEffect
        val cur = m.cameraPosition
        val pos = CameraPosition.Builder(cur)
            .tilt(if (is3d) MapConfig.TILT_3D else 0.0)
            .bearing(if (is3d) MapConfig.BEARING_3D else 0.0)
            .build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(pos), MapConfig.ANIM_MS)
    }

    val mapView = rememberMapViewWithLifecycle()

    BottomSheetScaffold(
        scaffoldState = sheetState,
        sheetPeekHeight = peek,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetShadowElevation = 12.dp,
        sheetContent = {
            MapSheet(
                vm = vm,
                agencies = agencies,
                reports = reports,
                forecasts = forecasts,
                selected = selected,
                onClearSelection = { selected = null },
                onAgencyRow = { select(MapPin.AgencyPin(it.id)) },
                onSegmentClick = { sf ->
                    selected = null
                    flyTo(LatLng(sf.segment.midLat, sf.segment.midLng), MapConfig.FOCUS_ZOOM)
                },
                myId = myId,
                onEdit = { r ->
                    editor = MarkerDraft(
                        reportId = r.id, lat = r.lat, lng = r.lng, name = r.waterbodyName,
                        level = r.manualLevel ?: r.level, note = r.note,
                        aiLevel = if (r.engine == Report.ENGINE_MANUAL) null else r.level
                    )
                },
                onMove = { startMove(it.id) },
                onDelete = { confirmDelete = it.id }
            )
        }
    ) {
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                factory = {
                    mapView.apply {
                        addOnDidFailLoadingMapListener { loadFailed = true }
                        getMapAsync { m ->
                            map = m
                            m.setMinZoomPreference(MapConfig.MIN_ZOOM)
                            m.setMaxZoomPreference(MapConfig.MAX_ZOOM)
                            m.uiSettings.isAttributionEnabled = false
                            m.uiSettings.isLogoEnabled = false
                            m.uiSettings.setCompassMargins(0, with(density) { 64.dp.toPx() }.toInt(), with(density) { 64.dp.toPx() }.toInt(), 0)
                            m.cameraPosition = CameraPosition.Builder()
                                .target(me)
                                .zoom(MapConfig.DEFAULT_ZOOM)
                                .tilt(MapConfig.TILT_3D)
                                .bearing(MapConfig.BEARING_3D)
                                .build()
                            loadStyle(m) { styleReady = true; loadFailed = false }
                            m.addOnMapLongClickListener { latLng -> onLongPress(latLng); true }
                            m.addOnMapClickListener { latLng ->
                                val p = m.projection.toScreenLocation(latLng)
                                val r = with(density) { 14.dp.toPx() }
                                val hit = m.queryRenderedFeatures(
                                    RectF(p.x - r, p.y - r, p.x + r, p.y + r),
                                    LYR_PINS
                                ).firstOrNull()
                                val pin = hit?.let { f ->
                                    val id = f.getStringProperty(PROP_ID)
                                    if (f.getStringProperty(PROP_KIND) == KIND_AGENCY) MapPin.AgencyPin(id) else MapPin.ReportPin(id)
                                }
                                onPinClick(pin)
                                pin != null
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (moving == null) {
            // 顶部：天气与通行度预测条 + 分类筛选 + 等级筛选
            Column(Modifier.align(Alignment.TopStart).fillMaxWidth()) {
            WeatherForecastBanner(
                vm = vm,
                forecasts = forecasts,
                onOpenPlanner = { showRoutePlanner = true }
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapChip(
                    if (vm.showSegmentsOnMap) stringResource(R.string.map_hide_segments) else stringResource(R.string.map_show_segments),
                    Color(0xFF06B6D4), vm.showSegmentsOnMap
                ) { vm.showSegmentsOnMap = !vm.showSegmentsOnMap }
                MapChip(stringResource(R.string.filter_all), null, vm.agencyFilter == null) { vm.agencyFilter = null }
                MapChip(stringResource(R.string.filter_campus), typeColor(AgencyType.CAMPUS), vm.agencyFilter == AgencyType.CAMPUS) { vm.agencyFilter = AgencyType.CAMPUS }
                MapChip(stringResource(R.string.filter_lab), typeColor(AgencyType.SHELTER), vm.agencyFilter == AgencyType.SHELTER) { vm.agencyFilter = AgencyType.SHELTER }
                MapChip(stringResource(R.string.filter_wwtp), typeColor(AgencyType.SHUTTLE), vm.agencyFilter == AgencyType.SHUTTLE) { vm.agencyFilter = AgencyType.SHUTTLE }
                MapChip(stringResource(R.string.filter_station), typeColor(AgencyType.DRAINAGE), vm.agencyFilter == AgencyType.DRAINAGE) { vm.agencyFilter = AgencyType.DRAINAGE }
                MapChip(stringResource(R.string.filter_gov), typeColor(AgencyType.GOVERNMENT), vm.agencyFilter == AgencyType.GOVERNMENT) { vm.agencyFilter = AgencyType.GOVERNMENT }
                MapChip(
                    if (vm.showReportsOnMap) stringResource(R.string.map_hide_reports) else stringResource(R.string.map_show_reports),
                    REPORT_COLOR, vm.showReportsOnMap
                ) { vm.showReportsOnMap = !vm.showReportsOnMap }
            }
            // MAP-03b：按通行阻碍等级筛选上报点位
            if (vm.showReportsOnMap) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapChip(stringResource(R.string.filter_level_all), null, vm.levelFilter == null) { vm.levelFilter = null }
                    SeverityLevel.entries.forEach { lvl ->   // P4 → P0，重的在前
                        MapChip(lvl.code + " · " + levelName(lvl), lvl.color, vm.levelFilter == lvl) {
                            vm.levelFilter = if (vm.levelFilter == lvl) null else lvl
                        }
                    }
                }
            }
            }

            // 右侧：3D / 全览 / 定位 / 缩放
            Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 12.dp, bottom = peek / 2),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MapTextBtn(if (is3d) "2D" else "3D", stringResource(if (is3d) R.string.map_switch_2d else R.string.map_switch_3d)) { is3d = !is3d }
                MapIconBtn(Icons.Filled.ZoomOutMap, stringResource(R.string.map_full_view)) { selected = null; fitAll() }
                MapIconBtn(Icons.Filled.MyLocation, stringResource(R.string.map_my_location)) { flyTo(me, MapConfig.FOCUS_ZOOM) }
                Spacer(Modifier.size(4.dp))
                MapIconBtn(Icons.Filled.Add, null) { map?.animateCamera(CameraUpdateFactory.zoomIn()) }
                MapIconBtn(Icons.Filled.Remove, null) { map?.animateCamera(CameraUpdateFactory.zoomOut()) }
            }
            } // moving == null

            // 移动模式：地图中心准星 + 顶部说明与确认
            moving?.let { movingId ->
                Crosshair(Modifier.align(Alignment.Center))
                CardBox(Modifier.align(Alignment.TopCenter).padding(12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(stringResource(R.string.marker_move_hint), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.size(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                SecondaryPill(stringResource(R.string.cancel)) {
                                    moving = null
                                    selected = MapPin.ReportPin(movingId)
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                PrimaryPill(stringResource(R.string.marker_move_confirm)) {
                                    map?.cameraPosition?.target?.let { t ->
                                        MarkerService.move(movingId, myId, t.latitude, t.longitude)
                                        vm.refresh()
                                    }
                                    moving = null
                                    select(MapPin.ReportPin(movingId))
                                }
                            }
                        }
                    }
                }
            }

            // 左下（面板上方）：署名，点开 OSM 版权页
            Text(
                MapConfig.ATTRIBUTION,
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = peek + 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.75f))
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(MapConfig.ATTRIBUTION_URL)))
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                fontSize = 8.5.sp,
                color = Color(0xFF374151)
            )

            // 底图加载失败（多半是离线）：给出说明和重试，下面的列表照常可用
            if (loadFailed && !styleReady) {
                CardBox(
                    Modifier.align(Alignment.Center).padding(horizontal = 32.dp)
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.map_tiles_failed), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.size(10.dp))
                        Text(
                            stringResource(R.string.map_retry),
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Water700)
                                .clickable {
                                    loadFailed = false
                                    map?.let { m -> loadStyle(m) { styleReady = true } }
                                }
                                .padding(horizontal = 16.dp, vertical = 7.dp),
                            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    // ---- 新增 / 编辑标记 ----
    editor?.let { d ->
        MarkerEditorSheet(
            draft = d,
            onDismiss = { editor = null },
            onSave = { name, level, note ->
                val uid = myId ?: return@MarkerEditorSheet
                val saved = if (d.reportId == null) {
                    MarkerService.create(uid, name, level, note, d.lat, d.lng, vm.locationPrecision)
                } else {
                    MarkerService.update(d.reportId, uid, name, level, note)
                }
                editor = null
                vm.refresh()
                saved?.let { select(MapPin.ReportPin(it.id)) }
            }
        )
    }

    // ---- 雨天避泥 / 遮雨路线规划器 ----
    if (showRoutePlanner) {
        RoutePlannerSheet(
            vm = vm,
            onDismiss = { showRoutePlanner = false },
            onHighlight = { rec ->
                vm.highlightActiveRoute(rec)
                showRoutePlanner = false
                fitAll(campusOnly = true)
            }
        )
    }

    // ---- 删除确认 ----
    confirmDelete?.let { id ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(stringResource(R.string.marker_delete_title)) },
            text = { Text(stringResource(R.string.marker_delete_body)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    MarkerService.delete(id, myId)
                    confirmDelete = null
                    selected = null
                    vm.refresh()
                }) { Text(stringResource(R.string.marker_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

// ============================================================================
// 底部面板
// ============================================================================

@Composable
private fun MapSheet(
    vm: AppViewModel,
    agencies: List<Pair<Agency, Int>>,
    reports: List<Report>,
    forecasts: List<SegmentForecast>,
    selected: MapPin?,
    onClearSelection: () -> Unit,
    onAgencyRow: (Agency) -> Unit,
    onSegmentClick: (SegmentForecast) -> Unit,
    myId: String?,
    onEdit: (Report) -> Unit,
    onMove: (Report) -> Unit,
    onDelete: (Report) -> Unit
) {
    var sheetTab by remember { mutableStateOf(0) } // 0 = Road Forecast, 1 = Shelters & Units

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        when (selected) {
            is MapPin.AgencyPin -> agencies.firstOrNull { it.first.id == selected.id }
                ?: DemoRepo.agencies.firstOrNull { it.id == selected.id }?.let {
                    it to TicketService.distMeters(AppViewModel.DEMO_LAT, AppViewModel.DEMO_LNG, it.lat, it.lng).toInt()
                }
            else -> null
        }?.let { (a, dist) ->
            SelectedAgencyCard(a, dist, onClose = onClearSelection) { vm.go(Screen.AgencyDetail(a.id)) }
            Spacer(Modifier.size(12.dp))
        }
        if (selected is MapPin.ReportPin) {
            DemoRepo.reports.firstOrNull { it.id == selected.id }?.let { r ->
                SelectedReportCard(
                    r, myId,
                    onClose = onClearSelection,
                    onEdit = { onEdit(r) }, onMove = { onMove(r) }, onDelete = { onDelete(r) }
                ) {
                    vm.go(r.ticketId?.let { Screen.TicketDetail(it) } ?: Screen.ReportResult(r.id))
                }
                Spacer(Modifier.size(12.dp))
            }
        }

        // 面板子切换：路段通行预测 / 避雨点与单位
        Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetTabPill(
                label = stringResource(R.string.map_sheet_tab_roads) + " (${forecasts.size})",
                selected = sheetTab == 0,
                modifier = Modifier.weight(1f)
            ) { sheetTab = 0 }
            SheetTabPill(
                label = stringResource(R.string.map_sheet_tab_places) + " (${agencies.size})",
                selected = sheetTab == 1,
                modifier = Modifier.weight(1f)
            ) { sheetTab = 1 }
        }

        if (myId != null && selected == null) {
            Text(
                "＋ " + stringResource(R.string.map_long_press_hint),
                fontSize = 11.sp, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (sheetTab == 0) {
            val ordered = forecasts.sortedByDescending { it.index }
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ordered, key = { it.segment.id }) { sf ->
                    SegmentForecastRow(
                        sf = sf,
                        inActiveRoute = sf.segment.id in vm.activeRouteSegmentIds,
                        onClick = { onSegmentClick(sf) }
                    )
                }
                item { Spacer(Modifier.size(16.dp)) }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Text(stringResource(R.string.map_nearby), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.map_sorted, agencies.size), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(agencies, key = { it.first.id }) { (a, dist) ->
                    AgencyRow(a, dist) { onAgencyRow(a) }
                }
                item { Spacer(Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
private fun SheetTabPill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Water700.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .border(1.dp, if (selected) Water700 else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SegmentForecastRow(
    sf: SegmentForecast,
    inActiveRoute: Boolean,
    onClick: () -> Unit
) {
    val statusRes = when {
        sf.isConvenient -> R.string.segment_passable
        sf.isAvoidRecommended -> R.string.segment_avoid
        else -> R.string.segment_caution
    }
    CardBox(
        container = if (inActiveRoute) Water700.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(sf.level.color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${sf.index}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = sf.level.color
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        sf.segment.name,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Tag(
                        stringResource(if (sf.segment.hasCoveredWalkway) R.string.segment_covered_tag else R.string.segment_open_tag),
                        if (sf.segment.hasCoveredWalkway) Color(0xFF10B981) else Color(0xFF64748B)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(statusRes),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = sf.level.color
                    )
                    Text(
                        "· ${sf.segment.walkMinutes} min",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sf.nearbyReportCount > 0) {
                        Text(
                            "· " + stringResource(R.string.segment_reports_count, sf.nearbyReportCount),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            SeverityChip(sf.level, text = sf.level.code, small = true)
        }
    }
}

@Composable
private fun WeatherForecastBanner(
    vm: AppViewModel,
    forecasts: List<SegmentForecast>,
    onOpenPlanner: () -> Unit
) {
    val w = vm.weather
    val weatherIcon = when (w.condition) {
        WeatherCondition.CLEAR -> "☀"
        WeatherCondition.LIGHT_RAIN -> "🌦"
        WeatherCondition.MODERATE_RAIN -> "🌧"
        WeatherCondition.HEAVY_RAIN -> "⛈"
    }
    val passableCount = forecasts.count { it.isConvenient }
    val avoidCount = forecasts.count { it.isAvoidRecommended }
    val cautionCount = (forecasts.size - passableCount - avoidCount).coerceAtLeast(0)
    val isHeavyTestActive = vm.useSimulatedWeather && vm.simCondition == WeatherCondition.HEAVY_RAIN
    val heavyAlertActive = vm.heavyRainAlert && w.condition == WeatherCondition.HEAVY_RAIN && avoidCount > 0

    val badgeText = when {
        vm.useSimulatedWeather -> stringResource(R.string.weather_test_badge)
        vm.weatherLoading && !vm.weatherSyncedOnce -> stringResource(R.string.weather_syncing)
        vm.weatherSyncFailed && !w.isLive -> stringResource(R.string.weather_offline_fallback)
        else -> stringResource(R.string.weather_live_auto)
    }
    val badgeColor = when {
        isHeavyTestActive -> Color(0xFFDC2626)
        vm.useSimulatedWeather -> Color(0xFFD97706)
        vm.weatherSyncFailed && !w.isLive -> Color(0xFFD97706)
        else -> Color(0xFF059669)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(if (heavyAlertActive) Color(0xFFFEF2F2) else FloatBg.copy(alpha = 0.96f))
            .border(
                width = if (heavyAlertActive) 1.5.dp else 0.dp,
                color = if (heavyAlertActive) Color(0xFFDC2626).copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(weatherIcon, fontSize = 19.sp)
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "UM %.1f°C".format(w.temperatureC),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FloatFg
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            badgeText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor
                        )
                    }
                }
                val syncTail = when {
                    isHeavyTestActive -> " · " + stringResource(R.string.weather_test_heavy_hint)
                    !vm.useSimulatedWeather && vm.weatherLastSyncedTime.isNotBlank() ->
                        " · " + stringResource(R.string.weather_synced_at, vm.weatherLastSyncedTime)
                    else -> ""
                }
                Text(
                    stringResource(R.string.weather_rain_rate, w.rainMmPerHour, w.rainProbabilityPct) + syncTail,
                    fontSize = 9.5.sp,
                    color = Color(0xFF4B5563),
                    maxLines = 1
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Water700)
                    .clickable(onClick = onOpenPlanner)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.AltRoute, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.route_planner_btn),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // 实时联网（每1分钟自动同步）+ 醒目「暴雨测试」开关 + 其余演示情景 + 预测时间窗口
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (!vm.useSimulatedWeather) Color(0xFF059669) else Color(0xFFF3F4F6))
                    .clickable { vm.enableLiveWeatherMode() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (vm.weatherLoading) {
                    CircularProgressIndicator(
                        Modifier.size(10.dp),
                        strokeWidth = 1.5.dp,
                        color = if (!vm.useSimulatedWeather) Color.White else Water700
                    )
                } else {
                    Icon(
                        Icons.Filled.Refresh, null,
                        tint = if (!vm.useSimulatedWeather) Color.White else FloatFg,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Spacer(Modifier.width(3.dp))
                Text(
                    stringResource(R.string.weather_refresh),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!vm.useSimulatedWeather) Color.White else FloatFg
                )
            }
            // 演示专用：一键切换「暴雨测试场景」（晴天演示时可立刻展示泥泞积水与避泥绕行）
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isHeavyTestActive) Color(0xFFDC2626) else Color(0xFFFEE2E2))
                    .border(
                        width = 1.dp,
                        color = Color(0xFFDC2626).copy(alpha = if (isHeavyTestActive) 1f else 0.45f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable { vm.toggleHeavyRainTestScenario() }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    stringResource(R.string.weather_test_heavy_btn),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isHeavyTestActive) Color.White else Color(0xFFB91C1C)
                )
            }
            listOf(
                WeatherCondition.CLEAR to R.string.weather_clear,
                WeatherCondition.LIGHT_RAIN to R.string.weather_light,
                WeatherCondition.MODERATE_RAIN to R.string.weather_moderate
            ).forEach { (cond, labelRes) ->
                val sel = vm.useSimulatedWeather && vm.simCondition == cond
                MiniBannerPill(stringResource(labelRes), sel) { vm.selectWeatherScenario(cond) }
            }
            Text("·", color = Color(0xFF9CA3AF), fontSize = 11.sp)
            listOf(
                ForecastHorizon.NOW to R.string.horizon_now,
                ForecastHorizon.PLUS_1H to R.string.horizon_1h,
                ForecastHorizon.PLUS_3H to R.string.horizon_3h
            ).forEach { (h, labelRes) ->
                MiniBannerPill(stringResource(labelRes), vm.selectedHorizon == h) { vm.selectHorizon(h) }
            }
        }

        Spacer(Modifier.height(5.dp))

        // 通行度汇总 + 已高亮路线快捷清除
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SummaryDot(Color(0xFF22C55E), stringResource(R.string.passability_convenient_count, passableCount))
            Spacer(Modifier.width(8.dp))
            SummaryDot(Color(0xFFEAB308), stringResource(R.string.passability_caution_count, cautionCount))
            Spacer(Modifier.width(8.dp))
            SummaryDot(Color(0xFFDC2626), stringResource(R.string.passability_avoid_count, avoidCount))
            Spacer(Modifier.weight(1f))
            if (vm.activeRouteSegmentIds.isNotEmpty()) {
                Text(
                    stringResource(R.string.route_clear_highlight) + " ✕",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Water700,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Water700.copy(alpha = 0.12f))
                        .clickable { vm.clearActiveRoute() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniBannerPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Water700 else Color(0xFFF3F4F6))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else FloatFg
        )
    }
}

@Composable
private fun SummaryDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 9.5.sp, color = Color(0xFF374151), fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutePlannerSheet(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onHighlight: (RouteRecommendation) -> Unit
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rec = vm.recommendedRoute()
    val activePref = vm.effectiveRoutePreference()

    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(stringResource(R.string.route_planner_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))

            Text(stringResource(R.string.route_from), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CampusZone.entries.forEach { z ->
                    FilterChipMini(z.id, vm.routeFrom == z) { vm.routeFrom = z; vm.refresh() }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.route_to), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CampusZone.entries.forEach { z ->
                    FilterChipMini(z.id, vm.routeTo == z) { vm.routeTo = z; vm.refresh() }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.route_pref_label), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    RoutePreference.COVERED to R.string.route_pref_covered,
                    RoutePreference.AVOID_MUD to R.string.route_pref_avoid_mud,
                    RoutePreference.BALANCED to R.string.route_pref_balanced
                ).forEach { (pref, labelRes) ->
                    FilterChipMini(stringResource(labelRes), activePref == pref) {
                        vm.routePreferenceOverride = pref
                        vm.refresh()
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (rec.recommendedSegments.isEmpty()) {
                CardBox(container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                    Text(
                        stringResource(R.string.route_same_zone),
                        Modifier.padding(14.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                CardBox(container = Water700.copy(alpha = 0.14f)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            stringResource(R.string.route_recommended),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.route_summary_line, rec.totalMinutes, rec.coveredRatioPct, rec.worstLevel.code),
                            fontSize = 11.5.sp, fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(10.dp))
                        rec.recommendedSegments.forEachIndexed { idx, sf ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(20.dp).clip(CircleShape).background(Water700),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${idx + 1}", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(sf.segment.name, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        stringResource(if (sf.segment.hasCoveredWalkway) R.string.segment_covered_tag else R.string.segment_open_tag) +
                                            " · ${sf.segment.walkMinutes} min · ${sf.segment.surfaceType}",
                                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SeverityChip(sf.level, text = sf.level.code, small = true)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                PrimaryPill(stringResource(R.string.route_highlight_on_map)) { onHighlight(rec) }
            }

            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.route_avoid_list), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            if (rec.avoidedSegments.isEmpty()) {
                Text(
                    stringResource(R.string.route_no_hazards),
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rec.avoidedSegments.forEach { sf ->
                    CardBox(container = Color(0xFFDC2626).copy(alpha = 0.08f)) {
                        Row(
                            Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(sf.segment.name, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "${sf.segment.surfaceType} · ${sf.index}/100",
                                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SeverityChip(sf.level, text = sf.level.code, small = true)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun SelectedAgencyCard(a: Agency, dist: Int, onClose: () -> Unit, onOpen: () -> Unit) {
    CardBox(container = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(typeColor(a.type)))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(a.type.labelRes) + " · " + fmtDist(dist),
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Filled.Close, null,
                    Modifier.size(20.dp).clip(CircleShape).clickable(onClick = onClose),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.size(6.dp))
            Text(a.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text(a.address, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Text(a.hours, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.size(10.dp))
            PrimaryPill(
                stringResource(R.string.map_view_details),
                onOpen
            )
        }
    }
}

@Composable
private fun SelectedReportCard(
    r: Report,
    myId: String?,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit
) {
    val level = r.effectiveLevel
    CardBox(container = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(level.color))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.legend_reports) + " · " + levelName(level) + " · " + r.index + "/100",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Filled.Close, null,
                    Modifier.size(20.dp).clip(CircleShape).clickable(onClick = onClose),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.size(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.waterbodyName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
                if (MarkerService.isMine(r, myId)) {
                    Spacer(Modifier.width(6.dp))
                    Tag(stringResource(R.string.marker_mine), Water700)
                }
                if (r.status == ReportStatus.DRAFT) {
                    Spacer(Modifier.width(4.dp))
                    Tag(stringResource(R.string.marker_draft), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (r.note.isNotBlank()) {
                Text(r.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Spacer(Modifier.size(10.dp))
            PrimaryPill(stringResource(R.string.map_view_details), onOpen)
            if (MarkerService.canEdit(r, myId)) {
                Spacer(Modifier.size(8.dp))
                val movable = MarkerService.canMoveOrDelete(r, myId)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { SecondaryPill(stringResource(R.string.marker_edit), onClick = onEdit) }
                    Box(Modifier.weight(1f)) { SecondaryPill(stringResource(R.string.marker_move), enabled = movable, onClick = onMove) }
                    Box(Modifier.weight(1f)) {
                        SecondaryPill(stringResource(R.string.marker_delete), enabled = movable, danger = true, onClick = onDelete)
                    }
                }
                if (!movable) {
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.marker_locked), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PrimaryPill(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Water700)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun SecondaryPill(label: String, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        danger -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, fg.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun Tag(text: String, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) { Text(text, fontSize = 9.5.sp, color = color, fontWeight = FontWeight.Medium) }
}

/** 移动模式的准星：竖线 + 圆点，尖端指向地图正中 */
@Composable
private fun Crosshair(modifier: Modifier) {
    Box(modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(44.dp).clip(CircleShape).border(2.dp, Water700, CircleShape).background(Water700.copy(alpha = 0.10f)))
        Box(Modifier.size(width = 2.dp, height = 44.dp).background(Water700.copy(alpha = 0.6f)))
        Box(Modifier.size(width = 44.dp, height = 2.dp).background(Water700.copy(alpha = 0.6f)))
        Box(Modifier.size(10.dp).clip(CircleShape).background(Water700).border(2.dp, Color.White, CircleShape))
    }
}

// ============================================================================
// 标记编辑表单（新增 / 编辑共用）
// ============================================================================

/** 表单初值。reportId = null 表示新增 */
private data class MarkerDraft(
    val reportId: String?,
    val lat: Double,
    val lng: Double,
    val name: String,
    val level: SeverityLevel?,
    val note: String,
    /** 拍照记录的 AI 判定，用于在选择器上显示「AI 建议」；手动标记为 null */
    val aiLevel: SeverityLevel?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkerEditorSheet(
    draft: MarkerDraft,
    onDismiss: () -> Unit,
    onSave: (name: String, level: SeverityLevel, note: String) -> Unit
) {
    var name by remember(draft) { mutableStateOf(draft.name) }
    var level by remember(draft) { mutableStateOf(draft.level) }
    var note by remember(draft) { mutableStateOf(draft.note) }
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)

    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                stringResource(if (draft.reportId == null) R.string.marker_new_title else R.string.marker_edit_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "%.5f, %.5f".format(draft.lat, draft.lng) + " · " +
                    stringResource(if (Campus.contains(draft.lat, draft.lng)) R.string.ticket_scope_campus else R.string.ticket_scope_external),
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.size(14.dp))
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(48) },
                label = { Text(stringResource(R.string.waterbody), fontSize = 12.sp) },
                placeholder = { Text(stringResource(R.string.waterbody_hint), fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.size(14.dp))
            ManualLevelPicker(selected = level, onSelect = { level = it }, aiSuggestion = draft.aiLevel)
            Spacer(Modifier.size(14.dp))
            SceneDescriptionField(value = note, onValueChange = { note = it })
            Spacer(Modifier.size(18.dp))
            val canSave = name.isNotBlank() && level != null
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (canSave) Water700 else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(enabled = canSave) { level?.let { onSave(name, it, note) } }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(if (level == null) R.string.marker_level_required else R.string.save),
                    color = if (canSave) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ============================================================================
// 悬浮控件（浅色，压在浅色底图上；风格参考 Jalan Pulang）
// ============================================================================

private val FloatBg = Color.White
private val FloatFg = Color(0xFF1F2937)
private val REPORT_COLOR = Color(0xFFDC2626)

@Composable
private fun MapChip(label: String, dot: Color?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .shadow(3.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Water700 else FloatBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) {
            Box(
                Modifier.size(8.dp).clip(CircleShape).background(dot)
                    .border(1.dp, Color.White.copy(alpha = if (selected) 0.9f else 0f), CircleShape)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label, fontSize = 11.5.sp,
            color = if (selected) Color.White else FloatFg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun MapIconBtn(icon: ImageVector, desc: String?, onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .shadow(3.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(FloatBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, desc, tint = FloatFg, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun MapTextBtn(text: String, desc: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .shadow(3.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(FloatBg)
            .clickable(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = FloatFg, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
}

// ============================================================================
// MapLibre：生命周期、样式、图层
// ============================================================================

private sealed class MapPin {
    data class AgencyPin(val id: String) : MapPin()
    data class ReportPin(val id: String) : MapPin()
}

private const val SRC_PINS = "st-pins"
private const val SRC_ME = "st-me"
private const val SRC_ACCURACY = "st-accuracy"
private const val SRC_SELECTED = "st-selected"
private const val SRC_CAMPUS = "st-campus"
private const val SRC_SEGMENTS = "st-segments"
private const val SRC_ROUTE = "st-route"

/** 校园围栏半径换算成度（用于首次框选），赤道附近 1° ≈ 111 km */
private const val RADIUS_DEG = Campus.RADIUS_M / 111_320.0
private const val LYR_PINS = "st-pins-circle"
private const val PROP_ID = "id"
private const val PROP_KIND = "kind"
private const val PROP_COLOR = "color"
private const val PROP_NAME = "name"
private const val KIND_AGENCY = "agency"
private const val KIND_REPORT = "report"

/** MapView 是普通 View，必须手动转发宿主生命周期，否则后台仍在渲染、且会泄漏 GL 资源 */
@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        val opts = MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true) // TextureView：和 Compose 叠层、底部面板动画不打架
        MapView(context, opts).apply { onCreate(null) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        var started = false
        var resumed = false
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> if (!started) { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> if (!resumed) { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> if (resumed) { mapView.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> if (started) { mapView.onStop(); started = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}

private fun loadStyle(m: MapLibreMap, onReady: () -> Unit) {
    m.setStyle(Style.Builder().fromUri(MapConfig.STYLE_URL)) { style ->
        addOverlayLayers(style)
        onReady()
    }
}

/** 叠加图层只在样式加载完时建一次；之后只更新 source 数据 */
private fun addOverlayLayers(style: Style) {
    style.addSource(GeoJsonSource(SRC_CAMPUS))
    style.addSource(GeoJsonSource(SRC_ACCURACY))
    style.addSource(GeoJsonSource(SRC_SEGMENTS))
    style.addSource(GeoJsonSource(SRC_ROUTE))
    style.addSource(GeoJsonSource(SRC_PINS))
    style.addSource(GeoJsonSource(SRC_ME))
    style.addSource(GeoJsonSource(SRC_SELECTED))

    // UM 校园范围：淡色填充 + 虚线边界，一眼看出「校内 / 校外」
    style.addLayer(
        FillLayer("st-campus-fill", SRC_CAMPUS).withProperties(
            PropertyFactory.fillColor("#EC4899"),
            PropertyFactory.fillOpacity(0.05f)
        )
    )
    style.addLayer(
        LineLayer("st-campus-line", SRC_CAMPUS).withProperties(
            PropertyFactory.lineColor("#DB2777"),
            PropertyFactory.lineOpacity(0.7f),
            PropertyFactory.lineWidth(2f),
            PropertyFactory.lineDasharray(arrayOf(2f, 2f))
        )
    )

    // 位置精度圈：半径 = 设置里的定位精度（米），直观说明隐私降级
    style.addLayer(
        FillLayer("st-accuracy-fill", SRC_ACCURACY).withProperties(
            PropertyFactory.fillColor("#0891B2"),
            PropertyFactory.fillOpacity(0.12f)
        )
    )
    style.addLayer(
        LineLayer("st-accuracy-line", SRC_ACCURACY).withProperties(
            PropertyFactory.lineColor("#0891B2"),
            PropertyFactory.lineOpacity(0.6f),
            PropertyFactory.lineWidth(1.5f)
        )
    )

    // UM 校园雨天路段通行度预测线（沿真实 OSM 道路贴合渲染，白底描边增强可读性）
    style.addLayer(
        LineLayer("st-segments-casing", SRC_SEGMENTS).withProperties(
            PropertyFactory.lineColor("#FFFFFF"),
            PropertyFactory.lineWidth(7.5f),
            PropertyFactory.lineOpacity(0.72f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer("st-segments-line", SRC_SEGMENTS).withProperties(
            PropertyFactory.lineColor(Expression.toColor(Expression.get(PROP_COLOR))),
            PropertyFactory.lineWidth(4.8f),
            PropertyFactory.lineOpacity(0.92f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // 推荐避泥/遮雨路线高亮外框与主线
    style.addLayer(
        LineLayer("st-route-casing", SRC_ROUTE).withProperties(
            PropertyFactory.lineColor("#0E7490"),
            PropertyFactory.lineWidth(10f),
            PropertyFactory.lineOpacity(0.95f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer("st-route-line", SRC_ROUTE).withProperties(
            PropertyFactory.lineColor("#22D3EE"),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineOpacity(1f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // 选中光圈（在点位下面）
    style.addLayer(
        CircleLayer("st-selected-halo", SRC_SELECTED).withProperties(
            PropertyFactory.circleRadius(22f),
            PropertyFactory.circleColor("#0E7490"),
            PropertyFactory.circleOpacity(0.22f),
            PropertyFactory.circleStrokeColor("#0E7490"),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP)
        )
    )

    // 机构 + 上报点位：一个圆点图层，颜色由数据决定
    style.addLayer(
        CircleLayer(LYR_PINS, SRC_PINS).withProperties(
            PropertyFactory.circleColor(Expression.toColor(Expression.get(PROP_COLOR))),
            PropertyFactory.circleRadius(
                Expression.interpolate(
                    Expression.linear(), Expression.zoom(),
                    Expression.stop(8, 4f), Expression.stop(13, 7f), Expression.stop(17, 11f)
                )
            ),
            // 我的点位：深青描边更粗；草稿：半透明，一眼分出「还没上报」
            PropertyFactory.circleStrokeColor(
                Expression.switchCase(
                    Expression.get(PROP_MINE), Expression.color(android.graphics.Color.parseColor("#0E7490")),
                    Expression.color(android.graphics.Color.WHITE)
                )
            ),
            PropertyFactory.circleStrokeWidth(
                Expression.switchCase(Expression.get(PROP_MINE), Expression.literal(3.5f), Expression.literal(2.5f))
            ),
            PropertyFactory.circleOpacity(
                Expression.switchCase(Expression.get(PROP_DRAFT), Expression.literal(0.55f), Expression.literal(1f))
            )
        )
    )

    // 名称标签：放大到街区级才显示，避免挤成一团
    style.addLayer(
        SymbolLayer("st-pins-label", SRC_PINS).withProperties(
            PropertyFactory.textField(Expression.get(PROP_NAME)),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(11f),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
            PropertyFactory.textOffset(arrayOf(0f, 1.1f)),
            PropertyFactory.textMaxWidth(9f),
            PropertyFactory.textColor("#1F2937"),
            PropertyFactory.textHaloColor("#FFFFFF"),
            PropertyFactory.textHaloWidth(1.4f),
            PropertyFactory.textOptional(true)
        ).apply { minZoom = 13.5f }
    )

    // 我的位置
    style.addLayer(
        CircleLayer("st-me", SRC_ME).withProperties(
            PropertyFactory.circleRadius(7f),
            PropertyFactory.circleColor("#0891B2"),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(3f)
        )
    )
}

private const val PROP_MINE = "mine"
private const val PROP_DRAFT = "draft"

private fun segmentsToGeoJson(
    forecasts: List<SegmentForecast>,
    liveGeometries: Map<String, List<GeoPoint>>
): FeatureCollection {
    val fs = forecasts.map { sf ->
        val seg = sf.segment
        val pts = liveGeometries[seg.id]?.takeIf { it.size >= 2 } ?: seg.waypoints
        val line = LineString.fromLngLats(pts.map { Point.fromLngLat(it.lng, it.lat) })
        Feature.fromGeometry(line).apply {
            addStringProperty(PROP_ID, seg.id)
            addStringProperty(PROP_COLOR, sf.level.color.hex())
            addStringProperty(PROP_NAME, seg.name)
        }
    }
    return FeatureCollection.fromFeatures(fs)
}

private fun routeToGeoJson(
    forecasts: List<SegmentForecast>,
    activeIds: Set<String>,
    liveGeometries: Map<String, List<GeoPoint>>
): FeatureCollection {
    if (activeIds.isEmpty()) return FeatureCollection.fromFeatures(emptyList())
    val fs = forecasts.filter { it.segment.id in activeIds }.map { sf ->
        val seg = sf.segment
        val pts = liveGeometries[seg.id]?.takeIf { it.size >= 2 } ?: seg.waypoints
        Feature.fromGeometry(
            LineString.fromLngLats(pts.map { Point.fromLngLat(it.lng, it.lat) })
        ).apply { addStringProperty(PROP_ID, seg.id) }
    }
    return FeatureCollection.fromFeatures(fs)
}

private fun pinsToGeoJson(agencies: List<Agency>, reports: List<Report>, myId: String?): FeatureCollection {
    val fs = agencies.map { a ->
        Feature.fromGeometry(Point.fromLngLat(a.lng, a.lat)).apply {
            addStringProperty(PROP_ID, a.id)
            addStringProperty(PROP_KIND, KIND_AGENCY)
            addStringProperty(PROP_COLOR, typeColor(a.type).hex())
            addStringProperty(PROP_NAME, a.name)
            addBooleanProperty(PROP_MINE, false)
            addBooleanProperty(PROP_DRAFT, false)
        }
    } + reports.map { r ->
        Feature.fromGeometry(Point.fromLngLat(r.lng, r.lat)).apply {
            addStringProperty(PROP_ID, r.id)
            addStringProperty(PROP_KIND, KIND_REPORT)
            addStringProperty(PROP_COLOR, r.effectiveLevel.color.hex())
            addStringProperty(PROP_NAME, r.waterbodyName)
            addBooleanProperty(PROP_MINE, r.userId == myId)
            addBooleanProperty(PROP_DRAFT, r.status == ReportStatus.DRAFT)
        }
    }
    return FeatureCollection.fromFeatures(fs)
}

private fun pinLatLng(pin: MapPin): LatLng? = when (pin) {
    is MapPin.AgencyPin -> DemoRepo.agencies.firstOrNull { it.id == pin.id }?.let { LatLng(it.lat, it.lng) }
    is MapPin.ReportPin -> DemoRepo.reports.firstOrNull { it.id == pin.id }?.let { LatLng(it.lat, it.lng) }
}

/** 以米为半径的近似圆（赤道附近误差可忽略） */
private fun circlePolygon(center: LatLng, radiusM: Double, steps: Int = 64): Polygon {
    val dLat = radiusM / 111_320.0
    val dLng = radiusM / (111_320.0 * cos(center.latitude * PI / 180))
    val ring = (0..steps).map { i ->
        val t = 2 * PI * i / steps
        Point.fromLngLat(center.longitude + dLng * cos(t), center.latitude + dLat * sin(t))
    }
    return Polygon.fromLngLats(listOf(ring))
}

private fun Color.hex(): String = String.format("#%06X", 0xFFFFFF and toArgb())

// ============================================================================
// 列表项（其他页面也可复用）
// ============================================================================

private fun typeColor(t: AgencyType): Color = when (t) {
    AgencyType.CAMPUS -> Color(0xFFEC4899)
    AgencyType.SHELTER -> Color(0xFF10B981)
    AgencyType.SHUTTLE -> Color(0xFF8B5CF6)
    AgencyType.DRAINAGE -> Color(0xFFF59E0B)
    AgencyType.GOVERNMENT -> Color(0xFF3B82F6)
}

@Composable
fun FilterChipMini(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Water700.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, if (selected) Water700 else Color.Transparent, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            label, fontSize = 11.sp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun AgencyRow(a: Agency, distMeters: Int, onClick: () -> Unit) {
    CardBox {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(typeColor(a.type).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Text(a.type.icon, fontSize = 17.sp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(
                    stringResource(a.type.labelRes) + " · " + fmtDist(distMeters),
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (Campus.contains(a.lat, a.lng)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(typeColor(AgencyType.CAMPUS).copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) { Text(stringResource(R.string.ticket_scope_campus), fontSize = 9.5.sp, color = typeColor(AgencyType.CAMPUS)) }
                Spacer(Modifier.width(6.dp))
            }
            if (a.type == AgencyType.SHELTER) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(typeColor(AgencyType.SHELTER).copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) { Text(stringResource(R.string.agency_booking_title), fontSize = 9.5.sp, color = typeColor(AgencyType.SHELTER)) }
            } else {
                Text("›", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun fmtDist(m: Int): String = if (m >= 1000) "%.1f km".format(m / 1000.0) else "$m m"
