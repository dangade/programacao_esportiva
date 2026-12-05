package br.com.esportesnatv.data.remote

import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object SampleScheduleSeed {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun forDate(dateIso: String): List<SportEvent> {
        val date = runCatching { LocalDate.parse(dateIso, fmt) }.getOrDefault(LocalDate.now(zone))
        fun epoch(hour: Int, min: Int): Long =
            LocalDateTime.of(date, LocalTime.of(hour, min)).atZone(zone).toInstant().toEpochMilli()

        fun time(hour: Int, min: Int): String = String.format("%02d:%02d", hour, min)

        return listOf(
            SportEvent(
                id = "seed_${dateIso}_f1_tl",
                dateIso = dateIso,
                startEpochMillis = epoch(7, 30),
                timeDisplay = time(7, 30),
                sport = SportCategory.MOTOR,
                competition = "Fórmula 1",
                title = "GP de Abu Dhabi — Treino Livre 3",
                channels = listOf(
                    BroadcastChannel("SporTV 3", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_f2",
                dateIso = dateIso,
                startEpochMillis = epoch(9, 15),
                timeDisplay = time(9, 15),
                sport = SportCategory.MOTOR,
                competition = "Fórmula 2",
                title = "GP de Abu Dhabi — Corrida Sprint",
                channels = listOf(
                    BroadcastChannel("SporTV 3", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_f1",
                dateIso = dateIso,
                startEpochMillis = epoch(11, 0),
                timeDisplay = time(11, 0),
                sport = SportCategory.MOTOR,
                competition = "Fórmula 1",
                title = "GP de Abu Dhabi — Classificação",
                channels = listOf(
                    BroadcastChannel("SporTV 3", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_fut0",
                dateIso = dateIso,
                startEpochMillis = epoch(9, 30),
                timeDisplay = time(9, 30),
                sport = SportCategory.FUTEBOL,
                competition = "Premier League",
                title = "Chelsea x Liverpool",
                homeTeam = "Chelsea",
                awayTeam = "Liverpool",
                channels = listOf(
                    BroadcastChannel("ESPN", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed",
                homeScore = "3",
                awayScore = "0",
                matchStatusText = "FIM",
                isFinishedConfirmed = true
            ),
            SportEvent(
                id = "seed_${dateIso}_fut1",
                dateIso = dateIso,
                startEpochMillis = epoch(16, 0),
                timeDisplay = time(16, 0),
                sport = SportCategory.FUTEBOL,
                competition = "Brasileirão Série A",
                title = "Flamengo x Palmeiras",
                homeTeam = "Flamengo",
                awayTeam = "Palmeiras",
                channels = listOf(
                    BroadcastChannel("Globo", BroadcastType.TV_ABERTA),
                    BroadcastChannel("Premiere", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_fut2",
                dateIso = dateIso,
                startEpochMillis = epoch(17, 0),
                timeDisplay = time(17, 0),
                sport = SportCategory.FUTEBOL,
                competition = "LaLiga",
                title = "Barcelona x Real Madrid",
                homeTeam = "Barcelona",
                awayTeam = "Real Madrid",
                channels = listOf(
                    BroadcastChannel("ESPN", BroadcastType.TV_FECHADA),
                    BroadcastChannel("CazéTV", BroadcastType.YOUTUBE, "https://www.youtube.com/@CazeTV")
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_volei1",
                dateIso = dateIso,
                startEpochMillis = epoch(18, 30),
                timeDisplay = time(18, 30),
                sport = SportCategory.VOLEI,
                competition = "Superliga Feminina",
                title = "Praia Clube x Minas",
                homeTeam = "Praia Clube",
                awayTeam = "Minas",
                channels = listOf(
                    BroadcastChannel("SporTV 2", BroadcastType.TV_FECHADA),
                    BroadcastChannel("Ge TV", BroadcastType.YOUTUBE, "https://www.youtube.com/@ge")
                ),
                source = "offline_seed",
                isWomen = true
            ),
            SportEvent(
                id = "seed_${dateIso}_basq1",
                dateIso = dateIso,
                startEpochMillis = epoch(19, 30),
                timeDisplay = time(19, 30),
                sport = SportCategory.BASQUETE,
                competition = "NBB",
                title = "Franca x Flamengo",
                homeTeam = "Franca",
                awayTeam = "Flamengo",
                channels = listOf(
                    BroadcastChannel("TV Cultura", BroadcastType.TV_ABERTA),
                    BroadcastChannel("NBB", BroadcastType.YOUTUBE, "https://www.youtube.com/@NBBOficial")
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_tenis1",
                dateIso = dateIso,
                startEpochMillis = epoch(20, 0),
                timeDisplay = time(20, 0),
                sport = SportCategory.TENIS,
                competition = "ATP Tour",
                title = "João Fonseca x Carlos Alcaraz",
                homeTeam = "João Fonseca",
                awayTeam = "Carlos Alcaraz",
                channels = listOf(
                    BroadcastChannel("ESPN 3", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed"
            ),
            SportEvent(
                id = "seed_${dateIso}_lutas1",
                dateIso = dateIso,
                startEpochMillis = epoch(22, 0),
                timeDisplay = time(22, 0),
                sport = SportCategory.LUTAS,
                competition = "UFC Fight Night",
                title = "Card Principal",
                channels = listOf(
                    BroadcastChannel("Combate", BroadcastType.TV_FECHADA)
                ),
                source = "offline_seed"
            )
        )
    }
}
