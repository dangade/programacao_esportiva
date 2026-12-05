package br.com.esportesnatv

import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.ChannelClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelClassifierTest {

    @Test
    fun `classifies Brazilian open TV, cable TV, YouTube and streaming accurately`() {
        assertEquals(BroadcastType.TV_ABERTA, ChannelClassifier.classify("Globo").type)
        assertEquals(BroadcastType.TV_ABERTA, ChannelClassifier.classify("Band").type)
        assertEquals(BroadcastType.TV_ABERTA, ChannelClassifier.classify("SBT").type)
        assertEquals(BroadcastType.TV_ABERTA, ChannelClassifier.classify("Record").type)

        assertEquals(BroadcastType.TV_FECHADA, ChannelClassifier.classify("sportv2").type)
        assertEquals(BroadcastType.TV_FECHADA, ChannelClassifier.classify("ESPN").type)
        assertEquals(BroadcastType.TV_FECHADA, ChannelClassifier.classify("BandSports").type)
        assertEquals(BroadcastType.TV_FECHADA, ChannelClassifier.classify("Premiere").type)
        assertEquals(BroadcastType.TV_FECHADA, ChannelClassifier.classify("Combate").type)

        val caze = ChannelClassifier.classify("CazéTV", "https://www.youtube.com/watch?v=abc")
        assertEquals(BroadcastType.YOUTUBE, caze.type)
        assertTrue(caze.isBrazilianTvOrYouTube)

        val goat = ChannelClassifier.classify("Canal GOAT")
        assertEquals(BroadcastType.YOUTUBE, goat.type)
        assertTrue(goat.isBrazilianTvOrYouTube)

        val geTv = ChannelClassifier.classify("Ge TV")
        assertEquals(BroadcastType.YOUTUBE, geTv.type)

        val disney = ChannelClassifier.classify("Disney+ Premium")
        assertEquals(BroadcastType.STREAMING, disney.type)
        assertFalse(disney.isBrazilianTvOrYouTube)
    }

    @Test
    fun `splits compound broadcast string correctly`() {
        val channels = ChannelClassifier.splitAndClassify("YouTube da XSports, XSports e sportv2")
        assertEquals(3, channels.size)
        assertEquals(BroadcastType.YOUTUBE, channels[0].type)
        assertEquals(BroadcastType.TV_ABERTA, channels[1].type)
        assertEquals(BroadcastType.TV_FECHADA, channels[2].type)
    }
}
