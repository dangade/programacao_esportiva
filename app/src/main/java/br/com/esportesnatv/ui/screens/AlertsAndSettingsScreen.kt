package br.com.esportesnatv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.data.local.BroadcastFilterMode
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.notifications.NotificationHelper
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import br.com.esportesnatv.ui.viewmodel.ScheduleUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsAndSettingsScreen(
    state: ScheduleUiState,
    onCancelAlert: (String) -> Unit,
    onRemoveFavorite: (String, String) -> Unit,
    onSelectDefaultLeadMinutes: (Int) -> Unit,
    onSelectBroadcastFilter: (BroadcastFilterMode) -> Unit,
    onRequestNotificationPermissionAndTest: () -> Unit
) {
    val colors = LocalEsportesColors.current
    val context = LocalContext.current
    val leadOptions = listOf(0, 5, 10, 15, 30, 60)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alertas e Preferências",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Cada notificação informa a atração esportiva e o canal da transmissão.",
                        color = colors.textMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Card de configurações rápidas
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Antecedência padrão do lembrete",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        leadOptions.forEach { mins ->
                            val selected = state.preferences.defaultLeadMinutes == mins
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDefaultLeadMinutes(mins) },
                                label = {
                                    Text(
                                        text = if (mins == 0) "Na hora" else "$mins min",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.brand.copy(alpha = 0.2f),
                                    selectedLabelColor = colors.brandStrong
                                )
                            )
                        }
                    }

                    Text(
                        text = "Filtro de transmissões brasileiras",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BroadcastFilterMode.entries.forEach { mode ->
                            val selected = state.preferences.broadcastFilterMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectBroadcastFilter(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.brand.copy(alpha = 0.2f),
                                    selectedLabelColor = colors.brandStrong
                                )
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onRequestNotificationPermissionAndTest()
                            NotificationHelper.sendTestNotification(context)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brand,
                            contentColor = colors.onBrand
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "Testar Notificação Agora",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Alertas Agendados
        item {
            Text(
                text = "Notificações Agendadas (${state.alerts.size})",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (state.alerts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Você ainda não ativou nenhum alerta. Toque no 🔔 em qualquer jogo, corrida ou luta para ser avisado onde assistir.",
                        color = colors.textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.alerts, key = { it.eventId }) { alert ->
                val sport = SportCategory.fromKey(alert.sportName)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = sport.emoji, fontSize = 22.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alert.title,
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${alert.dateIso} • ${alert.timeDisplay} (${alert.leadMinutes} min antes)",
                                color = colors.textMuted,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = "📺 Onde assistir: ${alert.channelsSummary}",
                                color = colors.brandStrong,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = { onCancelAlert(alert.eventId) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remover alerta",
                                tint = colors.liveRed
                            )
                        }
                    }
                }
            }
        }

        // Favoritos seguidos
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Esportes e Competições Seguidos (${state.favorites.size})",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (state.favorites.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhum favorito salvo. Use a aba Esportes para seguir modalidades e filtrar rapidamente.",
                        color = colors.textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.favorites, key = { it.key }) { fav ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = fav.displayName,
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onRemoveFavorite(fav.key, fav.displayName) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remover",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
