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
                val scheduler = AlarmScheduler(context)
                val dao = AppDatabase.getInstance(context).scheduledAlertDao()
                val futureAlerts = dao.getPendingFutureAlerts(System.currentTimeMillis())
                for (alert in futureAlerts) {
                    scheduler.schedule(alert)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
