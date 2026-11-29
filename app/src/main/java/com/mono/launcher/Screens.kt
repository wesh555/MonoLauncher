package com.mono.launcher

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// ---------------------------------------------------------------------------------------------
// Icons and app entries
// ---------------------------------------------------------------------------------------------

@Composable
fun AppIcon(app: AppEntry, style: IconStyle, size: Dp) {
    val c = LocalMono.current
    val (bitmap, filter) = when (style) {
        IconStyle.SILHOUETTE ->
            if (app.glyph != null) app.glyph to ColorFilter.tint(c.fg, BlendMode.SrcIn)
            else app.icon to ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        IconStyle.GRAY ->
            app.icon to ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        else -> app.icon to null
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            colorFilter = filter,
            modifier = Modifier.size(size)
        )
    } else {
        Spacer(Modifier.size(size))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppEntry,
    prefs: MonoPrefs,
    big: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val c = LocalMono.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = if (big) 9.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefs.iconStyle != IconStyle.TEXT) {
            AppIcon(app, prefs.iconStyle, if (big) 34.dp else 30.dp)
            Spacer(Modifier.width(16.dp))
        }
        Text(
            text = app.label,
            color = c.fg,
            fontSize = if (big) 22.sp else 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppCell(
    app: AppEntry,
    prefs: MonoPrefs,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val c = LocalMono.current
    Column(
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val textOnly = prefs.iconStyle == IconStyle.TEXT
        if (!textOnly) {
            AppIcon(app, prefs.iconStyle, 48.dp)
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = app.label,
            color = c.fg,
            fontSize = if (textOnly) 15.sp else 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Small glass pieces
// ---------------------------------------------------------------------------------------------

@Composable
fun GlassPill(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalMono.current
    GlassPanel(modifier = modifier, shape = RoundedCornerShape(50), onClick = onClick) {
        Text(
            text = text,
            color = c.fg,
            fontSize = 15.sp,
            letterSpacing = 1.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 14.dp, vertical = 15.dp)
        )
    }
}

/** A thin progress ring with a value in the middle and a label underneath. */
@Composable
fun Ring(progress: Float, label: String, value: String, diameter: Dp = 72.dp) {
    val c = LocalMono.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 4.dp.toPx()
                val topLeft = Offset(sw / 2f, sw / 2f)
                val arcSize = Size(this.size.width - sw, this.size.height - sw)
                drawArc(
                    color = c.faint,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = sw)
                )
                drawArc(
                    color = c.fg,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
            Text(value, color = c.fg, fontSize = 15.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = c.dim, fontSize = 11.sp, letterSpacing = 2.sp)
    }
}

// ---------------------------------------------------------------------------------------------
// Home
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    apps: List<AppEntry>,
    prefs: MonoPrefs,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenNotes: () -> Unit,
    onAppMenu: (AppEntry) -> Unit
) {
    val c = LocalMono.current
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val battery by rememberBattery()

    // Weather, next calendar event, music session and notification count (each hides itself if unused).
    LaunchedEffect(prefs.city) {
        while (true) {
            WeatherRepo.refresh(prefs.city)
            delay(10 * 60 * 1000L)
        }
    }
    val weather = WeatherRepo.info
    val event by produceState<AgendaEvent?>(null, prefs.calendar) {
        while (true) {
            value = if (prefs.calendar) withContext(Dispatchers.IO) { nextEvent(ctx) } else null
            delay(60_000)
        }
    }
    val media by produceState<MediaInfo?>(null) {
        while (true) {
            value = withContext(Dispatchers.Default) { readMedia(ctx) }
            delay(1500)
        }
    }
    val notifCount by produceState(0) {
        while (true) {
            value = notificationCount()
            delay(3000)
        }
    }

    fun tick() {
        if (prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(5_000)
        }
    }
    val hourFmt = remember(prefs.use24h) { DateTimeFormatter.ofPattern(if (prefs.use24h) "HH" else "h") }
    val minFmt = remember { DateTimeFormatter.ofPattern("mm") }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }

    val greet = when {
        now.hour < 5 -> "still up"
        now.hour < 12 -> "good morning"
        now.hour < 17 -> "good afternoon"
        now.hour < 22 -> "good evening"
        else -> "good night"
    }
    val greeting = if (prefs.userName.isBlank()) greet else "$greet, ${prefs.userName.trim()}"

    val day = now.toLocalTime().toSecondOfDay() / 86400f
    val week = (now.dayOfWeek.value - 1 + day) / 7f

    val pinnedApps = prefs.pinned.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    val s = prefs.clockScale

    // Big glowing clock: hours fade from solid to ghost, minutes are a glowing outline.
    val glow = Shadow(color = c.fg.copy(alpha = 0.55f), offset = Offset.Zero, blurRadius = 40f)
    val hourStyle = LocalTextStyle.current.copy(
        brush = Brush.verticalGradient(listOf(c.fg, c.fg.copy(alpha = 0.35f))),
        shadow = glow
    )
    val outlineStyle = LocalTextStyle.current.copy(drawStyle = Stroke(width = 3f), shadow = glow)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 22.dp)
            .pointerInput(Unit) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                    },
                    onDragEnd = {
                        if (abs(dy) > abs(dx)) {
                            if (dy < -100f) {
                                tick()
                                onOpenDrawer()
                            } else if (dy > 100f) {
                                tick()
                                onOpenControl()
                            }
                        } else {
                            if (dx > 120f) {
                                tick()
                                onOpenNotes()
                            } else if (dx < -120f) {
                                tick()
                                startSafe(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                            }
                        }
                    },
                    onDragCancel = {},
                    onDrag = { _, amount ->
                        dx += amount.x
                        dy += amount.y
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        tick()
                        if (!LockService.lock()) {
                            Toast.makeText(
                                ctx,
                                "Turn on double-tap to lock in wesh settings",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onLongPress = {
                        tick()
                        onOpenSettings()
                    }
                )
            }
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            text = greeting,
            color = c.dim,
            fontSize = 14.sp,
            letterSpacing = 2.sp,
            modifier = Modifier.staggerIn(0)
        )
        Spacer(Modifier.height(6.dp))

        when (prefs.clockStyle) {
            ClockStyle.STACK -> {
                Text(
                    text = now.format(hourFmt),
                    style = hourStyle,
                    fontSize = (128 * s).sp,
                    lineHeight = (112 * s).sp,
                    letterSpacing = (-4).sp,
                    maxLines = 1,
                    modifier = Modifier.staggerIn(1)
                )
                Text(
                    text = now.format(minFmt),
                    style = outlineStyle,
                    color = c.fg,
                    fontSize = (128 * s).sp,
                    lineHeight = (112 * s).sp,
                    letterSpacing = (-4).sp,
                    maxLines = 1,
                    modifier = Modifier.staggerIn(2)
                )
            }
            ClockStyle.LINE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.staggerIn(1)
                ) {
                    Text(
                        text = now.format(hourFmt),
                        style = hourStyle,
                        fontSize = (88 * s).sp,
                        letterSpacing = (-2).sp,
                        maxLines = 1
                    )
                    Text(
                        text = ":",
                        color = c.dim,
                        fontSize = (88 * s).sp,
                        maxLines = 1
                    )
                    Text(
                        text = now.format(minFmt),
                        style = outlineStyle,
                        color = c.fg,
                        fontSize = (88 * s).sp,
                        letterSpacing = (-2).sp,
                        maxLines = 1
                    )
                }
            }
            ClockStyle.MINI -> {
                Text(
                    text = now.format(hourFmt) + " : " + now.format(minFmt),
                    style = LocalTextStyle.current.copy(shadow = glow),
                    color = c.fg,
                    fontSize = (40 * s).sp,
                    letterSpacing = 4.sp,
                    maxLines = 1,
                    modifier = Modifier.staggerIn(1)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Column(Modifier.staggerIn(3)) {
            Text(
                text = now.format(dateFmt).lowercase(),
                color = c.dim,
                fontSize = 16.sp,
                letterSpacing = 1.sp
            )
            if (weather != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${weather.summary} · ${weather.temp}° · ${weather.high}°/${weather.low}° · ${weather.city.lowercase()}",
                    color = c.dim,
                    fontSize = 14.sp
                )
            }
            val nextEv = event
            if (nextEv != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "next · ${describeEvent(nextEv)}",
                    color = c.dim,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (notifCount > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (notifCount == 1) "1 notification" else "$notifCount notifications",
                    color = c.dim,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(Modifier.weight(1f))

        val nowPlaying = media
        if (nowPlaying != null) {
            Box(Modifier.staggerIn(4)) { MediaCard(nowPlaying) }
            Spacer(Modifier.height(12.dp))
        }

        if (prefs.stats) {
            GlassPanel(Modifier.fillMaxWidth().staggerIn(4)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Ring(day, "DAY", "${(day * 100).toInt()}%")
                    Ring(week, "WEEK", "${(week * 100).toInt()}%")
                    Ring(
                        battery.percent / 100f,
                        if (battery.charging) "CHARGING" else "BATTERY",
                        "${battery.percent}%"
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        GlassPanel(Modifier.fillMaxWidth().staggerIn(5)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                if (pinnedApps.isEmpty()) {
                    Text(
                        text = "swipe up for all apps\nhold an app there to pin it here\nswipe down for the control panel",
                        color = c.dim,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else if (prefs.layout == LayoutMode.LIST) {
                    pinnedApps.forEach { app ->
                        AppRow(
                            app = app,
                            prefs = prefs,
                            big = true,
                            onClick = {
                                prefs.recordLaunch(app.packageName)
                                launchApp(ctx, app)
                            },
                            onLongClick = {
                                tick()
                                onAppMenu(app)
                            }
                        )
                    }
                } else {
                    pinnedApps.chunked(4).forEach { rowApps ->
                        Row(Modifier.fillMaxWidth()) {
                            rowApps.forEach { app ->
                                AppCell(
                                    app = app,
                                    prefs = prefs,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        prefs.recordLaunch(app.packageName)
                                        launchApp(ctx, app)
                                    },
                                    onLongClick = {
                                        tick()
                                        onAppMenu(app)
                                    }
                                )
                            }
                            repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .staggerIn(6),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassPill("phone", Modifier.weight(1f)) {
                startSafe(ctx, Intent(Intent.ACTION_DIAL))
            }
            GlassPill("all apps", Modifier.weight(1.4f)) { onOpenDrawer() }
            GlassPill("camera", Modifier.weight(1f)) {
                startSafe(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Drawer
// ---------------------------------------------------------------------------------------------

private fun letterOf(label: String): Char =
    label.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

@Composable
private fun FastScroller(
    letters: List<Char>,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMono.current
    var active by remember { mutableStateOf<Char?>(null) }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(letters) {
                fun pick(y: Float) {
                    val idx = (y / size.height * letters.size).toInt().coerceIn(0, letters.size - 1)
                    val ch = letters[idx]
                    if (ch != active) {
                        active = ch
                        onLetter(ch)
                    }
                }
                detectDragGestures(
                    onDragStart = { pick(it.y) },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null },
                    onDrag = { change, _ ->
                        change.consume()
                        pick(change.position.y)
                    }
                )
            }
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { ch ->
            Text(
                text = ch.toString(),
                color = if (ch == active) c.fg else c.dim,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun DrawerScreen(
    apps: List<AppEntry>,
    prefs: MonoPrefs,
    onLaunched: () -> Unit,
    onAppMenu: (AppEntry) -> Unit
) {
    val c = LocalMono.current
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf("") }

    val pinnedSet = prefs.pinned.toSet()
    val base = remember(apps, prefs.focus, pinnedSet) {
        if (prefs.focus) apps.filter { it.packageName in pinnedSet } else apps
    }
    val hiddenSet = prefs.hidden.toSet()
    // Hidden apps stay out of the list but still turn up when you search for them by name.
    val filtered = remember(base, query, hiddenSet) {
        val q = query.trim()
        if (q.isEmpty()) {
            base.filter { it.packageName !in hiddenSet }
        } else {
            base.filter { it.label.contains(q, ignoreCase = true) }
        }
    }
    val calc = remember(query) { Calc.eval(query) }

    fun tick() {
        if (prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun open(app: AppEntry) {
        prefs.recordLaunch(app.packageName)
        launchApp(ctx, app)
        onLaunched()
    }

    val letters = remember { ('A'..'Z').toList() + '#' }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = if (prefs.focus) "focus" else "apps",
                color = c.fg,
                fontSize = 36.sp
            )
            Spacer(Modifier.weight(1f))
            Text("${filtered.size}", color = c.dim, fontSize = 16.sp)
        }

        val hiddenNow = prefs.hidden.toSet()
        val recentApps = prefs.recent
            .mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
            .filter { it.packageName !in hiddenNow }
            .take(4)
        if (query.isEmpty() && recentApps.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recentApps.forEach { app ->
                    GlassPill(app.label, Modifier.weight(1f)) { open(app) }
                }
                repeat(4 - recentApps.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (calc != null) {
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "= $calc",
                    color = c.fg,
                    fontSize = 30.sp,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (prefs.layout == LayoutMode.LIST) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 28.dp, end = 28.dp)
                ) {
                    item { Spacer(Modifier.height(4.dp)) }
                    items(filtered, key = { it.component.flattenToString() }) { app ->
                        AppRow(
                            app = app,
                            prefs = prefs,
                            big = false,
                            onClick = { open(app) },
                            onLongClick = {
                                tick()
                                onAppMenu(app)
                            }
                        )
                    }
                }
                if (query.isEmpty() && filtered.size > 12) {
                    FastScroller(
                        letters = letters,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        onLetter = { ch ->
                            tick()
                            val idx = if (ch == '#') {
                                filtered.indexOfFirst { letterOf(it.label) == '#' }
                            } else {
                                filtered.indexOfFirst {
                                    val l = letterOf(it.label)
                                    l != '#' && l >= ch
                                }
                            }
                            if (idx >= 0) scope.launch { listState.scrollToItem(idx + 1) }
                        }
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 4.dp)
                ) {
                    gridItems(filtered, key = { it.component.flattenToString() }) { app ->
                        AppCell(
                            app = app,
                            prefs = prefs,
                            modifier = Modifier,
                            onClick = { open(app) },
                            onLongClick = {
                                tick()
                                onAppMenu(app)
                            }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty() && query.isNotBlank() && calc == null) {
            GlassPill(
                text = "search the web for \"${query.trim()}\"",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            ) {
                webSearch(ctx, query)
                onLaunched()
            }
        }

        // Glass search bar at the bottom, within thumb reach.
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            shape = RoundedCornerShape(50)
        ) {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = c.fg, fontSize = 20.sp),
                cursorBrush = SolidColor(c.fg),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    val first = filtered.firstOrNull()
                    if (first != null) {
                        open(first)
                    } else if (query.isNotBlank() && calc == null) {
                        webSearch(ctx, query)
                        onLaunched()
                    }
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text("search", color = c.dim, fontSize = 20.sp)
                        }
                        inner()
                    }
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Long-press menu (a glass card floating over the screen)
// ---------------------------------------------------------------------------------------------

@Composable
fun AppMenuOverlay(app: AppEntry, prefs: MonoPrefs, onDismiss: () -> Unit) {
    val c = LocalMono.current
    val ctx = LocalContext.current
    val isPinned = app.packageName in prefs.pinned

    @Composable
    fun Item(label: String, onClick: () -> Unit) {
        Text(
            text = label,
            color = c.fg,
            fontSize = 18.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 13.dp)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(
            modifier = Modifier
                .padding(horizontal = 36.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            onClick = {}
        ) {
            Column(Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(
                        app,
                        if (prefs.iconStyle == IconStyle.TEXT) IconStyle.SILHOUETTE else prefs.iconStyle,
                        40.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        app.label,
                        color = c.fg,
                        fontSize = 22.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Item(if (isPinned) "Unpin from home" else "Pin to home") {
                    if (!prefs.togglePin(app.packageName)) {
                        Toast.makeText(
                            ctx, "Home is full (${MonoPrefs.MAX_PINNED} apps)", Toast.LENGTH_SHORT
                        ).show()
                    }
                    onDismiss()
                }
                Item(if (app.packageName in prefs.hidden) "Show in app list" else "Hide from app list") {
                    prefs.toggleHidden(app.packageName)
                    onDismiss()
                }
                Item("App info") {
                    startSafe(
                        ctx,
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${app.packageName}")
                        )
                    )
                    onDismiss()
                }
                Item("Uninstall") {
                    startSafe(
                        ctx,
                        Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
                    )
                    onDismiss()
                }
            }
        }
    }
}
