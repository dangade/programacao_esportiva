package br.com.esportesnatv

import br.com.esportesnatv.data.local.ScheduledAlertEntity
import br.com.esportesnatv.data.local.UserPreferences
import br.com.esportesnatv.data.remote.AthletePhotoDataSource
import br.com.esportesnatv.data.remote.ExternalMatchScore
import br.com.esportesnatv.data.remote.FootballLogosDataSource
import br.com.esportesnatv.data.remote.FutebolNaTvParser
import br.com.esportesnatv.data.remote.ScoreMatcher
import br.com.esportesnatv.data.remote.Scores365Parser
import org.junit.Assert.assertNull
import br.com.esportesnatv.domain.model.BrazilianClubFlags
import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.ChannelClassifier
import br.com.esportesnatv.domain.model.NationalTeamFlags
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FutebolNaTvAndPrefsTest {

    @Test
    fun `parses finished scores, team crests and women flag from FutebolnaTV HTML`() {
        val sampleHtml = """
            <html><body>
            <article class="match" data-status="final">
              <div class="m-head"><p><b>Campeonato Inglês</b> - Rodada 14</p></div>
              <div class="m-body">
                <div class="m-time"><strong>FIM</strong></div>
                <div class="m-teams">
                  <div class="m-team"><img src="https://static.futebolnatv.com.br/upload/teams/chelsea.png" class="m-crest"><span class="m-name">Chelsea</span><span class="m-score">3</span></div>
                  <div class="m-team"><img src="https://static.futebolnatv.com.br/upload/teams/liverpool.png" class="m-crest"><span class="m-name">Liverpool</span><span class="m-score">0</span></div>
                </div>
              </div>
            </article>
            <article class="match" data-status="final">
              <div class="m-head"><p><b>Amistoso Feminino</b></p></div>
              <div class="m-body">
                <div class="m-time"><strong>FIM</strong></div>
                <div class="m-teams">
                  <div class="m-team"><img src="https://static.futebolnatv.com.br/upload/teams/jp.png" class="m-crest"><span class="m-name">Japão (F)</span><span class="m-score">4</span></div>
                  <div class="m-team"><img src="https://static.futebolnatv.com.br/upload/teams/br.png" class="m-crest"><span class="m-name">Brasil (F)</span><span class="m-score">3</span></div>
                </div>
              </div>
            </article>
            </body></html>
        """.trimIndent()

        val parsed = FutebolNaTvParser.parseHtml(sampleHtml)
        assertEquals(2, parsed.size)
        assertEquals("3", parsed[0].homeScore)
        assertEquals("0", parsed[0].awayScore)
        assertEquals("https://static.futebolnatv.com.br/upload/teams/chelsea.png", parsed[0].homeLogoUrl)
        assertFalse(parsed[0].isWomen)

        assertEquals("4", parsed[1].homeScore)
        assertEquals("3", parsed[1].awayScore)
        assertTrue(parsed[1].isWomen)

        val baseEvents = listOf(
            SportEvent(
                id = "1",
                dateIso = "2026-12-05",
                startEpochMillis = 1000L,
                timeDisplay = "09:30",
                sport = SportCategory.FUTEBOL,
                competition = "Premier League",
                title = "Chelsea x Liverpool",
                homeTeam = "Chelsea",
                awayTeam = "Liverpool",
                channels = listOf(BroadcastChannel("ESPN", BroadcastType.TV_FECHADA))
            ),
            SportEvent(
                id = "2",
                dateIso = "2026-12-05",
                startEpochMillis = 500L,
                timeDisplay = "03:00",
                sport = SportCategory.FUTEBOL,
                competition = "Amistoso",
                title = "Japão x Brasil",
                homeTeam = "Japão",
                awayTeam = "Brasil",
                channels = listOf(BroadcastChannel("Globo", BroadcastType.TV_ABERTA))
            )
        )

        val enriched = ScoreMatcher.applyScores(baseEvents, parsed)
        assertEquals("3", enriched[0].homeScore)
        assertEquals("0", enriched[0].awayScore)
        assertEquals("https://static.futebolnatv.com.br/upload/teams/chelsea.png", enriched[0].homeLogoUrl)

        assertEquals("4", enriched[1].homeScore)
        assertEquals("3", enriched[1].awayScore)
        assertTrue(enriched[1].isWomen)
        assertEquals("Futebol Feminino", enriched[1].sportDisplayName())
    }

    @Test
    fun `resolves national team flags even with women or youth suffixes`() {
        assertEquals("🇧🇷", NationalTeamFlags.flagFor("Brasil"))
        assertEquals("🇧🇷", NationalTeamFlags.flagFor("Brasil (F)"))
        assertEquals("🇯🇵", NationalTeamFlags.flagFor("Japão"))
        assertEquals("🏴󠁧󠁢󠁥󠁮󠁧󠁿", NationalTeamFlags.flagFor("Inglaterra"))
        assertEquals(null, NationalTeamFlags.flagFor("Chelsea"))
    }

    @Test
    fun `resolves real PNG crest URLs for Brazilian clubs (including women teams), NBA and NHL`() {
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/819.png", BrazilianClubFlags.logoUrlFor("Flamengo"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/874.png", BrazilianClubFlags.logoUrlFor("Corinthians Feminino"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/1936.png", BrazilianClubFlags.logoUrlFor("Inter s20 F"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/3454.png", BrazilianClubFlags.logoUrlFor("Vasco s20 F"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/3445.png", BrazilianClubFlags.logoUrlFor("Fluminense (F)"))
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/bos.png", BrazilianClubFlags.logoUrlFor("Boston Celtics"))
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/det.png", BrazilianClubFlags.logoUrlFor("Detr. Pistons"))
        assertEquals("https://a.espncdn.com/i/teamlogos/nhl/500/nyr.png", BrazilianClubFlags.logoUrlFor("NY Rangers"))
        assertEquals("https://a.espncdn.com/i/teamlogos/nhl/500/col.png", BrazilianClubFlags.logoUrlFor("Colorado Avalanche"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/7634.png", BrazilianClubFlags.logoUrlFor("América-RN"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/6196.png", BrazilianClubFlags.logoUrlFor("ASA"))
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500/6219.png", BrazilianClubFlags.logoUrlFor("Ceilândia"))
        assertNotNull(BrazilianClubFlags.logoUrlFor("Franca"))
        assertNotNull(BrazilianClubFlags.logoUrlFor("Barueri (F)"))
    }

    @Test
    fun `separates Disney+ standard from Disney+ Premium and extracts Wikipedia athlete thumbnail`() {
        val standard = ChannelClassifier.classify("Disney+")
        val premium = ChannelClassifier.classify("Disney+ Premium")
        assertEquals("Disney+", standard.name)
        assertEquals("Disney+ Premium", premium.name)

        val prefsOnlyStandard = UserPreferences(
            enableStreaming = true,
            enabledStreamingChannels = setOf("disney+")
        )
        assertTrue(prefsOnlyStandard.isChannelEnabled(standard))
        assertFalse(prefsOnlyStandard.isChannelEnabled(premium))

        val wikiJson = """
            {
              "query": {
                "pages": {
                  "1234": {
                    "title": "Roger Federer",
                    "thumbnail": { "source": "https://upload.wikimedia.org/federer.jpg" }
                  }
                }
              }
            }
        """.trimIndent()
        assertEquals(
            "https://upload.wikimedia.org/federer.jpg",
            AthletePhotoDataSource.extractThumbnailUrl(wikiJson)
        )

        val flHtml = """
            <img src="https://assets.football-logos.cc/logos/brazil/256x256/flamengo.9bbb2b2a.png">
            <img src="https://assets.football-logos.cc/logos/england/256x256/chelsea.c111883f.png">
        """.trimIndent()
        val flCatalog = FootballLogosDataSource.parseCountryHtml(flHtml)
        assertEquals(
            "https://assets.football-logos.cc/logos/brazil/256x256/flamengo.9bbb2b2a.png",
            FootballLogosDataSource.resolveLogoUrl("Flamengo (F)", flCatalog)
        )
        assertEquals(
            "https://assets.football-logos.cc/logos/england/256x256/chelsea.c111883f.png",
            FootballLogosDataSource.resolveLogoUrl("Chelsea", flCatalog)
        )

        val wtaJson = """
            {"content":[{"id":318176,"fullName":"Beatriz Haddad Maia"}]}
        """.trimIndent()
        val wtaPlayer = AthletePhotoDataSource.parseWtaSearchPlayer(wtaJson, "Beatriz Haddad Maia")
        assertEquals(318176, wtaPlayer?.id)
        assertEquals("beatriz-haddad-maia", wtaPlayer?.slug)

        val wtaHtml = """
            <img src="https://photoresources.wtatennis.com/photo-resources/2026/04/08/f6964952/Haddad-Maia-Torso_318176.png?width=790&height=740" />
        """.trimIndent()
        assertEquals(
            "https://photoresources.wtatennis.com/photo-resources/2026/04/08/f6964952/Haddad-Maia-Torso_318176.png?width=160&height=160",
            AthletePhotoDataSource.extractWtaHeadshotUrl(wtaHtml, 318176)
        )

        val s365TennisJson = """
            {"competitors":[{"id":72178,"sportId":3,"name":"João Fonseca","imageVersion":7}]}
        """.trimIndent()
        assertEquals(
            "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2,d_Competitors:default1.png/v7/Competitors/72178",
            AthletePhotoDataSource.extractScores365TennisHeadshotUrl(s365TennisJson, "João Fonseca")
        )
    }

    @Test
    fun `granular channel preferences filter TV Aberta, YouTube, TV Fechada and Streaming`() {
        val prefs = UserPreferences(
            enableTvAberta = true,
            disabledTvAbertaChannels = setOf("band"),
            enableYouTube = true,
            disabledYouTubeChannels = setOf("canal goat"),
            enableTvFechada = true,
            disabledTvFechadaChannels = setOf("premiere"),
            enableStreaming = true,
            enabledStreamingChannels = setOf("disney+ premium")
        )

        assertTrue(prefs.isChannelEnabled(BroadcastChannel("Globo", BroadcastType.TV_ABERTA)))
        assertFalse(prefs.isChannelEnabled(BroadcastChannel("Band", BroadcastType.TV_ABERTA)))
        assertTrue(prefs.isChannelEnabled(BroadcastChannel("CazéTV", BroadcastType.YOUTUBE)))
        assertFalse(prefs.isChannelEnabled(BroadcastChannel("Canal GOAT", BroadcastType.YOUTUBE)))
        assertTrue(prefs.isChannelEnabled(BroadcastChannel("SporTV 3", BroadcastType.TV_FECHADA)))
        assertFalse(prefs.isChannelEnabled(BroadcastChannel("Premiere", BroadcastType.TV_FECHADA)))
        assertTrue(prefs.isChannelEnabled(BroadcastChannel("Disney+ Premium", BroadcastType.STREAMING)))
        assertFalse(prefs.isChannelEnabled(BroadcastChannel("Prime Video", BroadcastType.STREAMING)))
    }

    @Test
    fun `parses full yesterday events with channels and scores from FutebolnaTV HTML`() {
        val html = """
            <article class="match" data-ts="1796583600" data-status="final">
              <a href="/aovivo/gremio-x-palmeiras.html" class="m-link"></a>
              <div class="m-head"><p><b>Copa Do Brasil</b> - Final</p></div>
              <div class="m-body">
                <div class="m-time"><strong>16:00</strong> <small>FIM</small></div>
                <div class="m-teams">
                  <div class="m-team"><img src="https://static.futebolnatv.com.br/gremio.png" class="m-crest"><span class="m-name">Grêmio</span><span class="m-score">1</span></div>
                  <div class="m-team"><img src="https://static.futebolnatv.com.br/palmeiras.png" class="m-crest"><span class="m-name">Palmeiras</span><span class="m-score">2</span></div>
                </div>
              </div>
              <div class="m-channels">
                <span><b>GLOBO</b></span>
                <span><b>SPORTV</b></span>
                <span><b>PREMIERE FC</b></span>
                <span><b>GE TV</b></span>
                <span><b>PRIME VIDEO</b></span>
              </div>
            </article>
        """.trimIndent()

        val events = FutebolNaTvParser.parseEventsForDate(html, "2026-12-06")
        assertEquals(1, events.size)
        val ev = events[0]
        assertEquals("2026-12-06", ev.dateIso)
        assertEquals("16:00", ev.timeDisplay)
        assertEquals("Copa Do Brasil - Final", ev.competition)
        assertEquals("Grêmio", ev.homeTeam)
        assertEquals("Palmeiras", ev.awayTeam)
        assertEquals("1", ev.homeScore)
        assertEquals("2", ev.awayScore)
        assertEquals("FIM", ev.matchStatusText)
        assertTrue(ev.isFinishedConfirmed)
        assertEquals(
            listOf("Globo", "SporTV", "Premiere", "Ge TV", "Prime Video"),
            ev.channels.map { it.name }
        )
        assertEquals("https://www.futebolnatv.com.br/aovivo/gremio-x-palmeiras.html", ev.detailsUrl)
    }

    @Test
    fun `detects finished alerts by confirmed status or estimated sport duration`() {
        val startMillis = 1_700_000_000_000L
        val alert = ScheduledAlertEntity(
            eventId = "ev1",
            title = "Brasileirão: Flamengo x Palmeiras",
            competition = "Brasileirão",
            sportName = SportCategory.FUTEBOL.name,
            timeDisplay = "16:00",
            dateIso = "2026-12-07",
            channelsSummary = "Globo",
            youtubeUrl = null,
            startEpochMillis = startMillis,
            leadMinutes = 15,
            triggerEpochMillis = startMillis - 15 * 60_000L
        )

        // Antes do início e durante a partida (120 min): ativo
        assertFalse(alert.isEventFinished(startMillis - 60_000L))
        assertFalse(alert.isEventFinished(startMillis + 90 * 60_000L))
        // Após a duração estimada (120 min + 1 ms): encerrado
        assertTrue(alert.isEventFinished(startMillis + 120 * 60_000L + 1L))

        // Encerramento confirmado antes da duração estimada (ex.: placar FIM aos 105 min)
        val finishedEvent = SportEvent(
            id = "ev1",
            dateIso = "2026-12-07",
            startEpochMillis = startMillis,
            timeDisplay = "16:00",
            sport = SportCategory.FUTEBOL,
            competition = "Brasileirão",
            title = "Flamengo x Palmeiras",
            channels = listOf(BroadcastChannel("Globo", BroadcastType.TV_ABERTA)),
            isFinishedConfirmed = true
        )
        assertTrue(alert.isEventFinished(startMillis + 105 * 60_000L, finishedEvent))
    }

    @Test
    fun `does not apply Youth League finished score to senior Champions League match later in the day`() {
        val s365Json = """
            {
              "games": [
                {
                  "id": 4829000,
                  "sportId": 1,
                  "competitionId": 572,
                  "competitionDisplayName": "Uefa Youth League",
                  "startTime": "2026-12-08T08:00:00-03:00",
                  "statusGroup": 4,
                  "shortStatusText": "Fim",
                  "homeCompetitor": {"id": 1001, "name": "Barcelona Sub-19", "score": 1.0, "gender": 1},
                  "awayCompetitor": {"id": 1002, "name": "Manchester City Sub-19", "score": 3.0, "gender": 1}
                },
                {
                  "id": 4828405,
                  "sportId": 1,
                  "competitionId": 7,
                  "competitionDisplayName": "Liga dos Campeões",
                  "startTime": "2026-12-08T17:00:00-03:00",
                  "statusGroup": 2,
                  "shortStatusText": "Prog.",
                  "homeCompetitor": {"id": 2001, "name": "FC Barcelona", "score": -1.0, "gender": 1},
                  "awayCompetitor": {"id": 2002, "name": "Manchester City", "score": -1.0, "gender": 1}
                }
              ]
            }
        """.trimIndent()

        val scores = Scores365Parser.parseAllScores(s365Json)
        assertEquals(2, scores.size)

        val youthStartMillis = 1796727600000L // 2026-12-08T08:00:00-03:00
        val seniorStartMillis = 1796760000000L // 2026-12-08T17:00:00-03:00

        val youthEvent = SportEvent(
            id = "youth1",
            dateIso = "2026-12-08",
            startEpochMillis = youthStartMillis,
            timeDisplay = "08:00",
            sport = SportCategory.FUTEBOL,
            competition = "Youth League",
            title = "Barcelona x Manchester City",
            homeTeam = "Barcelona",
            awayTeam = "Manchester City",
            channels = listOf(BroadcastChannel("TNT", BroadcastType.TV_FECHADA))
        )
        val seniorEvent = SportEvent(
            id = "senior1",
            dateIso = "2026-12-08",
            startEpochMillis = seniorStartMillis,
            timeDisplay = "17:00",
            sport = SportCategory.FUTEBOL,
            competition = "Champions league",
            title = "Barcelona x Manchester City",
            homeTeam = "Barcelona",
            awayTeam = "Manchester City",
            channels = listOf(BroadcastChannel("SBT", BroadcastType.TV_ABERTA))
        )

        val enriched = ScoreMatcher.applyScores(listOf(youthEvent, seniorEvent), scores)

        // Youth League recebe o placar final Sub-19
        assertTrue(enriched[0].isFinishedConfirmed)
        assertEquals("1", enriched[0].homeScore)
        assertEquals("3", enriched[0].awayScore)

        // Champions League das 17h NÃO recebe o placar do Sub-19 e continua agendada
        assertFalse(enriched[1].isFinishedConfirmed)
        assertFalse(enriched[1].isLiveConfirmed)
        assertNull(enriched[1].homeScore)
        assertNull(enriched[1].awayScore)

        // Detalhes do jogo profissional escolhem o gameId da Champions League (4828405), não o Sub-19
        val bestSenior = ScoreMatcher.findBestScoreMatch(seniorEvent, scores)
        assertEquals(4828405, bestSenior?.first?.gameId)
    }

    @Test
    fun `prevents women and men score cross-matching`() {
        val baseStart = 1796756400000L
        val womenEvent = SportEvent(
            id = "w1",
            dateIso = "2026-12-08",
            startEpochMillis = baseStart,
            timeDisplay = "16:00",
            sport = SportCategory.FUTEBOL,
            competition = "Brasileirão Feminino",
            title = "Flamengo x Palmeiras",
            homeTeam = "Flamengo",
            awayTeam = "Palmeiras",
            channels = listOf(BroadcastChannel("SporTV", BroadcastType.TV_FECHADA)),
            isWomen = true
        )
        val menScore = ExternalMatchScore(
            sport = SportCategory.FUTEBOL,
            homeName = "Flamengo",
            homeShortName = "",
            awayName = "Palmeiras",
            awayShortName = "",
            homeScore = "2",
            awayScore = "0",
            isFinished = true,
            isLive = false,
            statusText = "FIM",
            isWomen = false,
            startEpochMillis = baseStart,
            competitionName = "Brasileirão Série A"
        )

        val enriched = ScoreMatcher.applyScores(listOf(womenEvent), listOf(menScore))
        assertFalse(enriched[0].isFinishedConfirmed)
        assertNull(enriched[0].homeScore)
    }
}
