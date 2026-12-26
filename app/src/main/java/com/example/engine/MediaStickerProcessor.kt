package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.model.StickerFilterPreset
import com.example.data.model.StickerMaskShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class StickerEditOptions(
    val removeBackgroundTolerance: Float = 0.25f, // 0 = off, up to 0.7
    val outlineWidthDp: Float = 6f,
    val outlineColorHex: String = "#FFFFFF",
    val maskShape: StickerMaskShape = StickerMaskShape.ROUNDED,
    val filterPreset: StickerFilterPreset = StickerFilterPreset.CARTOON_POP
)

/**
 * Offline on-device Image -> Die-Cut Sticker & Video -> Animated Sprite Frame processor.
 * Uses Android Photo Picker URIs only (zero broad storage permissions required).
 */
class MediaStickerProcessor(private val context: Context) {

    suspend fun loadSampledBitmapFromUri(uri: Uri, maxDim: Int = 512): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sample = 1
                while (longest / sample > maxDim * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null
                scaleDownBitmap(raw, maxDim)
            }.getOrNull()
        }

    suspend fun extractVideoFrames(
        uri: Uri,
        frameCount: Int = 6,
        maxDim: Int = 360
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val result = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 3000L
            val count = frameCount.coerceIn(2, 12)
            val stepUs = (durationMs * 1000L) / count
            for (i in 0 until count) {
                val timeUs = (i * stepUs).coerceAtLeast(0L)
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    result.add(scaleDownBitmap(frame, maxDim))
                }
            }
        } catch (_: Exception) {
            // Handled gracefully by caller
        } finally {
            runCatching { retriever.release() }
        }
        result
    }

    suspend fun processSticker(source: Bitmap, options: StickerEditOptions): Bitmap =
        withContext(Dispatchers.Default) {
            val base = scaleDownBitmap(source, 420)
            val filtered = applyColorFilter(base, options.filterPreset)
            val masked = applyMaskShape(filtered, options.maskShape)
            val cutout = if (options.removeBackgroundTolerance > 0.02f) {
                removeCornerBackground(masked, options.removeBackgroundTolerance)
            } else {
                masked
            }
            if (options.outlineWidthDp > 0.5f) {
                addStickerOutline(cutout, options.outlineWidthDp * 2.2f, options.outlineColorHex)
            } else {
                cutout
            }
        }

    suspend fun saveFramesToInternalStorage(characterId: String, frames: List<Bitmap>): List<String> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "stickers/$characterId")
            if (dir.exists()) dir.deleteRecursively()
            dir.mkdirs()

            frames.mapIndexedNotNull { index, bitmap ->
                runCatching {
                    val file = File(dir, "frame_$index.png")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                    file.absolutePath
                }.getOrNull()
            }
        }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val scale = maxDim.toFloat() / longest.toFloat()
        val nw = max(1, (w * scale).toInt())
        val nh = max(1, (h * scale).toInt())
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true).copy(Bitmap.Config.ARGB_8888, true)
    }

    private fun applyColorFilter(source: Bitmap, preset: StickerFilterPreset): Bitmap {
        if (preset == StickerFilterPreset.ORIGINAL) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = when (preset) {
            StickerFilterPreset.CARTOON_POP -> ColorMatrix().apply { setSaturation(1.6f) }
            StickerFilterPreset.HOLOGRAM -> ColorMatrix(
                floatArrayOf(
                    0.5f, 0.2f, 0.9f, 0f, 15f,
                    0.2f, 1.0f, 0.6f, 0f, 10f,
                    0.3f, 0.4f, 1.3f, 0f, 35f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            StickerFilterPreset.RETRO_ARCADE -> ColorMatrix(
                floatArrayOf(
                    1.25f, 0.1f, 0f, 0f, 18f,
                    0f, 1.05f, 0.1f, 0f, 4f,
                    0f, 0.2f, 0.72f, 0f, -12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            StickerFilterPreset.NEON_CYBER -> ColorMatrix(
                floatArrayOf(
                    1.3f, 0f, 0.35f, 0f, 12f,
                    0f, 1.35f, 0.15f, 0f, 10f,
                    0.25f, 0f, 1.45f, 0f, 22f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            StickerFilterPreset.SOFT_PASTEL -> ColorMatrix(
                floatArrayOf(
                    0.85f, 0.1f, 0.05f, 0f, 32f,
                    0.05f, 0.85f, 0.1f, 0f, 30f,
                    0.05f, 0.1f, 0.85f, 0f, 38f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            StickerFilterPreset.ORIGINAL -> ColorMatrix()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun applyMaskShape(source: Bitmap, shape: StickerMaskShape): Bitmap {
        if (shape == StickerMaskShape.ORIGINAL) return source
        val w = source.width
        val h = source.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = Path()
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val minDim = min(w, h).toFloat()
        val cx = w / 2f
        val cy = h / 2f

        when (shape) {
            StickerMaskShape.CIRCLE -> path.addCircle(cx, cy, minDim / 2f, Path.Direction.CW)
            StickerMaskShape.ROUNDED -> path.addRoundRect(rect, minDim * 0.22f, minDim * 0.22f, Path.Direction.CW)
            StickerMaskShape.SHIELD -> {
                path.moveTo(w * 0.12f, h * 0.08f)
                path.lineTo(w * 0.88f, h * 0.08f)
                path.lineTo(w * 0.88f, h * 0.56f)
                path.quadTo(w * 0.85f, h * 0.86f, cx, h * 0.96f)
                path.quadTo(w * 0.15f, h * 0.86f, w * 0.12f, h * 0.56f)
                path.close()
            }
            StickerMaskShape.HEXAGON -> {
                val r = minDim * 0.48f
                for (i in 0 until 6) {
                    val angle = Math.toRadians((60 * i - 30).toDouble())
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            StickerMaskShape.ORIGINAL -> Unit
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    /**
     * Lightweight offline corner-sampled background removal (color distance).
     */
    private fun removeCornerBackground(source: Bitmap, tolerance: Float): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val corners = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[(h - 1) * w + (w - 1)]
        ).filter { Color.alpha(it) > 200 }

        if (corners.isEmpty()) return source

        val avgR = corners.map { Color.red(it) }.average().toFloat()
        val avgG = corners.map { Color.green(it) }.average().toFloat()
        val avgB = corners.map { Color.blue(it) }.average().toFloat()
        val maxDist = tolerance.coerceIn(0.05f, 0.7f) * 441.6f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue
            val dr = Color.red(c) - avgR
            val dg = Color.green(c) - avgG
            val db = Color.blue(c) - avgB
            val dist = sqrt(dr * dr + dg * dg + db * db)
            if (dist < maxDist) {
                pixels[i] = Color.TRANSPARENT
            } else if (dist < maxDist * 1.18f) {
                val feather = ((dist - maxDist) / (maxDist * 0.18f)).coerceIn(0f, 1f)
                pixels[i] = Color.argb((a * feather).toInt(), Color.red(c), Color.green(c), Color.blue(c))
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun addStickerOutline(source: Bitmap, strokePx: Float, colorHex: String): Bitmap {
        val pad = strokePx.toInt().coerceIn(2, 24)
        val outW = source.width + pad * 2
        val outH = source.height + pad * 2
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val alphaBitmap = source.extractAlpha()
        val outlineColor = runCatching { Color.parseColor(colorHex) }.getOrDefault(Color.WHITE)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
        }

        // Draw dilated silhouette ring for die-cut sticker look
        val steps = 12
        for (i in 0 until steps) {
            val angle = (2.0 * Math.PI * i) / steps
            val dx = (cos(angle) * pad * 0.85f).toFloat()
            val dy = (sin(angle) * pad * 0.85f).toFloat()
            canvas.drawBitmap(alphaBitmap, pad + dx, pad + dy, borderPaint)
        }
        canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
        alphaBitmap.recycle()
        return out
    }
}
