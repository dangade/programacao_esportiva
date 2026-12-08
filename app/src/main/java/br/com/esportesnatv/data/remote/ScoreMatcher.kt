package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportEvent
import java.text.Normalizer
import kotlin.math.abs

object ScoreMatcher {

    private const val MAX_START_TIME_DIFF_MILLIS = 90 * 60_000L

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlnumRegex = Regex("[^a-z0-9\\s]")
    private val multiSpaceRegex = Regex("\\s+")
    private val trailingParensRegex = Regex("\\s*\\([^)]*\\)\\s*$")
    private val youthAgeRegex = Regex("\\b(?:sub[\\s-]?(\\d{2})|u[\\s-]?(\\d{2})|s(\\d{2})f?)\\b")
    private val youthKeywordRegex = Regex("\\b(?:youth|juniores|junior|juvenil|copinha|primavera|aspirantes)\\b")
    private val reserveTeamRegex = Regex("(?:^|\\s)(?:b|ii|reserves?)$")
    private val explicitMenRegex = Regex("\\b(?:masculino|masculina|masc\\.?|men)\\b|\\(m\\)")

    private val stopWords = setOf(
        "fc", "sc", "ec", "ac", "cf", "cd", "rc", "rcd", "sv", "tsg", "vfl", "vfb", "fsv",
        "rb", "spvgg", "ss", "us", "as", "de", "da", "do", "dos", "das", "la", "el", "st",
        "club", "clube", "sport", "esporte", "atletico", "atl", "united", "city", "real",
        "f", "m", "fem", "masc", "sub", "u17", "u19", "u20", "u21", "u23", "s17", "s19", "s20",
        "17", "19", "20", "21", "23", "ii", "1899", "05", "04"
    )

    private val wordAliases = mapOf(
        "colonia" to "koln",
        "hamburgo" to "hamburger",
        "bremen" to "werder",
        "frankfurt" to "eintracht",
        "coruna" to "deportivo",
        "mgladbach" to "monchengladbach",
        "inter" to "internazionale",
        "brusque" to "abel",
        "maringa" to "londrina",
        "japao" to "japan",
        "brasil" to "brazil",
        "alemanha" to "germany",
        "espanha" to "spain",
        "franca" to "france",
        "inglaterra" to "england"
    )

    private val phraseAliases = mapOf(
        "a coruna" to "deportivo",
        "man utd" to "manchester",
        "abel moda" to "abel"
    )

    private data class PreparedTeam(
        val norm: String,
        val tokens: Set<String>
    )

    private data class CategoryProfile(
        val isYouth: Boolean,
        val ageGroup: String?,
        val isReserve: Boolean
    )

    private data class PreparedScore(
        val raw: ExternalMatchScore,
        val home: PreparedTeam,
        val homeShort: PreparedTeam?,
        val away: PreparedTeam,
        val awayShort: PreparedTeam?,
        val category: CategoryProfile
    )

    fun applyScores(
        events: List<SportEvent>,
        scores: List<ExternalMatchScore>
    ): List<SportEvent> {
        if (scores.isEmpty()) return events

        val preparedBySport = scores
            .map { s ->
                PreparedScore(
                    raw = s,
                    home = prepareTeam(s.homeName),
                    homeShort = s.homeShortName.takeIf { it.isNotBlank() }?.let(::prepareTeam),
                    away = prepareTeam(s.awayName),
                    awayShort = s.awayShortName.takeIf { it.isNotBlank() }?.let(::prepareTeam),
                    category = extractCategoryProfile(s.competitionName, s.homeName, s.awayName)
                )
            }
            .groupBy { it.raw.sport }

        return events.map { event ->
            val homeRaw = event.homeTeam
            val awayRaw = event.awayTeam
            if (homeRaw.isNullOrBlank() || awayRaw.isNullOrBlank()) return@map event

            val candidates = preparedBySport[event.sport].orEmpty()
            if (candidates.isEmpty()) return@map event

            val cleanHome = prepareTeam(trailingParensRegex.replace(homeRaw, "").trim())
            val cleanAway = prepareTeam(trailingParensRegex.replace(awayRaw, "").trim())
            val eventCategory = extractCategoryProfile(
                "${event.competition} ${event.title}",
                homeRaw,
                awayRaw
            )
            val eventExplicitlyMen = isExplicitlyMen("${event.competition} ${event.title} $homeRaw $awayRaw")

            val compatible = mutableListOf<Triple<PreparedScore, Double, Boolean>>()
            for (cand in candidates) {
                if (!isTimeCompatible(event.startEpochMillis, cand.raw.startEpochMillis)) continue
                if (!isCategoryCompatible(eventCategory, cand.category)) continue
                if (event.isWomen && !cand.raw.isWomen) continue
                if (!event.isWomen && cand.raw.isWomen && eventExplicitlyMen) continue

                val directScore = pairSimilarity(cleanHome, cleanAway, cand)
                val reverseScore = if (directScore < 0.99) pairSimilarity(cleanAway, cleanHome, cand) else 0.0
                val quality = maxOf(directScore, reverseScore)
                if (quality < 0.70) continue

                compatible.add(Triple(cand, quality, reverseScore > directScore))
            }

            if (compatible.isEmpty()) return@map event

            // Se o evento não indica feminino e existe candidato masculino/neutro compatível,
            // não permite que um jogo feminino roube o placar.
            val filtered = if (!event.isWomen && compatible.any { !it.first.raw.isWomen }) {
                compatible.filter { !it.first.raw.isWomen }
            } else {
                compatible
            }

            var bestScoreMatch: ExternalMatchScore? = null
            var bestScoreQuality = 0.0
            var bestScoreTimeDiff = Long.MAX_VALUE
            var scoreSwapped = false

            var bestMetaMatch: ExternalMatchScore? = null
            var bestMetaQuality = 0.0
            var bestMetaTimeDiff = Long.MAX_VALUE
            var metaSwapped = false

            for ((cand, quality, swapped) in filtered) {
                val timeDiff = startTimeDiff(event.startEpochMillis, cand.raw.startEpochMillis)
                if (isBetterMatch(quality, timeDiff, bestMetaQuality, bestMetaTimeDiff)) {
                    bestMetaQuality = quality
                    bestMetaTimeDiff = timeDiff
                    bestMetaMatch = cand.raw
                    metaSwapped = swapped
                }
                val hasScoreOrState = (cand.raw.homeScore != null && cand.raw.awayScore != null) ||
                    cand.raw.isFinished || cand.raw.isLive
                if (hasScoreOrState && isBetterMatch(quality, timeDiff, bestScoreQuality, bestScoreTimeDiff)) {
                    bestScoreQuality = quality
                    bestScoreTimeDiff = timeDiff
                    bestScoreMatch = cand.raw
                    scoreSwapped = swapped
                }
            }

            val logoMatch = bestScoreMatch ?: bestMetaMatch
            val logoSwap = if (bestScoreMatch != null) scoreSwapped else metaSwapped

            if (bestScoreMatch == null && logoMatch == null) {
                return@map event
            }

            val resolvedHomeLogo = if (logoMatch != null) {
                if (logoSwap) logoMatch.awayLogoUrl else logoMatch.homeLogoUrl
            } else {
                null
            }
            val resolvedAwayLogo = if (logoMatch != null) {
                if (logoSwap) logoMatch.homeLogoUrl else logoMatch.awayLogoUrl
            } else {
                null
            }

            event.copy(
                homeScore = bestScoreMatch?.let { if (scoreSwapped) it.awayScore else it.homeScore } ?: event.homeScore,
                awayScore = bestScoreMatch?.let { if (scoreSwapped) it.homeScore else it.awayScore } ?: event.awayScore,
                matchStatusText = bestScoreMatch?.statusText ?: event.matchStatusText,
                isFinishedConfirmed = bestScoreMatch?.isFinished ?: event.isFinishedConfirmed,
                isLiveConfirmed = bestScoreMatch?.isLive ?: event.isLiveConfirmed,
                homeLogoUrl = event.homeLogoUrl ?: resolvedHomeLogo,
                awayLogoUrl = event.awayLogoUrl ?: resolvedAwayLogo,
                isWomen = event.isWomen || (bestScoreMatch?.isWomen == true) || (logoMatch?.isWomen == true)
            )
        }
    }

    private fun pairSimilarity(
        home: PreparedTeam,
        away: PreparedTeam,
        candidate: PreparedScore
    ): Double {
        val hSim = maxOf(
            preparedSimilarity(home, candidate.home),
            candidate.homeShort?.let { preparedSimilarity(home, it) } ?: 0.0
        )
        if (hSim < 0.55) return 0.0

        val aSim = maxOf(
            preparedSimilarity(away, candidate.away),
            candidate.awayShort?.let { preparedSimilarity(away, it) } ?: 0.0
        )
        if (aSim < 0.55) return 0.0

        return (hSim + aSim) / 2.0
    }

    fun findBestScoreMatch(
        event: SportEvent,
        scores: List<ExternalMatchScore>
    ): Pair<ExternalMatchScore, Boolean>? {
        val homeRaw = event.homeTeam
        val awayRaw = event.awayTeam
        if (homeRaw.isNullOrBlank() || awayRaw.isNullOrBlank() || scores.isEmpty()) return null

        val cleanHome = prepareTeam(trailingParensRegex.replace(homeRaw, "").trim())
        val cleanAway = prepareTeam(trailingParensRegex.replace(awayRaw, "").trim())
        val eventCategory = extractCategoryProfile(
            "${event.competition} ${event.title}",
            homeRaw,
            awayRaw
        )
        val eventExplicitlyMen = isExplicitlyMen("${event.competition} ${event.title} $homeRaw $awayRaw")

        val compatible = mutableListOf<Triple<ExternalMatchScore, Double, Boolean>>()
        for (raw in scores) {
            if (raw.sport != event.sport) continue
            if (!isTimeCompatible(event.startEpochMillis, raw.startEpochMillis)) continue
            val candCategory = extractCategoryProfile(raw.competitionName, raw.homeName, raw.awayName)
            if (!isCategoryCompatible(eventCategory, candCategory)) continue
            if (event.isWomen && !raw.isWomen) continue
            if (!event.isWomen && raw.isWomen && eventExplicitlyMen) continue

            val cand = PreparedScore(
                raw = raw,
                home = prepareTeam(raw.homeName),
                homeShort = raw.homeShortName.takeIf { it.isNotBlank() }?.let(::prepareTeam),
                away = prepareTeam(raw.awayName),
                awayShort = raw.awayShortName.takeIf { it.isNotBlank() }?.let(::prepareTeam),
                category = candCategory
            )
            val directScore = pairSimilarity(cleanHome, cleanAway, cand)
            val reverseScore = if (directScore < 0.99) pairSimilarity(cleanAway, cleanHome, cand) else 0.0
            val quality = maxOf(directScore, reverseScore)
            if (quality >= 0.70) {
                compatible.add(Triple(raw, quality, reverseScore > directScore))
            }
        }

        if (compatible.isEmpty()) return null
        val filtered = if (!event.isWomen && compatible.any { !it.first.isWomen }) {
            compatible.filter { !it.first.isWomen }
        } else {
            compatible
        }

        var bestMatch: ExternalMatchScore? = null
        var bestQuality = 0.0
        var bestTimeDiff = Long.MAX_VALUE
        var bestSwapped = false

        for ((raw, quality, swapped) in filtered) {
            val timeDiff = startTimeDiff(event.startEpochMillis, raw.startEpochMillis)
            if (isBetterMatch(quality, timeDiff, bestQuality, bestTimeDiff)) {
                bestQuality = quality
                bestTimeDiff = timeDiff
                bestMatch = raw
                bestSwapped = swapped
            }
        }
        return bestMatch?.let { it to bestSwapped }
    }

    private fun isTimeCompatible(eventStartMillis: Long, candStartMillis: Long?): Boolean {
        if (eventStartMillis <= 0L || candStartMillis == null || candStartMillis <= 0L) return true
        return abs(eventStartMillis - candStartMillis) <= MAX_START_TIME_DIFF_MILLIS
    }

    private fun startTimeDiff(eventStartMillis: Long, candStartMillis: Long?): Long {
        if (eventStartMillis <= 0L || candStartMillis == null || candStartMillis <= 0L) {
            return Long.MAX_VALUE / 2
        }
        return abs(eventStartMillis - candStartMillis)
    }

    private fun isBetterMatch(
        quality: Double,
        timeDiff: Long,
        bestQuality: Double,
        bestTimeDiff: Long
    ): Boolean {
        if (quality > bestQuality + 0.02) return true
        if (bestQuality > quality + 0.02) return false
        if (timeDiff != bestTimeDiff) return timeDiff < bestTimeDiff
        return quality > bestQuality
    }

    private fun extractCategoryProfile(
        competitionText: String,
        homeName: String,
        awayName: String
    ): CategoryProfile {
        val combined = normalizeSimple("$competitionText $homeName $awayName")
        val ageMatch = youthAgeRegex.find(combined)
        val ageGroup = ageMatch?.let { m ->
            m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }
        }?.ifBlank { null }
        val isYouth = ageGroup != null || youthKeywordRegex.containsMatchIn(combined)
        val isReserve = isReserveTeamName(homeName) || isReserveTeamName(awayName)
        return CategoryProfile(isYouth = isYouth, ageGroup = ageGroup, isReserve = isReserve)
    }

    private fun isReserveTeamName(teamName: String): Boolean {
        val norm = normalizeSimple(trailingParensRegex.replace(teamName, "").trim())
        return norm.isNotEmpty() && reserveTeamRegex.containsMatchIn(norm)
    }

    private fun isCategoryCompatible(eventCat: CategoryProfile, candCat: CategoryProfile): Boolean {
        if (eventCat.isYouth != candCat.isYouth) return false
        if (eventCat.ageGroup != null && candCat.ageGroup != null && eventCat.ageGroup != candCat.ageGroup) {
            return false
        }
        if (eventCat.isReserve != candCat.isReserve) return false
        return true
    }

    private fun isExplicitlyMen(text: String): Boolean {
        val norm = normalizeSimple(text)
        return explicitMenRegex.containsMatchIn(norm)
    }

    private fun normalizeSimple(raw: String): String {
        val nfd = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        val noAccents = diacriticsRegex.replace(nfd, "")
        return multiSpaceRegex.replace(noAccents, " ").trim()
    }

    internal fun teamSimilarity(aRaw: String, bRaw: String): Double {
        return preparedSimilarity(prepareTeam(aRaw), prepareTeam(bRaw))
    }

    private fun preparedSimilarity(a: PreparedTeam, b: PreparedTeam): Double {
        if (a.norm.isEmpty() || b.norm.isEmpty()) return 0.0
        if (a.norm == b.norm) return 1.0
        if (a.norm.contains(b.norm) || b.norm.contains(a.norm)) {
            if (minOf(a.norm.length, b.norm.length) >= 4) return 0.9
        }
        if (a.tokens.isEmpty() || b.tokens.isEmpty()) return 0.0

        var exactOverlap = 0
        for (ta in a.tokens) {
            if (ta in b.tokens || (ta.length >= 4 && b.tokens.any { tb ->
                    tb.length >= 4 && (ta.startsWith(tb) || tb.startsWith(ta))
                })
            ) {
                exactOverlap++
            }
        }
        if (exactOverlap == 0) return 0.0

        val union = maxOf(a.tokens.size, b.tokens.size)
        val ratio = (exactOverlap.toDouble() / union.toDouble()).coerceAtMost(0.95)
        return if (exactOverlap == minOf(a.tokens.size, b.tokens.size)) maxOf(ratio, 0.85) else ratio
    }

    private fun prepareTeam(raw: String): PreparedTeam {
        val nfd = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        var norm = diacriticsRegex.replace(nfd, "")
        norm = nonAlnumRegex.replace(norm, " ")
        norm = multiSpaceRegex.replace(norm, " ").trim()

        phraseAliases[norm]?.let { norm = it }

        val mappedWords = norm.split(' ')
            .filter { it.isNotEmpty() }
            .map { word -> wordAliases[word] ?: word }
        val canonical = mappedWords.joinToString(" ")
        val significant = mappedWords.filter { it.length >= 2 && it !in stopWords }.toSet()
        val tokens = significant.ifEmpty { mappedWords.filter { it.length >= 2 }.toSet() }
        return PreparedTeam(norm = canonical, tokens = tokens)
    }
}
