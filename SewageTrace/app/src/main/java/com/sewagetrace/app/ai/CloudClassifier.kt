package com.sewagetrace.app.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.sewagetrace.app.data.Settings
import com.sewagetrace.app.model.Confidence
import com.sewagetrace.app.model.Evidence
import com.sewagetrace.app.model.EvidenceDim
import com.sewagetrace.app.model.Report
import com.sewagetrace.app.model.SeverityLevel
import com.sewagetrace.app.model.SuspectedType
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** 云端识别失败时抛出，[reason] 为可直接用于日志/提示的短代码 */
class CloudException(val reason: String, message: String) : Exception(message)

/**
 * 云端视觉识别：DeepSeek `deepseek-flash`，OpenAI 兼容 /chat/completions。
 *
 * 关键约束（来自官方文档）：
 *  - 图片只能出现在 user 消息里，system/assistant 放图会 400；
 *  - 传图用 base64 data URL，单图 ≤ 32 MiB，请求体 ≤ 48 MiB；
 *  - 每张图片会被缩放到约 1300×1300，最多计 1024 tokens，所以本地先压到长边 1280 就能省流量；
 *  - `response_format: json_object` 保证返回可直接解析的 JSON。
 *
 * 这个类只做“一次网络调用 + 一次解析”，不做重试和回退——回退由 [AutoClassifier] 负责。
 */
class CloudClassifier(
    private val apiKey: String,
    private val model: String = Settings.MODEL,
    baseUrl: String = Settings.BASE_URL,
    private val timeoutSeconds: Int = 12,
    /** 一次识别调用的整体截止预算（毫秒），默认 20 s；测试可注入更小值 */
    private val totalBudgetMs: Long = TOTAL_BUDGET_MS,
    /**
     * 反代网关模式：为 true 时 [baseUrl] 指向自建网关，[apiKey] 是本应用自签的设备令牌
     * （`st:` 前缀），请求头用 `X-ST-Token`，**不带** `Authorization: Bearer`。
     * 服务器密钥永远留在网关侧，APK 里不存在任何第三方密钥。
     */
    private val proxyMode: Boolean = apiKey.startsWith(Settings.PROXY_PREFIX)
) : SeverityClassifier {

    /** 网关地址本身可能带子路径（如 /ai），统一去掉尾部斜杠 */
    private val baseUrl: String = baseUrl.trimEnd('/')

    override val name = if (proxyMode) "gateway" else "cloud"
    override val modelVersion get() = model

    /** 统一的鉴权头：网关用设备令牌，直连才用 Bearer */
    private fun authHeaders(c: HttpURLConnection) {
        if (proxyMode) {
            c.setRequestProperty("X-ST-Token", apiKey)
            c.setRequestProperty("X-ST-Client", "android")
        } else {
            c.setRequestProperty("Authorization", "Bearer $apiKey")
        }
    }

    private fun completionsUrl(): String =
        if (proxyMode) "$baseUrl/v1/ai/analyze" else "$baseUrl/chat/completions"

    private fun modelsUrl(): String =
        if (proxyMode) "$baseUrl/v1/ai/health" else "$baseUrl/models"

    override fun analyze(photoPath: String): AnalysisResult {
        if (apiKey.isBlank()) throw CloudException("no_key", "API key not configured")
        // NFR-1：预算从进入 analyze() 起计，包含读图/压缩/编码与网络调用，
        // 这样端到端调用不会因为「编码时间 + 20s 请求」而超过 20s。
        val t0 = System.currentTimeMillis()
        val deadlineMs = t0 + totalBudgetMs
        val dataUrl = encodeImage(photoPath)

        val body = JSONObject().apply {
            // 网关模式也照常带 model，网关会用白名单校验，不认就直接改写
            put("model", model)
            put("temperature", 0.1)
            put("max_tokens", 2000)
            put("stream", false)
            put("response_format", JSONObject().put("type", "json_object"))
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", PROMPT + "\nObservation language requirement: " + languageName() + ".")
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().apply {
                                put("url", dataUrl)
                                put("detail", "high")
                            })
                        })
                    })
                })
            })
        }

        val raw = post(body.toString().toByteArray(Charsets.UTF_8), deadlineMs)
        val content = extractContent(raw)
        return parse(content, System.currentTimeMillis() - t0, languageName())
    }

    // ---------------------------------------------------------------- HTTP

    /**
     * 轻量连通性测试：GET /models。
     * 不产生图像 token，只用来确认 key 是否有效、网络是否可达。
     * 返回一段可直接展示给用户的说明（含可用模型数量与是否含目标模型）。
     */
    fun ping(): String {
        val conn = (URL(modelsUrl()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TimeUnit.SECONDS.toMillis(15).toInt()
            readTimeout = TimeUnit.SECONDS.toMillis(15).toInt()
            setRequestProperty("Accept", "application/json")
            authHeaders(this)
        }
        try {
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val short = runCatching {
                    JSONObject(text).getJSONObject("error").optString("message")
                }.getOrNull().orEmpty().ifBlank { text.take(200) }
                throw CloudException("http_$code", "HTTP $code: $short")
            }
            if (proxyMode) {
                // 网关健康检查：{ "ok": true, "models": ["deepseek-flash"], "quota_left": 37 }
                val root = runCatching { JSONObject(text) }.getOrNull()
                val arr = root?.optJSONArray("models")
                val ids = buildList {
                    if (arr != null) for (i in 0 until arr.length()) {
                        arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                val quota = root?.optInt("quota_left", -1) ?: -1
                return buildString {
                    append("Gateway OK · ")
                    if (ids.isEmpty()) append("no model advertised") else append(ids.joinToString())
                    if (quota >= 0) append(" · quota ").append(quota)
                }
            }
            val arr = runCatching { JSONObject(text).optJSONArray("data") }.getOrNull()
            val ids = buildList {
                if (arr != null) for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            val hasModel = ids.any { it == model }
            return buildString {
                append("HTTP 200 · ").append(ids.size).append(" models")
                if (hasModel) append(" · ").append(model).append(" available")
                else if (ids.isNotEmpty()) append(" · ").append(model).append(" not in list")
            }
        } catch (e: CloudException) {
            throw e
        } catch (e: java.net.SocketTimeoutException) {
            throw CloudException("timeout", "request timed out")
        } catch (e: java.net.UnknownHostException) {
            throw CloudException("no_network", "network unavailable")
        } catch (e: java.io.IOException) {
            throw CloudException("io", "network error: ${e.message}")
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 一次 HTTP 调用，整体受 [deadlineMs]（本次调用的结束时刻，绝对毫秒）约束。
     *
     * 之前只用 connect(8s) + read(12s)，两者是分开计的：服务器先回响应头、首字节迟到后，
     * 读取超时重新计时，实测慢响应场景会放过 20s（22s 才回退）。
     * 这里改为一个贯穿整次调用的截止时间：剩余时间分配到连接/读取，并挂看门狗在
     * 截止时主动断开连接（阻塞中的读取会立刻抛 IOException），保证 ≤20s 必回退。
     */
    internal fun post(payload: ByteArray, deadlineMs: Long): String {
        val now = System.currentTimeMillis()
        val remainingMs = deadlineMs - now
        if (remainingMs <= 0) throw CloudException("timeout", "request timed out")
        val conn = (URL(completionsUrl()).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            // NFR-1：整体 ≤20s；连接最多 8s、单次读取最多 12s，但都不超过剩余预算
            connectTimeout = minOf(TimeUnit.SECONDS.toMillis(CONNECT_TIMEOUT_SECONDS.toLong()), remainingMs)
                .toInt().coerceAtLeast(1)
            readTimeout = minOf(TimeUnit.SECONDS.toMillis(timeoutSeconds.toLong()), remainingMs)
                .toInt().coerceAtLeast(1)
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            authHeaders(this)
        }
        // 看门狗：到点直接断开，让阻塞在 read()/write() 的调用立即返回
        val watchdog = WATCHDOG.get().schedule({
            runCatching { conn.disconnect() }
        }, remainingMs, TimeUnit.MILLISECONDS)
        try {
            conn.outputStream.use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream == null) "" else {
                // 分块读取并在每次读取前检查剩余预算，让迟到字节同样受截止时间约束
                val sb = StringBuilder()
                val buf = CharArray(8 * 1024)
                stream.bufferedReader(Charsets.UTF_8).use { r ->
                    while (true) {
                        if (System.currentTimeMillis() >= deadlineMs) throw CloudException("timeout", "request timed out")
                        val n = r.read(buf)
                        if (n < 0) break
                        sb.append(buf, 0, n)
                    }
                }
                sb.toString()
            }
            if (code !in 200..299) {
                val short = runCatching {
                    JSONObject(text).getJSONObject("error").optString("message")
                }.getOrNull().orEmpty().ifBlank { text.take(200) }
                throw CloudException("http_$code", "HTTP $code: $short")
            }
            return text
        } catch (e: CloudException) {
            throw e
        } catch (e: java.net.SocketTimeoutException) {
            throw CloudException("timeout", "request timed out")
        } catch (e: java.net.UnknownHostException) {
            throw CloudException("no_network", "network unavailable")
        } catch (e: java.io.IOException) {
            // 看门狗断开连接也会落到这里；若已到截止时间，报 timeout 而不是 io
            if (System.currentTimeMillis() >= deadlineMs) throw CloudException("timeout", "request timed out")
            throw CloudException("io", "network error: ${e.message}")
        } finally {
            watchdog.cancel(false)
            conn.disconnect()
        }
    }

    private fun extractContent(json: String): String {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw CloudException("bad_json", "response is not JSON")
        }
        val choices = root.optJSONArray("choices") ?: throw CloudException("no_choices", "response has no choices")
        if (choices.length() == 0) throw CloudException("no_choices", "empty choices")
        val choice = choices.getJSONObject(0)
        val msg = choice.optJSONObject("message")
            ?: throw CloudException("no_message", "choice has no message")
        val content = msg.optString("content", "")
        if (content.isBlank()) {
            // 便于定位：把 finish_reason / 推理内容长度 / usage 一并带出来
            val finish = choice.optString("finish_reason", "?")
            val reasoning = msg.optString("reasoning_content", "")
            val usage = root.optJSONObject("usage")?.toString().orEmpty()
            throw CloudException(
                "empty_content",
                "finish=$finish reasoningLen=${reasoning.length} usage=$usage raw=${json.take(300)}"
            )
        }
        return content
    }

    // ---------------------------------------------------------------- 解析

    /**
     * 解析模型返回。注意模型偶尔会在 JSON 外层包 ``` 或解说文字，[unwrap] 会剥离。
     * [language] 仅用于日志，不参与逻辑。
     */
    private fun parse(content: String, elapsed: Long, language: String = "English"): AnalysisResult {
        val json = unwrap(content)
        val o = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw CloudException("bad_model_json", "content=${content.take(400)}")
        }

        val idx = o.optDouble("index", -1.0)
        if (idx.isNaN() || idx < 0) throw CloudException("bad_index", "index missing")
        val index = idx.toInt().coerceIn(0, 100)

        val level = SeverityLevel.parseCode(o.optString("level", ""))
            ?: SeverityLevel.of(index)

        val confidence = when (o.optString("confidence", "medium").lowercase()) {
            "high" -> Confidence.HIGH
            "low" -> Confidence.LOW
            else -> Confidence.MEDIUM
        }

        val suspected = SuspectedType.byId(o.optString("suspected_type", "unknown"))

        val evidence = mutableListOf<Evidence>()
        val arr = o.optJSONArray("evidence")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                val text = e.optString("observation", "").trim()
                if (text.isBlank()) continue
                evidence += Evidence(
                    dim = dimOf(e.optString("dimension", "")),
                    weight = e.optDouble("score", 0.0).toInt().coerceIn(0, 100),
                    noteRes = text,
                    noteResId = null
                )
            }
        }
        if (evidence.isEmpty()) {
            evidence += Evidence(
                EvidenceDim.WATER_STATE, index,
                noteRes = o.optString("summary", "").ifBlank { "n/a" }, noteResId = null
            )
        }

        // 非道路/户外场景：保留结果但标记 isNonWater，由 ReportFlow 阻止上报
        val validScene = when {
            o.has("is_road") -> o.optBoolean("is_road", true)
            o.has("is_water") -> o.optBoolean("is_water", true)
            else -> true
        }
        return AnalysisResult(
            index = index,
            level = if (!validScene) SeverityLevel.R0 else level,
            confidence = confidence,
            suspectedType = suspected,
            evidence = evidence.sortedByDescending { it.weight }.take(5),
            modelVersion = model,
            isNonWater = !validScene,
            elapsedMs = elapsed,
            engine = Report.ENGINE_CLOUD
        )
    }

    /** 模型偶尔会把 JSON 包在 ```json ... ``` 里，或者前后带解说文字 */
    private fun unwrap(s: String): String {
        var t = s.trim()
        if (t.startsWith("```")) {
            t = t.removePrefix("```json").removePrefix("```JSON").removePrefix("```")
            val end = t.lastIndexOf("```")
            if (end > 0) t = t.substring(0, end)
            t = t.trim()
        }
        if (t.startsWith("{") && t.endsWith("}")) return t
        val a = t.indexOf('{')
        val b = t.lastIndexOf('}')
        if (a >= 0 && b > a) return t.substring(a, b + 1)
        return t
    }

    private fun dimOf(s: String): EvidenceDim = when (s.lowercase()) {
        "color", "colour", "color_turbidity", "turbidity" -> EvidenceDim.COLOR_TURBIDITY
        "floatables", "debris", "trash" -> EvidenceDim.FLOATABLES
        "foam", "oil", "foam_oil" -> EvidenceDim.FOAM_OIL
        "state", "bank", "water_state" -> EvidenceDim.WATER_STATE
        "eutrophication", "algae", "bloom" -> EvidenceDim.EUTROPHICATION
        "quality" -> EvidenceDim.QUALITY
        else -> EvidenceDim.WATER_STATE
    }

    // ---------------------------------------------------------------- 图像

    /** 压缩到长边 1280 的 JPEG（还能再让每像素更准确），base64 成 data URL */
    private fun encodeImage(path: String): String {
        val file = File(path)
        if (!file.exists() || file.length() < 64) throw CloudException("no_image", "photo file missing")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > 1280) sample *= 2

        val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw CloudException("decode_failed", "cannot decode photo")

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
        bmp.recycle()
        val bytes = out.toByteArray()
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun languageName(): String =
        if (Settings.currentLang().startsWith("zh")) "Simplified Chinese (简体中文)" else "English"

    companion object {
        /** NFR-1 云端超时总预算 ≤20s（连接 8s + 读取 12s，且整体受同一截止时间约束） */
        const val CONNECT_TIMEOUT_SECONDS = 8
        const val DEFAULT_READ_TIMEOUT_SECONDS = 12
        const val TOTAL_BUDGET_SECONDS = 20
        /**
         * 一次调用从开始计时到结束的最大毫秒数。
         * 留 500 ms 余量：看门狗断连、异常传播与线程调度本身要花几十毫秒，
         * 否则端到端实测会落在 20.02 s 这类「刚好超一点」的位置。
         */
        private const val SAFETY_MARGIN_MS = 500L
        const val TOTAL_BUDGET_MS = TOTAL_BUDGET_SECONDS * 1000L - SAFETY_MARGIN_MS

        /** 看门狗线程池：按调用剩余预算在截止时刻断开连接 */
        private val WATCHDOG: ThreadLocal<java.util.concurrent.ScheduledExecutorService> =
            ThreadLocal.withInitial {
                java.util.concurrent.Executors.newSingleThreadScheduledExecutor { r ->
                    Thread(r, "cloud-deadline-watchdog").apply { isDaemon = true }
                }
            }

        /**
         * 提示词：针对 UM 校园雨季道路泥泞、积水、排水口堵塞与倒树隐患输出 JSON，
         * 六维权重与 P0–P4 阈值和本机规则引擎完全一致。
         */
        val PROMPT = """
You are a campus rainy-day walkway and road passability assistant for Universiti Malaya.
Look at the photo and describe only what is visible on the path, road, or roadside drain.
Never claim an official meteorological or traffic authority verdict.

Score these six dimensions from 0 to 100:
  color          muddy runoff, brown/murky standing water, soil wash over the walkway
  floatables     fallen leaves, branches, litter, or debris blocking the path or storm drain
  foam_oil       reflective deep puddle sheen, slippery wet surface glare, or murky runoff foam
  state          standing floodwater coverage, submerged kerbs, impassable bottleneck, blocked drain
  eutrophication moss, wet algae slick, or soft muddy earth verge prone to slipping
  quality        how much the photo limits your certainty (0 = crisp, 100 = useless)

Then compute index = round(0.25*color + 0.20*floatables + 0.15*foam_oil
                              + 0.20*state + 0.10*eutrophication + 0.10*(100-quality))
Grade: P4 >= 70 (impassable/flooded), P3 50-69 (heavy mud/puddles), P2 30-49 (caution/muddy),
P1 15-29 (damp but passable), P0 < 15 (dry & clear).
confidence: "high" only when the road/walkway surface is clear with scale reference and decent
light; "low" when blurry, dark night, extreme close-up, screen photo, or not an outdoor path/road.

Reply with ONE json object and nothing else:
{
 "is_road": true|false,
 "index": int 0-100,
 "level": "P0"|"P1"|"P2"|"P3"|"P4",
 "confidence": "high"|"medium"|"low",
 "suspected_type": "domestic"|"industrial"|"livestock"|"blackodorous"|"dumping"|"construction"|"oil"|"unknown",
 "summary": "one sentence, <= 120 chars",
 "evidence": [
   {"dimension":"color","observation":"what you actually see on the path","score":int},
   {"dimension":"state","observation":"...","score":int}
 ]
}
Write observations in the language named by the caller (see the text line above); default to English.
Do not mention that you are an AI model.
        """.trimIndent()
    }
}
