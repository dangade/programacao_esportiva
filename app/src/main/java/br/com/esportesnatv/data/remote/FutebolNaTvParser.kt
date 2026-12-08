package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.ChannelClassifier
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object FutebolNaTvParser {

    private val saoPauloZone = ZoneId.of("America/Sao_Paulo")
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeRegex = Regex("(\\d{1,2})[h:](\\d{2})")

    fun parseHtml(html: String): List<ExternalMatchScore> {
        val doc = Jsoup.parse(html)
        val matches = doc.select("article.match")
        val results = mutableListOf<ExternalMatchScore>()

        for (article in matches) {
            val statusAttr = article.attr("data-status").trim().lowercase()
            val isFinished = statusAttr == "final" || statusAttr == "finished"
            val isLive = statusAttr == "live"

            val headText = article.selectFirst(".m-head")?.text()?.trim().orEmpty()
            val statusText = resolveStatusText(article, isFinished, isLive)

            val teamEls = article.select(".m-teams .m-team")
            if (teamEls.size < 2) continue

            val homeEl = teamEls[0]
            val awayEl = teamEls[1]

            val homeName = homeEl.selectFirst(".m-name")?.text()?.trim().orEmpty()
            val awayName = awayEl.selectFirst(".m-name")?.text()?.trim().orEmpty()
            if (homeName.isEmpty() || awayName.isEmpty()) continue

            val homeLogo = homeEl.selectFirst("img.m-crest")?.attr("src")?.trim()?.ifBlank { null }
            val awayLogo = awayEl.selectFirst("img.m-crest")?.attr("src")?.trim()?.ifBlank { null }

            val rawHomeScore = homeEl.selectFirst(".m-score")?.text()?.trim()
            val rawAwayScore = awayEl.selectFirst(".m-score")?.text()?.trim()

            val validScore = (isFinished || isLive) &&
                !rawHomeScore.isNullOrBlank() &&
                !rawAwayScore.isNullOrBlank() &&
                rawHomeScore.all { it.isDigit() } &&
                rawAwayScore.all { it.isDigit() }

            val isWomen = detectWomen("$headText $homeName $awayName")
            val startEpochMillis = article.attr("data-ts").trim().toLongOrNull()
                ?.takeIf { it > 0L }
                ?.times(1000L)

            results.add(
                ExternalMatchScore(
                    sport = SportCategory.FUTEBOL,
                    homeName = homeName,
                    homeShortName = "",
                    awayName = awayName,
                    awayShortName = "",
                    homeScore = if (validScore) rawHomeScore else null,
                    awayScore = if (validScore) rawAwayScore else null,
                    isFinished = isFinished,
                    isLive = isLive,
                    statusText = statusText,
                    homeLogoUrl = homeLogo,
                    awayLogoUrl = awayLogo,
                    isWomen = isWomen,
                    startEpochMillis = startEpochMillis,
                    competitionName = headText
                )
            )
        }
        return results
    }

    /**
     * Converte os jogos do FutebolNaTV (ex.: /jogos-ontem/) em [SportEvent] completos,
     * permitindo exibir a programação do dia anterior quando a fonte primária não mantém histórico.
     */
    fun parseEventsForDate(html: String, targetDateIso: String): List<SportEvent> {
        val doc = Jsoup.parse(html)
        val matches = doc.select("article.match")
        val targetDate = runCatching { LocalDate.parse(targetDateIso, isoDateFormatter) }
            .getOrDefault(LocalDate.now(saoPauloZone))
        val events = mutableListOf<SportEvent>()

        for (article in matches) {
            val statusAttr = article.attr("data-status").trim().lowercase()
            val isFinished = statusAttr == "final" || statusAttr == "finished"
            val isLive = statusAttr == "live"

            val teamEls = article.select(".m-teams .m-team")
            if (teamEls.size < 2) continue

            val homeEl = teamEls[0]
            val awayEl = teamEls[1]

            val homeName = homeEl.selectFirst(".m-name")?.text()?.trim().orEmpty()
            val awayName = awayEl.selectFirst(".m-name")?.text()?.trim().orEmpty()
            if (homeName.isEmpty() || awayName.isEmpty()) continue

            val headComp = article.selectFirst(".m-head p")?.text()?.trim().orEmpty()
                .ifBlank { article.selectFirst(".m-head b")?.text()?.trim().orEmpty() }
                .ifBlank { "Futebol" }
            val competition = headComp.replace(Regex("\\s+"), " ").trim()

            val (timeDisplay, startMillis) = resolveEventTime(article, targetDate)
            val statusText = resolveStatusText(article, isFinished, isLive)

            val homeLogo = homeEl.selectFirst("img.m-crest")?.attr("src")?.trim()?.ifBlank { null }
            val awayLogo = awayEl.selectFirst("img.m-crest")?.attr("src")?.trim()?.ifBlank { null }

            val rawHomeScore = homeEl.selectFirst(".m-score")?.text()?.trim()
            val rawAwayScore = awayEl.selectFirst(".m-score")?.text()?.trim()
            val validScore = (isFinished || isLive) &&
                !rawHomeScore.isNullOrBlank() &&
                !rawAwayScore.isNullOrBlank() &&
                rawHomeScore.all { it.isDigit() } &&
                rawAwayScore.all { it.isDigit() }

            val channels = parseChannels(article)
            val linkHref = article.selectFirst("a.m-link")?.attr("href")?.trim().orEmpty()
            val detailsUrl = when {
                linkHref.startsWith("http") -> linkHref
                linkHref.startsWith("/") -> "https://www.futebolnatv.com.br$linkHref"
                else -> null
            }

            val title = "$homeName x $awayName"
            val isWomen = detectWomen("$competition $homeName $awayName")
            val id = buildDeterministicId(targetDateIso, timeDisplay, "$competition|$title")

            events.add(
                SportEvent(
                    id = id,
                    dateIso = targetDateIso,
                    startEpochMillis = startMillis,
                    timeDisplay = timeDisplay,
                    sport = SportCategory.FUTEBOL,
                    competition = competition,
                    title = title,
                    homeTeam = homeName,
                    awayTeam = awayName,
                    channels = channels,
                    detailsUrl = detailsUrl,
                    source = "futebolnatv",
                    homeScore = if (validScore) rawHomeScore else null,
                    awayScore = if (validScore) rawAwayScore else null,
                    matchStatusText = statusText.ifBlank { null },
                    isFinishedConfirmed = isFinished,
                    isLiveConfirmed = isLive,
                    homeLogoUrl = homeLogo,
                    awayLogoUrl = awayLogo,
                    isWomen = isWomen
                )
            )
        }

        return events
            .distinctBy { it.id }
            .sortedBy { it.startEpochMillis }
    }

    private fun parseChannels(article: Element): List<BroadcastChannel> {
        val rawNames = article.select(".m-channels b")
            .map { it.text().trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                article.select(".m-channels span")
                    .map { it.text().trim() }
                    .filter { it.isNotEmpty() }
            }

        return rawNames
            .map { ChannelClassifier.classify(it) }
            .distinctBy { "${it.name.lowercase()}_${it.type}" }
    }

    private fun resolveStatusText(article: Element, isFinished: Boolean, isLive: Boolean): String {
        val smallText = article.selectFirst(".m-time small")?.text()?.trim().orEmpty()
        if (smallText.isNotBlank()) return smallText

        val strongText = article.selectFirst(".m-time strong")?.text()?.trim().orEmpty()
        if (strongText.isNotBlank() && !timeRegex.matches(strongText)) {
            return strongText
        }

        return when {
            isFinished -> "FIM"
            isLive -> "VIVO"
            else -> ""
        }
    }

    private fun resolveEventTime(article: Element, targetDate: LocalDate): Pair<String, Long> {
        val tsSeconds = article.attr("data-ts").trim().toLongOrNull()
        if (tsSeconds != null && tsSeconds > 0L) {
            val zdt = Instant.ofEpochSecond(tsSeconds).atZone(saoPauloZone)
            val timeDisplay = String.format("%02d:%02d", zdt.hour, zdt.minute)
            return timeDisplay to (tsSeconds * 1000L)
        }

        val strongText = article.selectFirst(".m-time strong")?.text()?.trim().orEmpty()
        val match = timeRegex.find(strongText)
        val hour = match?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 12
        val minute = match?.groupValues?.get(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val timeDisplay = String.format("%02d:%02d", hour, minute)
        val epoch = LocalDateTime.of(targetDate, LocalTime.of(hour, minute))
            .atZone(saoPauloZone)
            .toInstant()
            .toEpochMilli()
        return timeDisplay to epoch
    }

    private fun buildDeterministicId(dateIso: String, timeDisplay: String, rawTitle: String): String {
        val nfd = Normalizer.normalize("fntv|$dateIso|$timeDisplay|${rawTitle.lowercase()}", Normalizer.Form.NFD)
        val normalized = nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    internal fun detectWomen(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("(f)") ||
            lower.contains("feminino") ||
            lower.contains("feminina") ||
            lower.contains("women") ||
            Regex("\\bfem\\.?\\b").containsMatchIn(lower)
    }
}
