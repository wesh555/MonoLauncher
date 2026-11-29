package com.mono.launcher

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat

/**
 * Needs "Notification access" switched on for Mono. Android only lets apps read the
 * current music session (and notification count) through a notification listener.
 */
class MediaListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onListenerDisconnected() {
        instance = null
        super.onListenerDisconnected()
    }

    companion object {
        @Volatile
        var instance: MediaListener? = null
    }
}

data class MediaInfo(
    val title: String,
    val artist: String,
    val playing: Boolean,
    val controller: MediaController
)

fun notificationAccessOn(ctx: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

fun notificationCount(): Int {
    val listener = MediaListener.instance ?: return 0
    return try {
        listener.activeNotifications.count { it.isClearable }
    } catch (e: Exception) {
        0
    }
}

fun readMedia(ctx: Context): MediaInfo? {
    return try {
        val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val sessions = msm.getActiveSessions(ComponentName(ctx, MediaListener::class.java))
        val c = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
            ?: return null
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
        if (title.isNullOrBlank()) return null
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        MediaInfo(title, artist, c.playbackState?.state == PlaybackState.STATE_PLAYING, c)
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun MediaButton(text: String, onClick: () -> Unit) {
    val c = LocalMono.current
    Text(
        text = text,
        color = c.fg,
        fontSize = 13.sp,
        letterSpacing = 1.sp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
fun MediaCard(info: MediaInfo) {
    val c = LocalMono.current
    GlassPanel(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = info.title,
                    color = c.fg,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (info.artist.isNotBlank()) {
                    Text(
                        text = info.artist,
                        color = c.dim,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            MediaButton("prev") {
                runCatching { info.controller.transportControls.skipToPrevious() }
            }
            MediaButton(if (info.playing) "pause" else "play") {
                runCatching {
                    if (info.playing) info.controller.transportControls.pause()
                    else info.controller.transportControls.play()
                }
            }
            MediaButton("next") {
                runCatching { info.controller.transportControls.skipToNext() }
            }
        }
    }
}
