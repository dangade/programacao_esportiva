package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SocialAgendaImage
import br.com.esportesnatv.domain.model.SocialAgendaPost
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object BlueskyAgendaParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseAuthorFeed(rawJson: String): List<SocialAgendaPost> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val feed = root["feed"] as? JsonArray ?: return emptyList()

        return feed.mapNotNull { item ->
            val postObj = item.jsonObject["post"] as? JsonObject ?: return@mapNotNull null
            val uri = postObj["uri"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val authorHandle = postObj["author"]?.jsonObject?.get("handle")?.jsonPrimitive?.content
                ?: "esportesnatv.bsky.social"
            val record = postObj["record"] as? JsonObject ?: return@mapNotNull null
            val text = record["text"]?.jsonPrimitive?.content?.trim().orEmpty()
            val createdAt = record["createdAt"]?.jsonPrimitive?.content.orEmpty()

            val rkey = uri.substringAfterLast('/')
            val postUrl = "https://bsky.app/profile/$authorHandle/post/$rkey"

            val images = extractImages(postObj["embed"] as? JsonObject)

            if (text.isBlank() && images.isEmpty()) {
                null
            } else {
                SocialAgendaPost(
                    id = uri,
                    text = text,
                    createdAtIso = createdAt,
                    postUrl = postUrl,
                    images = images
                )
            }
        }
    }

    private fun extractImages(embedObj: JsonObject?): List<SocialAgendaImage> {
        if (embedObj == null) return emptyList()
        val imagesArr = embedObj["images"] as? JsonArray
            ?: (embedObj["media"] as? JsonObject)?.get("images") as? JsonArray
            ?: return emptyList()

        return imagesArr.mapNotNull { imgEl ->
            val obj = imgEl as? JsonObject ?: return@mapNotNull null
            val fullsize = obj["fullsize"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val thumb = obj["thumb"]?.jsonPrimitive?.content ?: fullsize
            val alt = obj["alt"]?.jsonPrimitive?.content.orEmpty()
            SocialAgendaImage(thumbUrl = thumb, fullsizeUrl = fullsize, alt = alt)
        }
    }
}
