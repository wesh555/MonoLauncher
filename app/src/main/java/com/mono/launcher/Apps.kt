package com.mono.launcher

import android.app.ActivityOptions
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AppEntry(
    val label: String,
    val packageName: String,
    val component: ComponentName,
    /** Full-colour icon. */
    val icon: ImageBitmap?,
    /** Transparent-background glyph used for the "Silhouette" icon style (null if unavailable). */
    val glyph: ImageBitmap?
)

class AppsViewModel(app: Application) : AndroidViewModel(app) {

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(app, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val pm = ctx.packageManager
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(query, 0)
                .filter { it.activityInfo.packageName != ctx.packageName }
                .map { ri ->
                    val drawable = runCatching { ri.loadIcon(pm) }.getOrNull()
                    AppEntry(
                        label = ri.loadLabel(pm).toString(),
                        packageName = ri.activityInfo.packageName,
                        component = ComponentName(ri.activityInfo.packageName, ri.activityInfo.name),
                        icon = drawable?.let { runCatching { it.toBitmap(128, 128).asImageBitmap() }.getOrNull() },
                        glyph = drawable?.let { runCatching { glyphOf(it) }.getOrNull() }
                    )
                }
                .distinctBy { it.component }
                .sortedBy { it.label.lowercase() }
            _apps.value = list
        }
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(receiver) }
        super.onCleared()
    }

    /**
     * Pulls a transparent glyph out of an adaptive icon: the themed "monochrome" layer on
     * Android 13+, otherwise the foreground layer. Cropped to the visible 72/108 area.
     */
    private fun glyphOf(d: Drawable): ImageBitmap? {
        if (d !is AdaptiveIconDrawable) return null
        val layer: Drawable = (if (Build.VERSION.SDK_INT >= 33) d.monochrome else null)
            ?: d.foreground
            ?: return null
        val full = 216
        val bmp = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
        layer.setBounds(0, 0, full, full)
        layer.draw(Canvas(bmp))
        // visible window is the centre 72dp of the 108dp layer => 36px inset at 216px
        return Bitmap.createBitmap(bmp, 36, 36, 144, 144).asImageBitmap()
    }
}

fun launchApp(ctx: Context, app: AppEntry) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(app.component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    // Custom zoom animation for opening the app (see res/anim).
    val options = ActivityOptions.makeCustomAnimation(ctx, R.anim.app_in, R.anim.launcher_out)
    runCatching { ctx.startActivity(intent, options.toBundle()) }
}
