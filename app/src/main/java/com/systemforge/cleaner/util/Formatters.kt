package com.systemforge.cleaner.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

private val RU_LOCALE = Locale.forLanguageTag("ru-RU")

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 Б"
    val units = arrayOf("Б", "КБ", "МБ", "ГБ", "ТБ")
    val group = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
    return if (group == 0) {
        "$bytes Б"
    } else {
        val value = bytes / 1024.0.pow(group.toDouble())
        String.format(RU_LOCALE, "%.1f %s", value, units[group])
    }
}

fun formatDuration(ms: Long): String {
    return when {
        ms < 1000L -> "$ms мс"
        ms < 60_000L -> String.format(RU_LOCALE, "%.1f с", ms / 1000.0)
        else -> {
            val totalSeconds = ms / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            "$minutes мин $seconds с"
        }
    }
}

fun formatClockTime(timestamp: Long): String {
    return SimpleDateFormat("HH:mm:ss", RU_LOCALE).format(Date(timestamp))
}

fun formatDateTime(timestamp: Long): String {
    return SimpleDateFormat("dd.MM.yyyy HH:mm", RU_LOCALE).format(Date(timestamp))
}

fun formatPercent(value: Float): String {
    val percent = (value * 100f).coerceIn(0f, 100f)
    return String.format(RU_LOCALE, "%.0f%%", percent)
}

fun formatSignedBytes(bytes: Long): String {
    val sign = if (bytes < 0) "−" else ""
    return sign + formatBytes(abs(bytes))
}
