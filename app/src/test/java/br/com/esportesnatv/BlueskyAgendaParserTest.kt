package br.com.esportesnatv

import br.com.esportesnatv.data.remote.BlueskyAgendaParser
import org.junit.Assert.assertEquals
import org.junit.Test

class BlueskyAgendaParserTest {

    @Test
    fun `parses @esportesnatv bluesky feed JSON with images`() {
        val sampleJson = """
            {
              "feed": [
                {
                  "post": {
                    "uri": "at://did:plc:abc123/app.bsky.feed.post/3n3uze43bck2l",
                    "author": { "handle": "esportesnatv.bsky.social" },
                    "record": {
                      "createdAt": "2026-12-05T00:11:05.033Z",
                      "text": "A agenda esportiva deste SÁBADO (05/12/2026)"
                    },
                    "embed": {
                      "images": [
                        {
                          "thumb": "https://cdn.bsky.app/img/feed_thumbnail/plain/thumb1.jpg",
                          "fullsize": "https://cdn.bsky.app/img/feed_fullsize/plain/full1.jpg",
                          "alt": "Agenda parte 1"
                        }
                      ]
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val posts = BlueskyAgendaParser.parseAuthorFeed(sampleJson)
        assertEquals(1, posts.size)
        assertEquals("A agenda esportiva deste SÁBADO (05/12/2026)", posts[0].text)
        assertEquals(
            "https://bsky.app/profile/esportesnatv.bsky.social/post/3n3uze43bck2l",
            posts[0].postUrl
        )
        assertEquals(1, posts[0].images.size)
        assertEquals(
            "https://cdn.bsky.app/img/feed_fullsize/plain/full1.jpg",
            posts[0].images[0].fullsizeUrl
        )
    }
}
