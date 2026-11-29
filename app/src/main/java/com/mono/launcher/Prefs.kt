package com.mono.launcher

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily

enum class ThemeMode(val label: String) {
    BLACK("Black"), WHITE("White"), SYSTEM("Auto")
}

enum class IconStyle(val label: String) {
    TEXT("Text only"), SILHOUETTE("Silhouette"), GRAY("Grayscale"), ORIGINAL("Original")
}

enum class LayoutMode(val label: String) {
    LIST("List"), GRID("Grid")
}

enum class LockStyle(val label: String) {
    MINIMAL("Minimal"), DOTS("Dots"), LINES("Lines"), RINGS("Rings"), WORD("Word")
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

    var lockStyle by mutableStateOf(read("lock_style", LockStyle.WORD, LockStyle.values()))
        private set
    var lockDark by mutableStateOf(sp.getBoolean("lock_dark", true))
        private set
    var lockText by mutableStateOf(sp.getString("lock_text", "stay present") ?: "stay present")
        private set

    val pinned = mutableStateListOf<String>()

    init {
        sp.getString("pinned", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.let { pinned.addAll(it) }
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
