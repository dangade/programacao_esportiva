package br.com.esportesnatv.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.esportesnatv.EsportesNaTvApp
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class DailySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as EsportesNaTvApp
        val repo = app.container.scheduleRepository
        val prefs = app.container.preferencesRepository.preferencesFlow.first()

        val zone = ZoneId.of("America/Sao_Paulo")
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
        val today = LocalDate.now(zone)
        val tomorrow = today.plusDays(1)

        val todayIso = today.format(fmt)
        val tomorrowIso = tomorrow.format(fmt)

        val resToday = repo.refreshScheduleForDate(todayIso, force = true)
        repo.refreshScheduleForDate(tomorrowIso, force = false)

        if (prefs.autoNotifyFavorites) {
            repo.autoScheduleForFavorites(todayIso, prefs.defaultLeadMinutes)
            repo.autoScheduleForFavorites(tomorrowIso, prefs.defaultLeadMinutes)
        }

        return if (resToday.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "daily_esportes_na_tv_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<DailySyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
