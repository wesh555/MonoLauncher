package com.mono.launcher

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Draws black & white lock screen designs and sets them as the lock screen wallpaper.
 *
 * Note: Android does not let a launcher replace the lock screen itself. What we CAN do is
 * set the lock screen wallpaper, which is what this does. The system clock/notifications
 * are drawn on top by Android (change their style in system Settings > Lock screen).
 */
object LockScreenDesigner {

    fun render(
        w: Int,
        h: Int,
        style: LockStyle,
        dark: Boolean,
        text: String,
        typeface: Typeface
    ): Bitmap {
        val bg = if (dark) Color.BLACK else Color.WHITE
        val fg = if (dark) Color.WHITE else Color.BLACK

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(bg)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            this.typeface = typeface
        }
        val wf = w.toFloat()
        val hf = h.toFloat()

        when (style) {
            LockStyle.MINIMAL -> drawMinimal(cv, p, wf, hf, text)
            LockStyle.DOTS -> drawDots(cv, p, wf, hf)
            LockStyle.LINES -> drawLines(cv, p, wf, hf, bg)
            LockStyle.RINGS -> drawRings(cv, p, wf, hf)
            LockStyle.WORD -> drawWord(cv, p, wf, hf, text)
        }
        return bmp
    }

    private fun drawMinimal(cv: Canvas, p: Paint, w: Float, h: Float, text: String) {
        p.strokeWidth = w * 0.003f
        cv.drawLine(w * 0.44f, h * 0.70f, w * 0.56f, h * 0.70f, p)
        p.textSize = w * 0.04f
        p.letterSpacing = 0.25f
        p.textAlign = Paint.Align.CENTER
        cv.drawText(text.trim().lowercase(), w / 2f, h * 0.74f, p)
    }

    private fun drawDots(cv: Canvas, p: Paint, w: Float, h: Float) {
        val step = w / 14f
        val cx = w / 2f
        val cy = h * 0.55f
        val maxDist = hypot(cx, cy.coerceAtLeast(h - cy))
        var y = step / 2f
        while (y < h) {
            var x = step / 2f
            while (x < w) {
                val d = hypot(x - cx, y - cy) / maxDist
                val r = step * 0.28f * (1f - d).coerceIn(0.05f, 1f)
                cv.drawCircle(x, y, r, p)
                x += step
            }
            y += step
        }
    }

    private fun drawLines(cv: Canvas, p: Paint, w: Float, h: Float, bg: Int) {
        val rnd = Random(7)
        val lines = 34
        val top = h * 0.30f
        val bottom = h * 0.90f
        val gap = (bottom - top) / lines
        val stroke = Paint(p).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.004f
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bg
            style = Paint.Style.FILL
        }
        val xs = 90
        for (i in 0 until lines) {
            val baseY = top + gap * i
            val path = Path()
            for (s in 0..xs) {
                val t = s / xs.toFloat()
                val x = t * w
                val bump = exp(-((t - 0.5f) * (t - 0.5f)) / 0.02f)
                val amp = gap * 3.2f * bump * rnd.nextFloat()
                val y = baseY - amp
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val area = Path(path).apply {
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            cv.drawPath(area, fill)
            cv.drawPath(path, stroke)
        }
    }

    private fun drawRings(cv: Canvas, p: Paint, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h * 0.62f
        val ring = Paint(p).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.004f
        }
        val count = 10
        for (i in 1..count) {
            ring.alpha = (255 * (1f - i / (count + 1f))).toInt().coerceIn(30, 255)
            cv.drawCircle(cx, cy, w * 0.055f * i, ring)
        }
        cv.drawCircle(cx, cy, w * 0.012f, p)
    }

    private fun drawWord(cv: Canvas, p: Paint, w: Float, h: Float, text: String) {
        val words = text.trim().uppercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("MONO") }
        p.textAlign = Paint.Align.LEFT
        p.textSize = 100f
        val widest = words.maxOf { p.measureText(it) }
        val size = min(100f * (w * 0.84f) / widest, h * 0.12f)
        p.textSize = size
        var y = h * 0.86f - (words.size - 1) * size
        for (word in words) {
            cv.drawText(word, w * 0.08f, y, p)
            y += size
        }
    }

    /** Sets [bmp] as the lock screen wallpaper only. Call from a background thread. */
    fun applyToLockScreen(ctx: Context, bmp: Bitmap): Boolean = runCatching {
        WallpaperManager.getInstance(ctx)
            .setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
        true
    }.getOrDefault(false)
}
