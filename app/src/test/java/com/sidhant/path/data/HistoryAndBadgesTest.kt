package com.sidhant.path.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HistoryAndBadgesTest {
    private val today = LocalDate.of(2027, 1, 1) // a Friday
    private val steps = mapOf(
        LocalDate.of(2025, 6, 10) to 4000,
        LocalDate.of(2026, 12, 27) to 1000, // the Sunday before
        LocalDate.of(2026, 12, 28) to 3000,
        LocalDate.of(2026, 12, 31) to 0,
        today to 5000
    )

    private fun summary(period: HistoryPeriod, ago: Int, first: DayOfWeek = DayOfWeek.MONDAY) =
        summarizeHistory(steps, period, ago, today, first)

    @Test
    fun weekSpansNewYearAndIgnoresEmptyDays() {
        val week = summary(HistoryPeriod.WEEK, 0)
        assertEquals(LocalDate.of(2026, 12, 28), week.start)
        assertEquals(LocalDate.of(2027, 1, 3), week.end)
        assertEquals(listOf(3000, 0, 0, 0, 5000, 0, 0), week.buckets.map { it.steps })
        assertEquals(8000, week.totalSteps)
        assertEquals(2, week.activeDays)
        assertEquals(4000, week.averageSteps)
        assertEquals(today, week.bestDay?.start)
        assertTrue(week.hasPrevious)
    }

    @Test
    fun weekHonoursSundayStart() {
        assertEquals(9000, summary(HistoryPeriod.WEEK, 0, DayOfWeek.SUNDAY).totalSteps)
    }

    @Test
    fun monthHasOneBucketPerDay() {
        val december = summary(HistoryPeriod.MONTH, 1)
        assertEquals(31, december.buckets.size)
        assertEquals(4000, december.totalSteps)
        assertEquals(28, summary(HistoryPeriod.MONTH, 11).buckets.size)
    }

    @Test
    fun yearGroupsByMonthAndStopsAtOldestRecord() {
        val year2026 = summary(HistoryPeriod.YEAR, 1)
        assertEquals(12, year2026.buckets.size)
        assertEquals(4000, year2026.buckets.last().steps)
        assertTrue(year2026.hasPrevious)
        assertFalse(summary(HistoryPeriod.YEAR, 2).hasPrevious)
    }

    @Test
    fun emptyHistory() {
        val empty = summarizeHistory(emptyMap(), HistoryPeriod.MONTH, 0, today, DayOfWeek.MONDAY)
        assertEquals(0, empty.averageSteps)
        assertNull(empty.bestDay)
        assertFalse(empty.hasPrevious)
    }

    @Test
    fun parsesBothDateFormats() {
        assertEquals(LocalDate.of(2026, 1, 5), parseHistoryDay("2026-01-05"))
        assertEquals(LocalDate.of(2026, 1, 5), parseHistoryDay("2026-1-5"))
        assertNull(parseHistoryDay("2026-13-05"))
        assertNull(parseHistoryDay("Today"))
    }

    @Test
    fun bmiCategoryMatchesDisplayedValue() {
        assertNull(Bmi.of(0, 60))
        assertNull(Bmi.of(170, 0))
        assertEquals(20.8f, Bmi.of(155, 50)!!.value, 1e-4f)
        assertEquals(BmiCategory.NORMAL, Bmi.of(155, 50)!!.category)
        assertEquals(BmiCategory.UNDERWEIGHT, Bmi(18.4f).category)
        assertEquals(BmiCategory.NORMAL, Bmi(18.5f).category)
        assertEquals(BmiCategory.NORMAL, Bmi(22.9f).category)
        assertEquals(BmiCategory.OVERWEIGHT, Bmi(23f).category)
        assertEquals(BmiCategory.OBESE, Bmi(25f).category)
        assertEquals(0f, Bmi(10f).scalePosition, 0f)
        assertEquals(1f, Bmi(50f).scalePosition, 0f)
    }

    @Test
    fun badgeBoundaries() {
        assertEquals(0, BadgeProgress(BadgeCategory.STREAK, 2).earnedCount)
        assertEquals(1, BadgeProgress(BadgeCategory.STREAK, 3).earnedCount)
        assertEquals(4, BadgeProgress(BadgeCategory.STREAK, 3).remaining)
        val done = BadgeProgress(BadgeCategory.STREAK, 400)
        assertNull(done.next)
        assertEquals(1f, done.fraction, 0f)
    }

    @Test
    fun bodyMetricsScaleFromOriginalConstants() {
        assertEquals(0.705f, BodyMetrics.stepLengthMeters(0), 1e-6f)
        assertEquals(0.705f, BodyMetrics.stepLengthMeters(999), 1e-6f)
        assertEquals(0.042f, BodyMetrics.kcalPerStep(170, 70), 1e-6f)
        assertEquals(0.6428f, BodyMetrics.stepLengthMeters(155), 1e-3f)
        assertEquals(0.0274f, BodyMetrics.kcalPerStep(155, 50), 1e-3f)
    }
}
