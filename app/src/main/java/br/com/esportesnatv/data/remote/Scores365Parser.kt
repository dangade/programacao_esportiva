package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportCategory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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
    val isWomen: Boolean = false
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
            val isWomen = homeGender == 2 || awayGender == 2 ||
                FutebolNaTvParser.detectWomen("$homeName $awayName")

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
                isWomen = isWomen
            )
        }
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
