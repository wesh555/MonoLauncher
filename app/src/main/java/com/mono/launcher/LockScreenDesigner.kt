package com.mono.launcher

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Draws black & white lock screen art and sets it as the lock screen wallpaper.
 *
 * Android does not let a launcher replace the lock screen itself. What we CAN do is set the lock
 * screen wallpaper, which is what this does. The system clock and notifications are drawn on top
 * by Android (change their style in system Settings > Lock screen). Every design keeps the top
 * third calm so the clock stays readable.
 */
object LockScreenDesigner {

    private class Scene(
        val cv: Canvas,
        val w: Float,
        val h: Float,
        val fg: Int,
        val bg: Int,
        val face: Typeface,
        val text: String
    )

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
        val s = Scene(cv, w.toFloat(), h.toFloat(), fg, bg, typeface, text)

        when (style) {
            LockStyle.GLASS -> s.drawGlass()
            LockStyle.LIQUID -> s.drawLiquid()
            LockStyle.ORBIT -> s.drawOrbit()
            LockStyle.HORIZON -> s.drawHorizon()
            LockStyle.MINIMAL -> s.drawMinimal()
            LockStyle.DOTS -> s.drawDots()
            LockStyle.LINES -> s.drawLines()
            LockStyle.RINGS -> s.drawRings()
            LockStyle.WORD -> s.drawWord()
        }
        s.vignette()
        s.grain()
        return bmp
    }

    // ---------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------

    private fun a(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun glow(radius: Float) =
        BlurMaskFilter(radius.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)

    private fun paint(color: Int, stroke: Float = 0f, blur: Float = 0f): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            if (stroke > 0f) {
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
            if (blur > 0f) maskFilter = glow(blur)
        }

    private fun Scene.blob(cx: Float, cy: Float, r: Float, alpha: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            cx, cy, r,
            intArrayOf(a(fg, alpha), a(fg, 0)),
            null,
            Shader.TileMode.CLAMP
        )
        cv.drawCircle(cx, cy, r, p)
    }

    private fun Scene.rings(cx: Float, cy: Float, step: Float, count: Int, alpha: Int, blur: Float = 0f) {
        val p = paint(a(fg, alpha), w * 0.003f, blur)
        for (k in 1..count) cv.drawCircle(cx, cy, step * k, p)
    }

    private fun Scene.fitText(p: Paint, text: String, maxWidth: Float, start: Float) {
        p.textSize = start
        val width = p.measureText(text)
        if (width > maxWidth) p.textSize = start * maxWidth / width
    }

    private fun Scene.vignette() {
        val p = Paint()
        p.shader = RadialGradient(
            w / 2f, h * 0.5f, hypot(w / 2f, h / 2f),
            intArrayOf(a(bg, 0), a(bg, 0), a(bg, 170)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        cv.drawRect(0f, 0f, w, h, p)
    }

    /** Fine film grain: it is what makes a flat render look expensive. */
    private fun Scene.grain() {
        val count = (w * h / 60f).toInt().coerceIn(8_000, 60_000)
        val rnd = Random(3)
        val pts = FloatArray(count * 2)
        for (i in 0 until count) {
            pts[i * 2] = rnd.nextFloat() * w
            pts[i * 2 + 1] = rnd.nextFloat() * h
        }
        val p = Paint().apply {
            color = a(fg, 20)
            strokeWidth = 1.6f
        }
        cv.drawPoints(pts, p)
    }

    // ---------------------------------------------------------------------------------------
    // GLASS: bright light, floating liquid bubbles, a frosted slab with your words
    // ---------------------------------------------------------------------------------------

    private fun Scene.bubble(cx: Float, cy: Float, r: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = RadialGradient(
            cx, cy, r,
            intArrayOf(a(fg, 8), a(fg, 35), a(fg, 120)),
            floatArrayOf(0f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        cv.drawCircle(cx, cy, r, fill)
        cv.drawCircle(cx, cy, r, paint(a(fg, 210), r * 0.05f))
        // caustic crescent at the bottom
        val arc = paint(a(fg, 90), r * 0.06f)
        cv.drawArc(
            RectF(cx - r * 0.72f, cy - r * 0.72f, cx + r * 0.72f, cy + r * 0.72f),
            30f, 110f, false, arc
        )
        // specular highlight top-left
        val hx = cx - r * 0.35f
        val hy = cy - r * 0.45f
        cv.save()
        cv.rotate(-35f, hx, hy)
        cv.drawOval(
            RectF(hx - r * 0.30f, hy - r * 0.11f, hx + r * 0.30f, hy + r * 0.11f),
            paint(a(fg, 235), 0f, r * 0.08f)
        )
        cv.restore()
    }

    private fun Scene.drawGlass() {
        blob(w * 0.20f, h * 0.30f, w * 0.75f, 120)
        blob(w * 0.85f, h * 0.55f, w * 0.85f, 90)
        blob(w * 0.35f, h * 0.88f, w * 0.70f, 110)
        blob(w * 0.70f, h * 0.12f, w * 0.50f, 60)

        val slab = RectF(w * 0.08f, h * 0.58f, w * 0.92f, h * 0.58f + h * 0.17f)
        val radius = w * 0.09f
        val path = Path().apply { addRoundRect(slab, radius, radius, Path.Direction.CW) }

        // sharp rings outside the slab ...
        cv.save()
        cv.clipOutPath(path)
        rings(w * 0.78f, h * 0.30f, w * 0.085f, 11, 120)
        rings(w * 0.12f, h * 0.80f, w * 0.10f, 8, 90)
        cv.restore()

        // ... and the same rings blurred inside it, which is what frosted glass does
        cv.save()
        cv.clipPath(path)
        rings(w * 0.78f, h * 0.30f, w * 0.085f, 11, 120, w * 0.02f)
        rings(w * 0.12f, h * 0.80f, w * 0.10f, 8, 90, w * 0.02f)
        cv.drawPath(path, paint(a(bg, 80)).apply { style = Paint.Style.FILL })
        val shine = Paint()
        shine.shader = LinearGradient(
            0f, slab.top, 0f, slab.bottom,
            a(fg, 70), a(fg, 0), Shader.TileMode.CLAMP
        )
        cv.drawRect(slab, shine)
        cv.restore()

        // rim light
        val rim = Paint(Paint.ANTI_ALIAS_FLAG)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = w * 0.004f
        rim.shader = LinearGradient(
            slab.left, slab.top, slab.right, slab.bottom,
            intArrayOf(a(fg, 240), a(fg, 30), a(fg, 170)),
            null,
            Shader.TileMode.CLAMP
        )
        cv.drawPath(path, rim)
        val inner = Path().apply {
            val r2 = RectF(slab.left + w * 0.012f, slab.top + w * 0.012f, slab.right - w * 0.012f, slab.bottom - w * 0.012f)
            addRoundRect(r2, radius * 0.85f, radius * 0.85f, Path.Direction.CW)
        }
        cv.drawPath(inner, paint(a(fg, 28), w * 0.002f))

        // words
        val label = text.trim().ifEmpty { "wesh" }
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            typeface = face
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        fitText(tp, label, slab.width() * 0.78f, w * 0.085f)
        cv.drawText(label, slab.centerX(), slab.centerY() + tp.textSize * 0.34f, tp)

        // liquid bubbles
        bubble(w * 0.80f, h * 0.50f, w * 0.070f)
        bubble(w * 0.16f, h * 0.51f, w * 0.035f)
        bubble(w * 0.62f, h * 0.81f, w * 0.050f)
        bubble(w * 0.30f, h * 0.92f, w * 0.028f)
    }

    // ---------------------------------------------------------------------------------------
    // LIQUID: a silk surface of glowing wave lines
    // ---------------------------------------------------------------------------------------

    private fun Scene.drawLiquid() {
        blob(w * 0.5f, h * 0.70f, w * 0.95f, 80)
        val lines = 44
        val sharp = paint(fg, w * 0.0022f)
        val soft = paint(fg, w * 0.008f, w * 0.012f)
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until lines) {
            val t = i / (lines - 1f)
            val baseY = h * (0.44f + 0.38f * t)
            val path = Path()
            val steps = 80
            for (s in 0..steps) {
                val u = s / steps.toFloat()
                val env = sin(PI.toFloat() * u).pow(1.3f)
                val y = baseY +
                    env * h * (0.085f * sin(u * twoPi * 1.6f + i * 0.17f) -
                        0.04f * cos(u * twoPi * 0.8f + i * 0.09f)) -
                    env * h * 0.10f * (1f - t)
                val x = u * w
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val alpha = (30 + 200 * (1f - abs(t - 0.45f) * 1.7f)).toInt()
            sharp.color = a(fg, alpha)
            cv.drawPath(path, sharp)
            if (i % 5 == 0) {
                soft.color = a(fg, alpha / 2)
                cv.drawPath(path, soft)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // ORBIT: a pearl with tilted rings and glowing planets
    // ---------------------------------------------------------------------------------------

    private fun Scene.drawOrbit() {
        val cx = w / 2f
        val cy = h * 0.62f
        blob(cx, cy, w * 0.78f, 95)

        val tilts = floatArrayOf(-24f, 18f, 62f, -58f)
        val radii = floatArrayOf(0.20f, 0.30f, 0.40f, 0.48f)
        val ringPaint = paint(fg, w * 0.0028f)
        for (i in 0 until 4) {
            cv.save()
            cv.rotate(tilts[i], cx, cy)
            val rx = w * radii[i]
            val ry = rx * 0.34f
            ringPaint.color = a(fg, 190 - i * 35)
            cv.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), ringPaint)
            val ang = i * 1.9f + 0.6f
            val px = cx + rx * cos(ang)
            val py = cy + ry * sin(ang)
            cv.drawCircle(px, py, w * 0.016f, paint(a(fg, 220), 0f, w * 0.014f))
            cv.drawCircle(px, py, w * 0.007f, paint(fg))
            cv.restore()
        }

        val r = w * 0.11f
        val pearl = Paint(Paint.ANTI_ALIAS_FLAG)
        pearl.shader = RadialGradient(
            cx - r * 0.35f, cy - r * 0.40f, r * 1.5f,
            intArrayOf(fg, ColorUtils.blendARGB(fg, bg, 0.70f), bg),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        cv.drawCircle(cx, cy, r, pearl)
        cv.drawCircle(cx, cy, r, paint(a(fg, 130), w * 0.0025f))
    }

    // ---------------------------------------------------------------------------------------
    // HORIZON: a slit sun over a glowing grid
    // ---------------------------------------------------------------------------------------

    private fun Scene.drawHorizon() {
        val horizon = h * 0.66f
        val cx = w / 2f

        val rnd = Random(11)
        val star = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(70) {
            star.color = a(fg, 60 + rnd.nextInt(150))
            cv.drawCircle(rnd.nextFloat() * w, h * 0.30f + rnd.nextFloat() * (horizon - h * 0.34f), 1f + rnd.nextFloat() * 2.2f, star)
        }

        val sunR = w * 0.30f
        val sunCy = horizon - sunR * 0.55f
        blob(cx, sunCy, sunR * 2.2f, 85)

        cv.save()
        cv.clipRect(0f, 0f, w, horizon)
        val sun = Paint(Paint.ANTI_ALIAS_FLAG)
        sun.shader = LinearGradient(
            0f, sunCy - sunR, 0f, sunCy + sunR,
            a(fg, 255), a(fg, 40), Shader.TileMode.CLAMP
        )
        cv.drawCircle(cx, sunCy, sunR, sun)
        val slit = paint(bg).apply { style = Paint.Style.FILL }
        for (k in 0..5) {
            val t = k / 5f
            val y = sunCy + sunR * (0.12f + 0.80f * t)
            val th = sunR * (0.02f + 0.075f * t)
            cv.drawRect(cx - sunR, y, cx + sunR, y + th, slit)
        }
        cv.restore()

        // ground
        val ground = Paint()
        ground.shader = LinearGradient(
            0f, horizon, 0f, h,
            a(fg, 40), a(bg, 0), Shader.TileMode.CLAMP
        )
        cv.drawRect(0f, horizon, w, h, ground)

        val sharp = paint(a(fg, 160), w * 0.0025f)
        val soft = paint(a(fg, 70), w * 0.008f, w * 0.01f)
        val n = 9
        for (j in 0..n) {
            val t = j / n.toFloat()
            val y = horizon + (h - horizon) * t * t
            cv.drawLine(0f, y, w, y, soft)
            cv.drawLine(0f, y, w, y, sharp)
        }
        for (k in -14..14) {
            val x0 = cx + k * w * 0.025f
            val x1 = cx + k * w * 0.34f
            cv.drawLine(x0, horizon, x1, h, soft)
            cv.drawLine(x0, horizon, x1, h, sharp)
        }
        cv.drawLine(0f, horizon, w, horizon, paint(a(fg, 255), w * 0.004f, w * 0.006f))
    }

    // ---------------------------------------------------------------------------------------
    // The simpler designs
    // ---------------------------------------------------------------------------------------

    private fun Scene.drawMinimal() {
        blob(w * 0.5f, h * 0.72f, w * 0.7f, 50)
        val p = paint(fg, w * 0.003f)
        cv.drawLine(w * 0.44f, h * 0.70f, w * 0.56f, h * 0.70f, p)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            typeface = face
            textSize = w * 0.04f
            letterSpacing = 0.25f
            textAlign = Paint.Align.CENTER
        }
        cv.drawText(text.trim().lowercase(), w / 2f, h * 0.74f, tp)
    }

    private fun Scene.drawDots() {
        val p = paint(fg)
        p.style = Paint.Style.FILL
        val step = w / 18f
        val cx = w / 2f
        val cy = h * 0.58f
        val maxDist = hypot(cx, cy.coerceAtLeast(h - cy))
        var y = step / 2f
        while (y < h) {
            var x = step / 2f
            while (x < w) {
                val d = hypot(x - cx, y - cy) / maxDist
                val r = step * 0.40f * (1f - d).pow(1.4f).coerceIn(0.03f, 1f)
                cv.drawCircle(x, y, r, p)
                x += step
            }
            y += step
        }
    }

    private fun Scene.drawLines() {
        val rnd = Random(7)
        val lines = 34
        val top = h * 0.30f
        val bottom = h * 0.90f
        val gap = (bottom - top) / lines
        val stroke = paint(fg, w * 0.004f)
        val fill = paint(bg).apply { style = Paint.Style.FILL }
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

    private fun Scene.drawRings() {
        val cx = w / 2f
        val cy = h * 0.62f
        blob(cx, cy, w * 0.7f, 80)
        val count = 12
        for (i in 1..count) {
            val alpha = (255 * (1f - i / (count + 1f))).toInt().coerceIn(30, 255)
            cv.drawCircle(cx, cy, w * 0.05f * i, paint(a(fg, alpha / 3), w * 0.012f, w * 0.01f))
            cv.drawCircle(cx, cy, w * 0.05f * i, paint(a(fg, alpha), w * 0.003f))
        }
        cv.drawCircle(cx, cy, w * 0.014f, paint(fg))
    }

    private fun Scene.drawWord() {
        val words = text.trim().uppercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("WESH") }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            typeface = face
            textAlign = Paint.Align.LEFT
            textSize = 100f
        }
        val widest = words.maxOf { p.measureText(it) }
        val size = min(100f * (w * 0.84f) / widest, h * 0.12f)
        p.textSize = size
        val glowP = Paint(p).apply {
            color = a(fg, 120)
            maskFilter = glow(size * 0.18f)
        }
        var y = h * 0.86f - (words.size - 1) * size
        for (word in words) {
            cv.drawText(word, w * 0.08f, y, glowP)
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
