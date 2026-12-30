package com.sidhant.path.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.sidhant.path.service.StepTrackingService

class TogglePauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        StepTrackingService.togglePause(context)
        PathWidget.updateWidget(context)
    }
}
