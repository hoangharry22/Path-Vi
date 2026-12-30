package com.sidhant.path.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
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
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.sidhant.path.MainActivity
import com.sidhant.path.R
import com.sidhant.path.data.StepRepository
import com.sidhant.path.receiver.DayChangeReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class PathWidget : GlanceAppWidget() {
    // The default mode always reports the minimum size, whatever the user resizes the widget to.
    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val stored = currentState<Preferences>()[prefsKeyData]
            val data = remember(stored) { WidgetData.load(context) }
            WidgetContent(data)
        }
    }

    @Composable
    private fun WidgetContent(data: WidgetData) {
        val context = LocalContext.current
        val size = LocalSize.current
        val widget = remember(data, size) {
            WidgetRenderer.render(context, data, size.width.value, size.height.value)
        }
        val touchArea = touchArea(widget.button, size.width.value, size.height.value)
        val steps = String.format(Locale.getDefault(), "%,d", data.steps)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(if (data.style == WidgetStyle.CLASSIC) 20.dp else 28.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Image(
                provider = ImageProvider(widget.bitmap),
                contentDescription = "$steps ${context.getString(R.string.widget_steps_today)}",
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize()
            )
            // The button itself is part of the picture; this only makes it respond.
            Box(modifier = GlanceModifier.padding(start = touchArea.left.dp, top = touchArea.top.dp)) {
                Box(
                    modifier = GlanceModifier
                        .size(touchArea.width().dp, touchArea.height().dp)
                        .cornerRadius((touchArea.height() / 2).dp)
                        .semantics {
                            contentDescription = context.getString(
                                if (data.isPaused) R.string.widget_resume else R.string.widget_pause
                            )
                        }
                        .clickable(actionRunCallback<TogglePauseAction>())
                ) {}
            }
        }
    }

    /** Grows the button to a comfortable size without leaving the widget. */
    private fun touchArea(button: RectF, width: Float, height: Float): RectF {
        val growX = ((MIN_TOUCH_SIZE - button.width()) / 2).coerceAtLeast(0f)
        val growY = ((MIN_TOUCH_SIZE - button.height()) / 2).coerceAtLeast(0f)
        return RectF(
            (button.left - growX).coerceAtLeast(0f),
            (button.top - growY).coerceAtLeast(0f),
            (button.right + growX).coerceAtMost(width),
            (button.bottom + growY).coerceAtMost(height)
        )
    }

    companion object {
        private const val MIN_TOUCH_SIZE = 48f

        /** Changes whenever the widget has to look different, which is what makes Glance redraw it. */
        private val prefsKeyData = stringPreferencesKey("widget_data")

        suspend fun updateWidget(context: Context) {
            try {
                StepRepository(context).handleDateChangeIfNeeded()
                val data = WidgetData.load(context).toString()

                val manager = GlanceAppWidgetManager(context)
                val widget = PathWidget()
                for (glanceId in manager.getGlanceIds(PathWidget::class.java)) {
                    updateAppWidgetState(context, glanceId) { prefs -> prefs[prefsKeyData] = data }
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
