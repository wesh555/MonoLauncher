package com.mono.launcher

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily

enum class ThemeMode(val label: String) {
    BLACK("Black"), WHITE("White"), SYSTEM("Auto"), TIMED("Day/Night")
}

enum class ClockStyle(val label: String) {
    STACK("Stacked"), LINE("One line"), MINI("Mini")
}

enum class IconStyle(val label: String) {
    TEXT("Text only"), SILHOUETTE("Silhouette"), GRAY("Grayscale"), ORIGINAL("Original")
}

enum class LayoutMode(val label: String) {
    LIST("List"), GRID("Grid")
}

enum class LockStyle(val label: String) {
    GLASS("Glass"), LIQUID("Liquid"), ORBIT("Orbit"), HORIZON("Horizon"),
    RINGS("Rings"), DOTS("Dots"), LINES("Lines"), WORD("Word"), MINIMAL("Minimal")
}

/**
 * Fonts available for the whole launcher AND the lock screen wallpaper.
 *
 * To add your own font: drop a .ttf into app/src/main/res/font/ (e.g. my_font.ttf),
 * then add an entry like:
 *   MYFONT("My font", ResourcesCompat.getFont(appContext, R.font.my_font)!!)
 * (You will need to pass a Context in; or use Typeface.createFromAsset with a font in assets/.)
 */
enum class FontChoice(val label: String, val typeface: Typeface) {
    SANS("Sans", Typeface.SANS_SERIF),
    SERIF("Serif", Typeface.SERIF),
    MONO("Mono", Typeface.MONOSPACE),
    THIN("Thin", Typeface.create("sans-serif-thin", Typeface.NORMAL)),
    LIGHT("Light", Typeface.create("sans-serif-light", Typeface.NORMAL)),
    CONDENSED("Condensed", Typeface.create("sans-serif-condensed", Typeface.NORMAL)),
    CURSIVE("Cursive", Typeface.create("cursive", Typeface.NORMAL)),
    CASUAL("Casual", Typeface.create("casual", Typeface.NORMAL));

    val family: FontFamily = FontFamily(typeface)
}

class MonoPrefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("mono_prefs", Context.MODE_PRIVATE)

    private fun <E : Enum<E>> read(key: String, default: E, values: Array<E>): E {
        val saved = sp.getString(key, null)
        return values.firstOrNull { it.name == saved } ?: default
    }

    var themeMode by mutableStateOf(read("theme", ThemeMode.BLACK, ThemeMode.values()))
        private set
    var font by mutableStateOf(read("font", FontChoice.SANS, FontChoice.values()))
        private set
    var iconStyle by mutableStateOf(read("icons", IconStyle.SILHOUETTE, IconStyle.values()))
        private set
    var layout by mutableStateOf(read("layout", LayoutMode.LIST, LayoutMode.values()))
        private set
    var clockScale by mutableStateOf(sp.getFloat("clock", 1f))
        private set
    var use24h by mutableStateOf(sp.getBoolean("h24", true))
        private set

    var lockStyle by mutableStateOf(read("lock_style", LockStyle.GLASS, LockStyle.values()))
        private set
    var lockDark by mutableStateOf(sp.getBoolean("lock_dark", true))
        private set
    var lockText by mutableStateOf(sp.getString("lock_text", "wesh") ?: "wesh")
        private set

    var glass by mutableStateOf(sp.getFloat("glass", 0.6f))
        private set
    var aurora by mutableStateOf(sp.getBoolean("aurora", true))
        private set
    var tilt by mutableStateOf(sp.getBoolean("tilt", true))
        private set
    var haptics by mutableStateOf(sp.getBoolean("haptics", true))
        private set
    var focus by mutableStateOf(sp.getBoolean("focus", false))
        private set
    var stats by mutableStateOf(sp.getBoolean("stats", true))
        private set
    var userName by mutableStateOf(sp.getString("name", "") ?: "")
        private set
    var clockStyle by mutableStateOf(read("clock_style", ClockStyle.STACK, ClockStyle.values()))
        private set
    var notes by mutableStateOf(sp.getString("notes", "") ?: "")
        private set
    var city by mutableStateOf(sp.getString("city", "") ?: "")
        private set
    var calendar by mutableStateOf(sp.getBoolean("calendar", false))
        private set
    // Read by LockService with the same key, so keep the name in sync.
    var volumePanel by mutableStateOf(sp.getBoolean("volume_panel", true))
        private set

    val hidden = mutableStateListOf<String>()

    /** Most recently launched apps, newest first. */
    val recent = mutableStateListOf<String>()

    var ripples by mutableStateOf(sp.getBoolean("ripples", true))
        private set

    val pinned = mutableStateListOf<String>()

    init {
        sp.getString("pinned", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.let { pinned.addAll(it) }
        sp.getString("hidden", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.let { hidden.addAll(it) }
        sp.getString("recent", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.let { recent.addAll(it) }
    }

    private fun save(key: String, e: Enum<*>) = sp.edit().putString(key, e.name).apply()

    fun updateTheme(v: ThemeMode) { themeMode = v; save("theme", v) }
    fun updateFont(v: FontChoice) { font = v; save("font", v) }
    fun updateIconStyle(v: IconStyle) { iconStyle = v; save("icons", v) }
    fun updateLayout(v: LayoutMode) { layout = v; save("layout", v) }
    fun updateClockScale(v: Float) { clockScale = v; sp.edit().putFloat("clock", v).apply() }
    fun updateUse24h(v: Boolean) { use24h = v; sp.edit().putBoolean("h24", v).apply() }

    fun updateLockStyle(v: LockStyle) { lockStyle = v; save("lock_style", v) }
    fun updateLockDark(v: Boolean) { lockDark = v; sp.edit().putBoolean("lock_dark", v).apply() }
    fun updateLockText(v: String) { lockText = v; sp.edit().putString("lock_text", v).apply() }

    fun updateGlass(v: Float) { glass = v; sp.edit().putFloat("glass", v).apply() }
    fun updateAurora(v: Boolean) { aurora = v; sp.edit().putBoolean("aurora", v).apply() }
    fun updateTilt(v: Boolean) { tilt = v; sp.edit().putBoolean("tilt", v).apply() }
    fun updateHaptics(v: Boolean) { haptics = v; sp.edit().putBoolean("haptics", v).apply() }
    fun updateFocus(v: Boolean) { focus = v; sp.edit().putBoolean("focus", v).apply() }
    fun updateStats(v: Boolean) { stats = v; sp.edit().putBoolean("stats", v).apply() }
    fun updateUserName(v: String) { userName = v; sp.edit().putString("name", v).apply() }
    fun updateClockStyle(v: ClockStyle) { clockStyle = v; save("clock_style", v) }
    fun updateNotes(v: String) { notes = v; sp.edit().putString("notes", v).apply() }
    fun updateCity(v: String) { city = v; sp.edit().putString("city", v).apply() }
    fun updateCalendar(v: Boolean) { calendar = v; sp.edit().putBoolean("calendar", v).apply() }
    fun updateVolumePanel(v: Boolean) { volumePanel = v; sp.edit().putBoolean("volume_panel", v).apply() }

    fun toggleHidden(pkg: String) {
        if (pkg in hidden) hidden.remove(pkg) else hidden.add(pkg)
        sp.edit().putString("hidden", hidden.joinToString(",")).apply()
    }

    fun updateRipples(v: Boolean) { ripples = v; sp.edit().putBoolean("ripples", v).apply() }

    fun recordLaunch(pkg: String) {
        recent.remove(pkg)
        recent.add(0, pkg)
        while (recent.size > 6) recent.removeAt(recent.size - 1)
        sp.edit().putString("recent", recent.joinToString(",")).apply()
    }

    fun clearHidden() {
        hidden.clear()
        sp.edit().putString("hidden", "").apply()
    }

    /** Returns false if the home screen is already full. */
    fun togglePin(pkg: String): Boolean {
        if (pkg in pinned) {
            pinned.remove(pkg)
        } else {
            if (pinned.size >= MAX_PINNED) return false
            pinned.add(pkg)
        }
        sp.edit().putString("pinned", pinned.joinToString(",")).apply()
        return true
    }

    companion object {
        const val MAX_PINNED = 8
    }
}
