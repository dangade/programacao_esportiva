package br.com.esportesnatv.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class Scores365DataSource(
    private val client: OkHttpClient
) {
    private val isoFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val brFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    suspend fun fetchScoresForDate(dateIso: String): Result<List<ExternalMatchScore>> = withContext(Dispatchers.IO) {
        runCatching {
            val brDate = LocalDate.parse(dateIso, isoFmt).format(brFmt)
            val url = "https://webws.365scores.com/web/games/allscores/" +
                "?appTypeId=5&langId=31&timezoneName=America/Sao_Paulo&userCountryId=21" +
                "&startDate=$brDate&endDate=$brDate&sports=1,2,3,4,6,8"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} ao consultar placares")
                }
                val body = response.body?.string()
                    ?: throw IOException("Resposta vazia ao consultar placares")
                Scores365Parser.parseAllScores(body)
            }
        }
    }
}
