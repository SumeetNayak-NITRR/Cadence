package com.sumeet.cadence.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

fun toMinutes(time: String): Int {
    try {
        val clean = time.replace(Regex("[^0-9:]"), "")
        val parts = clean.split(":")
        if (parts.size != 2) return 0
        val h = parts[0].toIntOrNull() ?: 0
        val m = parts[1].toIntOrNull() ?: 0
        return h * 60 + m
    } catch (e: Exception) {
        return 0
    }
}

fun blockProgress(startTime: String, endTime: String): Float {
    val now = LocalTime.now()
    val nowMin = now.hour * 60 + now.minute
    val start = toMinutes(startTime)
    val end = toMinutes(endTime)
    if (end <= start) return 0f
    return ((nowMin - start).toFloat() / (end - start)).coerceIn(0f, 1f)
}

fun minutesLeft(endTime: String): String {
    val now = LocalTime.now()
    val nowMin = now.hour * 60 + now.minute
    val diff = toMinutes(endTime) - nowMin
    return when {
        diff <= 0  -> "Ending now"
        diff >= 60 -> "${diff / 60}h ${diff % 60}m left"
        else       -> "${diff}m left"
    }
}

/** Always local device time — NEVER UTC */
fun todayDateKey(): String =
    LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

fun formatTime(time: String): String {
    try {
        val clean = time.replace(Regex("[^0-9:]"), "")
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val ap = if (h >= 12) "PM" else "AM"
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:${m.toString().padStart(2, '0')} $ap"
    } catch (e: Exception) {
        return time
    }
}
