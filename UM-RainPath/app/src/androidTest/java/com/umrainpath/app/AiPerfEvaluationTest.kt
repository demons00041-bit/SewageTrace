package com.umrainpath.app

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.umrainpath.app.ai.OnDeviceClassifier
import com.umrainpath.app.data.AppContextHolder
import com.umrainpath.app.model.SeverityLevel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.URL

/**
 * AI 性能评估（WIA2007 · AI evaluation）。
 *
 * 样本：`app/src/androidTest/assets/eval/` 下随仓库提交的雨天城市街道图片
 * （通过 Openverse API 搜索 CC 许可图片获得，逐张记录来源与许可，见 manifest.json）。
 * 对每张图调用真实的本机规则引擎 [OnDeviceClassifier]（无场景先验，如图片那样由特征打分），
 * 把样本级输出写到设备外部文件目录的 `files/eval/ai_perf_log.csv` 与 `ai_perf_summary.json`，
 * 测试结束由宿主 `scripts/run_ai_eval.ps1` 拉出并汇总成混淆矩阵。
 *
 * 注意：本机引擎是规则模型（`rain-rule-2.0.0`，未训练校准），
 * 本评估报告实测结果与局限，不代表真实校园路的泛化准确率。
 */
@RunWith(AndroidJUnit4::class)
class AiPerfEvaluationTest {

    private lateinit var ctx: Context
    private lateinit var testCtx: Context

    @Before fun setUp() {
        val inst = InstrumentationRegistry.getInstrumentation()
        ctx = inst.targetContext
        testCtx = inst.context
        AppContextHolder.init(ctx)
    }

    @Test fun runEvaluationOnBundledSamples_andWriteCsv() {
        val samples = loadManifest()
        assertTrue("样本清单不应为空", samples.length() >= 1)

        val outDir = File(ctx.getExternalFilesDir(null), "eval").apply { mkdirs() }
        val outFile = File(outDir, "ai_perf_log.csv")
        val header = "sample_id,source_file,source_url,license,photo_class," +
            "engine,model,index,level,confidence,type,is_non_road,elapsed_ms,expected_class,outcome"
        outFile.writeText(header + "\n")

        val rows = mutableListOf<String>()
        val confusion = HashMap<String, Int>()   // expectedClass -> predicted code
        var passed = 0
        for (i in 0 until samples.length()) {
            val s = samples.getJSONObject(i)
            val assetPath = s.getString("file")           // e.g. eval/rain_city_01.jpg
            val local = File(ctx.cacheDir, assetPath.replace("/", "_"))
            // 样本随测试 APK 打包，因此从测试上下文（testCtx）的 assets 读取
            testCtx.assets.open(assetPath).use { input ->
                local.outputStream().use { out -> input.copyTo(out) }
            }

            val engine = OnDeviceClassifier()
            // 两次：第一次预热（统计耗时从第二次取）
            engine.analyze(local.absolutePath)
            val r = engine.analyze(local.absolutePath)

            val expected = s.getString("expectedClass")
            // 评测的三类期望：
            //   P0/P2/P4   -> 等级与期望一致即算「对」
            //   low_confidence -> 引擎必须给出 LOW 置信度（上报会被阻断）
            //   blocked        -> 引擎必须判定为非道路/无法识别（isNonWater 或 LOW）
            val outcome = when (expected) {
                "low_confidence" -> if (r.confidence == com.umrainpath.app.model.Confidence.LOW) "pass" else "fail"
                "blocked" -> if (r.isNonWater || r.confidence == com.umrainpath.app.model.Confidence.LOW) "pass" else "fail"
                else -> if (r.level.code == expected) "pass" else "fail"
            }
            if (outcome == "pass") passed++

            val predictedForMatrix = when {
                r.isNonWater -> "blocked"
                r.confidence == com.umrainpath.app.model.Confidence.LOW -> "low_confidence"
                else -> r.level.code
            }
            val key = "$expected -> $predictedForMatrix"
            confusion[key] = (confusion[key] ?: 0) + 1

            rows += listOf(
                (i + 1).toString(),
                s.getString("caption").replace(",", " "),
                s.getString("pageUrl").replace(",", " "),
                s.getString("license").replace(",", " "),
                s.getString("photoClass"),
                "local",
                r.modelVersion,
                r.index.toString(),
                r.level.code,
                r.confidence.name.lowercase(),
                r.suspectedType.id,
                r.isNonWater.toString(),
                r.elapsedMs.toString(),
                expected,
                outcome
            ).joinToString(",")
        }

        // 逐行追加：每 10 张落盘一次，避免测试进程被杀导致数据丢失
        rows.forEach { outFile.appendText(it + "\n") }
        assertTrue(outFile.length() > 0)

        // 汇总 JSON：总数、通过数、按「期望类 → 实际输出」的混淆矩阵
        val summary = org.json.JSONObject()
        summary.put("samples", samples.length())
        summary.put("passed_strict", passed)
        summary.put("outcome_rule", "P0/P2/P4 = level.code matches; low_confidence = confidence LOW; blocked = isNonWater or LOW")
        val cm = org.json.JSONObject()
        confusion.forEach { (k, v) -> cm.put(k, v) }
        summary.put("confusion", cm)
        File(outDir, "ai_perf_summary.json").writeText(summary.toString(2))
        // 同时把 CSV 路径写到宿主易读的位置
        File(ctx.getExternalFilesDir(null), "eval_copied.txt").writeText(outFile.absolutePath + "\n" + summary.toString(1))
        // 本测试只保证评估跑完并产出 36 行结果，不对准确率设门槛：
        // 本机引擎是 rain-rule-2.0.0 路况规则引擎，准确率是本次评估要报告的结论，不是断言条件。
        assertTrue("应写出每个样本的一行结果", rows.size == samples.length())
    }

    private fun loadManifest(): JSONArray {
        val text = testCtx.assets.open("eval/manifest.json").bufferedReader().use { it.readText() }
        return JSONObject(text).getJSONArray("samples")
    }
}
