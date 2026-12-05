package br.com.esportesnatv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.data.repository.ScheduleRepository
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import br.com.esportesnatv.ui.viewmodel.ScheduleUiState

@Composable
fun SportsDirectoryScreen(
    state: ScheduleUiState,
    onOpenSportSchedule: (SportCategory) -> Unit,
    onToggleFollowSport: (SportCategory) -> Unit
) {
    val colors = LocalEsportesColors.current
    val countBySport = state.availableSports.toMap()
    val favKeys = state.favorites.map { it.key }.toSet()

    val orderedSports = SportCategory.entries.sortedWith(
        compareByDescending<SportCategory> { countBySport[it] ?: 0 }
            .thenByDescending { favKeys.contains(ScheduleRepository.sportFavoriteKey(it)) }
            .thenBy { it.ordinal }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "Modalidades Esportivas",
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Toque em um esporte para filtrar a agenda ou marque ⭐ para seguir e receber alertas.",
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(orderedSports, key = { it.name }) { sport ->
                val count = countBySport[sport] ?: 0
                val isFollowing = favKeys.contains(ScheduleRepository.sportFavoriteKey(sport))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSportSchedule(sport) },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isFollowing) sport.accentColor.copy(alpha = 0.6f) else colors.line
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(sport.accentColor.copy(alpha = 0.16f))
                            ) {
                                Text(text = sport.emoji, fontSize = 20.sp)
                            }

                            IconButton(
                                onClick = { onToggleFollowSport(sport) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFollowing) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Seguir ${sport.displayName}",
                                    tint = if (isFollowing) colors.accentLime else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = sport.displayName,
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (count > 0) {
                                colors.brand.copy(alpha = 0.14f)
                            } else {
                                colors.surfaceElevated
                            }
                        ) {
                            Text(
                                text = if (count > 0) "$count hoje" else "Sem eventos hoje",
                                color = if (count > 0) colors.brandStrong else colors.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
