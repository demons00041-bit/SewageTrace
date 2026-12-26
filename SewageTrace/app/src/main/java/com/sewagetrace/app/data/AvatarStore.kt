package com.sewagetrace.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.StringRes
import com.sewagetrace.app.R
import java.io.File
import java.io.FileOutputStream

/** 校园主题内置头像预设 */
data class AvatarPreset(
    val id: String,
    val emoji: String,
    val colorHex: Long,
    @param:StringRes val labelRes: Int
)

/**
 * 自定义用户头像本地存储与预设表：
 *  - 相册选图或相机实拍均居中裁成正方形并缩放到 256×256 JPEG 写入应用私有目录；
 *  - 替换头像时自动清理该用户旧头像文件，避免占用多余存储空间；
 *  - 同时提供 6 款 UM 雨季主题预设头像，不传照片也能个性化展示。
 */
object AvatarStore {

    private const val AVATAR_SIZE = 256

    val presets: List<AvatarPreset> = listOf(
        AvatarPreset("umbrella", "☂", 0xFF0E7490, R.string.preset_umbrella),
        AvatarPreset("raindrop", "💧", 0xFF2563EB, R.string.preset_raindrop),
        AvatarPreset("shield", "🛡", 0xFF059669, R.string.preset_shield),
        AvatarPreset("leaf", "🌿", 0xFF16A34A, R.string.preset_leaf),
        AvatarPreset("shuttle", "🚌", 0xFF7C3AED, R.string.preset_shuttle),
        AvatarPreset("compass", "🧭", 0xFFD97706, R.string.preset_compass)
    )

    fun presetById(id: String?): AvatarPreset? =
        if (id.isNullOrBlank()) null else presets.firstOrNull { it.id == id }

    fun avatarDir(ctx: Context): File = File(ctx.filesDir, "avatars").apply { mkdirs() }

    /** 从系统相册 URI 解码、居中裁切并持久化为本地头像 */
    fun saveFromUri(ctx: Context, userId: String, uri: Uri): String? = runCatching {
        val raw = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        persistSquareAvatar(ctx, userId, raw)
    }.getOrNull()

    /** 从相机拍摄文件解码、居中裁切并持久化为本地头像 */
    fun saveFromFile(ctx: Context, userId: String, srcFile: File): String? = runCatching {
        val raw = BitmapFactory.decodeFile(srcFile.absolutePath) ?: return null
        val saved = persistSquareAvatar(ctx, userId, raw)
        runCatching { srcFile.delete() }
        saved
    }.getOrNull()

    fun deleteUserAvatars(ctx: Context, userId: String, keepPath: String? = null) {
        val prefix = "avatar_${safeId(userId)}_"
        avatarDir(ctx).listFiles()?.forEach { f ->
            if (f.name.startsWith(prefix) && f.absolutePath != keepPath) {
                runCatching { f.delete() }
            }
        }
    }

    private fun persistSquareAvatar(ctx: Context, userId: String, raw: Bitmap): String? {
        val square = centerCropSquare(raw, AVATAR_SIZE)
        if (square !== raw) raw.recycle()
        val out = File(avatarDir(ctx), "avatar_${safeId(userId)}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(out).use { fos ->
            square.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        square.recycle()
        if (!out.exists() || out.length() <= 0L) {
            runCatching { out.delete() }
            return null
        }
        deleteUserAvatars(ctx, userId, keepPath = out.absolutePath)
        return out.absolutePath
    }

    private fun centerCropSquare(src: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(src.width, src.height).coerceAtLeast(1)
        val x = ((src.width - side) / 2).coerceAtLeast(0)
        val y = ((src.height - side) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(src, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }

    private fun safeId(id: String): String = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
}
