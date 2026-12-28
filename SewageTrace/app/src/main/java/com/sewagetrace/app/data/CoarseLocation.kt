package com.sewagetrace.app.data

import kotlin.math.cos

/**
 * 位置模糊精度（NFR-2 / FR5.3）。
 *
 * 设置里的 50 m / 500 m / 1 km 不再只是记录一个偏好值，而是真正把坐标吸附到
 * 对应大小的网格上（约 [precision] 米一格）：写库前就已完成取整，
 * 详情页、工单派单与地图点位都不会再暴露原始精确坐标。
 *
 * 纬度一格约 111 320 m；经度一格随纬度收缩（乘 cos(lat)），
 * 在马来亚大学所在纬度（≈3.12°）约等于同尺度，误差不超过一格。
 */
object CoarseLocation {

    private const val METERS_PER_DEGREE = 111_320.0

    /** 允许的精度档位（米）。其它值会按最近档位处理，避免界面以外的脏值导致意外精度。 */
    val ALLOWED = listOf(50, 500, 1000)

    fun normalizePrecision(precision: Int): Int =
        ALLOWED.minByOrNull { kotlin.math.abs(it - precision) } ?: 50

    /** 把坐标吸附到约 [precision] 米网格的中心点（floor 到格再取格中心，始终返回格中心） */
    fun round(lat: Double, lng: Double, precision: Int): Pair<Double, Double> {
        val p = normalizePrecision(precision)
        if (p <= 0) return lat to lng
        val latStep = p / METERS_PER_DEGREE
        val rLat = (kotlin.math.floor(lat / latStep) + 0.5) * latStep
        // 经度步长用「已取整后的纬度」算，保证 round(round(x)) == round(x)（幂等）：
        // 否则第二次计算会因 cos(lat) 的微小变化而换到另一套经度格点。
        val lngStep = p / (METERS_PER_DEGREE * cos(Math.toRadians(rLat)).coerceAtLeast(0.1))
        val rLng = (kotlin.math.floor(lng / lngStep) + 0.5) * lngStep
        return rLat to rLng
    }

    /** [round] 的便捷重载：直接给出 Pair */
    fun round(pos: Pair<Double, Double>, precision: Int): Pair<Double, Double> =
        round(pos.first, pos.second, precision)
}
