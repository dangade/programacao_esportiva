package br.com.esportesnatv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.esportesnatv.EsportesNaTvApp
import br.com.esportesnatv.data.local.BroadcastFilterMode
import br.com.esportesnatv.data.local.FavoriteItemEntity
import br.com.esportesnatv.data.local.FavoriteType
import br.com.esportesnatv.data.local.ScheduledAlertEntity
import br.com.esportesnatv.data.local.ThemeMode
import br.com.esportesnatv.data.local.UserPreferences
import br.com.esportesnatv.data.repository.ScheduleRepository
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.EventStatus
import br.com.esportesnatv.domain.model.SocialAgendaPost
import br.com.esportesnatv.domain.model.SportCategory
import br.com.esportesnatv.domain.model.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class DateTabKind {
    LIVE_NOW,
    DAY
}

data class DateTabOption(
    val id: String,
    val label: String,
    val subLabel: String,
    val dateIso: String,
    val kind: DateTabKind
)

enum class GroupByMode {
    TIME,
    SPORT_AND_COMPETITION
}

data class EventGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val sport: SportCategory?,
    val liveCount: Int,
    val isPinned: Boolean,
    val events: List<SportEvent>
)

data class ChannelSummary(
    val name: String,
    val type: BroadcastType,
    val eventCount: Int,
    val sampleYouTubeUrl: String?
)

data class ScheduleUiState(
    val dateTabs: List<DateTabOption> = emptyList(),
    val selectedDateTabId: String = "today",
    val selectedSport: SportCategory? = null,
    val onlyFollowing: Boolean = false,
    val selectedChannelFilter: String? = null,
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false,
    val groupByMode: GroupByMode = GroupByMode.TIME,
    val collapsedGroups: Set<String> = emptySet(),
    val allCollapsed: Boolean = false,
    val isLoading: Boolean = false,
    val isUsingOfflineSeed: Boolean = false,
    val errorMessage: String? = null,
    val liveCountToday: Int = 0,
    val totalEventsForDay: Int = 0,
    val availableSports: List<Pair<SportCategory, Int>> = emptyList(),
    val chronologicalEvents: List<SportEvent> = emptyList(),
    val groups: List<EventGroup> = emptyList(),
    val liveEvents: List<SportEvent> = emptyList(),
    val youtubeLiveEvents: List<SportEvent> = emptyList(),
    val todayChannels: List<ChannelSummary> = emptyList(),
    val alertEventIds: Set<String> = emptySet(),
    val alerts: List<ScheduledAlertEntity> = emptyList(),
    val favorites: List<FavoriteItemEntity> = emptyList(),
    val pinnedGroups: Set<String> = emptySet(),
    val preferences: UserPreferences = UserPreferences(),
    val socialPosts: List<SocialAgendaPost> = emptyList(),
    val isLoadingSocial: Boolean = false,
    val socialError: String? = null,
    val selectedEventForSheet: SportEvent? = null,
    val nowMillis: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as EsportesNaTvApp
    private val repo = app.container.scheduleRepository
    private val prefsRepo = app.container.preferencesRepository

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val brShortFormatter = DateTimeFormatter.ofPattern("dd/MM")

    private val dateTabs: List<DateTabOption> = buildDateTabs()
    private val todayIso: String = dateTabs.first { it.id == "today" }.dateIso

    private val selectedTabId = MutableStateFlow("today")
    private val selectedSport = MutableStateFlow<SportCategory?>(null)
    private val onlyFollowing = MutableStateFlow(false)
    private val selectedChannelFilter = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isSearchOpen = MutableStateFlow(false)
    private val collapsedGroups = MutableStateFlow<Set<String>>(emptySet())
    private val isLoading = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val socialPosts = MutableStateFlow<List<SocialAgendaPost>>(emptyList())
    private val isLoadingSocial = MutableStateFlow(false)
    private val socialError = MutableStateFlow<String?>(null)
    private val selectedEventForSheet = MutableStateFlow<SportEvent?>(null)

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    private val selectedDateEventsFlow = selectedTabId.flatMapLatest { tabId ->
        val tab = dateTabs.firstOrNull { it.id == tabId } ?: dateTabs.first { it.id == "today" }
        repo.observeEventsForDate(tab.dateIso)
    }

    private val todayEventsFlow = repo.observeEventsForDate(todayIso)

    private val filterBundle = combine(
        selectedTabId,
        selectedSport,
        onlyFollowing,
        selectedChannelFilter,
        searchQuery
    ) { tabId, sport, following, channel, query ->
        FilterParams(tabId, sport, following, channel, query)
    }

    private val viewOptionsBundle = combine(
        isSearchOpen,
        collapsedGroups,
        isLoading,
        errorMessage
    ) { searchOpen, collapsed, loading, error ->
        ViewOptionsParams(searchOpen, collapsed, loading, error)
    }

    private val socialBundle = combine(
        socialPosts,
        isLoadingSocial,
        socialError,
        selectedEventForSheet,
        tickerFlow
    ) { posts, loadingSocial, sError, sheetEvent, now ->
        SocialAndClockParams(posts, loadingSocial, sError, sheetEvent, now)
    }

    private val persistenceBundle = combine(
        repo.observeAlerts(),
        repo.observeFavorites(),
        repo.observePinnedGroups(),
        prefsRepo.preferencesFlow
    ) { alerts, favorites, pinned, prefs ->
        PersistenceParams(alerts, favorites, pinned, prefs)
    }

    val uiState: StateFlow<ScheduleUiState> = combine(
        selectedDateEventsFlow,
        todayEventsFlow,
        filterBundle,
        viewOptionsBundle,
        combine(persistenceBundle, socialBundle) { p, s -> p to s }
    ) { dayEvents, todayEvents, filters, viewOpts, (persist, social) ->
        buildUiState(
            dayEvents = dayEvents,
            todayEvents = todayEvents,
            filters = filters,
            viewOpts = viewOpts,
            persist = persist,
            social = social
        )
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScheduleUiState(dateTabs = dateTabs)
    )

    init {
        refreshCurrentTab(force = true)
        loadSocialAgenda()
    }

    private fun buildDateTabs(): List<DateTabOption> {
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)

        val tabs = mutableListOf(
            DateTabOption(
                id = "live",
                label = "AGORA",
                subLabel = "Ao vivo",
                dateIso = today.format(isoFormatter),
                kind = DateTabKind.LIVE_NOW
            ),
            DateTabOption(
                id = "yesterday",
                label = "ONTEM",
                subLabel = yesterday.format(brShortFormatter),
                dateIso = yesterday.format(isoFormatter),
                kind = DateTabKind.DAY
            ),
            DateTabOption(
                id = "today",
                label = "HOJE",
                subLabel = today.format(brShortFormatter),
                dateIso = today.format(isoFormatter),
                kind = DateTabKind.DAY
            ),
            DateTabOption(
                id = "tomorrow",
                label = "AMANHÃ",
                subLabel = tomorrow.format(brShortFormatter),
                dateIso = tomorrow.format(isoFormatter),
                kind = DateTabKind.DAY
            )
        )

        for (offset in 2L..5L) {
            val d = today.plusDays(offset)
            val dow = when (d.dayOfWeek.value) {
                1 -> "SEG"
                2 -> "TER"
                3 -> "QUA"
                4 -> "QUI"
                5 -> "SEX"
                6 -> "SÁB"
                else -> "DOM"
            }
            tabs.add(
                DateTabOption(
                    id = "plus_$offset",
                    label = dow,
                    subLabel = d.format(brShortFormatter),
                    dateIso = d.format(isoFormatter),
                    kind = DateTabKind.DAY
                )
            )
        }
        return tabs
    }

    private fun buildUiState(
        dayEvents: List<SportEvent>,
        todayEvents: List<SportEvent>,
        filters: FilterParams,
        viewOpts: ViewOptionsParams,
        persist: PersistenceParams,
        social: SocialAndClockParams
    ): ScheduleUiState {
        val now = social.nowMillis
        val prefs = persist.preferences
        val tab = dateTabs.firstOrNull { it.id == filters.tabId } ?: dateTabs.first { it.id == "today" }
        val activeGroupMode = if (prefs.sortByTime) GroupByMode.TIME else GroupByMode.SPORT_AND_COMPETITION

        val channelModeFiltered = dayEvents.filter { event ->
            matchesBroadcastFilter(event, prefs)
        }

        // Prioriza os esportes mais buscados nos chips (Futebol, Motor/F1, Vôlei, Basquete, Lutas, Tênis)
        val priorityOrder = listOf(
            SportCategory.FUTEBOL,
            SportCategory.MOTOR,
            SportCategory.VOLEI,
            SportCategory.BASQUETE,
            SportCategory.LUTAS,
            SportCategory.TENIS
        )
        val sportCounts = channelModeFiltered
            .groupingBy { it.sport }
            .eachCount()
            .entries
            .sortedWith(
                compareBy<Map.Entry<SportCategory, Int>> { entry ->
                    val idx = priorityOrder.indexOf(entry.key)
                    if (idx >= 0) idx else 100
                }.thenByDescending { it.value }.thenBy { it.key.ordinal }
            )
            .map { it.key to it.value }

        val favKeys = persist.favorites.map { it.key }.toSet()
        val favDisplayLower = persist.favorites.map { it.displayName.lowercase() }

        val finalEvents = channelModeFiltered.filter { event ->
            val matchesLive = if (tab.kind == DateTabKind.LIVE_NOW) {
                event.eventStatus(now) == EventStatus.LIVE
            } else {
                true
            }
            val matchesSport = filters.sport == null || event.sport == filters.sport
            val matchesFollowing = if (!filters.onlyFollowing) {
                true
            } else {
                favKeys.contains(ScheduleRepository.sportFavoriteKey(event.sport)) ||
                    favKeys.contains(ScheduleRepository.competitionFavoriteKey(event.competition)) ||
                    favDisplayLower.any { fav ->
                        event.title.contains(fav, ignoreCase = true) ||
                            event.channels.any { ch -> ch.name.equals(fav, ignoreCase = true) }
                    }
            }
            val matchesChannel = filters.channelFilter == null ||
                event.channels.any { it.name.equals(filters.channelFilter, ignoreCase = true) }
            val q = filters.query.trim()
            val matchesQuery = q.isEmpty() ||
                event.title.contains(q, ignoreCase = true) ||
                event.competition.contains(q, ignoreCase = true) ||
                event.sport.displayName.contains(q, ignoreCase = true) ||
                event.channels.any { it.name.contains(q, ignoreCase = true) }

            matchesLive && matchesSport && matchesFollowing && matchesChannel && matchesQuery
        }

        // Lista cronológica unificada com todos os esportes ordenados estritamente por horário
        val chronologicalEvents = finalEvents.sortedWith(
            compareBy<SportEvent> { it.startEpochMillis }
                .thenBy { it.sport.ordinal }
                .thenBy { it.competition }
        )

        val groups = buildEventGroups(
            events = finalEvents,
            pinnedGroups = persist.pinnedGroups,
            nowMillis = now
        )

        val todayFiltered = todayEvents.filter { matchesBroadcastFilter(it, prefs) }
        val liveToday = todayFiltered.filter { it.eventStatus(now) == EventStatus.LIVE }
        val youtubeToday = todayFiltered.filter { ev -> ev.channels.any { it.isYouTube } }
            .sortedBy { it.startEpochMillis }

        val channelMap = linkedMapOf<String, ChannelSummary>()
        for (ev in todayEvents) {
            for (ch in ev.channels) {
                val key = ch.name.trim()
                val existing = channelMap[key]
                if (existing == null) {
                    channelMap[key] = ChannelSummary(
                        name = key,
                        type = ch.type,
                        eventCount = 1,
                        sampleYouTubeUrl = ch.url
                    )
                } else {
                    channelMap[key] = existing.copy(
                        eventCount = existing.eventCount + 1,
                        sampleYouTubeUrl = existing.sampleYouTubeUrl ?: ch.url
                    )
                }
            }
        }
        val sortedChannels = channelMap.values.sortedWith(
            compareBy<ChannelSummary> { it.type.ordinal }.thenByDescending { it.eventCount }.thenBy { it.name }
        )

        val allGroupKeys = groups.map { it.key }.toSet()
        val allCollapsed = allGroupKeys.isNotEmpty() && allGroupKeys.all { viewOpts.collapsedGroups.contains(it) }

        return ScheduleUiState(
            dateTabs = dateTabs,
            selectedDateTabId = filters.tabId,
            selectedSport = filters.sport,
            onlyFollowing = filters.onlyFollowing,
            selectedChannelFilter = filters.channelFilter,
            searchQuery = filters.query,
            isSearchOpen = viewOpts.isSearchOpen,
            groupByMode = activeGroupMode,
            collapsedGroups = viewOpts.collapsedGroups,
            allCollapsed = allCollapsed,
            isLoading = viewOpts.isLoading,
            isUsingOfflineSeed = dayEvents.isNotEmpty() && dayEvents.all { it.source == "offline_seed" },
            errorMessage = viewOpts.errorMessage,
            liveCountToday = liveToday.size,
            totalEventsForDay = channelModeFiltered.size,
            availableSports = sportCounts,
            chronologicalEvents = chronologicalEvents,
            groups = groups,
            liveEvents = liveToday,
            youtubeLiveEvents = youtubeToday,
            todayChannels = sortedChannels,
            alertEventIds = persist.alerts.map { it.eventId }.toSet(),
            alerts = persist.alerts,
            favorites = persist.favorites,
            pinnedGroups = persist.pinnedGroups,
            preferences = prefs,
            socialPosts = social.posts,
            isLoadingSocial = social.isLoadingSocial,
            socialError = social.socialError,
            selectedEventForSheet = social.sheetEvent,
            nowMillis = now
        )
    }

    private fun matchesBroadcastFilter(event: SportEvent, prefs: UserPreferences): Boolean {
        if (event.channels.isEmpty()) {
            return prefs.broadcastFilterMode == BroadcastFilterMode.ALL_INCLUDING_STREAMING
        }
        return when (prefs.broadcastFilterMode) {
            BroadcastFilterMode.CUSTOM_CHANNELS -> event.channels.any { prefs.isChannelEnabled(it) }
            BroadcastFilterMode.TV_BR_AND_YOUTUBE -> event.hasBrazilianTvOrYouTube()
            BroadcastFilterMode.ONLY_TV_ABERTA -> event.channels.any { it.type == BroadcastType.TV_ABERTA }
            BroadcastFilterMode.ONLY_YOUTUBE -> event.channels.any { it.type == BroadcastType.YOUTUBE }
            BroadcastFilterMode.ALL_INCLUDING_STREAMING -> true
        }
    }

    private fun buildEventGroups(
        events: List<SportEvent>,
        pinnedGroups: Set<String>,
        nowMillis: Long
    ): List<EventGroup> {
        if (events.isEmpty()) return emptyList()

        return events.groupBy { "${it.sport.name}::${it.competition}" }
            .map { (key, list) ->
                val first = list.first()
                val liveCount = list.count { it.eventStatus(nowMillis) == EventStatus.LIVE }
                EventGroup(
                    key = key,
                    title = first.competition,
                    subtitle = first.sport.displayName,
                    sport = first.sport,
                    liveCount = liveCount,
                    isPinned = pinnedGroups.contains(key),
                    events = list.sortedBy { it.startEpochMillis }
                )
            }
            .sortedWith(
                compareByDescending<EventGroup> { it.isPinned }
                    .thenByDescending { it.liveCount > 0 }
                    .thenBy { it.events.minOf { ev -> ev.startEpochMillis } }
                    .thenBy { it.sport?.ordinal ?: 99 }
            )
    }

    fun selectDateTab(tabId: String) {
        selectedTabId.value = tabId
        refreshCurrentTab(force = false)
    }

    fun refreshCurrentTab(force: Boolean = true) {
        val tab = dateTabs.firstOrNull { it.id == selectedTabId.value } ?: dateTabs.first { it.id == "today" }
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            val res = repo.refreshScheduleForDate(tab.dateIso, force = force)
            res.onFailure { err ->
                errorMessage.value = "Não foi possível atualizar online (${err.localizedMessage ?: "sem conexão"})."
            }
            if (uiState.value.preferences.autoNotifyFavorites) {
                repo.autoScheduleForFavorites(tab.dateIso, uiState.value.preferences.defaultLeadMinutes)
            }
            isLoading.value = false
        }
    }

    fun loadSocialAgenda() {
        viewModelScope.launch {
            isLoadingSocial.value = true
            socialError.value = null
            repo.fetchSocialAgendaPosts().fold(
                onSuccess = { socialPosts.value = it },
                onFailure = { socialError.value = "Não foi possível carregar @esportesnatv agora." }
            )
            isLoadingSocial.value = false
        }
    }

    fun selectSportFilter(sport: SportCategory?) {
        selectedSport.value = sport
    }

    fun selectChannelFilter(channelName: String?) {
        selectedChannelFilter.value = channelName
    }

    fun toggleOnlyFollowing() {
        onlyFollowing.value = !onlyFollowing.value
    }

    fun setSearchOpen(open: Boolean) {
        isSearchOpen.value = open
        if (!open) searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setGroupByMode(mode: GroupByMode) {
        viewModelScope.launch {
            prefsRepo.setSortByTime(mode == GroupByMode.TIME)
        }
    }

    fun toggleGroupCollapsed(groupKey: String) {
        val cur = collapsedGroups.value.toMutableSet()
        if (!cur.add(groupKey)) cur.remove(groupKey)
        collapsedGroups.value = cur
    }

    fun toggleCollapseAll() {
        val currentGroups = uiState.value.groups.map { it.key }.toSet()
        val allCollapsed = currentGroups.isNotEmpty() && currentGroups.all { collapsedGroups.value.contains(it) }
        collapsedGroups.value = if (allCollapsed) emptySet() else currentGroups
    }

    fun toggleGroupPinned(group: EventGroup) {
        viewModelScope.launch {
            repo.setGroupPinned(group.key, group.title, !group.isPinned)
        }
    }

    fun toggleAlert(event: SportEvent, leadMinutes: Int? = null) {
        viewModelScope.launch {
            val lead = leadMinutes ?: uiState.value.preferences.defaultLeadMinutes
            if (leadMinutes != null) {
                repo.scheduleAlert(event, lead)
                _snackbarMessages.tryEmit(
                    "Alerta salvo ($lead min antes): ${event.title} • ${event.channelsSummary()}"
                )
            } else {
                val active = repo.toggleAlert(event, lead)
                val msg = if (active) {
                    "Alerta ativado ($lead min antes) • Onde assistir: ${event.channelsSummary()}"
                } else {
                    "Alerta removido: ${event.title}"
                }
                _snackbarMessages.tryEmit(msg)
            }
        }
    }

    fun cancelAlert(eventId: String) {
        viewModelScope.launch {
            repo.cancelAlert(eventId)
            _snackbarMessages.tryEmit("Alerta cancelado")
        }
    }

    fun toggleFavoriteSport(sport: SportCategory) {
        viewModelScope.launch {
            val added = repo.toggleFavorite(
                key = ScheduleRepository.sportFavoriteKey(sport),
                type = FavoriteType.SPORT,
                displayName = sport.displayName
            )
            if (added && uiState.value.preferences.autoNotifyFavorites) {
                repo.autoScheduleForFavorites(todayIso, uiState.value.preferences.defaultLeadMinutes)
            }
            _snackbarMessages.tryEmit(
                if (added) "Seguindo ${sport.displayName}" else "Deixou de seguir ${sport.displayName}"
            )
        }
    }

    fun removeFavorite(key: String, displayName: String) {
        viewModelScope.launch {
            repo.toggleFavorite(key, FavoriteType.SPORT, displayName)
        }
    }

    fun setBroadcastFilterMode(mode: BroadcastFilterMode) {
        viewModelScope.launch {
            prefsRepo.setBroadcastFilterMode(mode)
        }
    }

    fun setBroadcastTypeEnabled(type: BroadcastType, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBroadcastTypeEnabled(type, enabled)
        }
    }

    fun toggleTvAbertaChannel(channelName: String) {
        viewModelScope.launch {
            prefsRepo.toggleTvAbertaChannel(channelName)
        }
    }

    fun toggleYouTubeChannel(channelName: String) {
        viewModelScope.launch {
            prefsRepo.toggleYouTubeChannel(channelName)
        }
    }

    fun toggleTvFechadaChannel(channelName: String) {
        viewModelScope.launch {
            prefsRepo.toggleTvFechadaChannel(channelName)
        }
    }

    fun toggleStreamingChannel(channelName: String, allKnownStreamingNames: List<String>) {
        viewModelScope.launch {
            prefsRepo.toggleStreamingChannel(channelName, allKnownStreamingNames)
        }
    }

    fun setDefaultLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setDefaultLeadMinutes(minutes)
        }
    }

    fun toggleThemeMode() {
        viewModelScope.launch {
            val next = if (uiState.value.preferences.themeMode == ThemeMode.DARK) {
                ThemeMode.LIGHT
            } else {
                ThemeMode.DARK
            }
            prefsRepo.setThemeMode(next)
        }
    }

    fun openEventSheet(event: SportEvent?) {
        selectedEventForSheet.value = event
    }

    fun openEventById(eventId: String) {
        viewModelScope.launch {
            val found = repo.getEventById(eventId)
            if (found != null) {
                selectedEventForSheet.value = found
            }
        }
    }

    private data class FilterParams(
        val tabId: String,
        val sport: SportCategory?,
        val onlyFollowing: Boolean,
        val channelFilter: String?,
        val query: String
    )

    private data class ViewOptionsParams(
        val isSearchOpen: Boolean,
        val collapsedGroups: Set<String>,
        val isLoading: Boolean,
        val errorMessage: String?
    )

    private data class PersistenceParams(
        val alerts: List<ScheduledAlertEntity>,
        val favorites: List<FavoriteItemEntity>,
        val pinnedGroups: Set<String>,
        val preferences: UserPreferences
    )

    private data class SocialAndClockParams(
        val posts: List<SocialAgendaPost>,
        val isLoadingSocial: Boolean,
        val socialError: String?,
        val sheetEvent: SportEvent?,
        val nowMillis: Long
    )
}
