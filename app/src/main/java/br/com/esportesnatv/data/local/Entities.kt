package br.com.esportesnatv.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.EventStatus
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val jsonCodec = Json { ignoreUnknownKeys = true }

@Entity(
    tableName = "events",
    indices = [Index(value = ["dateIso"]), Index(value = ["startEpochMillis"])]
)
data class SportEventEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val startEpochMillis: Long,
    val timeDisplay: String,
    val sportName: String,
    val competition: String,
    val title: String,
    val homeTeam: String?,
    val awayTeam: String?,
    val channelsJson: String,
    val detailsUrl: String?,
    val source: String,
    val updatedAtMillis: Long,
    val homeScore: String? = null,
    val awayScore: String? = null,
    val matchStatusText: String? = null,
    val isFinishedConfirmed: Boolean = false,
    val isLiveConfirmed: Boolean = false,
    val homeLogoUrl: String? = null,
    val awayLogoUrl: String? = null,
    val isWomen: Boolean = false
) {
    fun toDomain(): SportEvent {
        val channels = runCatching {
            jsonCodec.decodeFromString<List<BroadcastChannel>>(channelsJson)
        }.getOrDefault(emptyList())

        return SportEvent(
            id = id,
            dateIso = dateIso,
            startEpochMillis = startEpochMillis,
            timeDisplay = timeDisplay,
            sport = SportCategory.fromKey(sportName),
            competition = competition,
            title = title,
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            channels = channels,
            detailsUrl = detailsUrl,
            source = source,
            homeScore = homeScore,
            awayScore = awayScore,
            matchStatusText = matchStatusText,
            isFinishedConfirmed = isFinishedConfirmed,
            isLiveConfirmed = isLiveConfirmed,
            homeLogoUrl = homeLogoUrl,
            awayLogoUrl = awayLogoUrl,
            isWomen = isWomen
        )
    }

    companion object {
        fun fromDomain(event: SportEvent, updatedAtMillis: Long): SportEventEntity {
            return SportEventEntity(
                id = event.id,
                dateIso = event.dateIso,
                startEpochMillis = event.startEpochMillis,
                timeDisplay = event.timeDisplay,
                sportName = event.sport.name,
                competition = event.competition,
                title = event.title,
                homeTeam = event.homeTeam,
                awayTeam = event.awayTeam,
                channelsJson = jsonCodec.encodeToString(event.channels),
                detailsUrl = event.detailsUrl,
                source = event.source,
                updatedAtMillis = updatedAtMillis,
                homeScore = event.homeScore,
                awayScore = event.awayScore,
                matchStatusText = event.matchStatusText,
                isFinishedConfirmed = event.isFinishedConfirmed,
                isLiveConfirmed = event.isLiveConfirmed,
                homeLogoUrl = event.homeLogoUrl,
                awayLogoUrl = event.awayLogoUrl,
                isWomen = event.isWomen
            )
        }
    }
}

@Entity(
    tableName = "scheduled_alerts",
    indices = [Index(value = ["triggerEpochMillis"])]
)
data class ScheduledAlertEntity(
    @PrimaryKey val eventId: String,
    val title: String,
    val competition: String,
    val sportName: String,
    val timeDisplay: String,
    val dateIso: String,
    val channelsSummary: String,
    val youtubeUrl: String?,
    val startEpochMillis: Long,
    val leadMinutes: Int,
    val triggerEpochMillis: Long,
    val isFired: Boolean = false
) {
    fun estimatedEndEpochMillis(): Long {
        val sport = SportCategory.fromKey(sportName)
        return startEpochMillis + sport.estimatedDurationMinutes * 60_000L
    }

    fun isEventFinished(nowMillis: Long, event: SportEvent? = null): Boolean {
        if (event != null) {
            return event.eventStatus(nowMillis) == EventStatus.FINISHED
        }
        return nowMillis > estimatedEndEpochMillis()
    }
}

@Entity(tableName = "pinned_groups")
data class PinnedGroupEntity(
    @PrimaryKey val groupKey: String,
    val displayName: String,
    val createdAtMillis: Long
)
