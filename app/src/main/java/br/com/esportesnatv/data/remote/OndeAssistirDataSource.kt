package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class OndeAssistirDataSource(
    private val client: OkHttpClient
) {
    suspend fun fetchScheduleForDate(dateIso: String): Result<List<SportEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://ondeassistir.net.br/?oa_dia=$dateIso"
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "pt-BR,pt;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} ao consultar programação")
                }
                val body = response.body?.string()
                    ?: throw IOException("Resposta vazia ao consultar programação")
                OndeAssistirParser.parseHtml(body, dateIso)
            }
        }
    }
}
