package com.sewagetrace.app.data

import com.sewagetrace.app.model.ForecastHorizon
import com.sewagetrace.app.model.WeatherCondition
import com.sewagetrace.app.model.WeatherSnapshot
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * UM 校园气象服务：
 *  - 联网模式调用免 API Key 的公开气象接口 Open-Meteo（按 UM 主校区坐标拉取当前与未来 1h/3h 降水）；
 *  - 离线或演示场景提供「晴朗 / 小雨 / 中雨 / 暴雨」情景模拟，确保无雨天或离线时依然可完整验证预测引擎。
 */
object WeatherService {

    private fun forecastUrl(lat: Double, lng: Double): String = String.format(
        Locale.US,
        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
            "&current=precipitation,rain,temperature_2m" +
            "&hourly=precipitation,precipitation_probability,temperature_2m" +
            "&forecast_hours=4&timezone=Asia%%2FKuala_Lumpur",
        lat, lng
    )

    /** 联网拉取 UM 校园实时/短临天气；失败或超时返回 null，由调用方平滑回退至模拟情景 */
    fun fetchLive(
        horizon: ForecastHorizon = ForecastHorizon.NOW,
        lat: Double = Campus.LAT,
        lng: Double = Campus.LNG,
        now: Long = System.currentTimeMillis()
    ): WeatherSnapshot? {
        val conn = runCatching {
            (URL(forecastUrl(lat, lng)).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("Accept", "application/json")
            }
        }.getOrNull() ?: return null
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseOpenMeteoJson(body, horizon, now)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /** 解析 Open-Meteo JSON（纯函数，便于 JVM 单元测试） */
    fun parseOpenMeteoJson(
        json: String,
        horizon: ForecastHorizon = ForecastHorizon.NOW,
        now: Long = System.currentTimeMillis()
    ): WeatherSnapshot? = runCatching {
        val root = JSONObject(json)
        val hourly = root.optJSONObject("hourly")
        val precipArr = hourly?.optJSONArray("precipitation")
        val probArr = hourly?.optJSONArray("precipitation_probability")
        val tempArr = hourly?.optJSONArray("temperature_2m")

        val rainMm: Double
        val prob: Int
        val temp: Double
        if (horizon == ForecastHorizon.NOW) {
            val cur = root.optJSONObject("current")
            val curRain = cur?.optDouble("rain", Double.NaN) ?: Double.NaN
            val curPrecip = cur?.optDouble("precipitation", Double.NaN) ?: Double.NaN
            rainMm = when {
                !curRain.isNaN() -> curRain.coerceAtLeast(0.0)
                !curPrecip.isNaN() -> curPrecip.coerceAtLeast(0.0)
                precipArr != null && precipArr.length() > 0 -> precipArr.optDouble(0, 0.0).coerceAtLeast(0.0)
                else -> 0.0
            }
            prob = probArr?.optInt(0, defaultProbFor(rainMm))?.coerceIn(0, 100) ?: defaultProbFor(rainMm)
            temp = cur?.optDouble("temperature_2m", 29.0)?.takeIf { !it.isNaN() } ?: 29.0
        } else {
            val idx = horizon.hours.coerceIn(0, maxOf(0, (precipArr?.length() ?: 1) - 1))
            rainMm = precipArr?.optDouble(idx, 0.0)?.takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0
            prob = probArr?.optInt(idx, defaultProbFor(rainMm))?.coerceIn(0, 100) ?: defaultProbFor(rainMm)
            temp = tempArr?.optDouble(idx, 28.5)?.takeIf { !it.isNaN() } ?: 28.5
        }

        WeatherSnapshot(
            condition = WeatherCondition.ofRainMm(rainMm),
            rainMmPerHour = rainMm,
            rainProbabilityPct = prob,
            temperatureC = temp,
            isLive = true,
            updatedAt = now,
            horizon = horizon
        )
    }.getOrNull()

    /** 离线/演示天气情景快照（按预测时窗微调降雨强度，模拟热带阵雨演变） */
    fun simulated(
        condition: WeatherCondition,
        horizon: ForecastHorizon = ForecastHorizon.NOW,
        now: Long = System.currentTimeMillis()
    ): WeatherSnapshot {
        val scale = when (horizon) {
            ForecastHorizon.NOW -> 1.0
            ForecastHorizon.PLUS_1H -> if (condition == WeatherCondition.CLEAR) 1.0 else 1.2
            ForecastHorizon.PLUS_3H -> if (condition == WeatherCondition.CLEAR) 1.0 else 0.65
        }
        val rain = (condition.defaultRainMm * scale).coerceAtLeast(0.0)
        val effCond = if (condition == WeatherCondition.CLEAR) WeatherCondition.CLEAR
        else WeatherCondition.ofRainMm(rain)
        val prob = when (effCond) {
            WeatherCondition.CLEAR -> if (horizon == ForecastHorizon.PLUS_3H) 20 else 10
            WeatherCondition.LIGHT_RAIN -> 60
            WeatherCondition.MODERATE_RAIN -> 80
            WeatherCondition.HEAVY_RAIN -> 95
        }
        val temp = when (effCond) {
            WeatherCondition.CLEAR -> 31.5
            WeatherCondition.LIGHT_RAIN -> 28.5
            WeatherCondition.MODERATE_RAIN -> 26.8
            WeatherCondition.HEAVY_RAIN -> 25.2
        }
        return WeatherSnapshot(
            condition = effCond,
            rainMmPerHour = rain,
            rainProbabilityPct = prob,
            temperatureC = temp,
            isLive = false,
            updatedAt = now,
            horizon = horizon
        )
    }

    private fun defaultProbFor(rainMm: Double): Int = when {
        rainMm >= 15.0 -> 95
        rainMm >= 5.0 -> 80
        rainMm >= 0.4 -> 60
        else -> 15
    }
}
