package br.com.esportesnatv.data.repository

import br.com.esportesnatv.data.local.AppDatabase
import br.com.esportesnatv.data.local.FavoriteItemEntity
import br.com.esportesnatv.data.local.FavoriteType
import br.com.esportesnatv.data.local.PinnedGroupEntity
import br.com.esportesnatv.data.local.ScheduledAlertEntity
import br.com.esportesnatv.data.local.SportEventEntity
import br.com.esportesnatv.data.remote.AthletePhotoDataSource
import br.com.esportesnatv.data.remote.BlueskyAgendaDataSource
import br.com.esportesnatv.data.remote.FootballLogosDataSource
import br.com.esportesnatv.data.remote.FutebolNaTvDataSource
import br.com.esportesnatv.data.remote.MeuGuiaSporTv3DataSource
import br.com.esportesnatv.data.remote.OndeAssistirDataSource
import br.com.esportesnatv.data.remote.SampleScheduleSeed
import br.com.esportesnatv.data.remote.ScoreMatcher
import br.com.esportesnatv.data.remote.Scores365DataSource
import br.com.esportesnatv.domain.model.SocialAgendaPost
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import br.com.esportesnatv.notifications.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

class ScheduleRepository(
    private val database: AppDatabase,
    private val ondeAssistirDataSource: OndeAssistirDataSource,
    private val futebolNaTvDataSource: FutebolNaTvDataSource,
    private val meuGuiaSporTv3DataSource: MeuGuiaSporTv3DataSource,
    private val scores365DataSource: Scores365DataSource,
    private val footballLogosDataSource: FootballLogosDataSource,
    private val athletePhotoDataSource: AthletePhotoDataSource,
    private val blueskyDataSource: BlueskyAgendaDataSource,
    private val alarmScheduler: AlarmScheduler
) {
    private val eventDao = database.sportEventDao()
    private val alertDao = database.scheduledAlertDao()
    private val favoriteDao = database.favoriteDao()
    private val pinnedDao = database.pinnedGroupDao()
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun observeEventsForDate(dateIso: String): Flow<List<SportEvent>> {
        return eventDao.observeEventsForDate(dateIso).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun observeEventsForDates(dates: List<String>): Flow<List<SportEvent>> {
        return eventDao.observeEventsForDates(dates).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun observeAlerts(): Flow<List<ScheduledAlertEntity>> = alertDao.observeAllAlerts()

    fun observeFavorites(): Flow<List<FavoriteItemEntity>> = favoriteDao.observeAll()

    fun observePinnedGroups(): Flow<Set<String>> {
        return pinnedDao.observeAll().map { list -> list.map { it.groupKey }.toSet() }
    }

    suspend fun getEventById(eventId: String): SportEvent? {
        return eventDao.getEventById(eventId)?.toDomain()
    }

    suspend fun refreshScheduleForDate(
        dateIso: String,
        force: Boolean = false
    ): Result<Boolean> = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val existing = eventDao.getEventsForDate(dateIso)
        val lastUpdated = eventDao.getLastUpdatedMillis(dateIso) ?: 0L
        val hasRealData = existing.any { it.source != "offline_seed" }
        val today = LocalDate.now(zone)
        val targetDate = runCatching { LocalDate.parse(dateIso, isoFmt) }.getOrDefault(today)
        val isTodayOrPast = !targetDate.isAfter(today)

        // Cache menor para hoje (3 min) para atualizar placares rapidamente; 20 min para datas futuras
        val cacheTtlMillis = if (targetDate == today) 3 * 60_000L else 20 * 60_000L
        if (!force && hasRealData && (now - lastUpdated) < cacheTtlMillis) {
            return@withContext Result.success(false)
        }

        coroutineScope {
            val primaryDeferred = async { ondeAssistirDataSource.fetchScheduleForDate(dateIso) }
            val futebolNaTvDeferred = async { futebolNaTvDataSource.fetchMatchesForDate(dateIso) }
            val sportv3Deferred = async { meuGuiaSporTv3DataSource.fetchLiveScheduleForDate(dateIso) }
            val scoresDeferred = async {
                if (isTodayOrPast) {
                    scores365DataSource.fetchScoresForDate(dateIso)
                } else {
                    Result.success(emptyList())
                }
            }

            val primaryResult = primaryDeferred.await()
            val futebolNaTvScores = futebolNaTvDeferred.await().getOrDefault(emptyList())
            val sportv3Events = sportv3Deferred.await().getOrDefault(emptyList())
            val scores365 = scoresDeferred.await().getOrDefault(emptyList())
            val combinedScores = futebolNaTvScores + scores365

            primaryResult.fold(
                onSuccess = { primaryEvents ->
                    val merged = mergeEventsWithSportv3(primaryEvents, sportv3Events)
                    val withScores = ScoreMatcher.applyScores(merged, combinedScores)
                    val withFootballLogos = footballLogosDataSource.enrichFootballLogos(withScores)
                    val enriched = athletePhotoDataSource.enrichIndividualAthletes(withFootballLogos)

                    if (enriched.isNotEmpty()) {
                        val entities = enriched.map { SportEventEntity.fromDomain(it, now) }
                        eventDao.replaceEventsForDate(dateIso, entities)
                        syncActiveAlertsWithNewSchedule(enriched)
                        Result.success(true)
                    } else {
                        if (existing.isEmpty()) {
                            val seed = SampleScheduleSeed.forDate(dateIso)
                            eventDao.replaceEventsForDate(
                                dateIso,
                                seed.map { SportEventEntity.fromDomain(it, now) }
                            )
                        }
                        Result.success(false)
                    }
                },
                onFailure = { error ->
                    // Se o primário falhou mas SporTV 3 respondeu, salvamos SporTV 3 + placares; senão fallback offline
                    if (sportv3Events.isNotEmpty()) {
                        val withScores = ScoreMatcher.applyScores(sportv3Events, combinedScores)
                        eventDao.replaceEventsForDate(
                            dateIso,
                            withScores.map { SportEventEntity.fromDomain(it, now) }
                        )
                        Result.success(true)
                    } else {
                        if (existing.isEmpty()) {
                            val seed = SampleScheduleSeed.forDate(dateIso)
                            eventDao.replaceEventsForDate(
                                dateIso,
                                seed.map { SportEventEntity.fromDomain(it, now) }
                            )
                        }
                        Result.failure(error)
                    }
                }
            )
        }
    }

    internal fun mergeEventsWithSportv3(
        primaryEvents: List<SportEvent>,
        sportv3Events: List<SportEvent>
    ): List<SportEvent> {
        if (sportv3Events.isEmpty()) return primaryEvents
        if (primaryEvents.isEmpty()) return sportv3Events

        val mutablePrimary = primaryEvents.toMutableList()
        val extras = mutableListOf<SportEvent>()

        for (sp3Event in sportv3Events) {
            val matchIndex = mutablePrimary.indexOfFirst { existing ->
                val sameSport = existing.sport == sp3Event.sport
                val closeInTime = abs(existing.startEpochMillis - sp3Event.startEpochMillis) <= 45 * 60_000L
                val alreadyHasSportv3 = existing.channels.any {
                    it.name.equals("SporTV 3", ignoreCase = true) ||
                        it.name.equals("sportv3", ignoreCase = true)
                }
                sameSport && closeInTime && (alreadyHasSportv3 || titlesOverlap(existing, sp3Event))
            }

            if (matchIndex >= 0) {
                val existing = mutablePrimary[matchIndex]
                val hasSp3 = existing.channels.any { it.name.equals("SporTV 3", ignoreCase = true) }
                if (!hasSp3) {
                    mutablePrimary[matchIndex] = existing.copy(
                        channels = existing.channels + sp3Event.channels
                    )
                }
            } else {
                extras.add(sp3Event)
            }
        }

        return (mutablePrimary + extras)
            .distinctBy { it.id }
            .sortedWith(compareBy<SportEvent> { it.startEpochMillis }.thenBy { it.sport.ordinal })
    }

    private fun titlesOverlap(a: SportEvent, b: SportEvent): Boolean {
        val textA = "${a.competition} ${a.title}".lowercase()
        val textB = "${b.competition} ${b.title}".lowercase()
        val tokensA = textA.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }.toSet()
        val tokensB = textB.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }.toSet()
        return tokensA.intersect(tokensB).isNotEmpty()
    }

    suspend fun fetchSocialAgendaPosts(): Result<List<SocialAgendaPost>> {
        return blueskyDataSource.fetchLatestPosts()
    }

    suspend fun scheduleAlert(event: SportEvent, leadMinutes: Int): ScheduledAlertEntity {
        val now = System.currentTimeMillis()
        val rawTrigger = event.startEpochMillis - (leadMinutes * 60_000L)
        val triggerMillis = if (rawTrigger <= now && event.startEpochMillis > now) {
            minOf(now + 5_000L, event.startEpochMillis)
        } else {
            rawTrigger
        }

        val entity = ScheduledAlertEntity(
            eventId = event.id,
            title = if (event.competition.isNotBlank() && !event.title.contains(event.competition, ignoreCase = true)) {
                "${event.competition}: ${event.title}"
            } else {
                event.title
            },
            competition = event.competition,
            sportName = event.sport.name,
            timeDisplay = event.timeDisplay,
            dateIso = event.dateIso,
            channelsSummary = event.channelsSummary(),
            youtubeUrl = event.primaryYouTubeUrl(),
            startEpochMillis = event.startEpochMillis,
            leadMinutes = leadMinutes,
            triggerEpochMillis = triggerMillis,
            isFired = false
        )
        alertDao.upsert(entity)
        alarmScheduler.schedule(entity)
        return entity
    }

    suspend fun cancelAlert(eventId: String) {
        alertDao.deleteByEventId(eventId)
        alarmScheduler.cancel(eventId)
    }

    suspend fun toggleAlert(event: SportEvent, defaultLeadMinutes: Int): Boolean {
        val existing = alertDao.getAlertByEventId(event.id)
        return if (existing != null) {
            cancelAlert(event.id)
            false
        } else {
            scheduleAlert(event, defaultLeadMinutes)
            true
        }
    }

    suspend fun toggleFavorite(
        key: String,
        type: FavoriteType,
        displayName: String
    ): Boolean {
        val current = favoriteDao.getAll().firstOrNull { it.key == key }
        return if (current != null) {
            favoriteDao.deleteByKey(key)
            false
        } else {
            favoriteDao.upsert(
                FavoriteItemEntity(
                    key = key,
                    type = type.name,
                    displayName = displayName,
                    autoNotify = true
                )
            )
            true
        }
    }

    suspend fun setGroupPinned(groupKey: String, displayName: String, pinned: Boolean) {
        if (pinned) {
            pinnedDao.insert(
                PinnedGroupEntity(
                    groupKey = groupKey,
                    displayName = displayName,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        } else {
            pinnedDao.delete(groupKey)
        }
    }

    suspend fun autoScheduleForFavorites(dateIso: String, defaultLeadMinutes: Int) {
        val favorites = favoriteDao.getAll()
        if (favorites.isEmpty()) return
        val events = eventDao.getEventsForDate(dateIso).map { it.toDomain() }
        val now = System.currentTimeMillis()

        for (event in events) {
            if (event.startEpochMillis <= now) continue
            val existing = alertDao.getAlertByEventId(event.id)
            if (existing != null) continue

            val matches = favorites.any { fav ->
                when (fav.favoriteType) {
                    FavoriteType.SPORT -> fav.key == "sport:${event.sport.name}"
                    FavoriteType.COMPETITION -> fav.displayName.equals(event.competition, ignoreCase = true)
                    FavoriteType.TEAM -> event.title.contains(fav.displayName, ignoreCase = true)
                    FavoriteType.CHANNEL -> event.channels.any { it.name.equals(fav.displayName, ignoreCase = true) }
                }
            }
            if (matches) {
                scheduleAlert(event, defaultLeadMinutes)
            }
        }
    }

    private suspend fun syncActiveAlertsWithNewSchedule(events: List<SportEvent>) {
        val now = System.currentTimeMillis()
        alertDao.deleteOldAlerts(now - 24 * 3600_000L)
        for (event in events) {
            val alert = alertDao.getAlertByEventId(event.id) ?: continue
            if (!alert.isFired && event.startEpochMillis > now) {
                val updatedChannels = event.channelsSummary()
                val newTrigger = event.startEpochMillis - (alert.leadMinutes * 60_000L)
                if (alert.startEpochMillis != event.startEpochMillis || alert.channelsSummary != updatedChannels) {
                    val updated = alert.copy(
                        startEpochMillis = event.startEpochMillis,
                        timeDisplay = event.timeDisplay,
                        channelsSummary = updatedChannels,
                        youtubeUrl = event.primaryYouTubeUrl(),
                        triggerEpochMillis = newTrigger
                    )
                    alertDao.upsert(updated)
                    alarmScheduler.schedule(updated)
                }
            }
        }
    }

    companion object {
        fun sportFavoriteKey(sport: SportCategory): String = "sport:${sport.name}"
        fun competitionFavoriteKey(competition: String): String =
            "comp:${competition.trim().lowercase()}"
        fun teamFavoriteKey(team: String): String = "team:${team.trim().lowercase()}"
        fun channelFavoriteKey(channel: String): String = "chan:${channel.trim().lowercase()}"
    }
}
