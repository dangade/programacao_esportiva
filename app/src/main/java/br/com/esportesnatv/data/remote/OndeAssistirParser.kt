package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.ChannelClassifier
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.security.MessageDigest
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object OndeAssistirParser {

    private val saoPauloZone = ZoneId.of("America/Sao_Paulo")
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun parseHtml(html: String, targetDateIso: String): List<SportEvent> {
        val doc = Jsoup.parse(html)
        val sections = doc.select("section[data-oa-modality]")
        val events = mutableListOf<SportEvent>()

        for (section in sections) {
            val modality = section.attr("data-oa-modality").trim()
            val competitionBlocks = section.select(".oa2-competition")

            if (competitionBlocks.isEmpty()) {
                val articles = section.select("article.oa2-event")
                for (article in articles) {
                    parseArticle(article, modality, "", targetDateIso)?.let { events.add(it) }
                }
            } else {
                for (block in competitionBlocks) {
                    val heading = block.selectFirst("h4")?.text()?.trim().orEmpty()
                    val articles = block.select("article.oa2-event")
                    for (article in articles) {
                        parseArticle(article, modality, heading, targetDateIso)?.let { events.add(it) }
                    }
                }
            }
        }

        return events
            .distinctBy { it.id }
            .sortedWith(compareBy<SportEvent> { it.startEpochMillis }.thenBy { it.sport.ordinal })
    }

    private fun parseArticle(
        article: Element,
        modality: String,
        sectionHeading: String,
        fallbackDateIso: String
    ): SportEvent? {
        val nameElement = article.selectFirst(".oa2-event-name") ?: return null
        val rawEventName = nameElement.text().trim()
        if (rawEventName.isEmpty()) return null

        val detailsUrl = nameElement.absUrl("href").ifBlank {
            nameElement.attr("href").takeIf { it.startsWith("http") }
        }

        val rawTime = article.selectFirst(".oa2-time")?.text()?.trim().orEmpty()
        val dataStart = article.attr("data-start").trim()

        val (dateIso, timeDisplay, startMillis) = resolveDateTime(dataStart, rawTime, fallbackDateIso)

        val (competition, eventTitle) = splitCompetitionAndTitle(
            rawEventName = rawEventName,
            fallbackCompetition = sectionHeading.ifBlank { modality }
        )

        val (homeTeam, awayTeam) = splitMatchup(eventTitle)
        val sport = SportCategory.fromRaw(modality, rawEventName)

        val broadcastEl = article.selectFirst(".oa2-broadcast")
        val channels = parseBroadcastChannels(broadcastEl)

        val id = buildDeterministicId(dateIso, timeDisplay, rawEventName)
        val isWomen = detectWomen("$rawEventName $sectionHeading ${detailsUrl.orEmpty()}")

        return SportEvent(
            id = id,
            dateIso = dateIso,
            startEpochMillis = startMillis,
            timeDisplay = timeDisplay,
            sport = sport,
            competition = competition,
            title = eventTitle,
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            channels = channels,
            detailsUrl = detailsUrl,
            source = "ondeassistir",
            isWomen = isWomen
        )
    }

    private fun detectWomen(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("feminina") ||
            lower.contains("feminino") ||
            lower.contains("women") ||
            lower.contains("(f)") ||
            Regex("\\b(fem\\.?|lff|wta|wnba|s20f|u20f)\\b").containsMatchIn(lower)
    }

    internal fun parseBroadcastChannels(broadcastEl: Element?): List<BroadcastChannel> {
        if (broadcastEl == null) return emptyList()
        val result = mutableListOf<BroadcastChannel>()

        for (node in broadcastEl.childNodes()) {
            when (node) {
                is Element -> {
                    if (node.tagName().equals("a", ignoreCase = true)) {
                        val name = node.text().trim()
                        val href = node.attr("href").trim().ifBlank { null }
                        if (name.isNotEmpty()) {
                            result.add(ChannelClassifier.classify(name, href))
                        }
                    } else {
                        val text = node.text().trim()
                        if (text.isNotEmpty()) {
                            result.addAll(ChannelClassifier.splitAndClassify(text))
                        }
                    }
                }
                is TextNode -> {
                    val raw = node.wholeText
                    val cleaned = cleanJoinerTokens(raw)
                    if (cleaned.isNotEmpty()) {
                        result.addAll(ChannelClassifier.splitAndClassify(cleaned))
                    }
                }
            }
        }

        return result.distinctBy { "${it.name.lowercase()}_${it.type}" }
    }

    private fun cleanJoinerTokens(raw: String): String {
        var text = raw.trim()
        text = text.removePrefix(",").trim()
        text = text.removeSuffix(",").trim()
        if (text.equals("e", ignoreCase = true)) return ""
        if (text.startsWith("e ", ignoreCase = true)) {
            text = text.substring(2).trim()
        }
        if (text.endsWith(" e", ignoreCase = true)) {
            text = text.dropLast(2).trim()
        }
        return text
    }

    private fun resolveDateTime(
        dataStart: String,
        rawTime: String,
        fallbackDateIso: String
    ): Triple<String, String, Long> {
        if (dataStart.isNotBlank()) {
            runCatching {
                val ldt = LocalDateTime.parse(dataStart.take(19))
                val dateIso = ldt.toLocalDate().format(isoDateFormatter)
                val timeDisplay = String.format("%02d:%02d", ldt.hour, ldt.minute)
                val epoch = ldt.atZone(saoPauloZone).toInstant().toEpochMilli()
                return Triple(dateIso, timeDisplay, epoch)
            }
        }

        val timeRegex = Regex("(\\d{1,2})[h:](\\d{2})")
        val match = timeRegex.find(rawTime)
        val hour = match?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 12
        val minute = match?.groupValues?.get(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val date = runCatching { LocalDate.parse(fallbackDateIso, isoDateFormatter) }
            .getOrDefault(LocalDate.now(saoPauloZone))
        val ldt = LocalDateTime.of(date, LocalTime.of(hour, minute))
        val timeDisplay = String.format("%02d:%02d", hour, minute)
        val epoch = ldt.atZone(saoPauloZone).toInstant().toEpochMilli()
        return Triple(date.format(isoDateFormatter), timeDisplay, epoch)
    }

    internal fun splitCompetitionAndTitle(
        rawEventName: String,
        fallbackCompetition: String
    ): Pair<String, String> {
        val colonIndex = rawEventName.indexOf(':')
        if (colonIndex in 2..48) {
            val left = rawEventName.substring(0, colonIndex).trim()
            val right = rawEventName.substring(colonIndex + 1).trim()
            if (right.isNotEmpty() && !left.contains(" x ", ignoreCase = true)) {
                return left to right
            }
        }
        val cleanFallback = fallbackCompetition
            .lowercase()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Esportes" }
        return cleanFallback to rawEventName
    }

    internal fun splitMatchup(title: String): Pair<String?, String?> {
        // Remove parênteses finais apenas para separar os nomes, preservando info se necessário
        val match = Regex("^(.+?)\\s+(?:x|vs\\.?)\\s+(.+)$", RegexOption.IGNORE_CASE).find(title.trim())
            ?: return null to null
        val home = match.groupValues[1].trim()
        val away = match.groupValues[2].trim()
        return if (home.isNotEmpty() && away.isNotEmpty()) home to away else null to null
    }

    private fun buildDeterministicId(dateIso: String, timeDisplay: String, rawTitle: String): String {
        val nfd = Normalizer.normalize("$dateIso|$timeDisplay|${rawTitle.lowercase()}", Normalizer.Form.NFD)
        val normalized = nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
