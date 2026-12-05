package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportCategory
import org.jsoup.Jsoup

object FutebolNaTvParser {

    fun parseHtml(html: String): List<ExternalMatchScore> {
        val doc = Jsoup.parse(html)
        val matches = doc.select("article.match")
        val results = mutableListOf<ExternalMatchScore>()

        for (article in matches) {
            val statusAttr = article.attr("data-status").trim().lowercase()
            val isFinished = statusAttr == "final" || statusAttr == "finished"
            val isLive = statusAttr == "live"

            val headText = article.selectFirst(".m-head")?.text()?.trim().orEmpty()
            val statusText = article.selectFirst(".m-time strong")?.text()?.trim().orEmpty()
                .ifBlank { if (isFinished) "FIM" else if (isLive) "VIVO" else "" }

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
                    isWomen = isWomen
                )
            )
        }
        return results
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
