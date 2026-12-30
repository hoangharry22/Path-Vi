package com.sidhant.path.ui.screens

import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * A label narrow enough to sit under a chart bar. The first letter is ambiguous in Vietnamese
 * ("Th 2", "Th 3"...), where the usual abbreviations are T2 to T7 and CN.
 */
internal fun shortDayLabel(date: Date, locale: Locale = Locale.getDefault()): String {
    if (locale.language != "vi") return SimpleDateFormat("E", locale).format(date).take(1)
    val day = Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_WEEK)
    return if (day == Calendar.SUNDAY) "CN" else "T$day"
}

internal fun shortDayLabel(date: LocalDate): String =
    shortDayLabel(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()))

/** Formats with the locale's own order and wording for the given fields, e.g. "MMMMyyyy". */
internal fun formatDate(date: LocalDate, skeleton: String): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}
