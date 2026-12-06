package br.com.esportesnatv.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.R
import br.com.esportesnatv.data.local.BroadcastFilterMode
import br.com.esportesnatv.domain.model.EventStatus
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlin.math.abs
import br.com.esportesnatv.ui.components.EventCard
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import br.com.esportesnatv.ui.viewmodel.DateTabKind
import br.com.esportesnatv.ui.viewmodel.DateTabOption
import br.com.esportesnatv.ui.viewmodel.EventGroup
import br.com.esportesnatv.ui.viewmodel.GroupByMode
import br.com.esportesnatv.ui.viewmodel.ScheduleUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onSelectDateTab: (String) -> Unit,
    onSelectSport: (SportCategory?) -> Unit,
    onClearChannelFilter: () -> Unit,
    onSelectBroadcastFilter: (BroadcastFilterMode) -> Unit,
    onSetSearchOpen: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSetGroupByMode: (GroupByMode) -> Unit,
    onToggleCollapseAll: () -> Unit,
    onToggleGroupCollapsed: (String) -> Unit,
    onToggleGroupPinned: (EventGroup) -> Unit,
    onRefresh: () -> Unit,
    onToggleTheme: () -> Unit,
    onEventClick: (SportEvent) -> Unit,
    onToggleAlert: (SportEvent) -> Unit
) {
    val colors = LocalEsportesColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Header compacto
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Esportes na TV",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.38f)
                    )
                }
                Column {
                    Text(
                        text = "Esportes na TV",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${state.totalEventsForDay} transmissões no guia",
                        color = colors.textMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSetSearchOpen(!state.isSearchOpen) }) {
                    Icon(
                        imageVector = if (state.isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Buscar",
                        tint = colors.textPrimary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar programação",
                        tint = colors.textPrimary
                    )
                }
                IconButton(onClick = onToggleTheme) {
                    Icon(
                        imageVector = if (colors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Alternar tema",
                        tint = colors.textPrimary
                    )
                }
            }
        }

        // Busca inline expansível
        AnimatedVisibility(visible = state.isSearchOpen) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Buscar time, esporte, campeonato ou canal...",
                        fontSize = 13.sp,
                        color = colors.textMuted
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textMuted)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar", tint = colors.textMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.brand,
                    unfocusedBorderColor = colors.line
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
            )
        }

        // Banner discreto se estiver usando dados de exemplo offline
        if (state.isUsingOfflineSeed) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
                    .clickable(onClick = onRefresh),
                shape = RoundedCornerShape(10.dp),
                color = colors.tvFechadaAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.tvFechadaAmber.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = colors.tvFechadaAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Programação offline de exemplo • Toque para atualizar",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Painel de Datas + Ordenação + Filtros
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column {
                // Abas de data: AGORA | ONTEM | HOJE | AMANHÃ + próximos dias
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.dateTabs, key = { it.id }) { tab ->
                        DateTabPill(
                            tab = tab,
                            liveCount = state.liveCountToday,
                            isSelected = tab.id == state.selectedDateTabId,
                            onClick = { onSelectDateTab(tab.id) }
                        )
                    }
                }

                HorizontalDivider(color = colors.line)

                // Linha 1 de ferramentas: Seletor destacado de Ordenação (Por Horário vs Esporte/Liga)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = colors.surfaceElevated,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            SortModeButton(
                                label = "Por Horário",
                                icon = Icons.Rounded.AccessTime,
                                selected = state.groupByMode == GroupByMode.TIME,
                                onClick = { onSetGroupByMode(GroupByMode.TIME) },
                                modifier = Modifier.weight(1f)
                            )
                            SortModeButton(
                                label = "Esporte / Liga",
                                icon = Icons.Rounded.EmojiEvents,
                                selected = state.groupByMode == GroupByMode.SPORT_AND_COMPETITION,
                                onClick = { onSetGroupByMode(GroupByMode.SPORT_AND_COMPETITION) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (state.groupByMode == GroupByMode.SPORT_AND_COMPETITION) {
                        IconButton(
                            onClick = onToggleCollapseAll,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (state.allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                                contentDescription = "Recolher ou expandir tudo",
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // Chip de filtro de canal ativo (se veio da aba Canais)
        if (state.selectedChannelFilter != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.brand.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.brand.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable(onClick = onClearChannelFilter)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Canal: ${state.selectedChannelFilter}",
                            color = colors.brandStrong,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remover filtro de canal",
                            tint = colors.brandStrong,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Chips horizontais de modalidades esportivas
        if (state.availableSports.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    SportFilterChip(
                        label = "Todos (${state.totalEventsForDay})",
                        selected = state.selectedSport == null,
                        accentColor = colors.brand,
                        onClick = { onSelectSport(null) }
                    )
                }
                items(state.availableSports, key = { it.first.name }) { (sport, count) ->
                    SportFilterChip(
                        label = "${sport.emoji} ${sport.displayName} ($count)",
                        selected = state.selectedSport == sport,
                        accentColor = sport.accentColor,
                        onClick = {
                            onSelectSport(if (state.selectedSport == sport) null else sport)
                        }
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Lista principal com Pull-to-Refresh
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            val isEmpty = if (state.groupByMode == GroupByMode.TIME) {
                state.chronologicalEvents.isEmpty()
            } else {
                state.groups.isEmpty()
            }

            if (isEmpty && !state.isLoading) {
                EmptyScheduleState(
                    hasFilter = state.selectedSport != null ||
                        state.selectedChannelFilter != null ||
                        state.searchQuery.isNotBlank() ||
                        state.selectedDateTabId == "live",
                    onClearFilters = {
                        onSelectSport(null)
                        onClearChannelFilter()
                        onSearchQueryChange("")
                        if (state.selectedDateTabId == "live") onSelectDateTab("today")
                    }
                )
            } else if (state.groupByMode == GroupByMode.TIME) {
                val chronoListState = rememberLazyListState()
                LaunchedEffect(
                    state.selectedDateTabId,
                    state.groupByMode,
                    state.selectedSport,
                    state.selectedChannelFilter,
                    state.chronologicalEvents.size
                ) {
                    if (state.selectedDateTabId == "today" && state.chronologicalEvents.isNotEmpty()) {
                        val now = state.nowMillis
                        val firstNotFinished = state.chronologicalEvents.indexOfFirst {
                            it.eventStatus(now) != EventStatus.FINISHED
                        }
                        val targetIdx = if (firstNotFinished >= 0) {
                            firstNotFinished
                        } else {
                            state.chronologicalEvents.indices.minByOrNull { idx ->
                                abs(state.chronologicalEvents[idx].startEpochMillis - now)
                            } ?: 0
                        }
                        chronoListState.scrollToItem(targetIdx)
                    }
                }

                // Ordenação cronológica pura com TODOS os esportes misturados por horário
                LazyColumn(
                    state = chronoListState,
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = 2.dp,
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = state.chronologicalEvents,
                        key = { "chrono_${it.id}" }
                    ) { event ->
                        EventCard(
                            event = event,
                            nowMillis = state.nowMillis,
                            isAlertScheduled = state.alertEventIds.contains(event.id),
                            showSportBadge = true,
                            onCardClick = { onEventClick(event) },
                            onToggleAlert = { onToggleAlert(event) }
                        )
                    }
                }
            } else {
                // Agrupado por Esporte / Liga com Pin e Recolher/Expandir
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    state.groups.forEach { group ->
                        val isCollapsed = state.collapsedGroups.contains(group.key)
                        item(key = "hdr_${group.key}") {
                            GroupHeaderRow(
                                group = group,
                                isCollapsed = isCollapsed,
                                onToggleCollapse = { onToggleGroupCollapsed(group.key) },
                                onTogglePin = { onToggleGroupPinned(group) }
                            )
                        }
                        if (!isCollapsed) {
                            items(
                                items = group.events,
                                key = { "${group.key}_${it.id}" }
                            ) { event ->
                                EventCard(
                                    event = event,
                                    nowMillis = state.nowMillis,
                                    isAlertScheduled = state.alertEventIds.contains(event.id),
                                    showSportBadge = state.selectedSport == null,
                                    onCardClick = { onEventClick(event) },
                                    onToggleAlert = { onToggleAlert(event) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEsportesColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(7.dp),
        color = if (selected) colors.surface else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, colors.brand.copy(alpha = 0.55f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.brandStrong else colors.textMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.size(5.dp))
            Text(
                text = label,
                color = if (selected) colors.brandStrong else colors.textMuted,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DateTabPill(
    tab: DateTabOption,
    liveCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalEsportesColors.current
    val bg = if (isSelected) colors.brand.copy(alpha = 0.18f) else colors.surfaceElevated.copy(alpha = 0.55f)
    val borderColor = if (isSelected) colors.brand else Color.Transparent

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (tab.kind == DateTabKind.LIVE_NOW) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.liveRed)
                    )
                }
                Text(
                    text = tab.label,
                    color = if (isSelected) colors.brandStrong else colors.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = if (tab.kind == DateTabKind.LIVE_NOW) "$liveCount" else tab.subLabel,
                color = if (isSelected) colors.textPrimary else colors.textPrimary.copy(alpha = 0.85f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ToolChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val colors = LocalEsportesColors.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) colors.brand.copy(alpha = 0.18f) else colors.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) colors.brand.copy(alpha = 0.5f) else Color.Transparent)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.brandStrong else colors.textMuted,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                color = if (selected) colors.brandStrong else colors.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BroadcastModeDropdownChip(
    current: BroadcastFilterMode,
    onSelect: (BroadcastFilterMode) -> Unit
) {
    val colors = LocalEsportesColors.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(8.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = current.label,
                    color = colors.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface
        ) {
            BroadcastFilterMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = mode.label,
                            color = if (mode == current) colors.brandStrong else colors.textPrimary,
                            fontWeight = if (mode == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(mode)
                    }
                )
            }
        }
    }
}

@Composable
private fun SportFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalEsportesColors.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) accentColor.copy(alpha = 0.22f) else colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else colors.line
        )
    ) {
        Text(
            text = label,
            color = if (selected) colors.textPrimary else colors.textMuted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GroupHeaderRow(
    group: EventGroup,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onTogglePin: () -> Unit
) {
    val colors = LocalEsportesColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp)
            .clickable(onClick = onToggleCollapse),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    (group.sport?.accentColor ?: colors.brand).copy(alpha = 0.16f)
                )
        ) {
            Text(
                text = group.sport?.emoji ?: "⏰",
                fontSize = 16.sp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${group.subtitle} • ${group.events.size} evento(s)",
                color = colors.textMuted,
                fontSize = 11.5.sp
            )
        }

        if (group.liveCount > 0) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.brand.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "${group.liveCount} ao vivo",
                    color = colors.brandStrong,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (group.sport != null) {
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Fixar no topo",
                    tint = if (group.isPinned) colors.brand else colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Icon(
            imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
            contentDescription = "Recolher grupo",
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EmptyScheduleState(
    hasFilter: Boolean,
    onClearFilters: () -> Unit
) {
    val colors = LocalEsportesColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "📺", fontSize = 38.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (hasFilter) {
                "Nenhum evento encontrado com os filtros atuais"
            } else {
                "Nenhuma transmissão carregada para esta data"
            },
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasFilter) {
                "Toque abaixo para limpar os filtros e ver toda a programação."
            } else {
                "Puxe para baixo para atualizar a programação."
            },
            color = colors.textMuted,
            fontSize = 13.sp
        )
        if (hasFilter) {
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClearFilters),
                shape = RoundedCornerShape(10.dp),
                color = colors.brand
            ) {
                Text(
                    text = "Limpar filtros",
                    color = colors.onBrand,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }
}
