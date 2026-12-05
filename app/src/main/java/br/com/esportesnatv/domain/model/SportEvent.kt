package br.com.esportesnatv.domain.model

enum class EventStatus {
    UPCOMING,
    LIVE,
    FINISHED
}

data class SportEvent(
    val id: String,
    val dateIso: String,
    val startEpochMillis: Long,
    val timeDisplay: String,
    val sport: SportCategory,
    val competition: String,
    val title: String,
    val homeTeam: String? = null,
    val awayTeam: String? = null,
    val channels: List<BroadcastChannel>,
    val detailsUrl: String? = null,
    val source: String = "ondeassistir",
    val homeScore: String? = null,
    val awayScore: String? = null,
    val matchStatusText: String? = null,
    val isFinishedConfirmed: Boolean = false,
    val isLiveConfirmed: Boolean = false,
    val homeLogoUrl: String? = null,
    val awayLogoUrl: String? = null,
    val isWomen: Boolean = false
) {
    fun eventStatus(nowMillis: Long): EventStatus {
        if (isFinishedConfirmed) return EventStatus.FINISHED
        if (isLiveConfirmed) return EventStatus.LIVE

        val durationMillis = sport.estimatedDurationMinutes * 60_000L
        return when {
            nowMillis < startEpochMillis -> EventStatus.UPCOMING
            nowMillis <= startEpochMillis + durationMillis -> EventStatus.LIVE
            else -> EventStatus.FINISHED
        }
    }

    fun sportDisplayName(): String {
        return if (isWomen && !sport.displayName.contains("Feminino", ignoreCase = true)) {
            "${sport.displayName} Feminino"
        } else {
            sport.displayName
        }
    }

    fun hasScore(): Boolean = !homeScore.isNullOrBlank() && !awayScore.isNullOrBlank()

    fun channelsSummary(): String {
        if (channels.isEmpty()) return "A confirmar"
        return channels.joinToString(" • ") { ch ->
            if (ch.isYouTube && !ch.name.contains("youtube", ignoreCase = true)) {
                "${ch.name} (YouTube)"
            } else {
                ch.name
            }
        }
    }

    fun primaryYouTubeUrl(): String? {
        return channels.firstOrNull { ch ->
            ch.isYouTube && !ch.url.isNullOrBlank()
        }?.url
    }

    fun hasBrazilianTvOrYouTube(): Boolean {
        return channels.any { it.isBrazilianTvOrYouTube }
    }

    fun isMatchup(): Boolean = !homeTeam.isNullOrBlank() && !awayTeam.isNullOrBlank()
}
