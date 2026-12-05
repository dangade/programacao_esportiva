package br.com.esportesnatv.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.esportesnatv.data.local.AppDatabase
import br.com.esportesnatv.domain.model.SportCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class EventReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getStringExtra(KEY_EVENT_ID) ?: return
        val title = intent.getStringExtra(KEY_TITLE) ?: "Evento esportivo"
        val competition = intent.getStringExtra(KEY_COMPETITION).orEmpty()
        val sportName = intent.getStringExtra(KEY_SPORT_NAME) ?: SportCategory.OUTROS.name
        val timeDisplay = intent.getStringExtra(KEY_TIME_DISPLAY) ?: "--:--"
        val channelsSummary = intent.getStringExtra(KEY_CHANNELS_SUMMARY) ?: "Consulte o app"
        val leadMinutes = intent.getIntExtra(KEY_LEAD_MINUTES, 15)
        val youtubeUrl = intent.getStringExtra(KEY_YOUTUBE_URL)

        NotificationHelper.showEventNotification(
            context = context,
            eventId = eventId,
            attractionTitle = title,
            competition = competition,
            sport = SportCategory.fromKey(sportName),
            timeDisplay = timeDisplay,
            channelsSummary = channelsSummary,
            leadMinutes = leadMinutes,
            youtubeUrl = youtubeUrl
        )

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppDatabase.getInstance(context).scheduledAlertDao().markFired(eventId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val KEY_EVENT_ID = "event_id"
        const val KEY_TITLE = "title"
        const val KEY_COMPETITION = "competition"
        const val KEY_SPORT_NAME = "sport_name"
        const val KEY_TIME_DISPLAY = "time_display"
        const val KEY_CHANNELS_SUMMARY = "channels_summary"
        const val KEY_LEAD_MINUTES = "lead_minutes"
        const val KEY_YOUTUBE_URL = "youtube_url"
    }
}
