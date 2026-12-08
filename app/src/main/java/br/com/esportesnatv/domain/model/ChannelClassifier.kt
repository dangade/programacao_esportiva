package br.com.esportesnatv.domain.model

import java.text.Normalizer

/**
 * Normaliza nomes de emissoras e classifica cada canal entre
 * TV Aberta, TV Fechada, YouTube BR ou Streaming.
 */
object ChannelClassifier {

    private val canonicalNames = mapOf(
        "sportv" to "SporTV",
        "sportv 1" to "SporTV",
        "sportv1" to "SporTV",
        "sportv2" to "SporTV 2",
        "sportv 2" to "SporTV 2",
        "sportv3" to "SporTV 3",
        "sportv 3" to "SporTV 3",
        "sportv4" to "SporTV 4",
        "sportv 4" to "SporTV 4",
        "espn" to "ESPN",
        "espn2" to "ESPN 2",
        "espn 2" to "ESPN 2",
        "espn3" to "ESPN 3",
        "espn 3" to "ESPN 3",
        "espn4" to "ESPN 4",
        "espn 4" to "ESPN 4",
        "espn5" to "ESPN 5",
        "espn 5" to "ESPN 5",
        "bandsports" to "BandSports",
        "band sports" to "BandSports",
        "cazetv" to "CazéTV",
        "caze tv" to "CazéTV",
        "ge tv" to "Ge TV",
        "getv" to "Ge TV",
        "globo" to "Globo",
        "tv globo" to "Globo",
        "band" to "Band",
        "sbt" to "SBT",
        "record" to "Record",
        "premiere" to "Premiere",
        "premiere fc" to "Premiere",
        "combate" to "Combate",
        "xsports" to "XSports",
        "sportynet" to "SportyNet",
        "tnt" to "TNT",
        "space" to "Space",
        "nosso futebol" to "Nosso Futebol",
        "tv cultura" to "TV Cultura",
        "tv brasil" to "TV Brasil",
        "redetv" to "RedeTV!",
        "redetv!" to "RedeTV!",
        "canal goat" to "Canal GOAT",
        "prime video" to "Prime Video",
        "amazon prime" to "Prime Video",
        "paramount+" to "Paramount+",
        "globoplay" to "Globoplay",
        "max" to "Max",
        "hbo max" to "Max",
        "onefootball" to "Onefootball",
        "disney+" to "Disney+",
        "disney plus" to "Disney+",
        "disney+ padrao" to "Disney+",
        "disney+ premium" to "Disney+ Premium",
        "disney plus premium" to "Disney+ Premium"
    )

    private val tvAbertaExact = setOf(
        "globo", "tv globo", "band", "sbt", "record", "redetv", "redetv!",
        "tv cultura", "cultura", "tv brasil", "xsports", "gazeta", "tv gazeta",
        "tve", "tv aparecida", "record news", "bandeirantes"
    )

    private val tvFechadaKeywords = listOf(
        "sportv", "espn", "bandsports", "band sports", "premiere", "combate",
        "tnt", "space", "sportynet", "nosso futebol", "fox sports", "eurosport",
        "nba tv", "nfl network", "canal brasil", "off", "cnn brasil"
    )

    private val youtubeBrChannels = setOf(
        "cazetv", "caze tv", "canal goat", "goat", "ge tv", "getv", "ge",
        "nbb", "basquetetv", "basquete tv", "volei brasil", "nsports", "n sports",
        "lnf tv", "lff tv", "cariocao tv", "metropoles esportes", "desimpedidos",
        "paulistao", "moto1000gpoficial", "tv sfb", "canal do benja",
        "jovem pan esportes", "tv fpf", "fcf tv", "cbv", "cbb", "fba",
        "german football", "twitch do gaules", "tv brasilia", "tv bahia",
        "sportynet (youtube)", "esporte na band", "youtube"
    )

    private val streamingKeywords = listOf(
        "disney+", "disney", "globoplay", "prime video", "amazon prime",
        "paramount+", "paramount", "max", "hbo max", "apple tv", "dazn",
        "onefootball", "fifa+", "ufc fight pass", "nba league pass",
        "f1 tv", "f1tv", "star+", "crunchyroll", "zapping", "claro tv+"
    )

    private fun normalize(value: String): String {
        val nfd = Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun canonicalizeName(rawName: String): String {
        val trimmed = rawName.trim().ifEmpty { "Canal não informado" }
        val norm = normalize(trimmed)
        return canonicalNames[norm] ?: trimmed
    }

    fun classify(rawName: String, url: String? = null): BroadcastChannel {
        val cleanName = canonicalizeName(rawName)
        val norm = normalize(cleanName)
        val normUrl = url?.lowercase()?.trim()

        // 1. Link explícito do YouTube ou menção a YouTube no nome
        if ((normUrl != null && (normUrl.contains("youtube.com") || normUrl.contains("youtu.be"))) ||
            norm.contains("youtube")
        ) {
            return BroadcastChannel(
                name = cleanName,
                type = BroadcastType.YOUTUBE,
                url = url
            )
        }

        // 2. Canais conhecidos de YouTube esportivo no Brasil
        if (youtubeBrChannels.any { it == norm || norm.startsWith("$it ") }) {
            return BroadcastChannel(
                name = cleanName,
                type = BroadcastType.YOUTUBE,
                url = url
            )
        }

        // 3. TV Aberta brasileira
        if (tvAbertaExact.any { it == norm || norm.startsWith("$it ") }) {
            return BroadcastChannel(
                name = cleanName,
                type = BroadcastType.TV_ABERTA,
                url = url
            )
        }

        // 4. Streaming (verificado antes de TV fechada para "Disney+ Premium" etc.)
        if (streamingKeywords.any { norm.contains(it) }) {
            return BroadcastChannel(
                name = cleanName,
                type = BroadcastType.STREAMING,
                url = url
            )
        }

        // 5. TV Fechada brasileira
        if (tvFechadaKeywords.any { norm.contains(it) }) {
            return BroadcastChannel(
                name = cleanName,
                type = BroadcastType.TV_FECHADA,
                url = url
            )
        }

        // 6. Heurística para canais com "TV" que não são streaming pago conhecido
        if (norm.endsWith(" tv") || norm.startsWith("tv ")) {
            return BroadcastChannel(
                name = cleanName,
                type = BroadcastType.YOUTUBE,
                url = url
            )
        }

        return BroadcastChannel(
            name = cleanName,
            type = BroadcastType.STREAMING,
            url = url
        )
    }

    fun splitAndClassify(rawText: String, linkedAnchors: List<Pair<String, String>> = emptyList()): List<BroadcastChannel> {
        val anchorMap = linkedAnchors.associate { normalize(it.first) to it.second }
        val parts = rawText
            .replace(Regex("\\s*,\\s*"), "|")
            .replace(Regex("\\s+e\\s+(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ0-9a-z])"), "|")
            .split("|")
            .map { it.trim().trimEnd('.', ';') }
            .filter { it.isNotBlank() }

        return parts.map { part ->
            val matchedUrl = anchorMap[normalize(part)]
            classify(part, matchedUrl)
        }.distinctBy { "${normalize(it.name)}_${it.type}" }
    }
}
