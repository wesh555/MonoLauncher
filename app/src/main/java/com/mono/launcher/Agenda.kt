package com.mono.launcher

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class AgendaEvent(
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean
)

fun hasCalendarPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) ==
        PackageManager.PERMISSION_GRANTED

/** The next (or current) calendar event in the coming 7 days, or null. */
fun nextEvent(ctx: Context): AgendaEvent? {
    if (!hasCalendarPermission(ctx)) return null
    val now = System.currentTimeMillis()
    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, now)
    ContentUris.appendId(builder, now + 7L * 24L * 3600L * 1000L)
    val projection = arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.ALL_DAY
    )
    return try {
        ctx.contentResolver.query(
            builder.build(),
            projection,
            null,
            null,
            CalendarContract.Instances.BEGIN + " ASC"
        )?.use { cursor ->
            var result: AgendaEvent? = null
            while (result == null && cursor.moveToNext()) {
                val end = cursor.getLong(2)
                if (end > now) {
                    result = AgendaEvent(
                        title = cursor.getString(0) ?: "event",
                        begin = cursor.getLong(1),
                        end = end,
                        allDay = cursor.getInt(3) == 1
                    )
                }
            }
            result
        }
    } catch (e: Exception) {
        null
    }
}

fun describeEvent(e: AgendaEvent): String {
    val title = e.title.lowercase()
    if (!e.allDay && e.begin <= System.currentTimeMillis()) return "now · $title"

    val zone: ZoneId = if (e.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(e.begin).atZone(zone)
    val today = LocalDate.now(ZoneId.systemDefault())
    val date = start.toLocalDate()
    val dayLabel = when (date) {
        today -> if (e.allDay) "today" else ""
        today.plusDays(1) -> "tomorrow"
        else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).lowercase()
    }
    val time = if (e.allDay) "" else start.format(DateTimeFormatter.ofPattern("HH:mm"))
    val whenText = listOf(dayLabel, time).filter { it.isNotEmpty() }.joinToString(" ")
    return "$whenText · $title"
}
