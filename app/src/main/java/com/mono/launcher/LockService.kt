package com.mono.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import java.time.LocalTime
import kotlin.math.roundToInt

/**
 * Mono's helper service (one accessibility switch gives you both features):
 *  - locks the screen when you double-tap the home screen
 *  - replaces the volume popup with Mono's own glass volume bar
 * It never reads your screen: see res/xml/lock_service.xml.
 */
class LockService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var overlay: VolumeView? = null
    private val hideRunnable = Runnable { dismissOverlay() }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        removeOverlayNow()
        return super.onUnbind(intent)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN) return false
        val prefs = getSharedPreferences("mono_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("volume_panel", true)) return false
        return try {
            if (event.action == KeyEvent.ACTION_DOWN) {
                adjust(code == KeyEvent.KEYCODE_VOLUME_UP, prefs)
            }
            true // we handled both key down and key up, so the system popup stays away
        } catch (e: Exception) {
            false
        }
    }

    private fun adjust(up: Boolean, prefs: SharedPreferences) {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val inCall = am.mode == AudioManager.MODE_IN_CALL ||
            am.mode == AudioManager.MODE_IN_COMMUNICATION
        val stream = if (inCall) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
        am.adjustStreamVolume(
            stream,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            0
        )
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val cur = am.getStreamVolume(stream)
        showOverlay(cur / max.toFloat(), if (inCall) "call" else "media", prefs)
    }

    private fun isDark(p: SharedPreferences): Boolean = when (p.getString("theme", "BLACK")) {
        "WHITE" -> false
        "SYSTEM" ->
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        "TIMED" -> LocalTime.now().hour.let { it < 6 || it >= 18 }
        else -> true
    }

    private fun showOverlay(level: Float, label: String, prefs: SharedPreferences) {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density
        var v = overlay
        if (v == null) {
            val face = FontChoice.values()
                .firstOrNull { it.name == prefs.getString("font", "SANS") }
                ?.typeface ?: Typeface.DEFAULT
            v = VolumeView(this, isDark(prefs), face)
            val lp = WindowManager.LayoutParams(
                (58 * d).toInt(),
                (230 * d).toInt(),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.END or Gravity.CENTER_VERTICAL
            lp.x = (14 * d).toInt()
            if (Build.VERSION.SDK_INT >= 31) {
                lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                lp.blurBehindRadius = (30 * d).toInt()
            }
            v.alpha = 0f
            v.translationX = 36 * d
            v.scaleX = 0.9f
            v.scaleY = 0.9f
            wm.addView(v, lp)
            overlay = v
        }
        v.animate().cancel()
        v.animate()
            .alpha(1f)
            .translationX(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(180)
            .start()
        v.set(level, label)
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 1400)
    }

    private fun dismissOverlay() {
        val v = overlay ?: return
        val d = resources.displayMetrics.density
        v.animate()
            .alpha(0f)
            .translationX(36 * d)
            .scaleX(0.9f)
            .scaleY(0.9f)
            .setDuration(220)
            .withEndAction { removeOverlayNow() }
            .start()
    }

    private fun removeOverlayNow() {
        handler.removeCallbacks(hideRunnable)
        val v = overlay ?: return
        overlay = null
        try {
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v)
        } catch (e: Exception) {
            // already gone
        }
    }

    companion object {
        @Volatile
        var instance: LockService? = null

        /** Returns false if the service is not switched on yet. */
        fun lock(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
    }
}

/** The volume bar: a frosted capsule with a thin level line. */
class VolumeView(
    ctx: Context,
    private val dark: Boolean,
    face: Typeface
) : View(ctx) {

    private var level = 0f
    private var label = ""
    private val d = resources.displayMetrics.density
    private val fg = if (dark) Color.WHITE else Color.BLACK
    private val bg = if (dark) Color.BLACK else Color.WHITE

    private fun tint(base: Int, alpha: Int): Int = (base and 0x00FFFFFF) or (alpha shl 24)

    private val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint(bg, 120) }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * d
        color = tint(fg, 130)
    }
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint(fg, 55) }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fg
        typeface = face
        textAlign = Paint.Align.CENTER
        textSize = 13 * d
    }

    fun set(newLevel: Float, newLabel: String) {
        level = newLevel.coerceIn(0f, 1f)
        label = newLabel
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w / 2f
        canvas.drawRoundRect(0f, 0f, w, h, r, r, panel)
        val inset = 0.6f * d
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, r, r, edge)

        text.textSize = 14 * d
        canvas.drawText((level * 100).roundToInt().toString(), w / 2f, 34 * d, text)

        val tw = 4f * d
        val top = 52 * d
        val bottom = h - 40 * d
        canvas.drawRoundRect(w / 2f - tw / 2f, top, w / 2f + tw / 2f, bottom, tw / 2f, tw / 2f, track)
        val fh = (bottom - top) * level
        if (fh > 0f) {
            canvas.drawRoundRect(w / 2f - tw / 2f, bottom - fh, w / 2f + tw / 2f, bottom, tw / 2f, tw / 2f, fill)
        }
        canvas.drawCircle(w / 2f, bottom - fh, 6f * d, fill)

        text.textSize = 10 * d
        canvas.drawText(label, w / 2f, h - 16 * d, text)
    }
}
