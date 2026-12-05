package br.com.esportesnatv

import br.com.esportesnatv.data.remote.OndeAssistirParser
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.SportCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OndeAssistirParserTest {

    @Test
    fun `parses football volleyball basketball formula1 and youtube links`() {
        val sampleHtml = """
            <html><body>
            <section data-oa-modality="Futebol" class="oa2-mod-section">
              <div class="oa2-competition">
                <h4>FUTEBOL ALEMÃO</h4>
                <article class="oa2-event oa24-timed" data-start="2026-12-05T14:30:00">
                  <span class="oa2-time">14h30</span>
                  <div class="oa2-event-info">
                    <a class="oa2-event-name" href="https://ondeassistir.net.br/evento-agenda/frankfurt-bremen/">Bundesliga: Frankfurt x Bremen</a>
                    <span class="oa2-broadcast"><a href="https://www.youtube.com/watch?v=caze123">CazéTV</a> e sportv</span>
                  </div>
                </article>
              </div>
            </section>
            <section data-oa-modality="Vôlei" class="oa2-mod-section">
              <div class="oa2-competition">
                <article class="oa2-event oa24-timed" data-start="2026-12-05T16:00:00">
                  <span class="oa2-time">16h00</span>
                  <div class="oa2-event-info">
                    <a class="oa2-event-name" href="https://ondeassistir.net.br/evento-agenda/maringa-barueri/">Superliga Feminina: Maringá x Barueri</a>
                    <span class="oa2-broadcast"><a href="https://www.youtube.com/watch?v=lGbjfxGMs1U">Ge TV</a></span>
                  </div>
                </article>
              </div>
            </section>
            <section data-oa-modality="Basquete" class="oa2-mod-section">
              <div class="oa2-competition">
                <article class="oa2-event oa24-timed" data-start="2026-12-05T16:10:00">
                  <span class="oa2-time">16h10</span>
                  <div class="oa2-event-info">
                    <a class="oa2-event-name" href="https://ondeassistir.net.br/evento-agenda/mogi-brasilia/">Liga Sul-Americana: Mogi x Brasília (semifinal)</a>
                    <span class="oa2-broadcast"><a href="https://www.youtube.com/watch?v=uY6yFwouMUI">BasqueteTV</a> e Espn2</span>
                  </div>
                </article>
              </div>
            </section>
            <section data-oa-modality="Motor" class="oa2-mod-section">
              <div class="oa2-competition">
                <article class="oa2-event oa24-timed" data-start="2026-12-05T11:00:00">
                  <span class="oa2-time">11h00</span>
                  <div class="oa2-event-info">
                    <a class="oa2-event-name" href="https://ondeassistir.net.br/evento-agenda/f1-abu-dhabi/">Fórmula 1: GP de Abu Dhabi (classificação)</a>
                    <span class="oa2-broadcast">sportv3</span>
                  </div>
                </article>
              </div>
            </section>
            </body></html>
        """.trimIndent()

        val events = OndeAssistirParser.parseHtml(sampleHtml, "2026-12-05")
        assertEquals(4, events.size)

        // Sorted chronologically: 11:00 Motor (F1) -> 14:30 Futebol -> 16:00 Vôlei -> 16:10 Basquete
        val f1 = events[0]
        assertEquals(SportCategory.MOTOR, f1.sport)
        assertEquals("Fórmula 1", f1.competition)
        assertEquals("GP de Abu Dhabi (classificação)", f1.title)
        assertEquals("11:00", f1.timeDisplay)
        assertEquals("SporTV 3", f1.channels.first().name)
        assertEquals(BroadcastType.TV_FECHADA, f1.channels.first().type)

        val fut = events[1]
        assertEquals(SportCategory.FUTEBOL, fut.sport)
        assertEquals("Bundesliga", fut.competition)
        assertEquals("Frankfurt", fut.homeTeam)
        assertEquals("Bremen", fut.awayTeam)
        assertEquals(2, fut.channels.size)
        assertEquals(BroadcastType.YOUTUBE, fut.channels[0].type)
        assertEquals("https://www.youtube.com/watch?v=caze123", fut.channels[0].url)
        assertEquals("SporTV", fut.channels[1].name)
        assertEquals(BroadcastType.TV_FECHADA, fut.channels[1].type)

        val volei = events[2]
        assertEquals(SportCategory.VOLEI, volei.sport)
        assertTrue(volei.isWomen)
        assertEquals("Vôlei Feminino", volei.sportDisplayName())
        assertEquals("Maringá", volei.homeTeam)
        assertEquals("Barueri", volei.awayTeam)
        assertNotNull(volei.primaryYouTubeUrl())

        val basq = events[3]
        assertEquals(SportCategory.BASQUETE, basq.sport)
        assertTrue(basq.channels.any { it.name == "BasqueteTV" && it.type == BroadcastType.YOUTUBE })
        assertTrue(basq.channels.any { it.name == "ESPN 2" && it.type == BroadcastType.TV_FECHADA })
    }
}
