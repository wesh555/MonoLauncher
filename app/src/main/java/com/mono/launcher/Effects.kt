package com.mono.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Fades and floats an element in, one after another (index 0, 1, 2...). Replays whenever the screen opens. */
@Composable
fun Modifier.staggerIn(index: Int): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 60L)
        progress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 36.dp.toPx()
    }
}

data class Ripple(val pos: Offset, val start: Long)

class RippleState {
    val items = mutableStateListOf<Ripple>()
    val tick = mutableLongStateOf(0L)

    fun add(p: Offset) {
        items.add(Ripple(p, System.nanoTime()))
    }
}

/** Watches touches (without stealing them) and adds a ripple where the finger lands. */
fun Modifier.rippleTracker(state: RippleState, enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        this.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    if (ev.type == PointerEventType.Press) {
                        ev.changes.firstOrNull()?.let { state.add(it.position) }
                    }
                }
            }
        }
    }

private const val RIPPLE_NANOS = 800_000_000f

@Composable
fun TouchRipples(state: RippleState) {
    val c = LocalMono.current
    LaunchedEffect(state.items.size) {
        while (state.items.isNotEmpty()) {
            withFrameNanos { }
            val limit = System.nanoTime() - RIPPLE_NANOS.toLong()
            state.items.removeAll { it.start < limit }
            state.tick.longValue = System.nanoTime()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val now = state.tick.longValue
        for (r in state.items) {
            val age = ((now - r.start) / RIPPLE_NANOS).coerceIn(0f, 1f)
            val ease = 1f - (1f - age) * (1f - age)
            drawCircle(
                color = c.fg.copy(alpha = 0.45f * (1f - age)),
                radius = 8.dp.toPx() + ease * 150.dp.toPx(),
                center = r.pos,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = c.fg.copy(alpha = 0.12f * (1f - age)),
                radius = ease * 80.dp.toPx(),
                center = r.pos
            )
        }
    }
}
