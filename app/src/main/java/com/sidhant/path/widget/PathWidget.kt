package com.sidhant.path.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.sidhant.path.MainActivity
import com.sidhant.path.R
import com.sidhant.path.data.StepRepository
import com.sidhant.path.receiver.DayChangeReceiver
import com.sidhant.path.ui.theme.getAccentColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class PathWidget : GlanceAppWidget() {
    // The default mode always reports the minimum size, whatever the user resizes the widget to.
    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = StepRepository(context)

        provideContent {
            val prefs = currentState<Preferences>()
            val todaySteps = prefs[prefsKeySteps] ?: repository.getTodaySteps()
            val goal = prefs[prefsKeyGoal] ?: repository.getCurrentGoal()
            val accentColorName = prefs[prefsKeyAccent] ?: repository.getAccentColorName()

            WidgetContent(
                todaySteps = todaySteps,
                goal = goal,
                isPaused = prefs[prefsKeyPaused] ?: repository.isPaused(),
                accentColor = getAccentColor(accentColorName)
            )
        }
    }

    @Composable
    private fun WidgetContent(
        todaySteps: Int,
        goal: Int,
        isPaused: Boolean,
        accentColor: Color
    ) {
        val context = LocalContext.current
        val size = LocalSize.current
        val isCompact = size.width < 200.dp
        val progress = if (goal > 0) (todaySteps.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f
        val remaining = goal - todaySteps
        val remainingText = if (remaining <= 0) context.getString(R.string.label_achieved) else context.getString(R.string.widget_remaining, formatNumber(remaining))
        val steps = formatNumber(todaySteps)

        val barWidth = size.width - 26.dp

        // The smallest widgets have no room for the word next to the button, only for the number.
        val goalWidth = barWidth.value - (if (isCompact) 40f else 110f)
        val fullGoalText = context.getString(R.string.widget_goal, formatNumber(goal))
        val goalText = if (fittingFontSize(fullGoalText, goalWidth, 11f) >= 8.5f) fullGoalText else formatNumber(goal)

        val caption = when {
            isPaused -> context.getString(R.string.widget_paused)
            isCompact -> remainingText
            else -> "${context.getString(R.string.label_daily_steps)} · $remainingText"
        }
        // Glance cannot shrink text to fit, so the size follows the space and the number of digits.
        val stepsFontSize = minOf(
            40f,
            barWidth.value / (steps.length * 0.62f),
            (size.height.value - 82f) * 0.65f
        ).coerceAtLeast(16f)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_background))
                .cornerRadius(20.dp)
                .padding(1.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ImageProvider(R.drawable.widget_header))
                    .height(38.dp)
                    .padding(start = 12.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetText(goalText, fittingFontSize(goalText, goalWidth, 11f))
                Spacer(modifier = GlanceModifier.defaultWeight())
                PauseButton(isPaused = isPaused, showLabel = !isCompact)
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetText(steps, stepsFontSize)
                WidgetText(caption, fittingFontSize(caption, barWidth.value, 12f))
            }

            Box(modifier = GlanceModifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                Box(
                    modifier = GlanceModifier
                        .width(barWidth)
                        .height(6.dp)
                        .cornerRadius(3.dp)
                        .background(Color.White.copy(alpha = 0.3f))
                ) {}
                if (progress > 0f) {
                    Box(
                        modifier = GlanceModifier
                            .width(barWidth * progress)
                            .height(6.dp)
                            .cornerRadius(3.dp)
                            .background(if (isPaused) Color.White.copy(alpha = 0.6f) else accentColor)
                    ) {}
                }
            }
        }
    }

    @Composable
    private fun PauseButton(isPaused: Boolean, showLabel: Boolean) {
        val label = LocalContext.current.getString(if (isPaused) R.string.btn_resume else R.string.btn_pause)
        // The outer box makes the touch area larger than the visible button.
        Box(
            modifier = GlanceModifier
                .fillMaxHeight()
                .padding(horizontal = 3.dp)
                .clickable(actionRunCallback<TogglePauseAction>()),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = GlanceModifier
                    .height(28.dp)
                    .background(ImageProvider(R.drawable.widget_button))
                    .padding(horizontal = if (showLabel) 8.dp else 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                    contentDescription = label,
                    modifier = GlanceModifier.size(18.dp)
                )
                if (showLabel) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    WidgetText(label, 11f)
                }
            }
        }
    }

    private fun fittingFontSize(text: String, width: Float, max: Float): Float =
        minOf(max, width / (text.length * 0.62f))

    @Composable
    private fun WidgetText(text: String, fontSize: Float) {
        Text(
            text = text,
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }

    private fun formatNumber(num: Int): String {
        return String.format(Locale.getDefault(), "%,d", num)
    }

    companion object {
        val prefsKeySteps = intPreferencesKey("widget_today_steps")
        val prefsKeyGoal = intPreferencesKey("widget_goal")
        val prefsKeyPaused = booleanPreferencesKey("widget_paused")
        val prefsKeyAccent = stringPreferencesKey("widget_accent_color")

        suspend fun updateWidget(context: Context) {
            try {
                val repository = StepRepository(context)
                repository.handleDateChangeIfNeeded()
                val todaySteps = repository.getTodaySteps()
                val goal = repository.getCurrentGoal()
                val isPaused = repository.isPaused()
                val accentColorName = repository.getAccentColorName()

                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(PathWidget::class.java)
                val widget = PathWidget()
                for (glanceId in glanceIds) {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[prefsKeySteps] = todaySteps
                        prefs[prefsKeyGoal] = goal
                        prefs[prefsKeyPaused] = isPaused
                        prefs[prefsKeyAccent] = accentColorName
                    }
                    widget.update(context, glanceId)
                }
            } catch (_: Exception) {}
        }
    }
}

class PathWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PathWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        DayChangeReceiver.schedule(context)
        CoroutineScope(Dispatchers.IO).launch {
            PathWidget.updateWidget(context)
        }
    }
}
