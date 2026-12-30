package com.sidhant.path.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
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
                accentColor = getAccentColor(accentColorName)
            )
        }
    }

    @Composable
    private fun WidgetContent(
        todaySteps: Int,
        goal: Int,
        accentColor: Color
    ) {
        val context = LocalContext.current
        val size = LocalSize.current
        val isCompact = size.width < 200.dp
        val progress = if (goal > 0) (todaySteps.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f
        val remaining = goal - todaySteps
        val remainingText = if (remaining <= 0) context.getString(R.string.label_achieved) else context.getString(R.string.widget_remaining, formatNumber(remaining))
        val steps = formatNumber(todaySteps)
        val goalText = context.getString(R.string.widget_goal, formatNumber(goal))

        val barWidth = size.width - 26.dp
        // Glance cannot shrink text to fit, so the size follows the space and the number of digits.
        val stepsFontSize = minOf(
            40f,
            barWidth.value / (steps.length * 0.62f),
            (size.height.value - 72f) * 0.6f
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
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetText(goalText, minOf(11f, barWidth.value / (goalText.length * 0.65f)))
                if (!isCompact) {
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    WidgetText(remainingText, 11f)
                }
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
                WidgetText(if (isCompact) remainingText else context.getString(R.string.label_daily_steps), 12f)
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
                            .background(accentColor)
                    ) {}
                }
            }
        }
    }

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
        val prefsKeyAccent = stringPreferencesKey("widget_accent_color")

        suspend fun updateWidget(context: Context) {
            try {
                val repository = StepRepository(context)
                val todaySteps = repository.getTodaySteps()
                val goal = repository.getCurrentGoal()
                val accentColorName = repository.getAccentColorName()

                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(PathWidget::class.java)
                val widget = PathWidget()
                for (glanceId in glanceIds) {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[prefsKeySteps] = todaySteps
                        prefs[prefsKeyGoal] = goal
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
        CoroutineScope(Dispatchers.IO).launch {
            PathWidget.updateWidget(context)
        }
    }
}
