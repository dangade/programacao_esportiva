package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.NationalTeamFlags
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class FootballLogosDataSource(
    private val client: OkHttpClient
) {
    private val logoIndex = ConcurrentHashMap<String, String>()
    private val loaded = AtomicBoolean(false)

    suspend fun enrichFootballLogos(events: List<SportEvent>): List<SportEvent> = withContext(Dispatchers.IO) {
        val hasFootball = events.any {
            (it.sport == SportCategory.FUTEBOL || it.sport == SportCategory.FUTSAL) && it.isMatchup()
        }
        if (!hasFootball) return@withContext events

        ensureCatalogLoaded()
        if (logoIndex.isEmpty()) return@withContext events

        events.map { ev ->
            if ((ev.sport != SportCategory.FUTEBOL && ev.sport != SportCategory.FUTSAL) || !ev.isMatchup()) {
                return@map ev
            }
            val home = ev.homeTeam.orEmpty()
            val away = ev.awayTeam.orEmpty()

            val hLogo = if (NationalTeamFlags.flagFor(home) == null) {
                resolveLogoUrl(home, logoIndex) ?: ev.homeLogoUrl
            } else {
                ev.homeLogoUrl
            }
            val aLogo = if (NationalTeamFlags.flagFor(away) == null) {
                resolveLogoUrl(away, logoIndex) ?: ev.awayLogoUrl
            } else {
                ev.awayLogoUrl
            }

            if (hLogo != ev.homeLogoUrl || aLogo != ev.awayLogoUrl) {
                ev.copy(homeLogoUrl = hLogo, awayLogoUrl = aLogo)
            } else {
                ev
            }
        }
    }

    private suspend fun ensureCatalogLoaded() {
        if (loaded.get() && logoIndex.isNotEmpty()) return
        coroutineScope {
            countryPages.map { country ->
                async {
                    fetchCountryLogos(country)
                }
            }.awaitAll()
        }
        if (logoIndex.isNotEmpty()) {
            loaded.set(true)
        }
    }

    private fun fetchCountryLogos(country: String) {
        runCatching {
            val request = Request.Builder()
                .url("https://football-logos.cc/$country/")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36")
                .header("Accept", "text/html")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching
                val body = response.body?.string() ?: return@runCatching
                val parsed = parseCountryHtml(body)
                for ((slug, url) in parsed) {
                    logoIndex.putIfAbsent(slug, url)
                }
            }
        }
    }

    companion object {
        private val countryPages = listOf(
            "brazil",
            "england",
            "spain",
            "germany",
            "italy",
            "france",
            "portugal",
            "argentina",
            "netherlands",
            "mexico",
            "saudi-arabia",
            "turkey",
            "russia"
        )

        private val logoUrlRegex = Regex(
            "https://assets\\.football-logos\\.cc/logos/[a-z0-9-]+/256x256/([a-z0-9-]+)\\.[a-f0-9]+\\.png"
        )
        private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val parensRegex = Regex("\\s*\\([^)]*\\)\\s*$")
        private val suffixRegex = Regex(
            "\\s*(?:\\b(?:feminino|feminina|masculino|masculina|women|woman|femeni|fem\\.?|masc\\.?|sub-?\\d+|u-?\\d+|s\\d+|fc|ec|sc|ac|cf|cd|rc|sv|vfl|vfb|fsv|rb|f|m|w)\\b)\\s*$",
            RegexOption.IGNORE_CASE
        )

        private val slugAliases = mapOf(
            "atletico-mg" to "atletico-mineiro",
            "athletico-pr" to "athletico-paranaense",
            "athletico" to "athletico-paranaense",
            "america-mg" to "america-mineiro",
            "atletico-go" to "atletico-goianiense",
            "bragantino" to "red-bull-bragantino",
            "rb-bragantino" to "red-bull-bragantino",
            "inter" to "internacional",
            "vasco" to "vasco-da-gama",
            "sport" to "sport-recife",
            "bayern" to "bayern-munchen",
            "psg" to "paris-saint-germain",
            "man-utd" to "manchester-united",
            "man-city" to "manchester-city",
            "colonia" to "fc-koln",
            "hamburgo" to "hamburger-sv",
            "bremen" to "werder-bremen",
            "frankfurt" to "eintracht-frankfurt",
            "monchengladbach" to "borussia-monchengladbach",
            "a-coruna" to "deportivo-la-coruna",
            "leverkusen" to "bayer-leverkusen"
        )

        fun parseCountryHtml(html: String): Map<String, String> {
            val result = linkedMapOf<String, String>()
            for (match in logoUrlRegex.findAll(html)) {
                val url = match.value
                val slug = match.groupValues[1]
                result.putIfAbsent(slug, url)
            }
            return result
        }

        fun resolveLogoUrl(teamName: String, catalog: Map<String, String>): String? {
            if (catalog.isEmpty()) return null
            val slug = toSlug(teamName)
            if (slug.isEmpty()) return null

            catalog[slug]?.let { return it }
            slugAliases[slug]?.let { aliased -> catalog[aliased]?.let { return it } }

            // Busca por sufixo/prefixo exato de palavra (ex: "leipzig" -> "rb-leipzig", "stuttgart" -> "vfb-stuttgart")
            if (slug.length >= 4) {
                catalog.entries.firstOrNull { (k, _) ->
                    k == slug || k.endsWith("-$slug") || k.startsWith("$slug-")
                }?.let { return it.value }
            }
            return null
        }

        internal fun toSlug(teamName: String): String {
            var norm = Normalizer.normalize(teamName.lowercase(), Normalizer.Form.NFD)
            norm = diacriticsRegex.replace(norm, "").replace("'", "").trim()
            repeat(4) {
                val before = norm
                norm = parensRegex.replace(norm, "").trim()
                norm = suffixRegex.replace(norm, "").trim()
                if (norm == before) return@repeat
            }
            return norm
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
        }
    }
}
