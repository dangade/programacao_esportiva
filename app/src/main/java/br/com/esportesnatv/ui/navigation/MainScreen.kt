package br.com.esportesnatv.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.esportesnatv.ui.components.EventDetailSheet
import br.com.esportesnatv.ui.screens.AlertsAndSettingsScreen
import br.com.esportesnatv.ui.screens.ChannelsDirectoryScreen
import br.com.esportesnatv.ui.screens.LiveAndSocialScreen
import br.com.esportesnatv.ui.screens.ScheduleScreen
import br.com.esportesnatv.ui.screens.SportsDirectoryScreen
import br.com.esportesnatv.ui.theme.LocalEsportesColors
import br.com.esportesnatv.ui.viewmodel.MainViewModel

enum class BottomNavTab(val label: String, val icon: ImageVector) {
    AGENDA("Agenda", Icons.Rounded.CalendarMonth),
    ESPORTES("Esportes", Icons.Rounded.EmojiEvents),
    AO_VIVO("Ao Vivo", Icons.Rounded.PlayCircle),
    ALERTAS("Alertas", Icons.Rounded.NotificationsActive),
    CANAIS("Canais", Icons.Rounded.Tv)
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEsportesColors.current
    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(BottomNavTab.AGENDA) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = colors.surface,
                tonalElevation = 0.dp
            ) {
                BottomNavTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val badgeCount = when (tab) {
                        BottomNavTab.AO_VIVO -> state.liveCountToday
                        BottomNavTab.ALERTAS -> state.alerts.size
                        else -> 0
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            if (badgeCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .then(
                                                    if (badgeCount < 10) {
                                                        Modifier.size(18.dp)
                                                    } else {
                                                        Modifier
                                                            .height(18.dp)
                                                            .widthIn(min = 18.dp)
                                                    }
                                                )
                                                .clip(CircleShape)
                                                .background(
                                                    if (tab == BottomNavTab.AO_VIVO) {
                                                        colors.liveRed
                                                    } else {
                                                        colors.brand
                                                    }
                                                )
                                                .padding(horizontal = if (badgeCount < 10) 0.dp else 4.dp)
                                        ) {
                                            Text(
                                                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                                color = if (tab == BottomNavTab.AO_VIVO) {
                                                    Color.White
                                                } else {
                                                    colors.onBrand
                                                },
                                                fontSize = 10.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                style = TextStyle(
                                                    platformStyle = PlatformTextStyle(
                                                        includeFontPadding = false
                                                    )
                                                )
                                            )
                                        }
                                    }
                                ) {
                                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(imageVector = tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.brandStrong,
                            selectedTextColor = colors.brandStrong,
                            unselectedIconColor = colors.textMuted,
                            unselectedTextColor = colors.textMuted,
                            indicatorColor = colors.brand.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                BottomNavTab.AGENDA -> {
                    ScheduleScreen(
                        state = state,
                        onSelectDateTab = viewModel::selectDateTab,
                        onSelectSport = viewModel::selectSportFilter,
                        onClearChannelFilter = { viewModel.selectChannelFilter(null) },
                        onSelectBroadcastFilter = viewModel::setBroadcastFilterMode,
                        onSetSearchOpen = viewModel::setSearchOpen,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onSetGroupByMode = viewModel::setGroupByMode,
                        onToggleCollapseAll = viewModel::toggleCollapseAll,
                        onToggleGroupCollapsed = viewModel::toggleGroupCollapsed,
                        onToggleGroupPinned = viewModel::toggleGroupPinned,
                        onRefresh = { viewModel.refreshCurrentTab(force = true) },
                        onToggleTheme = viewModel::toggleThemeMode,
                        onEventClick = { viewModel.openEventSheet(it) },
                        onToggleAlert = { event ->
                            ensureNotificationPermission()
                            viewModel.toggleAlert(event)
                        }
                    )
                }

                BottomNavTab.ESPORTES -> {
                    SportsDirectoryScreen(
                        state = state,
                        onOpenSportSchedule = { sport ->
                            viewModel.selectSportFilter(sport)
                            viewModel.selectChannelFilter(null)
                            currentTab = BottomNavTab.AGENDA
                        },
                        onToggleSportEnabled = viewModel::toggleSportEnabled,
                        onSetAllSportsEnabled = viewModel::setAllSportsEnabled
                    )
                }

                BottomNavTab.AO_VIVO -> {
                    LiveAndSocialScreen(
                        state = state,
                        onEventClick = { viewModel.openEventSheet(it) },
                        onToggleAlert = { event ->
                            ensureNotificationPermission()
                            viewModel.toggleAlert(event)
                        },
                        onRefreshSocial = viewModel::loadSocialAgenda
                    )
                }

                BottomNavTab.ALERTAS -> {
                    AlertsAndSettingsScreen(
                        state = state,
                        onCancelAlert = viewModel::cancelAlert,
                        onSelectDefaultLeadMinutes = viewModel::setDefaultLeadMinutes,
                        onSelectBroadcastFilter = viewModel::setBroadcastFilterMode,
                        onRequestNotificationPermissionAndTest = { ensureNotificationPermission() }
                    )
                }

                BottomNavTab.CANAIS -> {
                    ChannelsDirectoryScreen(
                        state = state,
                        onSelectChannel = { channelName ->
                            viewModel.selectChannelFilter(channelName)
                            viewModel.selectSportFilter(null)
                            viewModel.selectDateTab("today")
                            currentTab = BottomNavTab.AGENDA
                        },
                        onSetBroadcastTypeEnabled = viewModel::setBroadcastTypeEnabled,
                        onToggleTvAbertaChannel = viewModel::toggleTvAbertaChannel,
                        onToggleYouTubeChannel = viewModel::toggleYouTubeChannel,
                        onToggleTvFechadaChannel = viewModel::toggleTvFechadaChannel,
                        onToggleStreamingChannel = viewModel::toggleStreamingChannel
                    )
                }
            }
        }
    }

    val sheetEvent = state.selectedEventForSheet
    if (sheetEvent != null) {
        val isAlertScheduled = state.alertEventIds.contains(sheetEvent.id)
        EventDetailSheet(
            event = sheetEvent,
            isAlertScheduled = isAlertScheduled,
            defaultLeadMinutes = state.preferences.defaultLeadMinutes,
            footballDetails = state.selectedEventDetails,
            isLoadingDetails = state.isLoadingEventDetails,
            onDismiss = { viewModel.openEventSheet(null) },
            onScheduleAlert = { lead ->
                ensureNotificationPermission()
                viewModel.toggleAlert(sheetEvent, leadMinutes = lead)
                viewModel.openEventSheet(null)
            },
            onCancelAlert = {
                viewModel.cancelAlert(sheetEvent.id)
                viewModel.openEventSheet(null)
            }
        )
    }
}
