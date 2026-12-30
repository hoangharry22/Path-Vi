package com.sidhant.path.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class HistoryPeriod { WEEK, MONTH, YEAR }

/** One bar of the chart: a day (week and month views) or a month (year view). */
data class HistoryBucket(val start: LocalDate, val steps: Int)

data class HistorySummary(
    val period: HistoryPeriod,
    val start: LocalDate,
    val end: LocalDate,
    val buckets: List<HistoryBucket>,
    val totalSteps: Int,
    val activeDays: Int,
    val bestDay: HistoryBucket?,
    val hasPrevious: Boolean
) {
    /** Average over the days that have steps, so days before installing the app do not count. */
    val averageSteps: Int = if (activeDays > 0) totalSteps / activeDays else 0
}

/** [periodsAgo] is 0 for the current week, month or year, 1 for the one before it, and so on. */
fun summarizeHistory(
    stepsByDay: Map<LocalDate, Int>,
    period: HistoryPeriod,
    periodsAgo: Int,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek
): HistorySummary {
    val back = periodsAgo.toLong()
    val start = when (period) {
        HistoryPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)).minusWeeks(back)
        HistoryPeriod.MONTH -> today.withDayOfMonth(1).minusMonths(back)
        HistoryPeriod.YEAR -> today.withDayOfYear(1).minusYears(back)
    }
    val nextStart = when (period) {
        HistoryPeriod.WEEK -> start.plusWeeks(1)
        HistoryPeriod.MONTH -> start.plusMonths(1)
        HistoryPeriod.YEAR -> start.plusYears(1)
    }

    val days = stepsByDay.filter { (day, steps) -> steps > 0 && day >= start && day < nextStart }
    val buckets = if (period == HistoryPeriod.YEAR) {
        val byMonth = days.entries.groupBy({ it.key.monthValue }, { it.value })
        (1..12).map { HistoryBucket(start.withMonth(it), byMonth[it]?.sum() ?: 0) }
    } else {
        generateSequence(start) { it.plusDays(1) }
            .takeWhile { it < nextStart }
            .map { HistoryBucket(it, days[it] ?: 0) }
            .toList()
    }

    return HistorySummary(
        period = period,
        start = start,
        end = nextStart.minusDays(1),
        buckets = buckets,
        totalSteps = days.values.sum(),
        activeDays = days.size,
        bestDay = days.maxByOrNull { it.value }?.let { HistoryBucket(it.key, it.value) },
        hasPrevious = stepsByDay.any { (day, steps) -> steps > 0 && day < start }
    )
}

/** Accepts both "2026-01-05" and the legacy "2026-1-5" format found in old history entries. */
fun parseHistoryDay(text: String): LocalDate? {
    val parts = text.split("-").map { it.toIntOrNull() ?: return null }
    if (parts.size != 3) return null
    return runCatching { LocalDate.of(parts[0], parts[1], parts[2]) }.getOrNull()
}
