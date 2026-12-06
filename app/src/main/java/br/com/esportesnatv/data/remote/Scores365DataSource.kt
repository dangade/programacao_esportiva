package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.FootballMatchDetails
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

class Scores365DataSource(
    private val client: OkHttpClient
) {
    private val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val brFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private val scoresByDateCache = ConcurrentHashMap<String, Pair<Long, List<ExternalMatchScore>>>()
    private val standingsJsonCache = ConcurrentHashMap<Int, Pair<Long, String>>()

    suspend fun fetchScoresForDate(dateIso: String): Result<List<ExternalMatchScore>> = withContext(Dispatchers.IO) {
        runCatching {
            val brDate = LocalDate.parse(dateIso, isoFmt).format(brFmt)
            val url = "https://webws.365scores.com/web/games/allscores/" +
                "?appTypeId=5&langId=31&timezoneName=America/Sao_Paulo&userCountryId=21" +
                "&startDate=$brDate&endDate=$brDate&sports=1,2,3,4,6,8"

            val body = executeGet(url)
            val parsed = Scores365Parser.parseAllScores(body)
            scoresByDateCache[dateIso] = System.currentTimeMillis() to parsed
            parsed
        }
    }

    suspend fun fetchFootballMatchDetails(event: SportEvent): FootballMatchDetails? = withContext(Dispatchers.IO) {
        if (event.sport != SportCategory.FUTEBOL || !event.isMatchup()) return@withContext null

        val now = System.currentTimeMillis()
        val cachedScores = scoresByDateCache[event.dateIso]
        val scores = if (cachedScores != null && (now - cachedScores.first) < 5 * 60_000L) {
            cachedScores.second
        } else {
            fetchScoresForDate(event.dateIso).getOrDefault(emptyList())
        }

        val (match, swapped) = ScoreMatcher.findBestScoreMatch(event, scores) ?: return@withContext null

        val shouldFetchEvents = (event.isLiveConfirmed || event.isFinishedConfirmed || event.hasScore() ||
            match.isLive || match.isFinished) && match.gameId != null

        coroutineScope {
            val eventsDeferred = async {
                if (!shouldFetchEvents || match.gameId == null) return@async emptyList()
                runCatching {
                    val url = "https://webws.365scores.com/web/game/?appTypeId=5&langId=31&gameId=${match.gameId}"
                    val body = executeGet(url)
                    Scores365Parser.parseGameKeyEvents(body, swapped = swapped)
                }.getOrDefault(emptyList())
            }

            val standingsDeferred = async {
                val compId = match.competitionId ?: return@async null
                runCatching {
                    val cachedStanding = standingsJsonCache[compId]
                    val rawJson = if (cachedStanding != null && (now - cachedStanding.first) < 10 * 60_000L) {
                        cachedStanding.second
                    } else {
                        val url = "https://webws.365scores.com/web/standings/?appTypeId=5&langId=31&competitions=$compId"
                        executeGet(url).also { standingsJsonCache[compId] = now to it }
                    }
                    Scores365Parser.parseStandings(
                        rawJson = rawJson,
                        homeCompetitorId = match.homeCompetitorId,
                        awayCompetitorId = match.awayCompetitorId,
                        homeTeamName = event.homeTeam,
                        awayTeamName = event.awayTeam
                    )
                }.getOrNull()
            }

            val keyEvents = eventsDeferred.await()
            val standings = standingsDeferred.await()
            if (keyEvents.isEmpty() && standings == null) {
                null
            } else {
                FootballMatchDetails(keyEvents = keyEvents, standings = standings)
            }
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36")
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} ao consultar 365Scores")
            }
            return response.body?.string()
                ?: throw IOException("Resposta vazia do 365Scores")
        }
    }
}
