package br.com.esportesnatv

import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.notifications.NotificationHelper
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFormatterTest {

    @Test
    fun `notification always includes sport attraction and broadcast channel`() {
        val content = NotificationHelper.formatNotificationContent(
            attractionTitle = "Superliga Feminina: Maringá x Barueri",
            competition = "Superliga Feminina",
            sport = SportCategory.VOLEI,
            timeDisplay = "16:00",
            channelsSummary = "sportv2 • Ge TV (YouTube)",
            leadMinutes = 15
        )

        assertTrue(content.title.contains("Maringá x Barueri"))
        assertTrue(content.title.contains("15 min"))
        assertTrue(content.shortText.contains("sportv2"))
        assertTrue(content.shortText.contains("Ge TV (YouTube)"))
        assertTrue(content.bigText.contains("Onde assistir: sportv2 • Ge TV (YouTube)"))
    }
}
