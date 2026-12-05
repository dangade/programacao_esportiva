package br.com.esportesnatv

import br.com.esportesnatv.data.remote.MeuGuiaParser
import br.com.esportesnatv.domain.model.SportCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeuGuiaParserTest {

    @Test
    fun `parses live SporTV 3 events including Formula 1 and skips replays or documentaries`() {
        val sampleHtml = """
            <html><body>
            <ul class="mw">
              <li class="subheader devicepadding">sábado, 5/12</li>
              <li>
                <a>
                  <div class="lileft time">14:55</div>
                  <div class="licontent">
                    <h2>Fórmula 1 - Melhores Momentos - GP de Singapura</h2>
                    <h3>Esporte/Automobilismo</h3>
                  </div>
                </a>
              </li>
              <li>
                <a>
                  <div class="lileft time">15:50</div>
                  <div class="licontent">
                    <h2>Futebol de Areia - Ao Vivo</h2>
                    <h3>Esporte/Diversos</h3>
                  </div>
                </a>
              </li>
              <li>
                <a>
                  <div class="lileft time">22:55</div>
                  <div class="licontent">
                    <h2>Tênis de Mesa: Equipes Mistas - Ao Vivo</h2>
                    <h3>Esporte/Tênis De Mesa</h3>
                  </div>
                </a>
              </li>
              <li>
                <a>
                  <div class="lileft time">23:55</div>
                  <div class="licontent">
                    <h2>Tênis de Mesa: Equipes Mistas - Ao Vivo</h2>
                    <h3>Esporte/Tênis De Mesa</h3>
                  </div>
                </a>
              </li>
              <li class="subheader devicepadding">domingo, 6/12</li>
              <li>
                <a>
                  <div class="lileft time">09:30</div>
                  <div class="licontent">
                    <h2>Fórmula 1 - GP de Abu Dhabi - Ao Vivo</h2>
                    <h3>Esporte/Automobilismo</h3>
                  </div>
                </a>
              </li>
            </ul>
            </body></html>
        """.trimIndent()

        val satEvents = MeuGuiaParser.parseChannelSchedule(sampleHtml, "2026-12-05", "SporTV 3")
        assertEquals(2, satEvents.size)
        assertEquals(SportCategory.FUTEBOL, satEvents[0].sport)
        assertEquals("15:50", satEvents[0].timeDisplay)
        assertEquals("SporTV 3", satEvents[0].channels.first().name)
        assertEquals(SportCategory.TENIS_DE_MESA, satEvents[1].sport)
        assertEquals("22:55", satEvents[1].timeDisplay)

        val sunEvents = MeuGuiaParser.parseChannelSchedule(sampleHtml, "2026-12-06", "SporTV 3")
        assertEquals(1, sunEvents.size)
        assertEquals(SportCategory.MOTOR, sunEvents[0].sport)
        assertEquals("09:30", sunEvents[0].timeDisplay)
        assertTrue(sunEvents[0].title.contains("Abu Dhabi"))
    }
}
