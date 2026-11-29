package com.mono.launcher

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(prefs: MonoPrefs, onClose: () -> Unit) {
    val c = LocalMono.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> prefs.updateCalendar(granted) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 16.dp)
    ) {
        Text(
            text = "← back",
            color = c.dim,
            fontSize = 16.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onClose() }
                .padding(vertical = 8.dp, horizontal = 4.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text("settings", color = c.fg, fontSize = 40.sp)
        Text("wesh · v5 · liquid glass", color = c.dim, fontSize = 12.sp, letterSpacing = 2.sp)

        // ---- Look ---------------------------------------------------------------------------
        Header("THEME")
        Choice(
            options = ThemeMode.values().toList(),
            selected = prefs.themeMode,
            label = { it.label },
            onSelect = prefs::updateTheme
        )

        Header("YOUR NAME (shown in the greeting)")
        BasicTextField(
            value = prefs.userName,
            onValueChange = { prefs.updateUserName(it.take(20)) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = c.fg, fontSize = 18.sp),
            cursorBrush = SolidColor(c.fg),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, c.fg, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Header("GLASS AND MOTION")
        Choice(
            options = listOf(true, false),
            selected = prefs.aurora,
            label = { if (it) "Moving backdrop" else "Still backdrop" },
            onSelect = prefs::updateAurora
        )
        Spacer(Modifier.height(8.dp))
        Choice(
            options = listOf(true, false),
            selected = prefs.tilt,
            label = { if (it) "Tilt parallax on" else "Tilt parallax off" },
            onSelect = prefs::updateTilt
        )
        Spacer(Modifier.height(8.dp))
        Choice(
            options = listOf(true, false),
            selected = prefs.stats,
            label = { if (it) "Stat rings on" else "Stat rings off" },
            onSelect = prefs::updateStats
        )
        Spacer(Modifier.height(8.dp))
        Choice(
            options = listOf(true, false),
            selected = prefs.haptics,
            label = { if (it) "Haptics on" else "Haptics off" },
            onSelect = prefs::updateHaptics
        )
        Spacer(Modifier.height(8.dp))
        Choice(
            options = listOf(true, false),
            selected = prefs.focus,
            label = { if (it) "Focus mode on (drawer shows pinned apps only)" else "Focus mode off" },
            onSelect = prefs::updateFocus
        )
        Spacer(Modifier.height(8.dp))
        Choice(
            options = listOf(true, false),
            selected = prefs.ripples,
            label = { if (it) "Touch ripples on" else "Touch ripples off" },
            onSelect = prefs::updateRipples
        )
        Spacer(Modifier.height(8.dp))
        Text("Glass strength", color = c.dim, fontSize = 13.sp)
        Slider(
            value = prefs.glass,
            onValueChange = prefs::updateGlass,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = c.fg,
                activeTrackColor = c.fg,
                inactiveTrackColor = c.faint
            )
        )

        Header("FONT")
        Choice(
            options = FontChoice.values().toList(),
            selected = prefs.font,
            label = { it.label },
            fontOf = { it.family },
            onSelect = prefs::updateFont
        )

        Header("APP ICONS")
        Choice(
            options = IconStyle.values().toList(),
            selected = prefs.iconStyle,
            label = { it.label },
            onSelect = prefs::updateIconStyle
        )

        Header("LAYOUT")
        Choice(
            options = LayoutMode.values().toList(),
            selected = prefs.layout,
            label = { it.label },
            onSelect = prefs::updateLayout
        )

        Header("CLOCK STYLE")
        Choice(
            options = ClockStyle.values().toList(),
            selected = prefs.clockStyle,
            label = { it.label },
            onSelect = prefs::updateClockStyle
        )

        Header("CLOCK")
        Choice(
            options = listOf(true, false),
            selected = prefs.use24h,
            label = { if (it) "24 hour" else "12 hour" },
            onSelect = prefs::updateUse24h
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = prefs.clockScale,
            onValueChange = prefs::updateClockScale,
            valueRange = 0.6f..1.4f,
            colors = SliderDefaults.colors(
                thumbColor = c.fg,
                activeTrackColor = c.fg,
                inactiveTrackColor = c.faint
            )
        )

        // ---- Lock screen --------------------------------------------------------------------
        Spacer(Modifier.height(24.dp))
        Text("lock screen", color = c.fg, fontSize = 32.sp)
        Text(
            text = "Sets your lock screen wallpaper. Android draws the clock and notifications on top.",
            color = c.dim,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )

        Header("DESIGN")
        Choice(
            options = LockStyle.values().toList(),
            selected = prefs.lockStyle,
            label = { it.label },
            onSelect = prefs::updateLockStyle
        )

        Header("COLOUR")
        Choice(
            options = listOf(true, false),
            selected = prefs.lockDark,
            label = { if (it) "Black" else "White" },
            onSelect = prefs::updateLockDark
        )

        Header("TEXT (used by Minimal and Word)")
        BasicTextField(
            value = prefs.lockText,
            onValueChange = { prefs.updateLockText(it.take(40)) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = c.fg, fontSize = 18.sp),
            cursorBrush = SolidColor(c.fg),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, c.fg, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Spacer(Modifier.height(16.dp))
        val preview = remember(prefs.lockStyle, prefs.lockDark, prefs.lockText, prefs.font) {
            LockScreenDesigner.render(
                540, 1170, prefs.lockStyle, prefs.lockDark, prefs.lockText, prefs.font.typeface
            )
        }
        Image(
            bitmap = preview.asImageBitmap(),
            contentDescription = "Lock screen preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(380.dp)
                .align(androidx.compose.ui.Alignment.CenterHorizontally)
                .border(1.dp, c.fg, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
        )

        Spacer(Modifier.height(16.dp))
        PillButton("Apply to lock screen", filled = true) {
            scope.launch {
                val dm = ctx.resources.displayMetrics
                val ok = withContext(Dispatchers.IO) {
                    val full = LockScreenDesigner.render(
                        dm.widthPixels, dm.heightPixels,
                        prefs.lockStyle, prefs.lockDark, prefs.lockText, prefs.font.typeface
                    )
                    LockScreenDesigner.applyToLockScreen(ctx, full)
                }
                Toast.makeText(
                    ctx,
                    if (ok) "Lock screen updated" else "Couldn't set the lock screen",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // ---- System -------------------------------------------------------------------------
        Spacer(Modifier.height(32.dp))
        Text("system", color = c.fg, fontSize = 32.sp)
        Spacer(Modifier.height(12.dp))
        Header("WEATHER CITY (home screen)")
        BasicTextField(
            value = prefs.city,
            onValueChange = { prefs.updateCity(it.take(40)) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = c.fg, fontSize = 18.sp),
            cursorBrush = SolidColor(c.fg),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, c.fg, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )
        Header("EXTRAS")
        Choice(
            options = listOf(true, false),
            selected = prefs.calendar,
            label = { if (it) "Next event on home" else "Calendar off" },
            onSelect = { want ->
                if (!want) {
                    prefs.updateCalendar(false)
                } else if (hasCalendarPermission(ctx)) {
                    prefs.updateCalendar(true)
                } else {
                    calendarLauncher.launch(android.Manifest.permission.READ_CALENDAR)
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        Choice(
            options = listOf(true, false),
            selected = prefs.volumePanel,
            label = { if (it) "Glass volume bar on" else "Glass volume bar off" },
            onSelect = prefs::updateVolumePanel
        )
        Spacer(Modifier.height(12.dp))
        PillButton("Allow notification access (music + count)", filled = false) {
            startSafe(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        Text(
            text = "Turn wesh on in that list. It gives wesh the current song with prev / play / next and your notification count. If it is greyed out, do the same \"Allow restricted settings\" step as below.",
            color = c.dim,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Spacer(Modifier.height(12.dp))
        PillButton("Enable double-tap lock + volume bar", filled = false) {
            startSafe(ctx, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        Text(
            text = "Find wesh in the list and switch it on. If Samsung says \"restricted setting\": " +
                "long-press the wesh icon > App info > top-right menu > Allow restricted settings, then try again.",
            color = c.dim,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Hidden apps: ${prefs.hidden.size}. Hide an app by long-pressing it. Hidden apps still show up when you search their name.",
            color = c.dim,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(8.dp))
        PillButton("Unhide all apps", filled = false) { prefs.clearHidden() }
        Spacer(Modifier.height(12.dp))
        PillButton("Set wesh as default launcher", filled = false) {
            runCatching {
                ctx.startActivity(
                    Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun Header(text: String) {
    val c = LocalMono.current
    Spacer(Modifier.height(20.dp))
    Text(text, color = c.dim, fontSize = 12.sp, letterSpacing = 2.sp)
    Spacer(Modifier.height(8.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    fontOf: (T) -> FontFamily? = { null }
) {
    val c = LocalMono.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val shape = RoundedCornerShape(50)
            Text(
                text = label(option),
                color = if (isSelected) c.bg else c.fg,
                fontSize = 15.sp,
                fontFamily = fontOf(option),
                modifier = Modifier
                    .border(1.dp, c.fg, shape)
                    .clip(shape)
                    .background(if (isSelected) c.fg else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun PillButton(text: String, filled: Boolean, onClick: () -> Unit) {
    val c = LocalMono.current
    val shape = RoundedCornerShape(50)
    Text(
        text = text,
        color = if (filled) c.bg else c.fg,
        fontSize = 16.sp,
        modifier = Modifier
            .border(1.dp, c.fg, shape)
            .clip(shape)
            .background(if (filled) c.fg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    )
}
