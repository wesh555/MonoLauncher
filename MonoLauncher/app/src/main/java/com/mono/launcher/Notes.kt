package com.mono.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A glass scratchpad. Swipe right on the home screen to open it. Saves as you type. */
@Composable
fun NotesScreen(prefs: MonoPrefs, onClose: () -> Unit) {
    val c = LocalMono.current
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 22.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("notes", color = c.fg, fontSize = 36.sp)
            Spacer(Modifier.weight(1f))
            Text(
                text = "done",
                color = c.dim,
                fontSize = 16.sp,
                modifier = Modifier
                    .clickable { onClose() }
                    .padding(8.dp)
            )
        }
        GlassPanel(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp)
        ) {
            BasicTextField(
                value = prefs.notes,
                onValueChange = prefs::updateNotes,
                textStyle = LocalTextStyle.current.copy(color = c.fg, fontSize = 18.sp, lineHeight = 26.sp),
                cursorBrush = SolidColor(c.fg),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                decorationBox = { inner ->
                    Box {
                        if (prefs.notes.isEmpty()) {
                            Text("write anything...", color = c.dim, fontSize = 18.sp)
                        }
                        inner()
                    }
                }
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}
