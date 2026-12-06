package br.com.esportesnatv.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.data.remote.AthletePhotoDataSource
import br.com.esportesnatv.domain.model.BrazilianClubFlags
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.NationalTeamFlags
import br.com.esportesnatv.domain.model.SportEvent
import br.com.esportesnatv.ui.theme.LocalEsportesColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventDetailSheet(
    event: SportEvent,
    isAlertScheduled: Boolean,
    defaultLeadMinutes: Int,
    onDismiss: () -> Unit,
    onScheduleAlert: (Int) -> Unit,
    onCancelAlert: () -> Unit
) {
    val colors = LocalEsportesColors.current
    val context = LocalContext.current
    val initialLead = if (defaultLeadMinutes == 10) 15 else defaultLeadMinutes
    var chosenLead by remember(event.id, initialLead) { mutableIntStateOf(initialLead) }
    val leadOptions = listOf(0, 5, 15, 30, 60)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = event.sport.accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${event.sport.emoji} ${event.sportDisplayName()}",
                        color = event.sport.accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "${event.dateIso} • ${event.timeDisplay} (Brasília)",
                    color = colors.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = event.competition,
                    color = colors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (event.hasScore() && event.isMatchup()) {
                    DetailScoreCard(event = event)
                } else {
                    DetailMatchupHeader(event = event)
                }
            }

            HorizontalDivider(color = colors.line)

            // Onde assistir detalhado
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Onde assistir ao vivo",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (event.channels.isEmpty()) {
                    Text(
                        text = "Emissora ainda não confirmada.",
                        color = colors.textMuted,
                        fontSize = 13.sp
                    )
                } else {
                    event.channels.forEach { channel ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.name,
                                        color = colors.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = channel.type.label,
                                        color = colors.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                if (channel.type == BroadcastType.YOUTUBE && !channel.url.isNullOrBlank()) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(channel.url))
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.youtubeRed,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text("Abrir YouTube", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.line)

            // Configuração de notificação
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Lembrete por notificação",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    leadOptions.forEach { mins ->
                        val selected = chosenLead == mins
                        FilterChip(
                            selected = selected,
                            onClick = { chosenLead = mins },
                            label = {
                                Text(
                                    text = if (mins == 0) "Na hora" else "${mins} min antes",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.brand.copy(alpha = 0.20f),
                                selectedLabelColor = colors.brandStrong
                            )
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onScheduleAlert(chosenLead) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brand,
                            contentColor = colors.onBrand
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = if (isAlertScheduled) "Atualizar Alerta" else "Ativar Alerta",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isAlertScheduled) {
                        OutlinedButton(
                            onClick = onCancelAlert,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.liveRed.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsOff,
                                contentDescription = "Cancelar alerta",
                                tint = colors.liveRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Ações secundárias
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val shareText = "${event.sport.emoji} ${event.competition}: ${event.title}\n" +
                            "⏰ ${event.timeDisplay} (${event.dateIso})\n" +
                            "📺 Onde assistir: ${event.channelsSummary()}"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Compartilhar transmissão"))
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Compartilhar",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "Compartilhar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!event.detailsUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.detailsUrl)))
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Abrir fonte",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DetailScoreCard(event: SportEvent) {
    val colors = LocalEsportesColors.current
    val isIndividual = AthletePhotoDataSource.isIndividualSport(event.sport)
    val homeName = event.homeTeam.orEmpty()
    val awayName = event.awayTeam.orEmpty()

    val homeFlag = remember(homeName, isIndividual) {
        if (isIndividual) null else NationalTeamFlags.flagFor(homeName)
    }
    val awayFlag = remember(awayName, isIndividual) {
        if (isIndividual) null else NationalTeamFlags.flagFor(awayName)
    }
    val homeLogo = event.homeLogoUrl ?: remember(homeName, isIndividual) {
        if (isIndividual) null else BrazilianClubFlags.logoUrlFor(homeName)
    }
    val awayLogo = event.awayLogoUrl ?: remember(awayName, isIndividual) {
        if (isIndividual) null else BrazilianClubFlags.logoUrlFor(awayName)
    }

    var homeFailed by remember(homeLogo) { mutableStateOf(false) }
    var awayFailed by remember(awayLogo) { mutableStateOf(false) }

    val homeInt = event.homeScore?.toIntOrNull()
    val awayInt = event.awayScore?.toIntOrNull()
    val homeWon = homeInt != null && awayInt != null && homeInt > awayInt
    val awayWon = homeInt != null && awayInt != null && awayInt > homeInt

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(
            1.dp,
            if (event.isLiveConfirmed) colors.liveRed.copy(alpha = 0.45f) else colors.brand.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    event.isFinishedConfirmed -> "PLACAR FINAL (${event.matchStatusText ?: "FIM"})"
                    event.isLiveConfirmed -> "AO VIVO (${event.matchStatusText ?: "EM ANDAMENTO"})"
                    else -> "PLACAR"
                },
                color = if (event.isLiveConfirmed) colors.liveRed else colors.brandStrong,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            DetailSideRow(
                name = homeName,
                flagEmoji = homeFlag,
                logoUrl = if (homeFailed) null else homeLogo,
                isIndividualAthlete = isIndividual,
                score = event.homeScore,
                isWinner = homeWon,
                isLive = event.isLiveConfirmed,
                onImageError = { homeFailed = true }
            )
            DetailSideRow(
                name = awayName,
                flagEmoji = awayFlag,
                logoUrl = if (awayFailed) null else awayLogo,
                isIndividualAthlete = isIndividual,
                score = event.awayScore,
                isWinner = awayWon,
                isLive = event.isLiveConfirmed,
                onImageError = { awayFailed = true }
            )
        }
    }
}

@Composable
private fun DetailMatchupHeader(event: SportEvent) {
    val colors = LocalEsportesColors.current
    if (!event.isMatchup()) {
        Text(
            text = event.title,
            color = colors.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
        return
    }

    val isIndividual = AthletePhotoDataSource.isIndividualSport(event.sport)
    val homeName = event.homeTeam.orEmpty()
    val awayName = event.awayTeam.orEmpty()

    val homeFlag = remember(homeName, isIndividual) {
        if (isIndividual) null else NationalTeamFlags.flagFor(homeName)
    }
    val awayFlag = remember(awayName, isIndividual) {
        if (isIndividual) null else NationalTeamFlags.flagFor(awayName)
    }
    val homeLogo = event.homeLogoUrl ?: remember(homeName, isIndividual) {
        if (isIndividual) null else BrazilianClubFlags.logoUrlFor(homeName)
    }
    val awayLogo = event.awayLogoUrl ?: remember(awayName, isIndividual) {
        if (isIndividual) null else BrazilianClubFlags.logoUrlFor(awayName)
    }

    var homeFailed by remember(homeLogo) { mutableStateOf(false) }
    var awayFailed by remember(awayLogo) { mutableStateOf(false) }

    val hasAnyVisual = homeFlag != null ||
        awayFlag != null ||
        (!homeLogo.isNullOrBlank() && !homeFailed) ||
        (!awayLogo.isNullOrBlank() && !awayFailed)

    if (!hasAnyVisual) {
        Text(
            text = event.title,
            color = colors.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailSideRow(
            name = homeName,
            flagEmoji = homeFlag,
            logoUrl = if (homeFailed) null else homeLogo,
            isIndividualAthlete = isIndividual,
            onImageError = { homeFailed = true }
        )
        DetailSideRow(
            name = awayName,
            flagEmoji = awayFlag,
            logoUrl = if (awayFailed) null else awayLogo,
            isIndividualAthlete = isIndividual,
            onImageError = { awayFailed = true }
        )
    }
}

@Composable
private fun DetailSideRow(
    name: String,
    flagEmoji: String?,
    logoUrl: String?,
    isIndividualAthlete: Boolean,
    score: String? = null,
    isWinner: Boolean = false,
    isLive: Boolean = false,
    onImageError: () -> Unit
) {
    val colors = LocalEsportesColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TeamBadge(
            teamName = name,
            flagEmoji = flagEmoji,
            logoUrl = logoUrl,
            isIndividualAthlete = isIndividualAthlete,
            badgeSize = 26.dp,
            athleteBadgeSize = 28.dp,
            showMonogramFallback = false,
            onImageError = onImageError
        )
        Text(
            text = name,
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (score != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when {
                    isLive -> colors.liveRed.copy(alpha = 0.16f)
                    isWinner -> colors.brand.copy(alpha = 0.18f)
                    else -> colors.surface
                }
            ) {
                Text(
                    text = score,
                    color = when {
                        isLive -> colors.liveRed
                        isWinner -> colors.brandStrong
                        else -> colors.textPrimary
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(min = 30.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}
