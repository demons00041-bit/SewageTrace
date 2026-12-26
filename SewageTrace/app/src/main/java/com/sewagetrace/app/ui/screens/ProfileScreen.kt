package com.sewagetrace.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sewagetrace.app.R
import com.sewagetrace.app.ai.CameraCapture
import com.sewagetrace.app.data.AnalysisMode
import com.sewagetrace.app.data.AvatarStore
import com.sewagetrace.app.data.DemoRepo
import com.sewagetrace.app.model.CampusZone
import com.sewagetrace.app.model.RoutePreference
import com.sewagetrace.app.ui.AppViewModel
import com.sewagetrace.app.ui.Screen
import com.sewagetrace.app.ui.components.CardBox
import com.sewagetrace.app.ui.components.Divider2
import com.sewagetrace.app.ui.components.SectionTitle
import com.sewagetrace.app.ui.components.SeverityChip
import com.sewagetrace.app.ui.components.StatPill
import com.sewagetrace.app.ui.components.UserAvatar
import com.sewagetrace.app.ui.theme.Water300
import com.sewagetrace.app.ui.theme.Water700
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: AppViewModel) {
    vm.tick
    val u = vm.user ?: return
    val ctx = LocalContext.current
    val stats = vm.stats()
    val myReports = vm.myReports()
    val userZone = CampusZone.byId(u.campusZone)
    val userPref = RoutePreference.byId(u.routePreference)

    var showAvatarSheet by remember { mutableStateOf(false) }
    var showNicknameDialog by remember { mutableStateOf(false) }
    var nicknameInput by remember(u.nickname) { mutableStateOf(u.nickname) }
    var avatarNotice by remember { mutableStateOf<Int?>(null) }
    var pendingAvatarFile by remember { mutableStateOf<File?>(null) }

    val takeAvatarPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val f = pendingAvatarFile
        pendingAvatarFile = null
        if (f != null && CameraCapture.isValidCapture(f)) {
            val saved = AvatarStore.saveFromFile(ctx, u.id, f)
            if (saved != null) {
                vm.updateUserAvatar(path = saved, preset = "")
                avatarNotice = R.string.avatar_updated
                showAvatarSheet = false
            } else {
                avatarNotice = R.string.capture_failed
            }
        } else {
            f?.delete()
            if (res.resultCode != Activity.RESULT_CANCELED) {
                avatarNotice = R.string.capture_failed
            }
        }
    }

    val pickAvatarGallery = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = AvatarStore.saveFromUri(ctx, u.id, uri)
            if (saved != null) {
                vm.updateUserAvatar(path = saved, preset = "")
                avatarNotice = R.string.avatar_updated
                showAvatarSheet = false
            } else {
                avatarNotice = R.string.capture_failed
            }
        }
    }

    fun launchAvatarCamera() {
        runCatching {
            val f = CameraCapture.newFile(ctx)
            val uri = CameraCapture.uriFor(ctx, f)
            pendingAvatarFile = f
            takeAvatarPhoto.launch(CameraCapture.intent(ctx, uri))
        }.onFailure {
            pendingAvatarFile = null
            avatarNotice = R.string.camera_unavailable
        }
    }

    val avatarCamPerm = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchAvatarCamera() else avatarNotice = R.string.permission_camera_denied
    }

    fun onAvatarCameraClick() {
        val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchAvatarCamera() else avatarCamPerm.launch(Manifest.permission.CAMERA)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(
                nickname = u.nickname,
                avatarPath = u.avatarPath,
                avatarPreset = u.avatarPreset,
                sizeDp = 62,
                editable = true,
                onClick = { showAvatarSheet = true }
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        u.nickname,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = {
                            nicknameInput = u.nickname
                            showNicknameDialog = true
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.profile_edit_name),
                            tint = Water300,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    "${userZone.id} · ${u.studentEmail.ifBlank { u.city }}",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (u.realName) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF34E399)))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.realname_demo),
                            fontSize = 9.5.sp,
                            color = Color(0xFF34E399)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        stringResource(R.string.avatar_tap_hint),
                        fontSize = 9.5.sp,
                        color = Water300,
                        modifier = Modifier.clickable { showAvatarSheet = true }
                    )
                }
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .clickable { vm.go(Screen.About) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Settings, null, Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        avatarNotice?.let { res ->
            Spacer(Modifier.height(10.dp))
            CardBox(container = Water700.copy(alpha = 0.14f)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(res),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "✕",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { avatarNotice = null }
                    )
                }
            }
        }

        if (vm.needsCredentialPrompt) {
            Spacer(Modifier.height(14.dp))
            CredentialPromptCard(vm)
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatPill(stringResource(R.string.stat_valid), "${stats.valid}", Water300, Modifier.weight(1f))
            StatPill(stringResource(R.string.stat_open), "${stats.inProgress}", Color(0xFFF59E0B), Modifier.weight(1f))
            StatPill(stringResource(R.string.stat_closed), "${stats.closed}", Color(0xFF22C55E), Modifier.weight(1f))
            StatPill(stringResource(R.string.stat_avg), "${stats.avgProgress}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }

        // ── 自定义：校园常驻区与雨天出行偏好 ──
        Spacer(Modifier.height(16.dp))
        SectionTitle(stringResource(R.string.profile_custom_title))
        Spacer(Modifier.height(8.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn, null, Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(stringResource(R.string.profile_campus_zone), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    userZone.displayName,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    Modifier.padding(top = 8.dp, bottom = 6.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CampusZone.entries.forEach { z ->
                        SelectPill(z.id, userZone == z) { vm.updateUserCampusZone(z.id) }
                    }
                }
                Divider2()
                Spacer(Modifier.height(10.dp))

                Text(stringResource(R.string.profile_route_pref), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(
                    Modifier.padding(top = 8.dp, bottom = 6.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        RoutePreference.COVERED to R.string.route_pref_covered,
                        RoutePreference.AVOID_MUD to R.string.route_pref_avoid_mud,
                        RoutePreference.BALANCED to R.string.route_pref_balanced
                    ).forEach { (pref, labelRes) ->
                        SelectPill(stringResource(labelRes), userPref == pref) {
                            vm.updateUserRoutePreference(pref.id)
                        }
                    }
                }
                Divider2()
                SettingRow(
                    stringResource(R.string.profile_rain_alert),
                    stringResource(R.string.profile_rain_alert_desc),
                    vm.heavyRainAlert
                ) { vm.updateHeavyRainAlert(it) }
            }
        }

        // ── 我的路况上报记录 ──
        Spacer(Modifier.height(16.dp))
        SectionTitle(stringResource(R.string.my_reports_title), stringResource(R.string.entry_count, myReports.size))
        Spacer(Modifier.height(8.dp))
        if (myReports.isEmpty()) {
            CardBox {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.no_reports), fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.no_reports_sub), fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            myReports.forEach { r ->
                val shownLevel = r.displayLevel
                CardBox {
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.go(Screen.ReportResult(r.id)) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                                .background(shownLevel.color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${r.index}", fontSize = 15.sp,
                                fontWeight = FontWeight.Bold, color = shownLevel.color
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    r.waterbodyName,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(6.dp))
                                SeverityChip(shownLevel, small = true)
                            }
                            Text(
                                DemoRepo.fmtTime(r.createdAt) + " · " + stringResource(r.status.labelRes) +
                                    (r.ticketId?.let { " · $it" } ?: ""),
                                fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("›", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        // ── 设置 ──
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.settings))
        Spacer(Modifier.height(8.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                SettingRow(
                    stringResource(R.string.setting_auto_report),
                    stringResource(R.string.setting_auto_report_desc),
                    vm.autoReport
                ) { vm.updateAutoReport(it) }
                Divider2()
                SettingRow(
                    stringResource(R.string.setting_anon),
                    stringResource(R.string.setting_anon_desc),
                    u.anonymous
                ) { vm.updateProfile(u.nickname, u.city, it) }
                Divider2()
                val locPerm = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    vm.updateUseRealGps(granted)
                }
                SettingRow(
                    stringResource(R.string.setting_real_gps),
                    stringResource(R.string.setting_real_gps_desc),
                    vm.useRealGps
                ) { enable ->
                    if (!enable) {
                        vm.updateUseRealGps(false)
                    } else if (com.sewagetrace.app.data.LocationHelper.hasPermission(ctx)) {
                        vm.updateUseRealGps(true)
                    } else {
                        locPerm.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                }
                Divider2()
                Spacer(Modifier.height(10.dp))

                // 语言
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Language, null, Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.setting_language), fontSize = 13.sp)
                }
                Row(
                    Modifier.padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("en" to "English", "zh" to "中文").forEach { (code, label) ->
                        SelectPill(label, vm.language == code) { vm.updateLanguage(code) }
                    }
                }
                Divider2()
                Spacer(Modifier.height(10.dp))

                // AI 引擎模式
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Memory, null, Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.setting_engine), fontSize = 13.sp)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.setting_engine_desc),
                    fontSize = 9.5.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AnalysisMode.AUTO to stringResource(R.string.mode_auto),
                        AnalysisMode.CLOUD to stringResource(R.string.mode_cloud),
                        AnalysisMode.LOCAL to stringResource(R.string.mode_local)
                    ).forEach { (m, label) ->
                        SelectPill(label, vm.mode == m) { vm.updateMode(m) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(6.dp).clip(CircleShape)
                            .background(if (vm.cloudReady) Color(0xFF22C55E) else Color(0xFFF59E0B))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (vm.cloudReady) R.string.key_configured else R.string.key_missing
                        ),
                        fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Divider2()
                Spacer(Modifier.height(10.dp))

                Text(stringResource(R.string.loc_precision_with, vm.locationPrecision), fontSize = 12.sp)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        1000 to stringResource(R.string.prec_1km_short),
                        500 to stringResource(R.string.prec_500m_short),
                        50 to stringResource(R.string.prec_50m_short)
                    ).forEach { (v, label) ->
                        SelectPill(label, vm.locationPrecision == v) { vm.updateLocationPrecision(v) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.loc_precision_note),
                    fontSize = 9.5.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(14.dp)) {
                MenuRow(
                    Icons.Filled.Verified,
                    stringResource(R.string.menu_standards),
                    stringResource(R.string.menu_standards_sub)
                ) { vm.go(Screen.Standards) }
                Divider2()
                MenuRow(
                    Icons.Filled.VpnKey,
                    stringResource(R.string.menu_api_key),
                    if (vm.cloudReady) stringResource(R.string.menu_api_key_ok)
                    else stringResource(R.string.menu_api_key_none)
                ) { vm.go(Screen.ApiKey) }
                Divider2()
                MenuRow(
                    Icons.Filled.Shield,
                    stringResource(R.string.menu_privacy),
                    stringResource(R.string.menu_privacy_sub)
                ) { vm.go(Screen.About) }
                Divider2()
                MenuRow(
                    Icons.Filled.Settings,
                    stringResource(R.string.menu_about),
                    stringResource(R.string.menu_about_sub)
                ) { vm.go(Screen.About) }
            }
        }

        Spacer(Modifier.height(16.dp))
        var confirmReset by remember { mutableStateOf(false) }
        OutlinedButton(
            onClick = { confirmReset = true },
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(12.dp)
        ) { Text(stringResource(R.string.reset_demo), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text(stringResource(R.string.reset_demo)) },
                text = { Text(stringResource(R.string.reset_demo_body)) },
                confirmButton = {
                    TextButton(onClick = { confirmReset = false; vm.resetDemoData() }) {
                        Text(stringResource(R.string.reset_demo_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { vm.logout() },
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(12.dp)
        ) { Text(stringResource(R.string.logout), color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.footer_demo),
            Modifier.fillMaxWidth(), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }

    if (showAvatarSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showAvatarSheet = false }, sheetState = sheetState) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.avatar_edit_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(14.dp))
                UserAvatar(
                    nickname = u.nickname,
                    avatarPath = u.avatarPath,
                    avatarPreset = u.avatarPreset,
                    sizeDp = 76
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { pickAvatarGallery.launch("image/*") },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Water700)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.avatar_pick_gallery), fontSize = 11.5.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onAvatarCameraClick() },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PhotoCamera, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.avatar_take_photo), fontSize = 11.5.sp, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    stringResource(R.string.avatar_presets_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                AvatarStore.presets.chunked(3).forEach { rowItems ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { preset ->
                            val selected = u.avatarPath.isBlank() && u.avatarPreset == preset.id
                            val tint = Color(preset.colorHex)
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) tint.copy(alpha = 0.20f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) tint else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        AvatarStore.deleteUserAvatars(ctx, u.id)
                                        vm.updateUserAvatar(path = "", preset = preset.id)
                                        avatarNotice = R.string.avatar_updated
                                        showAvatarSheet = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(preset.emoji, fontSize = 24.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(preset.labelRes),
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        AvatarStore.deleteUserAvatars(ctx, u.id)
                        vm.updateUserAvatar(path = "", preset = "")
                        avatarNotice = R.string.avatar_updated
                        showAvatarSheet = false
                    }
                ) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.avatar_reset), fontSize = 12.sp)
                }
            }
        }
    }

    if (showNicknameDialog) {
        AlertDialog(
            onDismissRequest = { showNicknameDialog = false },
            title = { Text(stringResource(R.string.profile_nickname_title)) },
            text = {
                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { nicknameInput = it.take(24) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.display_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.updateUserNickname(nicknameInput)
                        showNicknameDialog = false
                    },
                    enabled = nicknameInput.trim().isNotEmpty()
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showNicknameDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun SelectPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(9.dp))
            .background(
                if (selected) Water700.copy(alpha = 0.24f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            label, fontSize = 10.5.sp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun CredentialPromptCard(vm: AppViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF59E0B).copy(alpha = 0.14f))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Warning, null, Modifier.size(16.dp),
                tint = Color(0xFFF59E0B)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.cred_prompt_title),
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = Color(0xFFF59E0B)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.cred_prompt_body),
            fontSize = 11.sp, lineHeight = 16.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.go(Screen.ApiKey) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) { Text(stringResource(R.string.cred_prompt_now), fontSize = 12.sp) }
            OutlinedButton(
                onClick = { vm.dismissCredentialPrompt() },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) { Text(stringResource(R.string.cred_prompt_later), fontSize = 12.sp) }
        }
    }
}

@Composable
private fun SettingRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp)
            Text(
                desc, fontSize = 9.5.sp, lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp)
            Text(subtitle, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
