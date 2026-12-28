package com.sewagetrace.app.ai

import com.sewagetrace.app.data.Campus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Environment
import com.sewagetrace.app.R
import com.sewagetrace.app.model.SuspectedType
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * 演示场景照片生成器。
 *
 * 模拟器没有真实相机可用，这里用 Canvas 合成"模拟拍摄画面"：不同场景对应的
 * 视觉特征（发黑、泡沫、藻华、油膜、模糊、屏幕翻拍……）会被识别引擎真实地"看"出来，
 * 从而让识别结果与所选场景在逻辑上自洽。
 *
 * 场景标题为资源 id，切换语言后跟着变。
 */
enum class DemoScene(
    val id: String,
    val titleRes: Int,
    val subtitleRes: Int,
    val prior: ScenePrior,
    val waterbody: String,
    /** 场景所在位置（示意坐标）。校内场景落在 UM 校园范围内，会先由校内部门受理 */
    val lat: Double = Campus.LAT,
    val lng: Double = Campus.LNG
) {
    HEAVY(
        "heavy", R.string.scene_heavy_title, R.string.scene_heavy_sub,
        ScenePrior(
            colorTurbidity = 0.90f, floatables = 0.62f, foamOil = 0.45f, state = 0.88f, eutrophication = 0.25f,
            suspectedType = SuspectedType.INDUSTRIAL, noteRes = "scene_heavy_note"
        ),
        "Tasik Varsiti low path", Campus.TASIK_LOW_PATH.lat, Campus.TASIK_LOW_PATH.lng
    ),
    MODERATE(
        "moderate", R.string.scene_moderate_title, R.string.scene_moderate_sub,
        ScenePrior(
            colorTurbidity = 0.68f, floatables = 0.42f, foamOil = 0.35f, state = 0.56f, eutrophication = 0.55f,
            suspectedType = SuspectedType.BLACK_ODOROUS, noteRes = "scene_moderate_note"
        ),
        "FSKTM Slope · north storm drain", 3.1224, 101.6548
    ),
    MILD(
        "mild", R.string.scene_mild_title, R.string.scene_mild_sub,
        ScenePrior(
            colorTurbidity = 0.46f, floatables = 0.52f, foamOil = 0.22f, state = 0.34f, eutrophication = 0.20f,
            suspectedType = SuspectedType.DOMESTIC, noteRes = "scene_mild_note"
        ),
        "KK12 shuttle verge · muddy path", 3.1182, 101.6504
    ),
    CLEAN(
        "clean", R.string.scene_clean_title, R.string.scene_clean_sub,
        ScenePrior(
            colorTurbidity = 0.06f, floatables = 0.05f, foamOil = 0.03f, state = 0.05f, eutrophication = 0.05f,
            suspectedType = SuspectedType.UNKNOWN, noteRes = "scene_clean_note"
        ),
        "Central Library · covered walkway", 3.1205, 101.6537
    ),
    BLURRED(
        "blurred", R.string.scene_blurred_title, R.string.scene_blurred_sub,
        ScenePrior.blurred(), "(road spot not identified)"
    ),
    SCREENSHOT(
        "screenshot", R.string.scene_screenshot_title, R.string.scene_screenshot_sub,
        ScenePrior.reverseShot(), "(road spot not identified)"
    ),
    NIGHT(
        "night", R.string.scene_night_title, R.string.scene_night_sub,
        ScenePrior.darkScene().copy(colorTurbidity = 0.55f, state = 0.45f, suspectedType = SuspectedType.DOMESTIC),
        "Jalan Universiti · flooded crossing", 3.1225, 101.6380
    );

    companion object {
        fun byId(id: String?): DemoScene = entries.firstOrNull { it.id == id } ?: MILD
    }
}

object DemoPhotoFactory {

    fun photoDir(ctx: Context): File {
        val base = ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: ctx.filesDir
        val d = File(base, "photos")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun ensure(ctx: Context, scene: DemoScene): String {
        val f = File(photoDir(ctx), "rain_v2_${scene.id}.jpg")
        if (f.exists() && f.length() > 1024) return f.absolutePath
        render(scene, f)
        return f.absolutePath
    }

    /** 最近一次 [generateRandom] 选中的场景，供 ViewModel 取用路段名与场景先验 */
    var lastScene: DemoScene = DemoScene.MILD
        private set

    fun generateRandom(ctx: Context): String {
        val scene = DemoScene.entries.filter { it.prior.qualityIssue < 0.5f }.random()
        lastScene = scene
        val f = File(photoDir(ctx), "rain_v2_${scene.id}.jpg")
        if (!f.exists() || f.length() <= 1024) render(scene, f)
        return f.absolutePath
    }

    private fun render(scene: DemoScene, out: File) {
        val w = 1080
        val h = 1440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = Random(scene.id.hashCode().toLong())

        // 阴雨 / 晴朗天空背景
        val skyColors = when (scene) {
            DemoScene.CLEAN -> intArrayOf(Color.parseColor("#6BA8C7"), Color.parseColor("#C2DCE6"))
            DemoScene.NIGHT -> intArrayOf(Color.parseColor("#0A1016"), Color.parseColor("#18222C"))
            else -> intArrayOf(Color.parseColor("#4C5D68"), Color.parseColor("#7D8E98"))
        }
        val skyPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h * 0.30f, skyColors, null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h * 0.30f, skyPaint)

        // 校园路沿绿植带
        val vergePaint = Paint().apply { color = Color.parseColor("#355238") }
        c.drawRect(0f, h * 0.25f, w.toFloat(), h * 0.33f, vergePaint)

        // 道路/步道底色（依据泥泞/积水/干爽变化）
        val roadColors = when (scene) {
            DemoScene.HEAVY -> intArrayOf(Color.parseColor("#4A3520"), Color.parseColor("#2B1F14"))
            DemoScene.MODERATE -> intArrayOf(Color.parseColor("#6E5030"), Color.parseColor("#4E3B25"))
            DemoScene.MILD -> intArrayOf(Color.parseColor("#68645B"), Color.parseColor("#54524D"))
            DemoScene.CLEAN -> intArrayOf(Color.parseColor("#A7B2B8"), Color.parseColor("#8D99A0"))
            DemoScene.BLURRED -> intArrayOf(Color.parseColor("#6B7075"), Color.parseColor("#8C9296"))
            DemoScene.SCREENSHOT -> intArrayOf(Color.parseColor("#3B4952"), Color.parseColor("#526470"))
            DemoScene.NIGHT -> intArrayOf(Color.parseColor("#11171D"), Color.parseColor("#1D2730"))
        }
        val roadPaint = Paint().apply {
            shader = LinearGradient(0f, h * 0.32f, 0f, h.toFloat(), roadColors, null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, h * 0.32f, w.toFloat(), h.toFloat(), roadPaint)

        // 步道透视边缘线
        val edgePaint = Paint().apply {
            color = Color.argb(120, 230, 234, 236)
            strokeWidth = 10f
            style = Paint.Style.STROKE
        }
        c.drawLine(w * 0.16f, h * 0.32f, w * 0.02f, h.toFloat(), edgePaint)
        c.drawLine(w * 0.84f, h * 0.32f, w * 0.98f, h.toFloat(), edgePaint)

        when (scene) {
            DemoScene.HEAVY -> {
                // 大面积黄褐色深积水 + 路边排水口 + 倒落树枝
                val flood = Paint().apply {
                    shader = RadialGradient(
                        w * 0.52f, h * 0.68f, w * 0.56f,
                        intArrayOf(Color.parseColor("#7A5934"), Color.parseColor("#3B2B1A")),
                        null, Shader.TileMode.CLAMP
                    )
                    alpha = 235
                }
                c.drawOval(w * 0.04f, h * 0.40f, w * 0.96f, h * 0.92f, flood)
                val branch = Paint().apply {
                    color = Color.parseColor("#2A1D12"); strokeWidth = 26f; strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(w * 0.12f, h * 0.48f, w * 0.78f, h * 0.62f, branch)
                c.drawLine(w * 0.44f, h * 0.55f, w * 0.68f, h * 0.44f, branch)
                val rain = Paint().apply { color = Color.argb(110, 220, 235, 245); strokeWidth = 3f }
                for (i in 0 until 90) {
                    val x = rnd.nextFloat() * w
                    val y = rnd.nextFloat() * h
                    c.drawLine(x, y, x - 14f, y + 48f, rain)
                }
            }
            DemoScene.MODERATE -> {
                // 泥浆斑块 + 浑浊水洼 + 堵塞路边排水沟的落叶
                val mud = Paint().apply { color = Color.parseColor("#7D562E"); alpha = 215 }
                for (i in 0 until 65) {
                    val x = w * 0.10f + rnd.nextFloat() * w * 0.75f
                    val y = h * 0.38f + rnd.nextFloat() * h * 0.52f
                    c.drawOval(x, y, x + 60f + rnd.nextFloat() * 110f, y + 26f + rnd.nextFloat() * 44f, mud)
                }
                val puddle = Paint().apply { color = Color.parseColor("#9FB8C4"); alpha = 140 }
                c.drawOval(w * 0.20f, h * 0.52f, w * 0.82f, h * 0.76f, puddle)
                val leaf = Paint().apply { color = Color.parseColor("#546B2F"); alpha = 220 }
                for (i in 0 until 40) {
                    val x = w * 0.70f + rnd.nextFloat() * w * 0.24f
                    val y = h * 0.38f + rnd.nextFloat() * h * 0.50f
                    c.drawOval(x, y, x + 22f, y + 12f, leaf)
                }
            }
            DemoScene.MILD -> {
                // 局部浅水洼 + 少量落叶
                val puddle = Paint().apply { color = Color.parseColor("#8FA9B8"); alpha = 150 }
                c.drawOval(w * 0.24f, h * 0.56f, w * 0.68f, h * 0.70f, puddle)
                val leaf = Paint().apply { color = Color.parseColor("#6D5A36"); alpha = 200 }
                for (i in 0 until 28) {
                    val x = rnd.nextFloat() * w
                    val y = h * 0.45f + rnd.nextFloat() * h * 0.45f
                    c.drawRect(x, y, x + 24f, y + 12f, leaf)
                }
            }
            DemoScene.CLEAN -> {
                // 遮雨连廊顶棚与干爽平整路面
                val roof = Paint().apply { color = Color.parseColor("#2B4856") }
                c.drawRect(0f, 0f, w.toFloat(), h * 0.14f, roof)
                val pillar = Paint().apply { color = Color.parseColor("#415B69") }
                c.drawRect(w * 0.08f, h * 0.14f, w * 0.13f, h * 0.85f, pillar)
                c.drawRect(w * 0.87f, h * 0.14f, w * 0.92f, h * 0.85f, pillar)
                val tileLine = Paint().apply { color = Color.argb(60, 255, 255, 255); strokeWidth = 3f }
                for (i in 1..10) {
                    val y = h * 0.34f + i * (h * 0.06f)
                    c.drawLine(w * 0.14f, y, w * 0.86f, y, tileLine)
                }
            }
            DemoScene.NIGHT -> {
                val lamp = Paint().apply {
                    shader = RadialGradient(
                        w * 0.3f, h * 0.22f, w * 0.55f,
                        intArrayOf(Color.argb(150, 255, 214, 140), Color.TRANSPARENT), null, Shader.TileMode.CLAMP
                    )
                }
                c.drawCircle(w * 0.3f, h * 0.22f, w * 0.55f, lamp)
            }
            else -> Unit
        }

        // 时间/位置水印（按场景坐标生成）
        val stamp = Paint().apply {
            color = Color.WHITE
            textSize = 34f
            alpha = 210
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        c.drawRect(40f, h - 150f, 660f, h - 40f, Paint().apply { color = Color.argb(120, 0, 0, 0) })
        c.drawText("UM RainPath · field capture", 60f, h - 100f, stamp)
        c.drawText(String.format(Locale.US, "%.4fN %.4fE", scene.lat, scene.lng), 60f, h - 56f, stamp)

        when (scene) {
            DemoScene.BLURRED -> {
                val src = bmp.copy(Bitmap.Config.ARGB_8888, true)
                val blurPaint = Paint().apply { alpha = 90 }
                for (i in 1..8) c.drawBitmap(src, i * 12f, i * 9f, blurPaint)
                val veil = Paint().apply { color = Color.argb(70, 200, 200, 200) }
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), veil)
                src.recycle()
            }
            DemoScene.SCREENSHOT -> {
                val frame = Paint().apply {
                    style = Paint.Style.STROKE; strokeWidth = 26f; color = Color.parseColor("#101418")
                }
                c.drawRect(30f, 30f, w - 30f, h - 30f, frame)
                val scan = Paint().apply { color = Color.argb(60, 120, 200, 255); strokeWidth = 2f }
                for (i in 0 until 60) c.drawLine(0f, i * 24f, w.toFloat(), i * 24f, scan)
                val moire = Paint().apply { color = Color.argb(50, 255, 255, 255); strokeWidth = 1f }
                for (i in 0 until 120) {
                    val y = ((i * 12f + rnd.nextFloat() * 4f))
                    c.drawLine(0f, y, w.toFloat(), y, moire)
                }
            }
            else -> Unit
        }

        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bmp.recycle()
    }

    /** 用于"路况现场指标 vs AI 视觉判定"对照演示的模拟实测值 */
    fun measuredSample(index: Int): List<Pair<String, String>> {
        val rnd = Random(index.toLong() * 7919)
        fun v(base: Double, spread: Double, digits: Int = 1) =
            String.format(Locale.US, "%.${digits}f", base + (rnd.nextDouble() - 0.5) * spread)
        return when {
            index >= 70 -> listOf(
                "Rainfall" to v(34.0, 8.0, 1) + " mm/h",
                "Standing water" to v(16.0, 5.0, 0) + " cm",
                "Mud coverage" to v(82.0, 12.0, 0) + "%",
                "Drainage flow" to "Blocked",
                "Passability" to "Impassable · detour"
            )
            index >= 50 -> listOf(
                "Rainfall" to v(15.0, 5.0, 1) + " mm/h",
                "Standing water" to v(7.5, 3.0, 1) + " cm",
                "Mud coverage" to v(58.0, 14.0, 0) + "%",
                "Drainage flow" to "Slow runoff",
                "Passability" to "Difficult · use covered walk"
            )
            index >= 30 -> listOf(
                "Rainfall" to v(6.0, 3.0, 1) + " mm/h",
                "Standing water" to v(2.5, 1.5, 1) + " cm",
                "Mud coverage" to v(28.0, 10.0, 0) + "%",
                "Drainage flow" to "Partial leaves",
                "Passability" to "Caution · slippery"
            )
            else -> listOf(
                "Rainfall" to v(0.5, 0.5, 1) + " mm/h",
                "Standing water" to "0 cm",
                "Mud coverage" to "< 5%",
                "Drainage flow" to "Clear",
                "Passability" to "Convenient & dry"
            )
        }
    }

    fun diff(a: Int, b: Int) = abs(a - b)
}
