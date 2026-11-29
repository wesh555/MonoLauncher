package com.mono.launcher

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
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

/**
 * Bright drifting light blobs, big glass discs with glowing rims, sharp rings and light beams.
 * Everything is bright and sharp on purpose: the glass panels blur it, so you SEE the glass.
 */
fun DrawScope.drawBackdrop(w: Float, h: Float, t: Float, tilt: Offset, fg: Color) {
    val tau = (2.0 * PI).toFloat()

    // 1. big bright light blobs
    for (i in 0 until 5) {
        val a = t * tau * (1 + i % 2) + i * 1.7f
        val cx = w * (0.5f + 0.42f * cos(a)) + tilt.x * w * 0.12f * (i + 1)
        val cy = h * (0.5f + 0.36f * sin(a + i)) + tilt.y * h * 0.06f * (i + 1)
        val r = w * (0.55f + 0.14f * i)
        val alpha = (0.42f - 0.05f * i).coerceAtLeast(0.12f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(fg.copy(alpha = alpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }

    // 2. three big glass discs on different depth layers
    for (i in 0 until 3) {
        val a = t * tau * (1 + i) + i * 2.3f
        val cx = w * (0.25f + 0.25f * i + 0.10f * cos(a)) + tilt.x * w * (0.08f + 0.06f * i)
        val cy = h * (0.30f + 0.22f * i + 0.06f * sin(a)) + tilt.y * h * (0.04f + 0.03f * i)
        val r = w * (0.30f + 0.08f * i)
        drawCircle(color = fg.copy(alpha = 0.07f), radius = r, center = Offset(cx, cy))
        drawCircle(
            color = fg.copy(alpha = 0.55f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )
        drawCircle(
            color = fg.copy(alpha = 0.22f),
            radius = r * 0.82f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f)
        )
    }

    // 3. sharp rings
    val ringCenter = Offset(w * 0.80f + tilt.x * w * 0.06f, h * 0.24f + tilt.y * h * 0.03f)
    for (k in 1..10) {
        drawCircle(
            color = fg.copy(alpha = 0.26f),
            radius = w * 0.09f * k,
            center = ringCenter,
            style = Stroke(width = 1.6f)
        )
    }
    val ringCenter2 = Offset(w * 0.10f - tilt.x * w * 0.04f, h * 0.88f - tilt.y * h * 0.02f)
    for (k in 1..7) {
        drawCircle(
            color = fg.copy(alpha = 0.22f),
            radius = w * 0.11f * k,
            center = ringCenter2,
            style = Stroke(width = 1.6f)
        )
    }

    // 4. diagonal light beams
    for (k in 0..6) {
        val x0 = w * (k / 6f) + tilt.x * w * 0.03f
        drawLine(
            color = fg.copy(alpha = 0.16f),
            start = Offset(x0, 0f),
            end = Offset(x0 - w * 0.35f, h),
            strokeWidth = 1.6f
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
 * Liquid glass panel:
 *  - a blurred copy of the backdrop (real frosted look on Android 12+)
 *  - a smoked tint so the pane reads against the bright backdrop
 *  - a top highlight and a light sweep that glides across every few seconds
 *  - a bright rim with a thin inner line
 *  - it squishes slightly and flashes when pressed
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "press"
    )

    Box(
        modifier
            .graphicsLayer {
                val s = 1f - 0.04f * press
                scaleX = s
                scaleY = s
            }
            .onGloballyPositioned { pos = it.positionInRoot() }
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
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

        // smoked tint
        Box(
            Modifier
                .matchParentSize()
                .background(c.bg.copy(alpha = 0.22f + 0.18f * glass))
        )

        // highlight + sweeping light + press flash
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(c.fg.copy(alpha = 0.22f), Color.Transparent),
                    endY = size.height * 0.6f
                )
            )
            val t = bd?.time?.value ?: 0f
            val sweep = (t * 6f) % 1f
            val x = -size.width * 0.5f + sweep * size.width * 2f
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color.Transparent, c.fg.copy(alpha = 0.16f), Color.Transparent),
                    start = Offset(x, 0f),
                    end = Offset(x + size.width * 0.5f, size.height * 0.6f)
                )
            )
            if (press > 0f) drawRect(c.fg.copy(alpha = 0.12f * press))
        }

        // rim light
        Box(
            Modifier
                .matchParentSize()
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(c.fg.copy(alpha = 0.9f), c.fg.copy(alpha = 0.08f), c.fg.copy(alpha = 0.55f))
                    ),
                    shape = shape
                )
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(3.dp)
                .border(0.8.dp, c.fg.copy(alpha = 0.10f), shape)
        )
        content()
    }
}
