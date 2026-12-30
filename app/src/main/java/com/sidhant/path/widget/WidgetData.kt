package com.sidhant.path.widget

import android.content.Context
import com.sidhant.path.data.StepRepository
import java.time.LocalDate
import java.util.Locale

enum class WidgetStyle(val id: String) {
    RING("ring"),
    WAVE("wave"),
    WEEK("week"),
    CLASSIC("classic");

    companion object {
        fun of(id: String): WidgetStyle = entries.firstOrNull { it.id == id } ?: RING
    }
}

/** Everything a widget shows. Two equal values always look the same. */
data class WidgetData(
    val style: WidgetStyle,
    val steps: Int,
    val goal: Int,
    val isPaused: Boolean,
    val accentName: String,
    val distance: Float,
    val distanceUnit: String,
    val calories: Int,
    val today: LocalDate,
    /** Steps of the last seven days, today last. */
    val week: List<Int>,
    val language: String
) {
    val progress: Float get() = if (goal > 0) (steps.toFloat() / goal).coerceIn(0f, 1f) else 0f
    val remaining: Int get() = (goal - steps).coerceAtLeast(0)

    companion object {
        fun load(context: Context): WidgetData {
            val repository = StepRepository(context)
            val steps = repository.getTodaySteps()
            val today = LocalDate.now()
            val stepsByDay = repository.getStepsByDay()
            return WidgetData(
                style = WidgetStyle.of(repository.getWidgetStyle()),
                steps = steps,
                goal = repository.getCurrentGoal(),
                isPaused = repository.isPaused(),
                accentName = repository.getAccentColorName(),
                distance = repository.getDistance(steps),
                distanceUnit = repository.getDistanceUnit(),
                calories = repository.getCalories(steps).toInt(),
                today = today,
                week = (6L downTo 0L).map { stepsByDay[today.minusDays(it)] ?: 0 },
                language = Locale.getDefault().toLanguageTag()
            )
        }
    }
}
