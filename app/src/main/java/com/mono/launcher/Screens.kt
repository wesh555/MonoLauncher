package com.mono.launcher

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
            .padding(vertical = if (big) 10.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefs.iconStyle != IconStyle.TEXT) {
            AppIcon(app, prefs.iconStyle, if (big) 36.dp else 30.dp)
            Spacer(Modifier.width(16.dp))
        }
        Text(
            text = app.label,
            color = c.fg,
            fontSize = if (big) 24.sp else 18.sp,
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
// Home
// ---------------------------------------------------------------------------------------------

@Composable
fun HomeScreen(
    apps: List<AppEntry>,
    prefs: MonoPrefs,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onAppMenu: (AppEntry) -> Unit
) {
    val c = LocalMono.current
    val ctx = LocalContext.current

    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(5_000)
        }
    }
    val timeFmt = remember(prefs.use24h) {
        DateTimeFormatter.ofPattern(if (prefs.use24h) "HH:mm" else "h:mm")
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }
    val pinnedApps = prefs.pinned.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 28.dp)
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -100f) onOpenDrawer() },
                    onDragCancel = {},
                    onVerticalDrag = { _, dy -> total += dy }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            }
    ) {
        Spacer(Modifier.height(56.dp))
        Text(
            text = now.format(timeFmt),
            color = c.fg,
            fontSize = (84 * prefs.clockScale).sp,
            letterSpacing = (-2).sp,
            maxLines = 1
        )
        Text(
            text = now.format(dateFmt).lowercase(),
            color = c.dim,
            fontSize = 16.sp,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.weight(1f))

        if (pinnedApps.isEmpty()) {
            Text(
                text = "swipe up for all apps\nhold an app there to pin it here",
                color = c.dim,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
        } else if (prefs.layout == LayoutMode.LIST) {
            pinnedApps.forEach { app ->
                AppRow(
                    app = app,
                    prefs = prefs,
                    big = true,
                    onClick = { launchApp(ctx, app) },
                    onLongClick = { onAppMenu(app) }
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
                            onClick = { launchApp(ctx, app) },
                            onLongClick = { onAppMenu(app) }
                        )
                    }
                    repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(2.dp))
                .clickable { onOpenDrawer() }
                .padding(vertical = 8.dp, horizontal = 24.dp)
        ) {
            Box(
                Modifier
                    .width(36.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.faint)
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Drawer
// ---------------------------------------------------------------------------------------------

@Composable
fun DrawerScreen(
    apps: List<AppEntry>,
    prefs: MonoPrefs,
    onLaunched: () -> Unit,
    onAppMenu: (AppEntry) -> Unit
) {
    val c = LocalMono.current
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }

    fun open(app: AppEntry) {
        launchApp(ctx, app)
        onLaunched()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (prefs.layout == LayoutMode.LIST) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp)
                ) {
                    item { Spacer(Modifier.height(16.dp)) }
                    items(filtered, key = { it.component.flattenToString() }) { app ->
                        AppRow(
                            app = app,
                            prefs = prefs,
                            big = false,
                            onClick = { open(app) },
                            onLongClick = { onAppMenu(app) }
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp)
                ) {
                    gridItems(filtered, key = { it.component.flattenToString() }) { app ->
                        AppCell(
                            app = app,
                            prefs = prefs,
                            modifier = Modifier,
                            onClick = { open(app) },
                            onLongClick = { onAppMenu(app) }
                        )
                    }
                }
            }
        }

        // Search bar sits at the bottom, within thumb reach.
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = c.fg, fontSize = 20.sp),
            cursorBrush = SolidColor(c.fg),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                filtered.firstOrNull()?.let { open(it) }
            }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 12.dp),
            decorationBox = { inner ->
                Column {
                    Box {
                        if (query.isEmpty()) {
                            Text("search", color = c.dim, fontSize = 20.sp)
                        }
                        inner()
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.faint))
                }
            }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Long-press menu
// ---------------------------------------------------------------------------------------------

@Composable
fun AppMenuDialog(app: AppEntry, prefs: MonoPrefs, onDismiss: () -> Unit) {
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
                .padding(vertical = 12.dp)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bg,
        titleContentColor = c.fg,
        textContentColor = c.fg,
        title = { Text(app.label) },
        text = {
            Column {
                Item(if (isPinned) "Unpin from home" else "Pin to home") {
                    if (!prefs.togglePin(app.packageName)) {
                        Toast.makeText(
                            ctx, "Home is full (${MonoPrefs.MAX_PINNED} apps)", Toast.LENGTH_SHORT
                        ).show()
                    }
                    onDismiss()
                }
                Item("App info") {
                    runCatching {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${app.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    onDismiss()
                }
                Item("Uninstall") {
                    runCatching {
                        ctx.startActivity(
                            Intent(
                                Intent.ACTION_DELETE,
                                Uri.parse("package:${app.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    onDismiss()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = c.fg) }
        }
    )
}
