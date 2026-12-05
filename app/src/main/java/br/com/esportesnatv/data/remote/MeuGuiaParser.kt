package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import org.jsoup.Jsoup
import java.security.MessageDigest
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object MeuGuiaParser {

    private val saoPauloZone = ZoneId.of("America/Sao_Paulo")
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val dateHeaderRegex = Regex("(\\d{1,2})/(\\d{1,2})")
    private val timeRegex = Regex("(\\d{1,2}):(\\d{2})")

    private val ignoredTitleKeywords = listOf(
        "melhores momentos",
        "vt -",
        "vt:",
        "baú do esporte",
        "bau do esporte",
        "documentário",
        "documentario",
        "jornalismo",
        "lendas",
        "heróis do futuro",
        "herois do futuro",
        "replay",
        "a onda",
        "meu nome",
        "redação",
        "redacao",
        "tá na área",
        "ta na area",
        "seleção sportv",
        "selecao sportv",
        "troca de passes",
        "sportv news"
    )

    fun parseChannelSchedule(
        html: String,
        targetDateIso: String,
        channelName: String = "SporTV 3"
    ): List<SportEvent> {
        val targetDate = runCatching { LocalDate.parse(targetDateIso, isoDateFormatter) }
            .getOrElse { return emptyList() }

        val doc = Jsoup.parse(html)
        val items = doc.select("ul.mw > li")
        if (items.isEmpty()) return emptyList()

        var currentDate: LocalDate? = null
        val events = mutableListOf<SportEvent>()

        for (li in items) {
            if (li.hasClass("subheader")) {
                val match = dateHeaderRegex.find(li.text())
                if (match != null) {
                    val day = match.groupValues[1].toIntOrNull()
                    val month = match.groupValues[2].toIntOrNull()
                    if (day != null && month != null) {
                        val year = resolveYear(targetDate, month)
                        currentDate = runCatching { LocalDate.of(year, month, day) }.getOrNull()
                    }
                }
                continue
            }

            if (currentDate != targetDate) continue

            val timeText = li.selectFirst(".time")?.text()?.trim().orEmpty()
            val rawTitle = li.selectFirst(".licontent h2")?.text()?.trim().orEmpty()
            val categoryText = li.selectFirst(".licontent h3")?.text()?.trim().orEmpty()
            if (timeText.isBlank() || rawTitle.isBlank()) continue

            if (!isLiveSportsBroadcast(rawTitle, categoryText)) continue

            val timeMatch = timeRegex.find(timeText) ?: continue
            val hour = timeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: continue
            val minute = timeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: continue

            val cleanTitle = rawTitle
                .replace(Regex("\\s*-\\s*Ao Vivo\\s*$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*\\(Ao Vivo\\)\\s*$", RegexOption.IGNORE_CASE), "")
                .trim()

            val sport = inferSport(cleanTitle, categoryText)
            val (competition, eventTitle) = extractCompetitionAndTitle(cleanTitle, sport)
            val (homeTeam, awayTeam) = OndeAssistirParser.splitMatchup(eventTitle)

            val timeDisplay = String.format("%02d:%02d", hour, minute)
            val startMillis = LocalDateTime.of(targetDate, LocalTime.of(hour, minute))
                .atZone(saoPauloZone)
                .toInstant()
                .toEpochMilli()

            val id = buildId(targetDateIso, timeDisplay, channelName, cleanTitle)

            events.add(
                SportEvent(
                    id = id,
                    dateIso = targetDateIso,
                    startEpochMillis = startMillis,
                    timeDisplay = timeDisplay,
                    sport = sport,
                    competition = competition,
                    title = eventTitle,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    channels = listOf(
                        BroadcastChannel(
                            name = channelName,
                            type = BroadcastType.TV_FECHADA
                        )
                    ),
                    detailsUrl = "https://meuguia.tv/programacao/canal/SP3",
                    source = "meuguia_sportv3"
                )
            )
        }

        // Remove blocos consecutivos idênticos (ex: TV dividida em parte 1/parte 2 do mesmo jogo)
        return deduplicateAdjacentBlocks(events)
    }

    private fun isLiveSportsBroadcast(rawTitle: String, categoryText: String): Boolean {
        val normTitle = normalize(rawTitle)
        val normCat = normalize(categoryText)

        if (ignoredTitleKeywords.any { normTitle.contains(it) }) return false
        if (normCat.contains("documentario") || normCat.contains("jornalismo") || normCat.contains("variedades")) {
            return false
        }

        // Inclui sempre transmissões explicitamente marcadas como Ao Vivo
        if (normTitle.contains("ao vivo")) return true

        // Inclui sessões ao vivo de F1/F2/Stock Car caso o guia omita o sufixo "Ao Vivo" apenas se for classificação/corrida/treino livre
        // (mas não reprises noturnas de GPs antigos como Singapura/México/Catar — por isso exigimos "ao vivo" para corridas)
        return false
    }

    private fun inferSport(title: String, category: String): SportCategory {
        val normTitle = normalize(title)
        val normCat = normalize(category)

        return when {
            normTitle.contains("formula 1") || Regex("\\bf1\\b").containsMatchIn(normTitle) -> SportCategory.MOTOR
            normTitle.contains("formula 2") || normTitle.contains("formula 3") ||
                normTitle.contains("stock car") || normTitle.contains("motogp") ||
                normCat.contains("automobilismo") -> SportCategory.MOTOR
            normTitle.contains("volei de praia") -> SportCategory.VOLEI_DE_PRAIA
            normTitle.contains("volei") || normTitle.contains("superliga") || normCat.contains("volei") -> SportCategory.VOLEI
            normTitle.contains("basquete") || normTitle.contains("nbb") || normTitle.contains("nba") || normCat.contains("basquete") -> SportCategory.BASQUETE
            normTitle.contains("tenis de mesa") || normCat.contains("tenis de mesa") -> SportCategory.TENIS_DE_MESA
            normTitle.contains("tenis") || normCat.contains("tenis") -> SportCategory.TENIS
            normTitle.contains("nfl") || normTitle.contains("futebol americano") || normCat.contains("futebol americano") -> SportCategory.FUTEBOL_AMERICANO
            normTitle.contains("futsal") -> SportCategory.FUTSAL
            normTitle.contains("futebol") || normCat.contains("futebol") -> SportCategory.FUTEBOL
            normTitle.contains("natacao") || normCat.contains("natacao") -> SportCategory.NATACAO
            normTitle.contains("ufc") || normTitle.contains("boxe") || normTitle.contains("judo") || normTitle.contains("mma") || normCat.contains("luta") -> SportCategory.LUTAS
            normTitle.contains("skate") -> SportCategory.SKATE
            normTitle.contains("golfe") -> SportCategory.GOLFE
            else -> SportCategory.OUTROS
        }
    }

    private fun extractCompetitionAndTitle(cleanTitle: String, sport: SportCategory): Pair<String, String> {
        val colonIdx = cleanTitle.indexOf(':')
        if (colonIdx in 2..36) {
            val left = cleanTitle.substring(0, colonIdx).trim()
            val right = cleanTitle.substring(colonIdx + 1).trim()
            if (right.isNotEmpty() && !left.contains(" x ", ignoreCase = true)) {
                return left to right
            }
        }
        val dashIdx = cleanTitle.indexOf(" - ")
        if (dashIdx in 2..30) {
            val left = cleanTitle.substring(0, dashIdx).trim()
            val right = cleanTitle.substring(dashIdx + 3).trim()
            if (right.isNotEmpty() && !left.contains(" x ", ignoreCase = true)) {
                return left to right
            }
        }
        return sport.displayName to cleanTitle
    }

    private fun deduplicateAdjacentBlocks(events: List<SportEvent>): List<SportEvent> {
        val result = mutableListOf<SportEvent>()
        for (ev in events.sortedBy { it.startEpochMillis }) {
            val prev = result.lastOrNull()
            val sameAsPrev = prev != null &&
                prev.sport == ev.sport &&
                normalize(prev.title) == normalize(ev.title) &&
                (ev.startEpochMillis - prev.startEpochMillis) <= 90 * 60_000L
            if (!sameAsPrev) {
                result.add(ev)
            }
        }
        return result
    }

    private fun resolveYear(targetDate: LocalDate, month: Int): Int {
        return when {
            targetDate.monthValue == 12 && month == 1 -> targetDate.year + 1
            targetDate.monthValue == 1 && month == 12 -> targetDate.year - 1
            else -> targetDate.year
        }
    }

    private fun normalize(text: String): String {
        val nfd = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
    }

    private fun buildId(dateIso: String, timeDisplay: String, channel: String, title: String): String {
        val raw = "mg|$dateIso|$timeDisplay|${normalize(channel)}|${normalize(title)}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
