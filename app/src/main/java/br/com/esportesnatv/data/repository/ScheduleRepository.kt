package br.com.esportesnatv.data.repository

import br.com.esportesnatv.data.local.AppDatabase
import br.com.esportesnatv.data.local.PinnedGroupEntity
import br.com.esportesnatv.data.local.ScheduledAlertEntity
import br.com.esportesnatv.data.local.SportEventEntity
import br.com.esportesnatv.data.remote.AthletePhotoDataSource
import br.com.esportesnatv.data.remote.BlueskyAgendaDataSource
import br.com.esportesnatv.data.remote.FootballLogosDataSource
import br.com.esportesnatv.data.remote.FutebolNaTvDataSource
import br.com.esportesnatv.data.remote.FutebolNaTvDayData
import br.com.esportesnatv.data.remote.MeuGuiaSporTv3DataSource
import br.com.esportesnatv.data.remote.OndeAssistirDataSource
import br.com.esportesnatv.data.remote.SampleScheduleSeed
import br.com.esportesnatv.data.remote.ScoreMatcher
import br.com.esportesnatv.data.remote.Scores365DataSource
import br.com.esportesnatv.domain.model.EventStatus
import br.com.esportesnatv.domain.model.FootballMatchDetails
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

/**
 * Repositório central da agenda esportiva (arquitetura local-first).
 * Orquestra a coleta paralela nas fontes públicas, cruza placares, enriquece escudos/fotos,
 * persiste no Room e sincroniza/limpa automaticamente os alertas agendados.
 */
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

    fun observePinnedGroups(): Flow<Set<String>> {
        return pinnedDao.observeAll().map { list -> list.map { it.groupKey }.toSet() }
    }

    suspend fun getEventById(eventId: String): SportEvent? {
        return eventDao.getEventById(eventId)?.toDomain()
    }

    suspend fun fetchFootballMatchDetails(event: SportEvent): FootballMatchDetails? {
        return scores365DataSource.fetchFootballMatchDetails(event)
    }

    suspend fun refreshScheduleForDate(
        dateIso: String,
        force: Boolean = false
    ): Result<Boolean> = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val existing = eventDao.getEventsForDate(dateIso)
        val existingRealEvents = existing.filter { it.source != "offline_seed" }.map { it.toDomain() }
        val lastUpdated = eventDao.getLastUpdatedMillis(dateIso) ?: 0L
        val hasRealData = existingRealEvents.isNotEmpty()
        val today = LocalDate.now(zone)
        val targetDate = runCatching { LocalDate.parse(dateIso, isoFmt) }.getOrDefault(today)
        val isTodayOrPast = !targetDate.isAfter(today)
        val isPastDate = targetDate.isBefore(today)

        // Cache menor para hoje (3 min) para atualizar placares rapidamente; 20 min para demais datas
        val cacheTtlMillis = if (targetDate == today) 3 * 60_000L else 20 * 60_000L
        if (!force && hasRealData && (now - lastUpdated) < cacheTtlMillis) {
            pruneFinishedAlerts(now)
            return@withContext Result.success(false)
        }

        coroutineScope {
            // ondeassistir.net.br não mantém histórico de datas passadas (retorna os jogos de hoje)
            val primaryDeferred = async {
                if (isPastDate) {
                    Result.success(emptyList())
                } else {
                    ondeAssistirDataSource.fetchScheduleForDate(dateIso)
                }
            }
            val futebolNaTvDeferred = async { futebolNaTvDataSource.fetchDayDataForDate(dateIso) }
            val sportv3Deferred = async { meuGuiaSporTv3DataSource.fetchLiveScheduleForDate(dateIso) }
            val scoresDeferred = async {
                if (isTodayOrPast) {
                    scores365DataSource.fetchScoresForDate(dateIso)
                } else {
                    Result.success(emptyList())
                }
            }

            val primaryResult = primaryDeferred.await()
            val futebolNaTvDay = futebolNaTvDeferred.await().getOrDefault(FutebolNaTvDayData())
            val sportv3Events = sportv3Deferred.await().getOrDefault(emptyList())
                .filter { it.dateIso == dateIso }
            val scores365 = scoresDeferred.await().getOrDefault(emptyList())
            val combinedScores = futebolNaTvDay.scores + scores365

            val primaryForDate = primaryResult.getOrDefault(emptyList())
                .filter { it.dateIso == dateIso }

            // Monta base real do dia:
            // - Datas de hoje/futuras: OndeAssistir + SporTV 3 (fallback: FutebolNaTV / cache existente)
            // - Datas passadas (ONTEM): preserva eventos já salvos do dia anterior + complementa com FutebolNaTV (/jogos-ontem/) e SporTV 3
            val baseEvents = when {
                primaryForDate.isNotEmpty() -> {
                    mergeEventsWithSportv3(primaryForDate, sportv3Events)
                }
                existingRealEvents.isNotEmpty() -> {
                    val withSp3 = mergeEventsWithSportv3(existingRealEvents, sportv3Events)
                    mergeMissingEvents(withSp3, futebolNaTvDay.events)
                }
                futebolNaTvDay.events.isNotEmpty() || sportv3Events.isNotEmpty() -> {
                    mergeEventsWithSportv3(futebolNaTvDay.events, sportv3Events)
                }
                else -> emptyList()
            }

            if (baseEvents.isNotEmpty()) {
                val withScores = ScoreMatcher.applyScores(baseEvents, combinedScores)
                val withFootballLogos = footballLogosDataSource.enrichFootballLogos(withScores)
                val enriched = athletePhotoDataSource.enrichIndividualAthletes(withFootballLogos)
                    .filter { it.dateIso == dateIso }

                val entities = enriched.map { SportEventEntity.fromDomain(it, now) }
                eventDao.replaceEventsForDate(dateIso, entities)
                syncActiveAlertsWithNewSchedule(enriched, now)
                Result.success(true)
            } else {
                pruneFinishedAlerts(now)
                if (existing.isEmpty() && !isPastDate) {
                    val seed = SampleScheduleSeed.forDate(dateIso)
                    eventDao.replaceEventsForDate(
                        dateIso,
                        seed.map { SportEventEntity.fromDomain(it, now) }
                    )
                }
                val failure = primaryResult.exceptionOrNull()
                if (failure != null && !isPastDate) {
                    Result.failure(failure)
                } else {
                    Result.success(false)
                }
            }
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

    internal fun mergeMissingEvents(
        baseEvents: List<SportEvent>,
        candidateEvents: List<SportEvent>
    ): List<SportEvent> {
        if (candidateEvents.isEmpty()) return baseEvents
        if (baseEvents.isEmpty()) return candidateEvents

        val result = baseEvents.toMutableList()
        for (cand in candidateEvents) {
            val alreadyExists = result.any { existing ->
                existing.id == cand.id || (
                    existing.sport == cand.sport &&
                        abs(existing.startEpochMillis - cand.startEpochMillis) <= 60 * 60_000L &&
                        matchupsOverlap(existing, cand)
                    )
            }
            if (!alreadyExists) {
                result.add(cand)
            }
        }
        return result
            .distinctBy { it.id }
            .sortedWith(compareBy<SportEvent> { it.startEpochMillis }.thenBy { it.sport.ordinal })
    }

    private fun matchupsOverlap(a: SportEvent, b: SportEvent): Boolean {
        if (a.isMatchup() && b.isMatchup()) {
            val h1 = a.homeTeam.orEmpty()
            val a1 = a.awayTeam.orEmpty()
            val h2 = b.homeTeam.orEmpty()
            val a2 = b.awayTeam.orEmpty()
            val direct = ScoreMatcher.teamSimilarity(h1, h2) >= 0.75 &&
                ScoreMatcher.teamSimilarity(a1, a2) >= 0.75
            val reverse = ScoreMatcher.teamSimilarity(h1, a2) >= 0.75 &&
                ScoreMatcher.teamSimilarity(a1, h2) >= 0.75
            return direct || reverse
        }
        return titlesOverlap(a, b)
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

    /**
     * Remove automaticamente dos alertas (e cancela no AlarmManager) todos os eventos
     * já encerrados — seja por confirmação de placar final (`FIM`) ou pelo término da duração estimada.
     */
    suspend fun pruneFinishedAlerts(nowMillis: Long = System.currentTimeMillis()): Int {
        val allAlerts = alertDao.getAllAlerts()
        var removedCount = 0
        for (alert in allAlerts) {
            val event = eventDao.getEventById(alert.eventId)?.toDomain()
            if (alert.isEventFinished(nowMillis, event)) {
                alarmScheduler.cancel(alert.eventId)
                alertDao.deleteByEventId(alert.eventId)
                removedCount++
            }
        }
        return removedCount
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

    private suspend fun syncActiveAlertsWithNewSchedule(
        events: List<SportEvent>,
        now: Long = System.currentTimeMillis()
    ) {
        pruneFinishedAlerts(now)
        for (event in events) {
            val alert = alertDao.getAlertByEventId(event.id) ?: continue
            if (event.eventStatus(now) == EventStatus.FINISHED) {
                alarmScheduler.cancel(event.id)
                alertDao.deleteByEventId(event.id)
                continue
            }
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
}
