package br.com.esportesnatv.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.esportesnatv.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val scheduler = AlarmScheduler(context)
                val db = AppDatabase.getInstance(context)
                val dao = db.scheduledAlertDao()
                val eventDao = db.sportEventDao()
                for (alert in dao.getAllAlerts()) {
                    val ev = eventDao.getEventById(alert.eventId)?.toDomain()
                    if (alert.isEventFinished(now, ev)) {
                        scheduler.cancel(alert.eventId)
                        dao.deleteByEventId(alert.eventId)
                    }
                }
                val futureAlerts = dao.getPendingFutureAlerts(now)
                for (alert in futureAlerts) {
                    scheduler.schedule(alert)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
