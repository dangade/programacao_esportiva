package br.com.esportesnatv.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.domain.model.SportCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class BroadcastFilterMode(val label: String) {
    CUSTOM_CHANNELS("Meus Canais"),
    TV_BR_AND_YOUTUBE("TV BR + YouTube"),
    ONLY_TV_ABERTA("Só TV Aberta"),
    ONLY_YOUTUBE("Só YouTube"),
    ALL_INCLUDING_STREAMING("Tudo (+Streaming)")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultLeadMinutes: Int = 15,
    val broadcastFilterMode: BroadcastFilterMode = BroadcastFilterMode.CUSTOM_CHANNELS,
    val autoNotifyFavorites: Boolean = true,
    val sortByTime: Boolean = true,
    val enableTvAberta: Boolean = true,
    val disabledTvAbertaChannels: Set<String> = emptySet(),
    val enableYouTube: Boolean = true,
    val disabledYouTubeChannels: Set<String> = emptySet(),
    val enableTvFechada: Boolean = true,
    val disabledTvFechadaChannels: Set<String> = emptySet(),
    val enableStreaming: Boolean = false,
    val enabledStreamingChannels: Set<String> = emptySet(),
    val disabledSports: Set<String> = emptySet()
) {
    val allSportsEnabled: Boolean
        get() = disabledSports.isEmpty()

    fun isSportEnabled(sport: SportCategory): Boolean {
        return sport.name !in disabledSports
    }
    fun isChannelEnabled(channel: BroadcastChannel): Boolean {
        val normName = channel.name.trim().lowercase()
        return when (channel.type) {
            BroadcastType.TV_ABERTA -> enableTvAberta && normName !in disabledTvAbertaChannels
            BroadcastType.YOUTUBE -> enableYouTube && normName !in disabledYouTubeChannels
            BroadcastType.TV_FECHADA -> enableTvFechada && normName !in disabledTvFechadaChannels
            BroadcastType.STREAMING -> enableStreaming &&
                (enabledStreamingChannels.isEmpty() || normName in enabledStreamingChannels)
        }
    }

    fun isTvAbertaChannelChecked(channelName: String): Boolean {
        return enableTvAberta && channelName.trim().lowercase() !in disabledTvAbertaChannels
    }

    fun isYouTubeChannelChecked(channelName: String): Boolean {
        return enableYouTube && channelName.trim().lowercase() !in disabledYouTubeChannels
    }

    fun isTvFechadaChannelChecked(channelName: String): Boolean {
        return enableTvFechada && channelName.trim().lowercase() !in disabledTvFechadaChannels
    }

    fun isStreamingChannelChecked(channelName: String): Boolean {
        val norm = channelName.trim().lowercase()
        return enableStreaming && (enabledStreamingChannels.isEmpty() || norm in enabledStreamingChannels)
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_LEAD_MINUTES = intPreferencesKey("default_lead_minutes")
        val BROADCAST_FILTER = stringPreferencesKey("broadcast_filter")
        val AUTO_NOTIFY_FAVORITES = booleanPreferencesKey("auto_notify_favorites")
        val SORT_BY_TIME = booleanPreferencesKey("sort_by_time")
        val ENABLE_TV_ABERTA = booleanPreferencesKey("enable_tv_aberta")
        val DISABLED_TV_ABERTA = stringSetPreferencesKey("disabled_tv_aberta")
        val ENABLE_YOUTUBE = booleanPreferencesKey("enable_youtube")
        val DISABLED_YOUTUBE = stringSetPreferencesKey("disabled_youtube")
        val ENABLE_TV_FECHADA = booleanPreferencesKey("enable_tv_fechada")
        val DISABLED_TV_FECHADA = stringSetPreferencesKey("disabled_tv_fechada")
        val ENABLE_STREAMING = booleanPreferencesKey("enable_streaming")
        val ENABLED_STREAMING = stringSetPreferencesKey("enabled_streaming")
        val DISABLED_SPORTS = stringSetPreferencesKey("disabled_sports")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            runCatching { ThemeMode.valueOf(name) }.getOrNull()
        } ?: ThemeMode.DARK

        val filter = prefs[Keys.BROADCAST_FILTER]?.let { name ->
            runCatching { BroadcastFilterMode.valueOf(name) }.getOrNull()
        } ?: BroadcastFilterMode.CUSTOM_CHANNELS

        UserPreferences(
            themeMode = theme,
            defaultLeadMinutes = prefs[Keys.DEFAULT_LEAD_MINUTES] ?: 15,
            broadcastFilterMode = filter,
            autoNotifyFavorites = prefs[Keys.AUTO_NOTIFY_FAVORITES] ?: true,
            sortByTime = prefs[Keys.SORT_BY_TIME] ?: true,
            enableTvAberta = prefs[Keys.ENABLE_TV_ABERTA] ?: true,
            disabledTvAbertaChannels = prefs[Keys.DISABLED_TV_ABERTA] ?: emptySet(),
            enableYouTube = prefs[Keys.ENABLE_YOUTUBE] ?: true,
            disabledYouTubeChannels = prefs[Keys.DISABLED_YOUTUBE] ?: emptySet(),
            enableTvFechada = prefs[Keys.ENABLE_TV_FECHADA] ?: true,
            disabledTvFechadaChannels = prefs[Keys.DISABLED_TV_FECHADA] ?: emptySet(),
            enableStreaming = prefs[Keys.ENABLE_STREAMING] ?: false,
            enabledStreamingChannels = prefs[Keys.ENABLED_STREAMING] ?: emptySet(),
            disabledSports = prefs[Keys.DISABLED_SPORTS] ?: emptySet()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultLeadMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_LEAD_MINUTES] = minutes }
    }

    suspend fun setBroadcastFilterMode(mode: BroadcastFilterMode) {
        context.dataStore.edit { it[Keys.BROADCAST_FILTER] = mode.name }
    }

    suspend fun setSortByTime(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SORT_BY_TIME] = enabled }
    }

    suspend fun toggleSportEnabled(sport: SportCategory) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.DISABLED_SPORTS] ?: emptySet()).toMutableSet()
            if (!current.add(sport.name)) current.remove(sport.name)
            prefs[Keys.DISABLED_SPORTS] = current
        }
    }

    suspend fun setAllSportsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISABLED_SPORTS] = if (enabled) {
                emptySet()
            } else {
                SportCategory.entries.map { it.name }.toSet()
            }
        }
    }

    suspend fun setBroadcastTypeEnabled(type: BroadcastType, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BROADCAST_FILTER] = BroadcastFilterMode.CUSTOM_CHANNELS.name
            when (type) {
                BroadcastType.TV_ABERTA -> prefs[Keys.ENABLE_TV_ABERTA] = enabled
                BroadcastType.YOUTUBE -> prefs[Keys.ENABLE_YOUTUBE] = enabled
                BroadcastType.TV_FECHADA -> prefs[Keys.ENABLE_TV_FECHADA] = enabled
                BroadcastType.STREAMING -> prefs[Keys.ENABLE_STREAMING] = enabled
            }
        }
    }

    suspend fun toggleTvAbertaChannel(channelName: String) {
        toggleDisabledChannel(Keys.ENABLE_TV_ABERTA, Keys.DISABLED_TV_ABERTA, channelName)
    }

    suspend fun toggleYouTubeChannel(channelName: String) {
        toggleDisabledChannel(Keys.ENABLE_YOUTUBE, Keys.DISABLED_YOUTUBE, channelName)
    }

    suspend fun toggleTvFechadaChannel(channelName: String) {
        toggleDisabledChannel(Keys.ENABLE_TV_FECHADA, Keys.DISABLED_TV_FECHADA, channelName)
    }

    private suspend fun toggleDisabledChannel(
        enableKey: Preferences.Key<Boolean>,
        disabledKey: Preferences.Key<Set<String>>,
        channelName: String
    ) {
        val norm = channelName.trim().lowercase()
        context.dataStore.edit { prefs ->
            prefs[Keys.BROADCAST_FILTER] = BroadcastFilterMode.CUSTOM_CHANNELS.name
            prefs[enableKey] = true
            val current = (prefs[disabledKey] ?: emptySet()).toMutableSet()
            if (!current.add(norm)) current.remove(norm)
            prefs[disabledKey] = current
        }
    }

    suspend fun toggleStreamingChannel(channelName: String, allKnownStreamingNames: List<String>) {
        val norm = channelName.trim().lowercase()
        context.dataStore.edit { prefs ->
            prefs[Keys.BROADCAST_FILTER] = BroadcastFilterMode.CUSTOM_CHANNELS.name
            val currentlyEnabled = prefs[Keys.ENABLE_STREAMING] ?: false
            val currentSet = (prefs[Keys.ENABLED_STREAMING] ?: emptySet()).toMutableSet()

            if (!currentlyEnabled) {
                prefs[Keys.ENABLE_STREAMING] = true
                prefs[Keys.ENABLED_STREAMING] = setOf(norm)
            } else {
                if (currentSet.isEmpty()) {
                    val allNorm = allKnownStreamingNames.map { it.trim().lowercase() }.toMutableSet()
                    allNorm.remove(norm)
                    if (allNorm.isEmpty()) {
                        prefs[Keys.ENABLE_STREAMING] = false
                        prefs[Keys.ENABLED_STREAMING] = emptySet()
                    } else {
                        prefs[Keys.ENABLED_STREAMING] = allNorm
                    }
                } else {
                    if (!currentSet.add(norm)) currentSet.remove(norm)
                    if (currentSet.isEmpty()) {
                        prefs[Keys.ENABLE_STREAMING] = false
                        prefs[Keys.ENABLED_STREAMING] = emptySet()
                    } else {
                        prefs[Keys.ENABLED_STREAMING] = currentSet
                    }
                }
            }
        }
    }
}
