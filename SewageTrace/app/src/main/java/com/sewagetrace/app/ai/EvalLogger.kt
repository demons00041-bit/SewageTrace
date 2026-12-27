package com.sewagetrace.app.ai

import com.sewagetrace.app.data.AppContextHolder
import com.sewagetrace.app.model.Confidence
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 轻量本地 AI 性能评估日志器（仅写应用私有目录，零网络上传）：
 *  每次完成照片识别后自动追加一行 CSV 至 `files/eval/ai_eval_log.csv`，
 *  便于 WIA2007 小组批量测 40–100 张校园样本时直接导出统计混淆矩阵、耗时与阻断率。
 */
object EvalLogger {

    const val HEADER =
        "timestamp,photo,engine,model,index,level,confidence,type,latency_ms,is_non_road,blocked,fallback"

    fun log(photoPath: String, outcome: EngineOutcome, now: Long = System.currentTimeMillis()) {
        runCatching {
            val dir = File(AppContextHolder.ctx.filesDir, "eval").apply { mkdirs() }
            val file = File(dir, "ai_eval_log.csv")
            val needHeader = !file.exists() || file.length() == 0L
            file.appendText(
                buildString {
                    if (needHeader) appendLine(HEADER)
                    appendLine(formatCsvRow(photoPath, outcome, now))
                }
            )
        }
    }

    fun formatCsvRow(
        photoPath: String,
        outcome: EngineOutcome,
        now: Long = System.currentTimeMillis()
    ): String {
        val r = outcome.result
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(now))
        val photoName = File(photoPath).name.ifBlank { "unknown" }
        val blocked = r.confidence == Confidence.LOW || r.isNonWater
        return listOf(
            ts,
            photoName,
            r.engine,
            r.modelVersion,
            r.index.toString(),
            r.level.code,
            r.confidence.name.lowercase(Locale.US),
            r.suspectedType.id,
            r.elapsedMs.toString(),
            r.isNonWater.toString(),
            blocked.toString(),
            outcome.fallback.orEmpty()
        ).joinToString(",") { csvEscape(it) }
    }

    private fun csvEscape(v: String): String =
        if (v.contains(',') || v.contains('"') || v.contains('\n')) {
            "\"" + v.replace("\"", "\"\"") + "\""
        } else v
}
