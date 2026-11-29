package com.mono.launcher

import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Tile(
    label: String,
    sub: String,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = LocalMono.current
    GlassPanel(
        modifier = modifier.aspectRatio(0.85f),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick
    ) {
        if (active) Box(Modifier.matchParentSize().background(c.fg.copy(alpha = 0.92f)))
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = if (active) c.bg else c.fg, fontSize = 14.sp, maxLines = 1)
            Text(
                sub,
                color = if (active) c.bg.copy(alpha = 0.7f) else c.dim,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

/** The glass control panel. Swipe down on the home screen to open it. */
@Composable
fun ControlCenter(
    prefs: MonoPrefs,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotes: () -> Unit
) {
    val c = LocalMono.current
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val battery by rememberBattery()
    val (torchState, setTorch) = rememberTorch()
    val torchOn by torchState

    fun tick() {
        if (prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
    ) {
        GlassPanel(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding()
                .padding(16.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            onClick = {}
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("control", color = c.fg, fontSize = 28.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${battery.percent}%" + if (battery.charging) "  charging" else "",
                        color = c.dim,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.height(16.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("Light", if (torchOn) "on" else "off", torchOn, Modifier.weight(1f)) {
                        tick()
                        setTorch(!torchOn)
                    }
                    Tile("Theme", prefs.themeMode.label.lowercase(), false, Modifier.weight(1f)) {
                        tick()
                        val all = ThemeMode.values()
                        prefs.updateTheme(all[(prefs.themeMode.ordinal + 1) % all.size])
                    }
                    Tile("Haptics", if (prefs.haptics) "on" else "off", prefs.haptics, Modifier.weight(1f)) {
                        prefs.updateHaptics(!prefs.haptics)
                        if (!prefs.haptics) Unit else tick()
                    }
                    Tile("Aurora", if (prefs.aurora) "moving" else "still", prefs.aurora, Modifier.weight(1f)) {
                        tick()
                        prefs.updateAurora(!prefs.aurora)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("Focus", if (prefs.focus) "on" else "off", prefs.focus, Modifier.weight(1f)) {
                        tick()
                        prefs.updateFocus(!prefs.focus)
                    }
                    Tile("Tilt", if (prefs.tilt) "on" else "off", prefs.tilt, Modifier.weight(1f)) {
                        tick()
                        prefs.updateTilt(!prefs.tilt)
                    }
                    Tile("Wi-Fi", "panel", false, Modifier.weight(1f)) {
                        tick()
                        val action = if (Build.VERSION.SDK_INT >= 29) {
                            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        } else {
                            Settings.ACTION_WIFI_SETTINGS
                        }
                        startSafe(ctx, Intent(action))
                        onClose()
                    }
                    Tile("Bluetooth", "settings", false, Modifier.weight(1f)) {
                        tick()
                        startSafe(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        onClose()
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("Notes", "scratchpad", false, Modifier.weight(1f)) {
                        tick()
                        onOpenNotes()
                    }
                    Tile("Alarm", "clock", false, Modifier.weight(1f)) {
                        tick()
                        startSafe(ctx, Intent(AlarmClock.ACTION_SHOW_ALARMS))
                        onClose()
                    }
                    Tile("Timer", "clock", false, Modifier.weight(1f)) {
                        tick()
                        startSafe(ctx, Intent(AlarmClock.ACTION_SHOW_TIMERS))
                        onClose()
                    }
                    Tile("Lock", "screen", false, Modifier.weight(1f)) {
                        tick()
                        onClose()
                        if (!LockService.lock()) {
                            Toast.makeText(
                                ctx,
                                "Turn on double-tap to lock in wesh settings",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("GLASS", color = c.dim, fontSize = 12.sp, letterSpacing = 2.sp)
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

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassPill("settings", Modifier.weight(1f)) { onOpenSettings() }
                    GlassPill("close", Modifier.weight(1f)) { onClose() }
                }
            }
        }
    }
}
