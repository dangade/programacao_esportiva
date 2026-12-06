package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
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

    private data class FetchKey(
        val name: String,
        val sport: SportCategory,
        val isWomen: Boolean
    ) {
        val cacheKey: String get() = "${sport.name}_${if (isWomen) "W" else "M"}_${normalize(name)}"
    }

    suspend fun enrichIndividualAthletes(events: List<SportEvent>): List<SportEvent> = withContext(Dispatchers.IO) {
        val individualEvents = events.filter { isIndividualSport(it.sport) && it.isMatchup() }
        if (individualEvents.isEmpty()) return@withContext events

        val toFetch = linkedSetOf<FetchKey>()
        for (ev in individualEvents) {
            val isWomen = isWomenEvent(ev)
            val h = cleanAthleteName(ev.homeTeam.orEmpty())
            val a = cleanAthleteName(ev.awayTeam.orEmpty())
            if (ev.homeLogoUrl.isNullOrBlank() && isSingleAthleteName(h)) {
                val key = FetchKey(h, ev.sport, isWomen)
                if (!cache.containsKey(key.cacheKey) && !missing.contains(key.cacheKey)) {
                    toFetch.add(key)
                }
            }
            if (ev.awayLogoUrl.isNullOrBlank() && isSingleAthleteName(a)) {
                val key = FetchKey(a, ev.sport, isWomen)
                if (!cache.containsKey(key.cacheKey) && !missing.contains(key.cacheKey)) {
                    toFetch.add(key)
                }
            }
        }

        if (toFetch.isNotEmpty()) {
            coroutineScope {
                toFetch.take(16).map { key ->
                    async {
                        val url = when (key.sport) {
                            SportCategory.TENIS -> fetchTennisHeadshot(key.name, key.isWomen)
                            else -> fetchWikipediaThumbnail(key.name, key.sport)
                        }
                        if (url != null) {
                            cache[key.cacheKey] = url
                        } else {
                            missing.add(key.cacheKey)
                        }
                    }
                }.awaitAll()
            }
        }

        events.map { ev ->
            if (!isIndividualSport(ev.sport) || !ev.isMatchup()) return@map ev
            val isWomen = isWomenEvent(ev)
            val hName = cleanAthleteName(ev.homeTeam.orEmpty())
            val aName = cleanAthleteName(ev.awayTeam.orEmpty())
            val hKey = FetchKey(hName, ev.sport, isWomen).cacheKey
            val aKey = FetchKey(aName, ev.sport, isWomen).cacheKey
            val hUrl = ev.homeLogoUrl ?: cache[hKey]
            val aUrl = ev.awayLogoUrl ?: cache[aKey]
            if (hUrl != ev.homeLogoUrl || aUrl != ev.awayLogoUrl) {
                ev.copy(homeLogoUrl = hUrl, awayLogoUrl = aUrl)
            } else {
                ev
            }
        }
    }

    /**
     * Busca fotos de tenistas sem usar Wikipedia:
     * - Feminino (WTA): consulta oficial em wtatennis.com (API de busca + página do perfil),
     *   com fallback para 365Scores quando a jogadora não possui foto cadastrada na WTA.
     * - Masculino (ATP): como atptour.com bloqueia requisições diretas via Cloudflare (HTTP 403),
     *   utiliza a busca pública de tenistas do 365Scores (sportId=3) com retratos oficiais PNG.
     */
    private fun fetchTennisHeadshot(athleteName: String, isWomen: Boolean): String? {
        val canonicalName = resolveTennisAlias(athleteName)
        if (isWomen) {
            fetchWtaTennisPhoto(canonicalName)?.let { return it }
        }
        return fetchScores365TennisPhoto(canonicalName)
            ?: if (!isWomen) fetchWtaTennisPhoto(canonicalName) else null
    }

    private fun fetchWtaTennisPhoto(athleteName: String): String? {
        val asciiName = stripDiacritics(athleteName)
        val player = searchWtaPlayer(asciiName, athleteName)
            ?: run {
                val surname = asciiName.split(" ").lastOrNull { it.length >= 3 } ?: return null
                if (surname.equals(asciiName, ignoreCase = true)) return null
                searchWtaPlayer(surname, athleteName)
            }
            ?: return null

        val profileUrl = "https://www.wtatennis.com/players/${player.id}/${player.slug}"
        val html = executeGet(profileUrl) ?: return null
        return extractWtaHeadshotUrl(html, player.id)
    }

    private fun searchWtaPlayer(query: String, targetName: String): WtaPlayerMatch? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.wtatennis.com/tennis/players?page=0&pageSize=20&name=$encoded"
        val body = executeGet(url) ?: return null
        return parseWtaSearchPlayer(body, targetName)
    }

    private fun fetchScores365TennisPhoto(athleteName: String): String? {
        val encoded = URLEncoder.encode(athleteName, "UTF-8")
        val url = "https://webws.365scores.com/web/search/?appTypeId=5&langId=31&query=$encoded&filter=competitors"
        val body = executeGet(url) ?: return null
        return extractScores365TennisHeadshotUrl(body, athleteName)
    }

    private fun fetchWikipediaThumbnail(athleteName: String, sport: SportCategory): String? {
        val (ptDisambig, enDisambig) = when (sport) {
            SportCategory.LUTAS -> "lutador" to "fighter"
            SportCategory.TENIS_DE_MESA -> "mesa-tenista" to "table_tennis"
            SportCategory.GOLFE -> "golfista" to "golfer"
            else -> "" to ""
        }

        if (ptDisambig.isNotEmpty()) {
            queryRestSummary("pt", "${athleteName}_($ptDisambig)")?.let { return it }
            queryRestSummary("en", "${athleteName}_($enDisambig)")?.let { return it }
        }

        queryRestSummary("en", athleteName)?.let { return it }
        queryRestSummary("pt", athleteName)?.let { return it }

        val lastName = normalize(athleteName).split(" ").lastOrNull { it.length >= 3 }.orEmpty()
        return queryWikipediaSearch("en", athleteName, lastName)
            ?: queryWikipediaSearch("pt", athleteName, lastName)
    }

    private fun queryRestSummary(lang: String, rawTitle: String): String? {
        val slug = URLEncoder.encode(rawTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
        val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug"
        val body = executeGet(url) ?: return null
        return extractRestSummaryThumbnail(body)
    }

    private fun queryWikipediaSearch(lang: String, query: String, mustContainToken: String): String? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://$lang.wikipedia.org/w/api.php?action=query" +
            "&generator=search&gsrsearch=$encoded&gsrlimit=3" +
            "&prop=pageimages&pithumbsize=160&format=json"
        val body = executeGet(url) ?: return null
        return extractThumbnailUrl(body, mustContainToken)
    }

    private fun executeGet(url: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) EsportesNaTV/1.0")
                .header("Accept", "application/json, text/html;q=0.9, */*;q=0.8")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                response.body?.string()
            }
        }.getOrNull()
    }

    data class WtaPlayerMatch(
        val id: Int,
        val fullName: String,
        val slug: String
    )

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        private val parensRegex = Regex("\\s*\\([^)]*\\)\\s*$")
        private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val nonAlphaNumRegex = Regex("[^a-z0-9\\s]+")
        private val spacesRegex = Regex("\\s+")
        private val womenHintRegex = Regex("\\b(wta|feminino|feminina|women|billie\\s+jean|bjk)\\b")

        private val tennisAliases = mapOf(
            "bia haddad" to "Beatriz Haddad Maia",
            "bia haddad maia" to "Beatriz Haddad Maia",
            "laura pigossi" to "Laura Pigossi",
            "luisa stefani" to "Luisa Stefani",
            "thiago wild" to "Thiago Seyboth Wild",
            "thiago monteiro" to "Thiago Monteiro",
            "felipe meligeni" to "Felipe Meligeni Alves",
            "joao fonseca" to "João Fonseca"
        )

        fun isIndividualSport(sport: SportCategory): Boolean {
            return sport == SportCategory.TENIS ||
                sport == SportCategory.LUTAS ||
                sport == SportCategory.TENIS_DE_MESA ||
                sport == SportCategory.GOLFE
        }

        internal fun isWomenEvent(event: SportEvent): Boolean {
            if (event.isWomen) return true
            val combined = normalize("${event.competition} ${event.title}")
            return womenHintRegex.containsMatchIn(combined)
        }

        internal fun cleanAthleteName(raw: String): String {
            return parensRegex.replace(raw.trim(), "").trim()
        }

        internal fun isSingleAthleteName(name: String): Boolean {
            if (name.isBlank()) return false
            if (name.contains('/') || name.contains('&')) return false
            return true
        }

        internal fun resolveTennisAlias(name: String): String {
            return tennisAliases[normalize(name)] ?: name
        }

        private fun stripDiacritics(text: String): String {
            val nfd = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            return diacriticsRegex.replace(nfd, "")
        }

        private fun normalize(text: String): String {
            val clean = stripDiacritics(text.lowercase())
            return spacesRegex.replace(nonAlphaNumRegex.replace(clean, " "), " ").trim()
        }

        private fun toSlug(fullName: String): String {
            return normalize(fullName).replace(' ', '-')
        }

        fun parseWtaSearchPlayer(rawJson: String, targetName: String): WtaPlayerMatch? {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val content = root["content"] as? JsonArray ?: return null
                if (content.isEmpty()) return null

                val targetNorm = normalize(targetName)
                val targetTokens = targetNorm.split(" ").filter { it.isNotBlank() }
                val targetFirst = targetTokens.firstOrNull().orEmpty()
                val targetLast = targetTokens.lastOrNull().orEmpty()

                var best: WtaPlayerMatch? = null
                var bestScore = -1

                for (item in content) {
                    val obj = item.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.intOrNull ?: continue
                    val fullName = obj["fullName"]?.jsonPrimitive?.content.orEmpty().trim()
                    if (fullName.isBlank()) continue
                    val fullNorm = normalize(fullName)
                    val fullTokens = fullNorm.split(" ").filter { it.isNotBlank() }

                    val score = when {
                        fullNorm == targetNorm -> 100
                        targetTokens.size >= 2 &&
                            targetTokens.all { tok -> fullTokens.any { it == tok || it.startsWith(tok) } } -> 85
                        targetLast.length >= 3 &&
                            fullTokens.any { it == targetLast } &&
                            targetFirst.isNotEmpty() &&
                            fullTokens.firstOrNull()?.startsWith(targetFirst.take(2)) == true -> 70
                        targetTokens.size == 1 && fullTokens.any { it == targetLast } -> 50
                        else -> 0
                    }

                    if (score > bestScore && score > 0) {
                        bestScore = score
                        best = WtaPlayerMatch(id = id, fullName = fullName, slug = toSlug(fullName))
                    }
                }
                best
            }.getOrNull()
        }

        fun extractWtaHeadshotUrl(html: String, playerId: Int): String? {
            val pattern = Regex(
                """https://photoresources\.wtatennis\.com/photo-resources/[^"'\s,<>]*_${playerId}\.(?:png|jpe?g|webp)(?:\?[^"'\s,<>]*)?""",
                RegexOption.IGNORE_CASE
            )
            val rawUrl = pattern.find(html)?.value ?: return null
            val baseUrl = rawUrl.substringBefore('?')
            return "$baseUrl?width=160&height=160"
        }

        fun extractScores365TennisHeadshotUrl(rawJson: String, targetName: String): String? {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val competitors = root["competitors"]?.jsonArray ?: return null
                val targetNorm = normalize(targetName)
                val targetTokens = targetNorm.split(" ").filter { it.isNotBlank() }
                val targetLast = targetTokens.lastOrNull().orEmpty()

                var bestId: Int? = null
                var bestVersion = 1
                var bestScore = -1

                for (item in competitors) {
                    val obj = item.jsonObject
                    val sportId = obj["sportId"]?.jsonPrimitive?.intOrNull ?: continue
                    if (sportId != 3) continue // 3 = Tênis no 365Scores
                    val id = obj["id"]?.jsonPrimitive?.intOrNull ?: continue
                    val name = obj["name"]?.jsonPrimitive?.content.orEmpty()
                    val imageVersion = obj["imageVersion"]?.jsonPrimitive?.intOrNull ?: 0
                    if (imageVersion <= 0) continue

                    val normName = normalize(name)
                    val tokens = normName.split(" ").filter { it.isNotBlank() }
                    val score = when {
                        normName == targetNorm -> 100
                        targetTokens.size >= 2 && targetTokens.all { tok -> tokens.any { it == tok || it.startsWith(tok) } } -> 85
                        targetLast.length >= 3 && tokens.any { it == targetLast } -> 60
                        else -> 0
                    }

                    if (score > bestScore && score > 0) {
                        bestScore = score
                        bestId = id
                        bestVersion = imageVersion
                    }
                }

                bestId?.let { id ->
                    "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2,d_Competitors:default1.png/v$bestVersion/Competitors/$id"
                }
            }.getOrNull()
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
