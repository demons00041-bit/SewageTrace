package com.sewagetrace.app.data

import androidx.annotation.StringRes
import com.sewagetrace.app.R
import com.sewagetrace.app.ai.AnalysisResult
import com.sewagetrace.app.ai.DemoScene
import com.sewagetrace.app.model.Evidence
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.Ticket

/** 上报尝试的结果分级，UI 据此展示不同文案 */
sealed class SubmitOutcome {
    /** 被拦截（低置信度 / 无关图片），[reasonRes] 是驳回原因资源 */
    data class Blocked(@StringRes val reasonRes: Int) : SubmitOutcome()

    /** 同一用户在附近已有上报，保留原记录供查看。 */
    data class Duplicate(val existing: Report, val retryAt: Long) : SubmitOutcome()

    /** 未达自动上报阈值，只存草稿 */
    data class DraftOnly(@StringRes val reasonRes: Int) : SubmitOutcome()

    /** 已上报（可能同时建了工单） */
    data class Reported(
        val report: Report,
        val ticket: Ticket?,
        val autoReported: Boolean,
        val escalated: Boolean
    ) : SubmitOutcome()

    /**
     * 失败（未登录 / 限流 / 记录缺失）。
     * 文案统一走字符串资源，[args] 用于填充占位符，保证中英文都能正确显示。
     */
    data class Failed(
        @StringRes val reasonRes: Int,
        val args: List<Any> = emptyList()
    ) : SubmitOutcome()
}

/** 识别引擎模式 */
enum class AnalysisMode(val key: String, @StringRes val labelRes: Int) {
    AUTO(Settings.AI_AUTO, R.string.mode_auto),
    CLOUD(Settings.AI_CLOUD, R.string.mode_cloud),
    LOCAL(Settings.AI_LOCAL, R.string.mode_local);

    companion object {
        fun of(key: String?): AnalysisMode = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

/** 默认推荐的抓拍场景：FSKTM 斜坡。 */
@Suppress("UNUSED_PARAMETER")
fun defaultSceneForCity(city: String): DemoScene = DemoScene.MODERATE

/** 把引擎结果整理成一行"引擎说明"给 UI 用 */
fun AnalysisResult.engineLabel(): String = when (engine) {
    Report.ENGINE_CLOUD -> "deepseek-flash"
    else -> modelVersion
}

/** 解析单条视觉证据的展示文案：兼容资源 ID、本机规则/样例键、云端自由文本，并拦截无效资源 ID 0 */
sealed interface EvidenceNote {
    data class Res(@StringRes val resId: Int) : EvidenceNote
    data class Text(val text: String) : EvidenceNote
    data object Empty : EvidenceNote
}

private val evidenceKeyMap: Map<String, Int> = mapOf(
    "ev_heavy_color" to R.string.ev_heavy_color,
    "ev_moderate_color" to R.string.ev_moderate_color,
    "ev_mild_color" to R.string.ev_mild_color,
    "ev_clean_color" to R.string.ev_clean_color,
    "ev_blurred" to R.string.ev_blurred,
    "ev_night" to R.string.ev_night,
    "ev_screenshot" to R.string.ev_screenshot,
    "ev_demo_note" to R.string.ev_demo_note,
    "color_dark" to R.string.note_color_dark,
    "color_green" to R.string.note_color_green,
    "color_murky" to R.string.note_color_murky,
    "float_many" to R.string.note_float_many,
    "float_some" to R.string.note_float_some,
    "foam" to R.string.note_foam,
    "state" to R.string.note_state,
    "eutro" to R.string.note_eutro,
    "quality" to R.string.note_quality,
    "clean" to R.string.note_clean,
    "scene_heavy_note" to R.string.scene_heavy_note,
    "scene_moderate_note" to R.string.scene_moderate_note,
    "scene_mild_note" to R.string.scene_mild_note,
    "scene_clean_note" to R.string.scene_clean_note
)

fun resolveEvidenceNote(e: Evidence): EvidenceNote {
    val id = e.noteResId
    if (id != null && id != 0) return EvidenceNote.Res(id)
    e.sampleKey?.let { key ->
        evidenceKeyMap[key]?.let { return EvidenceNote.Res(it) }
    }
    val raw = e.noteRes?.trim().orEmpty()
    if (raw.isNotEmpty()) {
        evidenceKeyMap[raw]?.let { return EvidenceNote.Res(it) }
        return EvidenceNote.Text(raw)
    }
    return EvidenceNote.Empty
}
