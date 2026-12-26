package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.FullScreenFxStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws full-screen live atmospheric & beat-reactive animation effects behind the character
 * across the Stage Preview, Live Wallpaper, and Play Hub.
 */
class FullScreenFxRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()

    fun drawFx(
        canvas: Canvas,
        style: FullScreenFxStyle,
        width: Float,
        height: Float,
        timeSec: Float,
        beatPulse: Float,
        tiltX: Float = 0f,
        primaryColor: Int = Color.parseColor("#C8FF3E"),
        secondaryColor: Int = Color.parseColor("#38E8FF"),
        accentColor: Int = Color.parseColor("#FF4D8D")
    ) {
        if (style == FullScreenFxStyle.NONE || width <= 0f || height <= 0f) return
        when (style) {
            FullScreenFxStyle.CONCERT_EQUALIZER -> drawConcertEqualizer(canvas, width, height, timeSec, beatPulse, primaryColor, secondaryColor, accentColor)
            FullScreenFxStyle.STADIUM_LIGHTS -> drawStadiumLights(canvas, width, height, timeSec, beatPulse, primaryColor, secondaryColor)
            FullScreenFxStyle.COMIC_SPEEDLINES -> drawComicSpeedlines(canvas, width, height, timeSec, beatPulse, secondaryColor, accentColor)
            FullScreenFxStyle.CYBER_RAIN -> drawCyberRain(canvas, width, height, timeSec, secondaryColor, primaryColor)
            FullScreenFxStyle.STARFIELD_WARP -> drawStarfield(canvas, width, height, timeSec, beatPulse, tiltX, primaryColor, secondaryColor)
            FullScreenFxStyle.NONE -> Unit
        }
    }

    private fun drawConcertEqualizer(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        beat: Float,
        primary: Int,
        secondary: Int,
        accent: Int
    ) {
        val barCount = 16
        val gap = w * 0.015f
        val barW = (w - gap * (barCount + 1)) / barCount
        for (i in 0 until barCount) {
            val wave = abs(sin(t * 4.6f + i * 0.65f)) * 0.65f + beat * 0.35f
            val barH = (h * 0.06f + h * 0.24f * wave).coerceAtMost(h * 0.38f)
            val left = gap + i * (barW + gap)
            val top = h - barH
            val c1 = when (i % 3) {
                0 -> primary
                1 -> secondary
                else -> accent
            }
            paint.shader = LinearGradient(
                left, top, left, h,
                argb(c1, 160), argb(c1, 22), Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(left, top, left + barW, h + 6f), barW * 0.4f, barW * 0.4f, paint)
        }
        paint.shader = null

        // Ambient beat halo from bottom center
        val haloR = w * (0.36f + beat * 0.14f)
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.9f, haloR,
            argb(accent, (48 + beat * 55).toInt()), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, h * 0.9f, haloR, paint)
        paint.shader = null
    }

    private fun drawStadiumLights(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        beat: Float,
        primary: Int,
        secondary: Int
    ) {
        val sweepL = sin(t * 1.15f) * 0.28f
        val sweepR = cos(t * 0.95f) * 0.28f
        drawSpotlightCone(canvas, w * 0.12f, 0f, w * (0.45f + sweepL), h, primary, (38 + beat * 36).toInt())
        drawSpotlightCone(canvas, w * 0.88f, 0f, w * (0.55f + sweepR), h, secondary, (38 + beat * 36).toInt())

        // Drifting confetti specks
        for (i in 0..15) {
            val seed = i * 47.3f
            val x = ((sin(seed + t * 0.55f) * 0.5f + 0.5f) * w)
            val y = (((t * (0.14f + (i % 4) * 0.05f) + seed * 0.1f) % 1.0f) * h)
            val col = if (i % 2 == 0) primary else secondary
            paint.color = argb(col, 155)
            canvas.drawCircle(x, y, 2.5f + (i % 3) * 1.6f, paint)
        }
    }

    private fun drawSpotlightCone(
        canvas: Canvas,
        originX: Float,
        originY: Float,
        targetX: Float,
        height: Float,
        color: Int,
        alpha: Int
    ) {
        path.reset()
        path.moveTo(originX - 18f, originY)
        path.lineTo(originX + 18f, originY)
        path.lineTo(targetX + height * 0.26f, height)
        path.lineTo(targetX - height * 0.26f, height)
        path.close()
        paint.shader = LinearGradient(
            originX, originY, targetX, height,
            argb(color, alpha), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)
        paint.shader = null
    }

    private fun drawComicSpeedlines(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        beat: Float,
        secondary: Int,
        accent: Int
    ) {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = kotlin.math.hypot(cx, cy) * 1.1f
        val lineCount = 24
        strokePaint.strokeWidth = 2.6f + beat * 2.2f
        for (i in 0 until lineCount) {
            val angle = (i.toFloat() / lineCount) * (2f * PI.toFloat()) + t * 0.35f
            val innerFactor = 0.44f + 0.14f * abs(sin(t * 6f + i * 1.3f))
            val x1 = cx + cos(angle) * maxR * innerFactor
            val y1 = cy + sin(angle) * maxR * innerFactor
            val x2 = cx + cos(angle) * maxR
            val y2 = cy + sin(angle) * maxR
            strokePaint.color = argb(if (i % 3 == 0) accent else secondary, (42 + beat * 50).toInt())
            canvas.drawLine(x1, y1, x2, y2, strokePaint)
        }
    }

    private fun drawCyberRain(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        secondary: Int,
        primary: Int
    ) {
        strokePaint.strokeWidth = 2.4f
        val drops = 22
        for (i in 0 until drops) {
            val x = ((i * 73 % 100) / 100f) * w
            val speed = 0.38f + (i % 5) * 0.11f
            val yHead = ((t * speed + i * 0.17f) % 1.25f - 0.1f) * h
            val len = 24f + (i % 4) * 18f
            val col = if (i % 4 == 0) primary else secondary
            strokePaint.shader = LinearGradient(
                x, yHead - len, x, yHead,
                Color.TRANSPARENT, argb(col, 150), Shader.TileMode.CLAMP
            )
            canvas.drawLine(x, yHead - len, x, yHead, strokePaint)
        }
        strokePaint.shader = null
    }

    private fun drawStarfield(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        beat: Float,
        tiltX: Float,
        primary: Int,
        secondary: Int
    ) {
        val cx = w * 0.5f + tiltX * w * 0.1f
        val cy = h * 0.5f
        for (i in 0 until 28) {
            val angle = i * 2.3999f
            val progress = ((t * (0.28f + (i % 3) * 0.1f) + i * 0.08f) % 1f)
            val dist = progress * progress * kotlin.math.hypot(w, h) * 0.62f
            val sx = cx + cos(angle) * dist
            val sy = cy + sin(angle) * dist
            val r = (1.2f + progress * 4.5f) * (1f + beat * 0.3f)
            val col = when (i % 3) {
                0 -> Color.WHITE
                1 -> secondary
                else -> primary
            }
            paint.color = argb(col, (progress * 210).toInt())
            canvas.drawCircle(sx, sy, r, paint)
        }
    }

    private fun argb(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
