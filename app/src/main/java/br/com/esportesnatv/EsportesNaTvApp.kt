package br.com.esportesnatv

import android.app.Application
import android.content.Context
import br.com.esportesnatv.data.local.AppDatabase
import br.com.esportesnatv.data.local.UserPreferencesRepository
import br.com.esportesnatv.data.remote.AthletePhotoDataSource
import br.com.esportesnatv.data.remote.BlueskyAgendaDataSource
import br.com.esportesnatv.data.remote.FootballLogosDataSource
import br.com.esportesnatv.data.remote.FutebolNaTvDataSource
import br.com.esportesnatv.data.remote.MeuGuiaSporTv3DataSource
import br.com.esportesnatv.data.remote.OndeAssistirDataSource
import br.com.esportesnatv.data.remote.Scores365DataSource
import br.com.esportesnatv.data.repository.ScheduleRepository
import br.com.esportesnatv.notifications.AlarmScheduler
import br.com.esportesnatv.notifications.DailySyncWorker
import br.com.esportesnatv.notifications.NotificationHelper
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val database: AppDatabase by lazy { AppDatabase.getInstance(context) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(context) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(context) }

    val scheduleRepository: ScheduleRepository by lazy {
        ScheduleRepository(
            database = database,
            ondeAssistirDataSource = OndeAssistirDataSource(okHttpClient),
            futebolNaTvDataSource = FutebolNaTvDataSource(okHttpClient),
            meuGuiaSporTv3DataSource = MeuGuiaSporTv3DataSource(okHttpClient),
            scores365DataSource = Scores365DataSource(okHttpClient),
            footballLogosDataSource = FootballLogosDataSource(okHttpClient),
            athletePhotoDataSource = AthletePhotoDataSource(okHttpClient),
            blueskyDataSource = BlueskyAgendaDataSource(okHttpClient),
            alarmScheduler = alarmScheduler
        )
    }
}

class EsportesNaTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
        DailySyncWorker.schedulePeriodic(this)
    }
}
