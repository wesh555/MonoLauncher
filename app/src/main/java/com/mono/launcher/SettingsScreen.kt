package com.mono.launcher

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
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

        // ---- Look ---------------------------------------------------------------------------
        Header("THEME")
        Choice(
            options = ThemeMode.values().toList(),
            selected = prefs.themeMode,
            label = { it.label },
            onSelect = prefs::updateTheme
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
        PillButton("Set Mono as default launcher", filled = false) {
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
