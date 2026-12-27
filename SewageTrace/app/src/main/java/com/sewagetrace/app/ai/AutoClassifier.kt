package com.sewagetrace.app.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.sewagetrace.app.data.AppContextHolder
import com.sewagetrace.app.data.Settings

/** 一次识别的最终产出：结果 + 实际使用的引擎 + 回退原因（用于 UI 提示） */
data class EngineOutcome(val result: AnalysisResult, val usedCloud: Boolean, val fallback: String?)

object NetworkState {
    fun online(): Boolean = try {
        val cm = AppContextHolder.ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (e: Exception) {
        false
    }
}

/**
 * 引擎路由：
 *  AUTO  —— 联网 + 有凭据 → 云端，失败自动回退本机并告知原因；
 *  LOCAL —— 只用本机规则引擎；
 *  CLOUD —— 仅云端，未配置/断网/调用失败时直接抛出 [CloudException] 报错，不静默回退。
 */
class AutoClassifier(private val scenePrior: ScenePrior = ScenePrior.none()) {

    private val local = OnDeviceClassifier(scenePrior)

    fun run(photoPath: String): EngineOutcome {
        val outcome = runInternal(photoPath)
        EvalLogger.log(photoPath, outcome)
        return outcome
    }

    private fun runInternal(photoPath: String): EngineOutcome {
        val mode = Settings.aiMode
        val key = Settings.apiKey
        val gateway = Settings.gatewayUrl
        val proxy = key.startsWith(Settings.PROXY_PREFIX)

        // 网关模式必须同时有令牌和网关地址，缺一个就当没配
        val configured = key.isNotBlank() && (!proxy || gateway.isNotBlank())
        val cloudOnly = mode == Settings.AI_CLOUD
        val wantCloud = cloudOnly || (mode == Settings.AI_AUTO && configured)

        if (!wantCloud || !configured) {
            val reason = when {
                mode == Settings.AI_LOCAL -> "forced_local"
                key.isBlank() -> "no_key"
                proxy && gateway.isBlank() -> "no_gateway"
                else -> "no_key"
            }
            if (cloudOnly) throw CloudException(reason, reason)
            return EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = reason)
        }
        if (!NetworkState.online()) {
            if (cloudOnly) throw CloudException("no_network", "network unavailable")
            return EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = "no_network")
        }

        return try {
            val r = if (proxy) {
                CloudClassifier(
                    apiKey = key,
                    model = Settings.cloudModel,
                    baseUrl = gateway,
                    proxyMode = true
                ).analyze(photoPath)
            } else {
                CloudClassifier(key).analyze(photoPath)
            }
            EngineOutcome(r, usedCloud = true, fallback = null)
        } catch (e: CloudException) {
            if (cloudOnly) throw e
            EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = e.reason)
        } catch (e: Exception) {
            if (cloudOnly) throw CloudException("io", e.message ?: "network error")
            EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = "io")
        }
    }
}
