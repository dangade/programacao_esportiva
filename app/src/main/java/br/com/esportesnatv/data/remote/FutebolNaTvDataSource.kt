package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class FutebolNaTvDayData(
    val scores: List<ExternalMatchScore> = emptyList(),
    val events: List<SportEvent> = emptyList()
)

class FutebolNaTvDataSource(
    private val client: OkHttpClient
) {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    suspend fun fetchDayDataForDate(dateIso: String): Result<FutebolNaTvDayData> = withContext(Dispatchers.IO) {
        runCatching {
            val today = LocalDate.now(zone)
            val target = runCatching { LocalDate.parse(dateIso, fmt) }.getOrDefault(today)
            val path = when (target) {
                today -> "jogos-hoje"
                today.minusDays(1) -> "jogos-ontem"
                today.plusDays(1) -> "jogos-amanha"
                else -> return@runCatching FutebolNaTvDayData()
            }

            val request = Request.Builder()
                .url("https://www.futebolnatv.com.br/$path/")
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "pt-BR,pt;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} ao consultar futebolnatv")
                }
                val body = response.body?.string()
                    ?: throw IOException("Resposta vazia do futebolnatv")
                FutebolNaTvDayData(
                    scores = FutebolNaTvParser.parseHtml(body),
                    events = FutebolNaTvParser.parseEventsForDate(body, dateIso)
                )
            }
        }
    }

    suspend fun fetchMatchesForDate(dateIso: String): Result<List<ExternalMatchScore>> {
        return fetchDayDataForDate(dateIso).map { it.scores }
    }
}
