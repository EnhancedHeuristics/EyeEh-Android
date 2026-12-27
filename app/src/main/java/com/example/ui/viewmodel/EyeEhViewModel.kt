package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.BreachAdvisoryItem
import com.example.data.model.CanadianNetworkHealth
import com.example.data.model.IncidentItem
import com.example.data.model.LocalProbeResult
import com.example.data.model.LocalProbeType
import com.example.data.model.MonitoredService
import com.example.data.model.ServiceCategory
import com.example.data.model.StatusSnapshot
import com.example.data.model.UserPreferences
import com.example.di.AppContainer
import com.example.probe.CaDnssecLocalCheck
import com.example.probe.NetworkTransportInfo
import com.example.probe.ProbeProgressStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val snapshot: StatusSnapshot? = null,
    val errorMessage: String? = null,
    val selectedCategory: ServiceCategory? = null,
    val issuesOnly: Boolean = false,
    val searchQuery: String = "",
    val activeProbingServiceId: String? = null,
    val activeProbeStep: ProbeProgressStep? = null
) {
    val filteredServices: List<MonitoredService>
        get() {
            val all = snapshot?.services.orEmpty()
            return all.filter { svc ->
                val matchesCat = selectedCategory == null || svc.category == selectedCategory
                val matchesIssue = !issuesOnly || svc.status.isIssue
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    svc.nameEn.contains(q, ignoreCase = true) ||
                    svc.nameFr.contains(q, ignoreCase = true) ||
                    svc.id.contains(q, ignoreCase = true) ||
                    svc.rawCategoryLabel.contains(q, ignoreCase = true)
                matchesCat && matchesIssue && matchesQuery
            }
        }
}

data class NetworkUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val networkHealth: CanadianNetworkHealth? = null,
    val errorMessage: String? = null,
    val asnSearchQuery: String = "",
    val isRunningLocalDnssec: Boolean = false,
    val localCaDnssecChecks: List<CaDnssecLocalCheck> = emptyList()
)

data class AdvisoriesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val incidents: List<IncidentItem> = emptyList(),
    val breaches: List<BreachAdvisoryItem> = emptyList(),
    val isFromCache: Boolean = false,
    val errorMessage: String? = null
)

data class ProbeLabUiState(
    val targetInput: String = "eyeeh.ca",
    val portInput: String = "443",
    val selectedType: LocalProbeType = LocalProbeType.FULL_SUITE,
    val isRunningProbe: Boolean = false,
    val progressStep: ProbeProgressStep? = null,
    val latestResult: LocalProbeResult? = null,
    val isRunningBatch: Boolean = false,
    val batchCompletedCount: Int = 0,
    val batchTotalCount: Int = 0,
    val statusNotice: String? = null
)

class EyeEhViewModel(private val container: AppContainer) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = container.preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val transportInfo: StateFlow<NetworkTransportInfo> = container.transportMonitor.transportInfo

    val probeHistory: StateFlow<List<LocalProbeResult>> = container.repository.observeProbeHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val latestProbeByServiceId: StateFlow<Map<String, LocalProbeResult>> = probeHistory
        .map { history ->
            val map = mutableMapOf<String, LocalProbeResult>()
            for (item in history) {
                val sid = item.serviceId ?: continue
                if (!map.containsKey(sid)) {
                    map[sid] = item
                }
            }
            map
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    private val _dashboardState = MutableStateFlow(DashboardUiState())
    val dashboardState: StateFlow<DashboardUiState> = _dashboardState.asStateFlow()

    private val _networkState = MutableStateFlow(NetworkUiState())
    val networkState: StateFlow<NetworkUiState> = _networkState.asStateFlow()

    private val _advisoriesState = MutableStateFlow(AdvisoriesUiState())
    val advisoriesState: StateFlow<AdvisoriesUiState> = _advisoriesState.asStateFlow()

    private val _probeLabState = MutableStateFlow(ProbeLabUiState())
    val probeLabState: StateFlow<ProbeLabUiState> = _probeLabState.asStateFlow()

    init {
        hydrateFromCacheAndRefresh()
    }

    private fun hydrateFromCacheAndRefresh() {
        viewModelScope.launch {
            // Instant Room cache hydration
            container.repository.getCachedStatusSnapshot()?.let { cached ->
                _dashboardState.update { it.copy(isLoading = false, snapshot = cached) }
            }
            container.repository.getCachedNetworkHealth()?.let { cachedNet ->
                _networkState.update { it.copy(isLoading = false, networkHealth = cachedNet) }
            }
            val (cachedInc, cachedBreaches) = container.repository.getCachedAdvisoriesAndIncidents()
            if (cachedInc.isNotEmpty() || cachedBreaches.isNotEmpty()) {
                _advisoriesState.update {
                    it.copy(
                        isLoading = false,
                        incidents = cachedInc,
                        breaches = cachedBreaches,
                        isFromCache = true
                    )
                }
            }

            // Live fetch from data.eyeeh.ca
            val baseUrl = container.preferencesRepository.preferencesFlow.first().customBaseUrl
            refreshAll(baseUrlOverride = baseUrl)
        }
    }

    fun refreshAll(baseUrlOverride: String? = null) {
        val url = baseUrlOverride ?: preferences.value.customBaseUrl
        refreshDashboard(url)
        refreshNetwork(url)
        refreshAdvisories(url)
    }

    fun refreshDashboard(baseUrl: String = preferences.value.customBaseUrl) {
        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    isRefreshing = true,
                    isLoading = it.snapshot == null,
                    errorMessage = null
                )
            }
            container.repository.fetchStatusSnapshot(baseUrl).fold(
                onSuccess = { snap ->
                    _dashboardState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            snapshot = snap,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _dashboardState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = err.message ?: "Network error"
                        )
                    }
                }
            )
        }
    }

    fun refreshNetwork(baseUrl: String = preferences.value.customBaseUrl) {
        viewModelScope.launch {
            _networkState.update {
                it.copy(
                    isRefreshing = true,
                    isLoading = it.networkHealth == null,
                    errorMessage = null
                )
            }
            container.repository.fetchNetworkHealth(baseUrl).fold(
                onSuccess = { health ->
                    _networkState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            networkHealth = health,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _networkState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = err.message ?: "Network error"
                        )
                    }
                }
            )
        }
    }

    fun refreshAdvisories(baseUrl: String = preferences.value.customBaseUrl) {
        viewModelScope.launch {
            _advisoriesState.update {
                it.copy(
                    isRefreshing = true,
                    isLoading = it.incidents.isEmpty() && it.breaches.isEmpty(),
                    errorMessage = null
                )
            }
            container.repository.fetchAdvisoriesAndIncidents(baseUrl).fold(
                onSuccess = { (incidents, breaches, fromCache) ->
                    val statusIncidents = _dashboardState.value.snapshot?.activeIncidents.orEmpty()
                    val mergedIncidents = (statusIncidents + incidents).distinctBy { it.id }
                    _advisoriesState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            incidents = mergedIncidents,
                            breaches = breaches,
                            isFromCache = fromCache,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _advisoriesState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = err.message ?: "Network error"
                        )
                    }
                }
            )
        }
    }

    fun selectCategory(category: ServiceCategory?) {
        _dashboardState.update { it.copy(selectedCategory = category) }
    }

    fun toggleIssuesOnly() {
        _dashboardState.update { it.copy(issuesOnly = !it.issuesOnly) }
    }

    fun updateSearchQuery(query: String) {
        _dashboardState.update { it.copy(searchQuery = query) }
    }

    fun updateAsnSearchQuery(query: String) {
        _networkState.update { it.copy(asnSearchQuery = query) }
    }

    fun findServiceById(serviceId: String): MonitoredService? =
        _dashboardState.value.snapshot?.services?.firstOrNull { it.id == serviceId }

    fun probeServiceLocally(
        service: MonitoredService,
        probeType: LocalProbeType = LocalProbeType.FULL_SUITE
    ) {
        if (_dashboardState.value.activeProbingServiceId != null) return
        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    activeProbingServiceId = service.id,
                    activeProbeStep = ProbeProgressStep("Starting...", 0.1f)
                )
            }
            val result = container.probeEngine.probeService(
                service = service,
                probeType = probeType,
                onProgress = { step ->
                    _dashboardState.update { it.copy(activeProbeStep = step) }
                }
            )
            container.repository.saveProbeResult(result)
            _probeLabState.update { it.copy(latestResult = result) }
            _dashboardState.update {
                it.copy(activeProbingServiceId = null, activeProbeStep = null)
            }
        }
    }

    fun updateProbeTarget(target: String) {
        _probeLabState.update { it.copy(targetInput = target) }
    }

    fun updateProbePort(port: String) {
        val filtered = port.filter { it.isDigit() }.take(5)
        _probeLabState.update { it.copy(portInput = filtered) }
    }

    fun selectProbeType(type: LocalProbeType) {
        _probeLabState.update { it.copy(selectedType = type) }
    }

    fun runCustomProbe() {
        val state = _probeLabState.value
        val target = state.targetInput.trim()
        if (target.isEmpty() || state.isRunningProbe) return
        val port = state.portInput.toIntOrNull()?.coerceIn(1, 65535) ?: 443

        // Match against EyeEh monitored service if host overlaps for side-by-side comparison
        val matchedService = _dashboardState.value.snapshot?.services?.firstOrNull { svc ->
            svc.probeHost != null && target.contains(svc.probeHost, ignoreCase = true)
        }

        viewModelScope.launch {
            _probeLabState.update {
                it.copy(
                    isRunningProbe = true,
                    progressStep = ProbeProgressStep("Initializing...", 0.1f),
                    statusNotice = null
                )
            }
            val result = container.probeEngine.runProbe(
                serviceId = matchedService?.id,
                serviceName = matchedService?.nameEn ?: target,
                probeType = state.selectedType,
                rawTarget = target,
                port = port,
                backendStatus = matchedService?.status,
                onProgress = { step ->
                    _probeLabState.update { it.copy(progressStep = step) }
                }
            )
            container.repository.saveProbeResult(result)
            _probeLabState.update {
                it.copy(
                    isRunningProbe = false,
                    progressStep = null,
                    latestResult = result
                )
            }
        }
    }

    fun runCanadianBatchSweep() {
        if (_probeLabState.value.isRunningBatch) return
        viewModelScope.launch {
            val services = _dashboardState.value.snapshot?.services.orEmpty()
                .filter { !it.probeTargetUrl.isNullOrBlank() || !it.probeHost.isNullOrBlank() }
                .take(8)

            val targets: List<Pair<MonitoredService?, Pair<String, String>>> = if (services.isNotEmpty()) {
                services.map { svc -> svc to (svc.nameEn to (svc.probeTargetUrl ?: "https://${svc.probeHost}/")) }
            } else {
                listOf(
                    null to ("EyeEh Data Plane" to "https://data.eyeeh.ca/v1/status.json"),
                    null to ("Microsoft Entra OIDC" to "https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration"),
                    null to ("Google Identity OIDC" to "https://accounts.google.com/.well-known/openid-configuration"),
                    null to ("CIRA (.ca Registry)" to "https://www.cira.ca/"),
                    null to ("Canada.ca Portal" to "https://www.canada.ca/"),
                    null to ("Cloudflare Edge" to "https://1.1.1.1/cdn-cgi/trace")
                )
            }

            _probeLabState.update {
                it.copy(
                    isRunningBatch = true,
                    batchCompletedCount = 0,
                    batchTotalCount = targets.size
                )
            }

            targets.forEachIndexed { idx, (svc, nameUrl) ->
                val result = if (svc != null) {
                    container.probeEngine.probeService(svc, LocalProbeType.FULL_SUITE)
                } else {
                    val type = if (nameUrl.second.contains("openid-configuration")) {
                        LocalProbeType.OIDC
                    } else {
                        LocalProbeType.FULL_SUITE
                    }
                    container.probeEngine.runProbe(
                        serviceName = nameUrl.first,
                        probeType = type,
                        rawTarget = nameUrl.second
                    )
                }
                container.repository.saveProbeResult(result)
                _probeLabState.update {
                    it.copy(
                        batchCompletedCount = idx + 1,
                        latestResult = result
                    )
                }
            }

            _probeLabState.update { it.copy(isRunningBatch = false) }
        }
    }

    fun runLocalCaDnssecChecks() {
        if (_networkState.value.isRunningLocalDnssec) return
        viewModelScope.launch {
            _networkState.update { it.copy(isRunningLocalDnssec = true) }
            val checks = container.probeEngine.runCaDnssecLocalChecks()
            _networkState.update {
                it.copy(
                    isRunningLocalDnssec = false,
                    localCaDnssecChecks = checks
                )
            }
        }
    }

    fun deleteProbeRecord(id: Long) {
        viewModelScope.launch {
            container.repository.deleteProbeRecord(id)
        }
    }

    fun clearProbeHistory() {
        viewModelScope.launch {
            container.repository.clearProbeHistory()
            _probeLabState.update { it.copy(latestResult = null) }
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            container.repository.clearCache()
        }
    }

    fun toggleLanguage() {
        val next = if (preferences.value.language == AppLanguage.EN) AppLanguage.FR else AppLanguage.EN
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.preferencesRepository.setLanguage(language)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            container.preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setAlertsEnabled(enabled)
            container.healthCheckScheduler.syncSchedule(
                enabled = enabled,
                intervalMinutes = preferences.value.pollIntervalMinutes
            )
        }
    }

    fun setPollIntervalMinutes(minutes: Long) {
        viewModelScope.launch {
            container.preferencesRepository.setPollIntervalMinutes(minutes)
            if (preferences.value.alertsEnabled) {
                container.healthCheckScheduler.syncSchedule(enabled = true, intervalMinutes = minutes)
            }
        }
    }

    fun setNotifyOnDegraded(notify: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setNotifyOnDegraded(notify)
        }
    }

    fun setCustomBaseUrl(url: String) {
        viewModelScope.launch {
            container.preferencesRepository.setCustomBaseUrl(url)
            refreshAll(baseUrlOverride = url.trim().ifBlank { UserPreferences.DEFAULT_BASE_URL })
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EyeEhViewModel(container) as T
        }
    }
}
