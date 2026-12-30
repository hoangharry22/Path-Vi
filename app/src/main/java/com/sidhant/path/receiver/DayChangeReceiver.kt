package com.sidhant.path.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sidhant.path.widget.PathWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Starts the new day on the widget even when the system has stopped the tracking service.
 * The alarm does not wake the device: if it is asleep at midnight, it runs once the device wakes up.
 */
class DayChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        schedule(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PathWidget.updateWidget(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val WINDOW_MILLIS = 10 * 60 * 1000L

        fun schedule(context: Context) {
            val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, Intent(context, DayChangeReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            context.getSystemService(AlarmManager::class.java)
                .setWindow(AlarmManager.RTC, midnight.toEpochMilli() + 1000L, WINDOW_MILLIS, pendingIntent)
        }
    }
}
