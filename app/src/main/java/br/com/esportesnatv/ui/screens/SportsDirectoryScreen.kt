package br.com.esportesnatv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import br.com.esportesnatv.ui.viewmodel.ScheduleUiState

@Composable
fun SportsDirectoryScreen(
    state: ScheduleUiState,
    onOpenSportSchedule: (SportCategory) -> Unit,
    onToggleSportEnabled: (SportCategory) -> Unit,
    onSetAllSportsEnabled: (Boolean) -> Unit
) {
    val colors = LocalEsportesColors.current
    val prefs = state.preferences
    val countBySport = state.availableSports.toMap()

    val orderedSports = SportCategory.entries.sortedWith(
        compareByDescending<SportCategory> { prefs.isSportEnabled(it) }
            .thenByDescending { countBySport[it] ?: 0 }
            .thenBy { it.ordinal }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Modalidades Esportivas",
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Selecione quais esportes devem aparecer na Agenda ou ative Todos.",
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }

        // Controle mestre: Mostrar Todos os Esportes
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (prefs.allSportsEnabled) colors.brand.copy(alpha = 0.5f) else colors.line
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Todos os esportes",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (prefs.allSportsEnabled) {
                            "Todas as modalidades visíveis na Agenda"
                        } else {
                            "${SportCategory.entries.count { prefs.isSportEnabled(it) }} modalidade(s) selecionada(s)"
                        },
                        color = if (prefs.allSportsEnabled) colors.brandStrong else colors.textMuted,
                        fontSize = 11.5.sp
                    )
                }
                Switch(
                    checked = prefs.allSportsEnabled,
                    onCheckedChange = onSetAllSportsEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onBrand,
                        checkedTrackColor = colors.brand
                    )
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(orderedSports, key = { it.name }) { sport ->
                val count = countBySport[sport] ?: 0
                val isEnabled = prefs.isSportEnabled(sport)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenSportSchedule(sport) },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isEnabled) sport.accentColor.copy(alpha = 0.5f) else colors.line
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(sport.accentColor.copy(alpha = 0.16f))
                            ) {
                                Text(text = sport.emoji, fontSize = 18.sp)
                            }

                            Checkbox(
                                checked = isEnabled,
                                onCheckedChange = { onToggleSportEnabled(sport) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.brand,
                                    checkmarkColor = colors.onBrand
                                ),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = sport.displayName,
                            color = if (isEnabled) colors.textPrimary else colors.textMuted,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (count > 0 && isEnabled) {
                                colors.brand.copy(alpha = 0.14f)
                            } else {
                                colors.surfaceElevated
                            }
                        ) {
                            Text(
                                text = when {
                                    !isEnabled -> "Oculto na Agenda"
                                    count > 0 -> "$count hoje"
                                    else -> "Sem eventos hoje"
                                },
                                color = if (count > 0 && isEnabled) colors.brandStrong else colors.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
