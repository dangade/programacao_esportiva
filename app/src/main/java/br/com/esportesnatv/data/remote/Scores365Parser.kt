package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.CompetitionStandings
import br.com.esportesnatv.domain.model.MatchKeyEvent
import br.com.esportesnatv.domain.model.MatchKeyEventType
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.StandingRow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

import java.time.OffsetDateTime

data class ExternalMatchScore(
    val sport: SportCategory,
    val homeName: String,
    val homeShortName: String,
    val awayName: String,
    val awayShortName: String,
    val homeScore: String?,
    val awayScore: String?,
    val isFinished: Boolean,
    val isLive: Boolean,
    val statusText: String,
    val homeLogoUrl: String? = null,
    val awayLogoUrl: String? = null,
    val isWomen: Boolean = false,
    val gameId: Int? = null,
    val competitionId: Int? = null,
    val homeCompetitorId: Int? = null,
    val awayCompetitorId: Int? = null,
    val startEpochMillis: Long? = null,
    val competitionName: String = ""
)

object Scores365Parser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseAllScores(rawJson: String): List<ExternalMatchScore> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val games = root["games"] as? JsonArray ?: return emptyList()

        return games.mapNotNull { el ->
            val game = el as? JsonObject ?: return@mapNotNull null
            val statusGroup = game["statusGroup"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
            if (statusGroup != 2 && statusGroup != 3 && statusGroup != 4) return@mapNotNull null

            val sportId = game["sportId"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
            val sport = mapSportId(sportId) ?: return@mapNotNull null

            val homeObj = game["homeCompetitor"] as? JsonObject ?: return@mapNotNull null
            val awayObj = game["awayCompetitor"] as? JsonObject ?: return@mapNotNull null

            val homeName = homeObj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
            val awayName = awayObj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (homeName.isEmpty() || awayName.isEmpty()) return@mapNotNull null

            val homeScoreDouble = homeObj["score"]?.jsonPrimitive?.doubleOrNull ?: -1.0
            val awayScoreDouble = awayObj["score"]?.jsonPrimitive?.doubleOrNull ?: -1.0
            val hasValidScores = (statusGroup == 3 || statusGroup == 4) &&
                homeScoreDouble >= 0.0 && awayScoreDouble >= 0.0

            val homeShort = homeObj["shortName"]?.jsonPrimitive?.content?.trim().orEmpty()
            val awayShort = awayObj["shortName"]?.jsonPrimitive?.content?.trim().orEmpty()

            val shortStatus = game["shortStatusText"]?.jsonPrimitive?.content?.trim().orEmpty()
            val fullStatus = game["statusText"]?.jsonPrimitive?.content?.trim().orEmpty()
            val statusText = shortStatus.ifBlank { fullStatus }.ifBlank {
                when (statusGroup) {
                    4 -> "FIM"
                    3 -> "VIVO"
                    else -> ""
                }
            }

            val homeLogo = buildCompetitorLogoUrl(homeObj)
            val awayLogo = buildCompetitorLogoUrl(awayObj)

            val homeGender = homeObj["gender"]?.jsonPrimitive?.intOrNull
            val awayGender = awayObj["gender"]?.jsonPrimitive?.intOrNull
            val competitionName = game["competitionDisplayName"]?.jsonPrimitive?.content?.trim().orEmpty()
            val startEpochMillis = game["startTime"]?.jsonPrimitive?.content?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { raw -> runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull() }
            val isWomen = homeGender == 2 || awayGender == 2 ||
                FutebolNaTvParser.detectWomen("$competitionName $homeName $awayName")

            ExternalMatchScore(
                sport = sport,
                homeName = homeName,
                homeShortName = homeShort,
                awayName = awayName,
                awayShortName = awayShort,
                homeScore = if (hasValidScores) formatScore(homeScoreDouble) else null,
                awayScore = if (hasValidScores) formatScore(awayScoreDouble) else null,
                isFinished = statusGroup == 4,
                isLive = statusGroup == 3,
                statusText = statusText,
                homeLogoUrl = homeLogo,
                awayLogoUrl = awayLogo,
                isWomen = isWomen,
                gameId = game["id"]?.jsonPrimitive?.intOrNull,
                competitionId = game["competitionId"]?.jsonPrimitive?.intOrNull,
                homeCompetitorId = homeObj["id"]?.jsonPrimitive?.intOrNull,
                awayCompetitorId = awayObj["id"]?.jsonPrimitive?.intOrNull,
                startEpochMillis = startEpochMillis,
                competitionName = competitionName
            )
        }
    }

    fun parseGameKeyEvents(
        rawJson: String,
        swapped: Boolean = false
    ): List<MatchKeyEvent> {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val game = root["game"] as? JsonObject ?: return emptyList()
            val homeId = (game["homeCompetitor"] as? JsonObject)?.get("id")?.jsonPrimitive?.intOrNull
            val awayId = (game["awayCompetitor"] as? JsonObject)?.get("id")?.jsonPrimitive?.intOrNull

            val members = hashMapOf<Int, String>()
            (game["members"] as? JsonArray)?.forEach { item ->
                val obj = item as? JsonObject ?: return@forEach
                val id = obj["id"]?.jsonPrimitive?.intOrNull ?: return@forEach
                val name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                    .ifBlank { obj["shortName"]?.jsonPrimitive?.content?.trim().orEmpty() }
                if (name.isNotBlank()) members[id] = name
            }

            val eventsArray = game["events"] as? JsonArray ?: return emptyList()
            eventsArray.mapNotNull { item ->
                val ev = item as? JsonObject ?: return@mapNotNull null
                val et = ev["eventType"] as? JsonObject ?: return@mapNotNull null
                val typeId = et["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val subTypeId = et["subTypeId"]?.jsonPrimitive?.intOrNull ?: -1
                val typeName = et["name"]?.jsonPrimitive?.content?.lowercase().orEmpty()
                val subTypeName = et["subTypeName"]?.jsonPrimitive?.content?.lowercase().orEmpty()

                val keyType = when {
                    typeId == 1 -> when {
                        subTypeId == 2 || subTypeName.contains("own") || subTypeName.contains("contra") ->
                            MatchKeyEventType.OWN_GOAL
                        subTypeId == 3 || subTypeName.contains("pen") ->
                            MatchKeyEventType.PENALTY_GOAL
                        else -> MatchKeyEventType.GOAL
                    }
                    typeId == 3 || typeId == 4 ||
                        typeName.contains("vermelho") || typeName.contains("red") ->
                        MatchKeyEventType.RED_CARD
                    else -> return@mapNotNull null
                }

                val compId = ev["competitorId"]?.jsonPrimitive?.intOrNull
                val isRawHome = when {
                    homeId != null && compId == homeId -> true
                    awayId != null && compId == awayId -> false
                    else -> true
                }
                val isHomeTeam = if (swapped) !isRawHome else isRawHome

                val playerId = ev["playerId"]?.jsonPrimitive?.intOrNull
                val playerName = (playerId?.let { members[it] } ?: "").ifBlank { "Jogador" }

                val baseMin = ev["gameTime"]?.jsonPrimitive?.intOrNull ?: 0
                val addedMin = ev["addedTime"]?.jsonPrimitive?.intOrNull ?: 0
                val rawDisplay = ev["gameTimeDisplay"]?.jsonPrimitive?.content?.trim().orEmpty()
                val minuteDisplay = when {
                    addedMin > 0 && baseMin > 0 -> "${baseMin}+${addedMin}'"
                    rawDisplay.isNotBlank() -> rawDisplay
                    baseMin > 0 -> "${baseMin}'"
                    else -> ""
                }

                MatchKeyEvent(
                    minuteDisplay = minuteDisplay,
                    sortMinute = baseMin * 100 + addedMin,
                    playerName = playerName,
                    type = keyType,
                    isHomeTeam = isHomeTeam
                )
            }.sortedBy { it.sortMinute }
        }.getOrDefault(emptyList())
    }

    fun parseStandings(
        rawJson: String,
        homeCompetitorId: Int?,
        awayCompetitorId: Int?,
        homeTeamName: String?,
        awayTeamName: String?
    ): CompetitionStandings? {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val standingsArr = root["standings"] as? JsonArray ?: return null
            val first = standingsArr.firstOrNull() as? JsonObject ?: return null
            val allRows = first["rows"] as? JsonArray ?: return null
            if (allRows.isEmpty()) return null

            val compName = first["displayName"]?.jsonPrimitive?.content?.trim().orEmpty()
            val groupNamesByNum = hashMapOf<Int, String>()
            (first["groups"] as? JsonArray)?.forEach { g ->
                val gObj = g as? JsonObject ?: return@forEach
                val num = gObj["num"]?.jsonPrimitive?.intOrNull ?: return@forEach
                val name = gObj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (name.isNotBlank()) groupNamesByNum[num] = name
            }

            // Detecta se há grupos (ex.: fase de grupos) e filtra para o grupo dos times do jogo
            val rowObjects = allRows.mapNotNull { it as? JsonObject }
            fun matchesTeam(rowObj: JsonObject): Boolean {
                val comp = rowObj["competitor"] as? JsonObject ?: return false
                val id = comp["id"]?.jsonPrimitive?.intOrNull
                val name = comp["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (id != null && (id == homeCompetitorId || id == awayCompetitorId)) return true
                if (!homeTeamName.isNullOrBlank() && ScoreMatcher.teamSimilarity(name, homeTeamName) >= 0.80) return true
                if (!awayTeamName.isNullOrBlank() && ScoreMatcher.teamSimilarity(name, awayTeamName) >= 0.80) return true
                return false
            }

            val distinctGroups = rowObjects.mapNotNull { it["groupNum"]?.jsonPrimitive?.intOrNull }.toSet()
            var selectedGroupName: String? = null
            val filteredRowObjects = if (distinctGroups.size > 1) {
                val targetGroupNum = rowObjects
                    .firstOrNull { matchesTeam(it) }
                    ?.get("groupNum")?.jsonPrimitive?.intOrNull
                if (targetGroupNum != null) {
                    selectedGroupName = groupNamesByNum[targetGroupNum]
                    rowObjects.filter { it["groupNum"]?.jsonPrimitive?.intOrNull == targetGroupNum }
                } else {
                    rowObjects
                }
            } else {
                rowObjects
            }

            val parsedRows = filteredRowObjects.mapNotNull { rowObj ->
                val comp = rowObj["competitor"] as? JsonObject ?: return@mapNotNull null
                val compId = comp["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val name = comp["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (name.isBlank()) return@mapNotNull null

                StandingRow(
                    position = rowObj["position"]?.jsonPrimitive?.intOrNull ?: 0,
                    competitorId = compId,
                    teamName = name,
                    played = rowObj["gamePlayed"]?.jsonPrimitive?.intOrNull ?: 0,
                    won = rowObj["gamesWon"]?.jsonPrimitive?.intOrNull ?: 0,
                    drawn = rowObj["gamesEven"]?.jsonPrimitive?.intOrNull ?: 0,
                    lost = rowObj["gamesLost"]?.jsonPrimitive?.intOrNull ?: 0,
                    goalDiff = (rowObj["ratio"]?.jsonPrimitive?.doubleOrNull ?: 0.0).toInt(),
                    points = (rowObj["points"]?.jsonPrimitive?.doubleOrNull ?: 0.0).toInt(),
                    isHighlighted = matchesTeam(rowObj)
                )
            }.sortedBy { it.position }

            if (parsedRows.isEmpty()) return null

            CompetitionStandings(
                competitionName = compName,
                groupName = selectedGroupName,
                rows = parsedRows
            )
        }.getOrNull()
    }

    private fun buildCompetitorLogoUrl(compObj: JsonObject): String? {
        val id = compObj["id"]?.jsonPrimitive?.intOrNull ?: return null
        val version = compObj["imageVersion"]?.jsonPrimitive?.intOrNull ?: 1
        return "https://imagecache.365scores.com/image/upload/f_png,w_48,h_48,c_limit,q_auto:eco,dpr_2,d_Competitors:default1.png/v$version/Competitors/$id"
    }

    private fun mapSportId(sportId: Int): SportCategory? = when (sportId) {
        1 -> SportCategory.FUTEBOL
        2 -> SportCategory.BASQUETE
        3 -> SportCategory.TENIS
        4 -> SportCategory.HOQUEI
        6 -> SportCategory.FUTEBOL_AMERICANO
        8 -> SportCategory.VOLEI
        else -> null
    }

    private fun formatScore(value: Double): String {
        val asInt = value.toInt()
        return if (value == asInt.toDouble()) asInt.toString() else value.toString()
    }
}
