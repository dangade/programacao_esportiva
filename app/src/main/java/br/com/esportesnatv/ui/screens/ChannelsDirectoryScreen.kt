package br.com.esportesnatv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import br.com.esportesnatv.ui.viewmodel.ChannelSummary
import br.com.esportesnatv.ui.viewmodel.ScheduleUiState

private val defaultTvAbertaCatalog = listOf(
    "Globo", "Band", "SBT", "Record", "TV Cultura", "TV Brasil", "RedeTV!", "XSports"
)

private val defaultYouTubeCatalog = listOf(
    "CazéTV", "Canal GOAT", "Ge TV", "NBB", "BasqueteTV", "Vôlei Brasil",
    "NSports", "SportyNet (YouTube)", "LNF TV", "Metrópoles Esportes", "Esporte na Band", "Desimpedidos"
)

private val defaultTvFechadaCatalog = listOf(
    "SporTV", "SporTV 2", "SporTV 3", "ESPN", "ESPN 2", "ESPN 3", "ESPN 4",
    "BandSports", "Premiere", "Combate", "SportyNet", "TNT"
)

private val defaultStreamingCatalog = listOf(
    "Disney+", "Disney+ Premium", "Prime Video", "Paramount+", "Globoplay", "Max", "Onefootball"
)

@Composable
fun ChannelsDirectoryScreen(
    state: ScheduleUiState,
    onSelectChannel: (String) -> Unit,
    onSetBroadcastTypeEnabled: (BroadcastType, Boolean) -> Unit,
    onToggleTvAbertaChannel: (String) -> Unit,
    onToggleYouTubeChannel: (String) -> Unit,
    onToggleTvFechadaChannel: (String) -> Unit,
    onToggleStreamingChannel: (String, List<String>) -> Unit
) {
    val colors = LocalEsportesColors.current
    val prefs = state.preferences
    val todayByType = state.todayChannels.groupBy { it.type }

    val mergedTvAberta = mergeWithDefaultCatalog(
        today = todayByType[BroadcastType.TV_ABERTA].orEmpty(),
        defaults = defaultTvAbertaCatalog,
        type = BroadcastType.TV_ABERTA
    )
    val mergedYouTube = mergeWithDefaultCatalog(
        today = todayByType[BroadcastType.YOUTUBE].orEmpty(),
        defaults = defaultYouTubeCatalog,
        type = BroadcastType.YOUTUBE
    )
    val mergedTvFechada = mergeWithDefaultCatalog(
        today = todayByType[BroadcastType.TV_FECHADA].orEmpty(),
        defaults = defaultTvFechadaCatalog,
        type = BroadcastType.TV_FECHADA
    )
    val mergedStreaming = mergeWithDefaultCatalog(
        today = todayByType[BroadcastType.STREAMING].orEmpty(),
        defaults = defaultStreamingCatalog,
        type = BroadcastType.STREAMING
    )
    val allStreamingNames = mergedStreaming.map { it.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "Canais e Filtro da Agenda",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Marque quais categorias e canais específicos de TV Aberta, TV Fechada, YouTube e Streaming devem aparecer na Agenda. Toque no nome para filtrar os jogos.",
                    color = colors.textMuted,
                    fontSize = 12.sp
                )
            }
        }

        BroadcastType.entries.forEach { type ->
            val list = when (type) {
                BroadcastType.TV_ABERTA -> mergedTvAberta
                BroadcastType.YOUTUBE -> mergedYouTube
                BroadcastType.TV_FECHADA -> mergedTvFechada
                BroadcastType.STREAMING -> mergedStreaming
            }

            val isTypeEnabled = when (type) {
                BroadcastType.TV_ABERTA -> prefs.enableTvAberta
                BroadcastType.YOUTUBE -> prefs.enableYouTube
                BroadcastType.TV_FECHADA -> prefs.enableTvFechada
                BroadcastType.STREAMING -> prefs.enableStreaming
            }

            val (accent, icon) = when (type) {
                BroadcastType.TV_ABERTA -> colors.tvAbertaBlue to Icons.Rounded.Tv
                BroadcastType.TV_FECHADA -> colors.tvFechadaAmber to Icons.Rounded.LiveTv
                BroadcastType.YOUTUBE -> colors.youtubeRed to Icons.Rounded.PlayArrow
                BroadcastType.STREAMING -> colors.streamingPurple to Icons.Rounded.Public
            }

            item(key = "cat_${type.name}") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isTypeEnabled) accent.copy(alpha = 0.45f) else colors.line
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${type.label} (${list.size})",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isTypeEnabled) {
                                    "Exibindo transmissões na Agenda"
                                } else {
                                    "Oculto da Agenda"
                                },
                                color = if (isTypeEnabled) colors.brandStrong else colors.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = isTypeEnabled,
                            onCheckedChange = { checked -> onSetBroadcastTypeEnabled(type, checked) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onBrand,
                                checkedTrackColor = colors.brand
                            )
                        )
                    }
                }
            }

            items(list, key = { "${type.name}_${it.name}" }) { ch ->
                val isChannelChecked = when (type) {
                    BroadcastType.TV_ABERTA -> prefs.isTvAbertaChannelChecked(ch.name)
                    BroadcastType.YOUTUBE -> prefs.isYouTubeChannelChecked(ch.name)
                    BroadcastType.TV_FECHADA -> prefs.isTvFechadaChannelChecked(ch.name)
                    BroadcastType.STREAMING -> prefs.isStreamingChannelChecked(ch.name)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectChannel(ch.name) },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 6.dp,
                            end = 12.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = isChannelChecked,
                            onCheckedChange = {
                                when (type) {
                                    BroadcastType.TV_ABERTA -> onToggleTvAbertaChannel(ch.name)
                                    BroadcastType.YOUTUBE -> onToggleYouTubeChannel(ch.name)
                                    BroadcastType.TV_FECHADA -> onToggleTvFechadaChannel(ch.name)
                                    BroadcastType.STREAMING -> onToggleStreamingChannel(ch.name, allStreamingNames)
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.brand,
                                checkmarkColor = colors.onBrand
                            )
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.name,
                                color = if (isChannelChecked) colors.textPrimary else colors.textMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (ch.eventCount > 0) {
                                    "${ch.eventCount} evento(s) hoje"
                                } else {
                                    "Sem jogos hoje"
                                },
                                color = colors.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.textMuted
                        )
                    }
                }
            }
        }
    }
}

private fun mergeWithDefaultCatalog(
    today: List<ChannelSummary>,
    defaults: List<String>,
    type: BroadcastType
): List<ChannelSummary> {
    val map = linkedMapOf<String, ChannelSummary>()
    for (ch in today) {
        map[ch.name.trim().lowercase()] = ch
    }
    for (def in defaults) {
        val key = def.trim().lowercase()
        if (key !in map) {
            map[key] = ChannelSummary(
                name = def,
                type = type,
                eventCount = 0,
                sampleYouTubeUrl = null
            )
        }
    }
    return map.values.sortedWith(
        compareByDescending<ChannelSummary> { it.eventCount > 0 }
            .thenByDescending { it.eventCount }
            .thenBy { it.name }
    )
}
