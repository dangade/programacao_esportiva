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
}
