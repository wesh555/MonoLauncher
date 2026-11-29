package com.mono.launcher

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared "world" that every glass panel looks through.
 * time: 0..1 loop of the slow animation, tilt: phone tilt -1..1, screen: full screen size in px.
 */
class Backdrop(
    val time: State<Float>,
    val tilt: State<Offset>,
    val screen: MutableState<Size>
)

val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalGlass = staticCompositionLocalOf { 0.6f }

/** Draws soft drifting orbs plus sharp rings and lines (the sharp parts are what the glass blurs). */
fun DrawScope.drawBackdrop(w: Float, h: Float, t: Float, tilt: Offset, fg: Color) {
    val tau = (2.0 * PI).toFloat()

    // soft orbs
    for (i in 0 until 4) {
        val a = t * tau * (1 + i % 2) + i * 1.9f
        val cx = w * (0.5f + 0.40f * cos(a)) + tilt.x * w * 0.10f * (i + 1)
        val cy = h * (0.5f + 0.34f * sin(a + i)) + tilt.y * h * 0.05f * (i + 1)
        val r = w * (0.60f + 0.12f * i)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(fg.copy(alpha = 0.20f - 0.03f * i), Color.Transparent),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }

    // sharp concentric rings, top right
    val ringCenter = Offset(w * 0.80f + tilt.x * w * 0.06f, h * 0.24f + tilt.y * h * 0.03f)
    for (k in 1..10) {
        drawCircle(
            color = fg.copy(alpha = 0.13f),
            radius = w * 0.09f * k,
            center = ringCenter,
            style = Stroke(width = 1.5f)
        )
    }

    // sharp rings, bottom left
    val ringCenter2 = Offset(w * 0.10f - tilt.x * w * 0.04f, h * 0.88f - tilt.y * h * 0.02f)
    for (k in 1..7) {
        drawCircle(
            color = fg.copy(alpha = 0.10f),
            radius = w * 0.11f * k,
            center = ringCenter2,
            style = Stroke(width = 1.5f)
        )
    }

    // diagonal lines
    for (k in 0..6) {
        val x0 = w * (k / 6f) + tilt.x * w * 0.03f
        drawLine(
            color = fg.copy(alpha = 0.07f),
            start = Offset(x0, 0f),
            end = Offset(x0 - w * 0.35f, h),
            strokeWidth = 1.5f
        )
    }
}

@Composable
fun AuroraBackground() {
    val c = LocalMono.current
    val bd = LocalBackdrop.current
    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged {
                if (bd != null) bd.screen.value = Size(it.width.toFloat(), it.height.toFloat())
            }
    ) {
        drawRect(c.bg)
        if (bd != null) {
            drawBackdrop(size.width, size.height, bd.time.value, bd.tilt.value, c.fg)
        }
    }
}

/**
 * Frosted glass: shows a blurred copy of the backdrop (aligned to the screen), a light tint,
 * a top highlight and a bright hairline edge. Blur needs Android 12+, older phones get a plain tint.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalMono.current
    val bd = LocalBackdrop.current
    val glass = LocalGlass.current
    var pos by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier
            .onGloballyPositioned { pos = it.positionInRoot() }
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (bd != null && Build.VERSION.SDK_INT >= 31) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val r = (10f + 34f * glass).dp.toPx()
                        renderEffect = BlurEffect(r, r, TileMode.Clamp)
                        clip = true
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(c.bg)
                    val s = bd.screen.value
                    translate(left = -pos.x, top = -pos.y) {
                        drawBackdrop(s.width, s.height, bd.time.value, bd.tilt.value, c.fg)
                    }
                }
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .background(c.fg.copy(alpha = 0.04f + 0.10f * glass))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(c.fg.copy(alpha = 0.14f), Color.Transparent),
                        endY = 300f
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(c.fg.copy(alpha = 0.55f), c.fg.copy(alpha = 0.06f), c.fg.copy(alpha = 0.30f))
                    ),
                    shape = shape
                )
        )
        content()
    }
}
