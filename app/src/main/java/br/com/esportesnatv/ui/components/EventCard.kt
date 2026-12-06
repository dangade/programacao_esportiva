package br.com.esportesnatv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.data.remote.AthletePhotoDataSource
import br.com.esportesnatv.domain.model.BrazilianClubFlags
import br.com.esportesnatv.domain.model.EventStatus
import br.com.esportesnatv.domain.model.NationalTeamFlags
import br.com.esportesnatv.domain.model.SportEvent
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import coil.compose.AsyncImage
import kotlin.math.abs

@Composable
fun EventCard(
    event: SportEvent,
    nowMillis: Long,
    isAlertScheduled: Boolean,
    showSportBadge: Boolean,
    onCardClick: () -> Unit,
    onToggleAlert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEsportesColors.current
    val status = event.eventStatus(nowMillis)
    val showScores = event.hasScore() && (status == EventStatus.FINISHED || status == EventStatus.LIVE)

    val homeNum = event.homeScore?.toIntOrNull()
    val awayNum = event.awayScore?.toIntOrNull()
    val homeWon = status == EventStatus.FINISHED && homeNum != null && awayNum != null && homeNum > awayNum
    val awayWon = status == EventStatus.FINISHED && homeNum != null && awayNum != null && awayNum > homeNum

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (status == EventStatus.LIVE) {
                colors.brand.copy(alpha = 0.45f)
            } else {
                colors.line
            }
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (showSportBadge) {
                    Text(
                        text = "${event.sport.emoji} ${event.sportDisplayName()}",
                        color = event.sport.accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "•",
                        color = colors.textMuted,
                        fontSize = 10.5.sp
                    )
                }
                Text(
                    text = event.competition,
                    color = colors.textMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(48.dp)
                ) {
                    when (status) {
                        EventStatus.LIVE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(colors.liveRed)
                                )
                                Text(
                                    text = event.matchStatusText?.take(6)?.ifBlank { "VIVO" } ?: "VIVO",
                                    color = colors.liveRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = event.timeDisplay,
                                color = colors.textMuted,
                                fontSize = 10.sp
                            )
                        }
                        EventStatus.UPCOMING -> {
                            Text(
                                text = event.timeDisplay,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        EventStatus.FINISHED -> {
                            Text(
                                text = "FIM",
                                color = if (showScores) colors.brandStrong else colors.textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = event.timeDisplay,
                                color = colors.textMuted.copy(alpha = 0.75f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val isIndividual = AthletePhotoDataSource.isIndividualSport(event.sport)
                    if (event.isMatchup()) {
                        TeamRow(
                            teamName = event.homeTeam.orEmpty(),
                            logoUrl = event.homeLogoUrl,
                            score = if (showScores) event.homeScore else null,
                            isWinner = homeWon,
                            isLive = status == EventStatus.LIVE,
                            isIndividualAthlete = isIndividual
                        )
                        TeamRow(
                            teamName = event.awayTeam.orEmpty(),
                            logoUrl = event.awayLogoUrl,
                            score = if (showScores) event.awayScore else null,
                            isWinner = awayWon,
                            isLive = status == EventStatus.LIVE,
                            isIndividualAthlete = isIndividual
                        )
                    } else {
                        Text(
                            text = event.title,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleAlert,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isAlertScheduled) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Outlined.Notifications
                        },
                        contentDescription = if (isAlertScheduled) {
                            "Remover notificação"
                        } else {
                            "Ativar notificação"
                        },
                        tint = if (isAlertScheduled) colors.brand else colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            ChannelBadgeRow(channels = event.channels)
        }
    }
}

@Composable
private fun TeamRow(
    teamName: String,
    logoUrl: String?,
    score: String?,
    isWinner: Boolean,
    isLive: Boolean,
    isIndividualAthlete: Boolean = false
) {
    val colors = LocalEsportesColors.current
    val flagEmoji = remember(teamName, isIndividualAthlete) {
        if (isIndividualAthlete) null else NationalTeamFlags.flagFor(teamName)
    }
    val effectiveLogoUrl = logoUrl ?: remember(teamName, isIndividualAthlete) {
        if (isIndividualAthlete) null else BrazilianClubFlags.logoUrlFor(teamName)
    }
    var imageFailed by remember(effectiveLogoUrl) { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TeamBadge(
            teamName = teamName,
            flagEmoji = flagEmoji,
            logoUrl = if (imageFailed) null else effectiveLogoUrl,
            isIndividualAthlete = isIndividualAthlete,
            onImageError = { imageFailed = true }
        )

        Text(
            text = teamName,
            color = if (isWinner) colors.textPrimary else colors.textPrimary.copy(alpha = 0.92f),
            fontSize = 13.sp,
            fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (score != null) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = when {
                    isLive -> colors.liveRed.copy(alpha = 0.16f)
                    isWinner -> colors.brand.copy(alpha = 0.18f)
                    else -> colors.surfaceElevated
                }
            ) {
                Text(
                    text = score,
                    color = when {
                        isLive -> colors.liveRed
                        isWinner -> colors.brandStrong
                        else -> colors.textPrimary
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(min = 24.dp)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
internal fun TeamBadge(
    teamName: String,
    flagEmoji: String?,
    logoUrl: String?,
    isIndividualAthlete: Boolean = false,
    badgeSize: Dp = 20.dp,
    athleteBadgeSize: Dp = 22.dp,
    showMonogramFallback: Boolean = true,
    onImageError: () -> Unit
) {
    val colors = LocalEsportesColors.current

    if (flagEmoji != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
        ) {
            Text(
                text = flagEmoji,
                fontSize = (badgeSize.value * 0.6f).sp
            )
        }
        return
    }

    if (!logoUrl.isNullOrBlank()) {
        if (isIndividualAthlete) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(athleteBadgeSize)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
            ) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = teamName,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    onError = { onImageError() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(badgeSize)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.92f))
                    .padding(1.5.dp)
            ) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = teamName,
                    contentScale = ContentScale.Fit,
                    onError = { onImageError() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    if (!showMonogramFallback) return

    val initials = teamName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "•" }

    val badgeColor = teamMonogramColor(teamName)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(badgeColor.copy(alpha = 0.22f))
    ) {
        Text(
            text = initials,
            color = badgeColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun teamMonogramColor(name: String): Color {
    val palette = listOf(
        Color(0xFF4ADE80),
        Color(0xFF38BDF8),
        Color(0xFFFBBF24),
        Color(0xFFF87171),
        Color(0xFFA78BFA),
        Color(0xFFFB923C),
        Color(0xFF2DD4BF)
    )
    return palette[abs(name.hashCode()) % palette.size]
}
