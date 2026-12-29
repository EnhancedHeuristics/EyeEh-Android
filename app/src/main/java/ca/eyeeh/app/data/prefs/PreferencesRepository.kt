package ca.eyeeh.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ca.eyeeh.app.data.model.AppLanguage
import ca.eyeeh.app.data.model.AppThemeMode
import ca.eyeeh.app.data.model.UserPreferences
import ca.eyeeh.app.util.SafeUriOpener
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.eyeEhDataStore: DataStore<Preferences> by preferencesDataStore(name = "eyeeh_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language")
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyUseUtc = booleanPreferencesKey("use_utc_time")
    private val keyAlertsEnabled = booleanPreferencesKey("alerts_enabled")
    private val keyPollInterval = longPreferencesKey("poll_interval_minutes")
    private val keyNotifyDegraded = booleanPreferencesKey("notify_degraded")
    private val keyAlertsWatchlistOnly = booleanPreferencesKey("alerts_watchlist_only")
    private val keyRegionNoticeEnabled = booleanPreferencesKey("region_notice_enabled")
    private val keyPinnedServices = stringSetPreferencesKey("pinned_service_ids")
    private val keyBaseUrl = stringPreferencesKey("custom_base_url")

    val preferencesFlow: Flow<UserPreferences> = context.eyeEhDataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromCode(prefs[keyLanguage]),
            themeMode = AppThemeMode.fromCode(prefs[keyTheme]),
            useUtcTime = prefs[keyUseUtc] ?: true,
            alertsEnabled = prefs[keyAlertsEnabled] ?: false,
            pollIntervalMinutes = prefs[keyPollInterval] ?: 30L,
            notifyOnDegraded = prefs[keyNotifyDegraded] ?: true,
            alertsWatchlistOnly = prefs[keyAlertsWatchlistOnly] ?: false,
            regionNoticeEnabled = prefs[keyRegionNoticeEnabled] ?: true,
            pinnedServiceIds = prefs[keyPinnedServices] ?: emptySet(),
            customBaseUrl = SafeUriOpener.normalizeValidBaseUrl(prefs[keyBaseUrl]) ?: UserPreferences.DEFAULT_BASE_URL
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.eyeEhDataStore.edit { it[keyLanguage] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.eyeEhDataStore.edit { it[keyTheme] = mode.code }
    }

    suspend fun setUseUtcTime(useUtc: Boolean) {
        context.eyeEhDataStore.edit { it[keyUseUtc] = useUtc }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.eyeEhDataStore.edit { it[keyAlertsEnabled] = enabled }
    }

    suspend fun setPollIntervalMinutes(minutes: Long) {
        context.eyeEhDataStore.edit { it[keyPollInterval] = minutes }
    }

    suspend fun setNotifyOnDegraded(notify: Boolean) {
        context.eyeEhDataStore.edit { it[keyNotifyDegraded] = notify }
    }

    suspend fun setAlertsWatchlistOnly(watchlistOnly: Boolean) {
        context.eyeEhDataStore.edit { it[keyAlertsWatchlistOnly] = watchlistOnly }
    }

    suspend fun setRegionNoticeEnabled(enabled: Boolean) {
        context.eyeEhDataStore.edit { it[keyRegionNoticeEnabled] = enabled }
    }

    suspend fun togglePinnedService(serviceId: String) {
        context.eyeEhDataStore.edit { prefs ->
            val current = prefs[keyPinnedServices]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(serviceId)) {
                current.remove(serviceId)
            }
            prefs[keyPinnedServices] = current
        }
    }

    suspend fun setPinnedServices(serviceIds: Set<String>) {
        context.eyeEhDataStore.edit { it[keyPinnedServices] = serviceIds }
    }

    suspend fun clearPinnedServices() {
        context.eyeEhDataStore.edit { it[keyPinnedServices] = emptySet() }
    }

    suspend fun setCustomBaseUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            context.eyeEhDataStore.edit { it[keyBaseUrl] = UserPreferences.DEFAULT_BASE_URL }
            return true
        }
        val validated = SafeUriOpener.normalizeValidBaseUrl(trimmed) ?: return false
        context.eyeEhDataStore.edit { it[keyBaseUrl] = validated }
        return true
    }
}
