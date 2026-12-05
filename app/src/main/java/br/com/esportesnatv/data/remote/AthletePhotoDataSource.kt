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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

class AthletePhotoDataSource(
    private val client: OkHttpClient
) {
    private val cache = ConcurrentHashMap<String, String>()
    private val missing = ConcurrentHashMap.newKeySet<String>()

    suspend fun enrichIndividualAthletes(events: List<SportEvent>): List<SportEvent> = withContext(Dispatchers.IO) {
        val individualEvents = events.filter { isIndividualSport(it.sport) && it.isMatchup() }
        if (individualEvents.isEmpty()) return@withContext events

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
        val (ptDisambig, enDisambig) = when (sport) {
            SportCategory.TENIS -> "tenista" to "tennis"
            SportCategory.LUTAS -> "lutador" to "fighter"
            SportCategory.TENIS_DE_MESA -> "mesa-tenista" to "table_tennis"
            SportCategory.GOLFE -> "golfista" to "golfer"
            else -> "" to ""
        }

        // 1. Tenta título exato com desambiguação esportiva (ex: "João_Fonseca_(tenista)", "João_Fonseca_(tennis)")
        if (ptDisambig.isNotEmpty()) {
            queryRestSummary("pt", "${athleteName}_($ptDisambig)")?.let { return it }
            queryRestSummary("en", "${athleteName}_($enDisambig)")?.let { return it }
        }

        // 2. Tenta título exato direto (ex: "Roger_Federer", "Israel_Adesanya")
        queryRestSummary("en", athleteName)?.let { return it }
        queryRestSummary("pt", athleteName)?.let { return it }

        // 3. Fallback: busca ordenada por relevância filtrando pelo sobrenome do atleta
        val lastName = normalize(athleteName).split(" ").lastOrNull { it.length >= 3 }.orEmpty()
        return queryWikipediaSearch("en", athleteName, lastName)
            ?: queryWikipediaSearch("pt", athleteName, lastName)
    }

    private fun queryRestSummary(lang: String, rawTitle: String): String? {
        return runCatching {
            val slug = URLEncoder.encode(rawTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
            val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "EsportesNaTV/1.0 (Android)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                extractRestSummaryThumbnail(body)
            }
        }.getOrNull()
    }

    private fun queryWikipediaSearch(lang: String, query: String, mustContainToken: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://$lang.wikipedia.org/w/api.php?action=query" +
                "&generator=search&gsrsearch=$encoded&gsrlimit=3" +
                "&prop=pageimages&pithumbsize=160&format=json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "EsportesNaTV/1.0 (Android)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                extractThumbnailUrl(body, mustContainToken)
            }
        }.getOrNull()
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        private val parensRegex = Regex("\\s*\\([^)]*\\)\\s*$")
        private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

        fun isIndividualSport(sport: SportCategory): Boolean {
            return sport == SportCategory.TENIS ||
                sport == SportCategory.LUTAS ||
                sport == SportCategory.TENIS_DE_MESA ||
                sport == SportCategory.GOLFE
        }

        internal fun cleanAthleteName(raw: String): String {
            return parensRegex.replace(raw.trim(), "").trim()
        }

        private fun normalize(text: String): String {
            val nfd = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            return diacriticsRegex.replace(nfd, "").trim()
        }

        fun extractRestSummaryThumbnail(rawJson: String): String? {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val type = root["type"]?.jsonPrimitive?.content.orEmpty()
                if (type == "disambiguation") return null
                root["thumbnail"]?.jsonObject?.get("source")?.jsonPrimitive?.content
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        fun extractThumbnailUrl(rawJson: String, mustContainToken: String = ""): String? {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val pages = root["query"]?.jsonObject?.get("pages") as? JsonObject ?: return null
                val sortedPages = pages.values
                    .map { it.jsonObject }
                    .sortedBy { it["index"]?.jsonPrimitive?.intOrNull ?: Int.MAX_VALUE }

                for (page in sortedPages) {
                    val title = normalize(page["title"]?.jsonPrimitive?.content.orEmpty())
                    if (mustContainToken.isNotBlank() && !title.contains(mustContainToken)) continue
                    val source = page["thumbnail"]?.jsonObject?.get("source")?.jsonPrimitive?.content
                    if (!source.isNullOrBlank()) return source
                }
                null
            }.getOrNull()
        }
    }
}
