package br.com.esportesnatv.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import br.com.esportesnatv.data.local.ScheduledAlertEntity

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(alert: ScheduledAlertEntity) {
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            putExtra(EventReminderReceiver.KEY_EVENT_ID, alert.eventId)
            putExtra(EventReminderReceiver.KEY_TITLE, alert.title)
            putExtra(EventReminderReceiver.KEY_COMPETITION, alert.competition)
            putExtra(EventReminderReceiver.KEY_SPORT_NAME, alert.sportName)
            putExtra(EventReminderReceiver.KEY_TIME_DISPLAY, alert.timeDisplay)
            putExtra(EventReminderReceiver.KEY_CHANNELS_SUMMARY, alert.channelsSummary)
            putExtra(EventReminderReceiver.KEY_LEAD_MINUTES, alert.leadMinutes)
            putExtra(EventReminderReceiver.KEY_YOUTUBE_URL, alert.youtubeUrl)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alert.eventId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = maxOf(alert.triggerEpochMillis, System.currentTimeMillis() + 2_000L)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    fun cancel(eventId: String) {
        val intent = Intent(context, EventReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
