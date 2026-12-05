package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SocialAgendaPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class BlueskyAgendaDataSource(
    private val client: OkHttpClient
) {
    suspend fun fetchLatestPosts(limit: Int = 7): Result<List<SocialAgendaPost>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://public.api.bsky.app/xrpc/app.bsky.feed.getAuthorFeed" +
                "?actor=esportesnatv.bsky.social&limit=$limit"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} ao consultar @esportesnatv")
                }
                val body = response.body?.string()
                    ?: throw IOException("Resposta vazia ao consultar @esportesnatv")
                BlueskyAgendaParser.parseAuthorFeed(body)
            }
        }
    }
}
