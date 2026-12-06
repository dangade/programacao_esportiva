package br.com.esportesnatv.domain.model

enum class MatchKeyEventType {
    GOAL,
    OWN_GOAL,
    PENALTY_GOAL,
    RED_CARD
}

data class MatchKeyEvent(
    val minuteDisplay: String,
    val sortMinute: Int,
    val playerName: String,
    val type: MatchKeyEventType,
    val isHomeTeam: Boolean
)

data class StandingRow(
    val position: Int,
    val competitorId: Int,
    val teamName: String,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val goalDiff: Int,
    val points: Int,
    val isHighlighted: Boolean
)

data class CompetitionStandings(
    val competitionName: String,
    val groupName: String?,
    val rows: List<StandingRow>
)

data class FootballMatchDetails(
    val keyEvents: List<MatchKeyEvent> = emptyList(),
    val standings: CompetitionStandings? = null
)
