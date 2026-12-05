package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class AthletePhotoDataSource(
    private val client: OkHttpClient
) {
    private val cache = ConcurrentHashMap<String, String>()
    private val missing = ConcurrentHashMap.newKeySet<String>()

    suspend fun enrichIndividualAthletes(events: List<SportEvent>): List<SportEvent> = withContext(Dispatchers.IO) {
        val individualEvents = events.filter { isIndividualSport(it.sport) && it.isMatchup() }
        if (individualEvents.isEmpty()) return@withContext events

        // Coleta nomes únicos de atletas que ainda não têm miniatura
        val toFetch = linkedSetOf<Pair<String, SportCategory>>()
        for (ev in individualEvents) {
            val h = cleanAthleteName(ev.homeTeam.orEmpty())
            val a = cleanAthleteName(ev.awayTeam.orEmpty())
            if (ev.homeLogoUrl.isNullOrBlank() && h.isNotBlank() && !cache.containsKey(h) && !missing.contains(h)) {
                toFetch.add(h to ev.sport)
            }
            if (ev.awayLogoUrl.isNullOrBlank() && a.isNotBlank() && !cache.containsKey(a) && !missing.contains(a)) {
                toFetch.add(a to ev.sport)
            }
        }

        // Busca em paralelo até 12 atletas por atualização para manter abertura rápida
        if (toFetch.isNotEmpty()) {
            coroutineScope {
                toFetch.take(12).map { (name, sport) ->
                    async {
                        val url = fetchThumbnail(name, sport)
                        if (url != null) {
                            cache[name] = url
                        } else {
                            missing.add(name)
                        }
                    }
                }.awaitAll()
            }
        }

        events.map { ev ->
            if (!isIndividualSport(ev.sport) || !ev.isMatchup()) return@map ev
            val hName = cleanAthleteName(ev.homeTeam.orEmpty())
            val aName = cleanAthleteName(ev.awayTeam.orEmpty())
            val hUrl = ev.homeLogoUrl ?: cache[hName]
            val aUrl = ev.awayLogoUrl ?: cache[aName]
            if (hUrl != ev.homeLogoUrl || aUrl != ev.awayLogoUrl) {
                ev.copy(homeLogoUrl = hUrl, awayLogoUrl = aUrl)
            } else {
                ev
            }
        }
    }

    private fun fetchThumbnail(athleteName: String, sport: SportCategory): String? {
        val sportHint = when (sport) {
            SportCategory.TENIS -> "tennis"
            SportCategory.LUTAS -> "boxer OR fighter OR MMA"
            SportCategory.TENIS_DE_MESA -> "table tennis"
            SportCategory.GOLFE -> "golfer"
            else -> ""
        }
        return queryWikipedia("pt", athleteName)
            ?: queryWikipedia("en", "$athleteName $sportHint".trim())
            ?: queryWikipedia("en", athleteName)
    }

    private fun queryWikipedia(lang: String, query: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://$lang.wikipedia.org/w/api.php?action=query" +
                "&generator=search&gsrsearch=$encoded&gsrlimit=1" +
                "&prop=pageimages&pithumbsize=120&format=json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "EsportesNaTV/1.0 (Android)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                extractThumbnailUrl(body)
            }
        }.getOrNull()
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        private val parensRegex = Regex("\\s*\\([^)]*\\)\\s*$")

        fun isIndividualSport(sport: SportCategory): Boolean {
            return sport == SportCategory.TENIS ||
                sport == SportCategory.LUTAS ||
                sport == SportCategory.TENIS_DE_MESA ||
                sport == SportCategory.GOLFE
        }

        internal fun cleanAthleteName(raw: String): String {
            return parensRegex.replace(raw.trim(), "").trim()
        }

        fun extractThumbnailUrl(rawJson: String): String? {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val pages = root["query"]?.jsonObject?.get("pages") as? JsonObject ?: return null
                for ((_, value) in pages) {
                    val thumb = value.jsonObject["thumbnail"]?.jsonObject
                    val source = thumb?.get("source")?.jsonPrimitive?.content
                    if (!source.isNullOrBlank()) return source
                }
                null
            }.getOrNull()
        }
    }
}
