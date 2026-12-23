package com.sewagetrace.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat

/**
 * 可选真实 GPS 定位（无第三方依赖，使用系统 LocationManager）。
 *
 * 默认关闭（由 Settings.useRealGps 控制），防止模拟器默认定位飘到海外导致 UM 校园演示失效；
 * 真机在校园实地测试时打开开关并授予位置权限后，拍照与地图会自动使用设备真实坐标，
 * 取不到有效定位时平滑回落到 UM 校园默认点位。
 */
object LocationHelper {

    fun hasPermission(ctx: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun lastKnown(ctx: Context): Pair<Double, Double>? {
        if (!hasPermission(ctx)) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy || loc.time > best.time + 120_000L) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }

    fun resolveCoords(
        ctx: Context,
        useRealGps: Boolean,
        fallbackLat: Double,
        fallbackLng: Double
    ): Pair<Double, Double> {
        if (!useRealGps) return fallbackLat to fallbackLng
        return lastKnown(ctx) ?: (fallbackLat to fallbackLng)
    }
}
