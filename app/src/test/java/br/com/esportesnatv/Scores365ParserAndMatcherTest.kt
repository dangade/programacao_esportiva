package br.com.esportesnatv

import br.com.esportesnatv.data.remote.ScoreMatcher
import br.com.esportesnatv.data.remote.Scores365Parser
import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Scores365ParserAndMatcherTest {

    @Test
    fun `parses finished scores from 365scores and attaches them to matching schedule events`() {
        val sampleJson = """
            {
              "games": [
                {
                  "sportId": 1,
                  "statusGroup": 4,
                  "shortStatusText": "Fim",
                  "homeCompetitor": { "name": "Chelsea", "shortName": "Chelsea", "score": 3.0 },
                  "awayCompetitor": { "name": "Liverpool", "shortName": "Liverpool", "score": 0.0 }
                },
                {
                  "sportId": 2,
                  "statusGroup": 4,
                  "shortStatusText": "Fim",
                  "homeCompetitor": { "name": "Paulistano", "shortName": "Paulistano", "score": 72.0 },
                  "awayCompetitor": { "name": "Pinheiros", "shortName": "Pinheiros", "score": 81.0 }
                },
                {
                  "sportId": 8,
                  "statusGroup": 4,
                  "shortStatusText": "Fim",
                  "homeCompetitor": { "name": "Fluminense (F)", "shortName": "Fluminense", "score": 3.0 },
                  "awayCompetitor": { "name": "Abel Moda Vôlei (F)", "shortName": "Brusque", "score": 1.0 }
                },
                {
                  "sportId": 1,
                  "statusGroup": 2,
                  "shortStatusText": "Agendado",
                  "homeCompetitor": { "name": "Barcelona", "shortName": "Barcelona", "score": -1.0 },
                  "awayCompetitor": { "name": "Celta", "shortName": "Celta", "score": -1.0 }
                }
              ]
            }
        """.trimIndent()

        val parsedScores = Scores365Parser.parseAllScores(sampleJson)
        assertEquals(4, parsedScores.size)
        assertEquals(null, parsedScores[3].homeScore)

        val events = listOf(
            SportEvent(
                id = "e1",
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
                id = "e2",
                dateIso = "2026-12-05",
                startEpochMillis = 2000L,
                timeDisplay = "11:00",
                sport = SportCategory.BASQUETE,
                competition = "NBB",
                title = "Paulistano x Pinheiros",
                homeTeam = "Paulistano",
                awayTeam = "Pinheiros",
                channels = listOf(BroadcastChannel("NBB", BroadcastType.YOUTUBE))
            ),
            SportEvent(
                id = "e3",
                dateIso = "2026-12-05",
                startEpochMillis = 3000L,
                timeDisplay = "18:30",
                sport = SportCategory.VOLEI,
                competition = "Superliga Feminina",
                title = "Fluminense x Brusque",
                homeTeam = "Fluminense",
                awayTeam = "Brusque",
                channels = listOf(BroadcastChannel("SporTV 2", BroadcastType.TV_FECHADA))
            )
        )

        val enriched = ScoreMatcher.applyScores(events, parsedScores)
        assertEquals("3", enriched[0].homeScore)
        assertEquals("0", enriched[0].awayScore)
        assertTrue(enriched[0].isFinishedConfirmed)

        assertEquals("72", enriched[1].homeScore)
        assertEquals("81", enriched[1].awayScore)
        assertTrue(enriched[1].isFinishedConfirmed)

        assertEquals("3", enriched[2].homeScore)
        assertEquals("1", enriched[2].awayScore)
        assertTrue(enriched[2].isFinishedConfirmed)
    }

    @Test
    fun `parses football goals, red cards and highlighted league standings from 365Scores`() {
        val gameJson = """
            {
              "game": {
                "homeCompetitor": { "id": 100, "name": "Flamengo" },
                "awayCompetitor": { "id": 200, "name": "Palmeiras" },
                "members": [
                  { "id": 1, "name": "Pedro" },
                  { "id": 2, "name": "Gustavo Gómez" }
                ],
                "events": [
                  { "competitorId": 100, "gameTime": 22, "addedTime": 0, "gameTimeDisplay": "22'", "playerId": 1, "eventType": { "id": 1, "name": "Gol", "subTypeId": 3, "subTypeName": "Penalty" } },
                  { "competitorId": 200, "gameTime": 45, "addedTime": 2, "gameTimeDisplay": "45'", "playerId": 2, "eventType": { "id": 3, "name": "Cartão Vermelho", "subTypeId": -1 } },
                  { "competitorId": 200, "gameTime": 50, "addedTime": 0, "gameTimeDisplay": "50'", "playerId": 2, "eventType": { "id": 2, "name": "Cartão Amarelo", "subTypeId": -1 } }
                ]
              }
            }
        """.trimIndent()

        val keyEvents = Scores365Parser.parseGameKeyEvents(gameJson)
        assertEquals(2, keyEvents.size)
        assertEquals("22'", keyEvents[0].minuteDisplay)
        assertEquals("Pedro", keyEvents[0].playerName)
        assertEquals(br.com.esportesnatv.domain.model.MatchKeyEventType.PENALTY_GOAL, keyEvents[0].type)
        assertTrue(keyEvents[0].isHomeTeam)

        assertEquals("45+2'", keyEvents[1].minuteDisplay)
        assertEquals("Gustavo Gómez", keyEvents[1].playerName)
        assertEquals(br.com.esportesnatv.domain.model.MatchKeyEventType.RED_CARD, keyEvents[1].type)
        assertEquals(false, keyEvents[1].isHomeTeam)

        val standingsJson = """
            {
              "standings": [{
                "displayName": "Brasileirão Série A",
                "rows": [
                  { "position": 1, "competitor": { "id": 100, "name": "Flamengo" }, "gamePlayed": 10, "gamesWon": 7, "gamesEven": 2, "gamesLost": 1, "ratio": 12.0, "points": 23.0 },
                  { "position": 2, "competitor": { "id": 300, "name": "Botafogo" }, "gamePlayed": 10, "gamesWon": 6, "gamesEven": 2, "gamesLost": 2, "ratio": 7.0, "points": 20.0 },
                  { "position": 3, "competitor": { "id": 200, "name": "Palmeiras" }, "gamePlayed": 10, "gamesWon": 6, "gamesEven": 1, "gamesLost": 3, "ratio": 5.0, "points": 19.0 }
                ]
              }]
            }
        """.trimIndent()

        val standings = Scores365Parser.parseStandings(
            rawJson = standingsJson,
            homeCompetitorId = 100,
            awayCompetitorId = 200,
            homeTeamName = "Flamengo",
            awayTeamName = "Palmeiras"
        )
        assertEquals("Brasileirão Série A", standings?.competitionName)
        assertEquals(3, standings?.rows?.size)
        assertTrue(standings?.rows?.get(0)?.isHighlighted == true)
        assertEquals(false, standings?.rows?.get(1)?.isHighlighted)
        assertTrue(standings?.rows?.get(2)?.isHighlighted == true)
    }
}
