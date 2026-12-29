package ca.eyeeh.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ca.eyeeh.app.data.model.AppLanguage
import ca.eyeeh.app.data.model.AppThemeMode
import ca.eyeeh.app.data.model.AtlasDataset
import ca.eyeeh.app.data.model.BreachAdvisoryItem
import ca.eyeeh.app.data.model.CanadianNetworkHealth
import ca.eyeeh.app.data.model.CanadianRegion
import ca.eyeeh.app.data.model.EntityIndexSummary
import ca.eyeeh.app.data.model.HistoryTimeframe
import ca.eyeeh.app.data.model.IncidentItem
import ca.eyeeh.app.data.model.KnowledgeDomainDetail
import ca.eyeeh.app.data.model.KnowledgeIndustrySummary
import ca.eyeeh.app.data.model.LitigationFeedSummary
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.data.model.MonitoredService
import ca.eyeeh.app.data.model.SectorEdition
import ca.eyeeh.app.data.model.ServiceCategory
import ca.eyeeh.app.data.model.StatusSnapshot
import ca.eyeeh.app.data.model.UserPreferences
import ca.eyeeh.app.data.model.VendorAdvisoryItem
import ca.eyeeh.app.di.AppContainer
import ca.eyeeh.app.util.SafeUriOpener
import ca.eyeeh.app.probe.CaDnssecLocalCheck
import ca.eyeeh.app.probe.NetworkTransportInfo
import ca.eyeeh.app.probe.ProbeProgressStep
import ca.eyeeh.app.probe.RegionCheckResult
import ca.eyeeh.app.probe.RegionCheckStatus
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
    val selectedSectorSlug: String? = null,
    val issuesOnly: Boolean = false,
    val pinnedOnly: Boolean = false,
    val selectedTimeframe: HistoryTimeframe = HistoryTimeframe.HOURS_24,
    val searchQuery: String = "",
    val activeProbingServiceId: String? = null,
    val activeProbeStep: ProbeProgressStep? = null
) {
    fun filteredServices(pinnedIds: Set<String>): List<MonitoredService> {
        val all = snapshot?.services.orEmpty()
        return all.filter { svc ->
            val matchesCat = selectedCategory == null || svc.category == selectedCategory
            val matchesSector = selectedSectorSlug == null || selectedSectorSlug in svc.sectorTags
            val matchesIssue = !issuesOnly || svc.status.isIssue
            val matchesPinned = !pinnedOnly || svc.id in pinnedIds
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                svc.nameEn.contains(q, ignoreCase = true) ||
                svc.nameFr.contains(q, ignoreCase = true) ||
                svc.id.contains(q, ignoreCase = true) ||
                svc.rawCategoryLabel.contains(q, ignoreCase = true)
            matchesCat && matchesSector && matchesIssue && matchesPinned && matchesQuery
        }
    }
}

data class NetworkUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val networkHealth: CanadianNetworkHealth? = null,
    val atlasDataset: AtlasDataset? = null,
    val errorMessage: String? = null,
    val asnSearchQuery: String = "",
    val selectedAsnTier: String? = null,
    val isRunningLocalDnssec: Boolean = false,
    val localCaDnssecChecks: List<CaDnssecLocalCheck> = emptyList()
)

data class SectorsUiState(
    val isLoading: Boolean = true,
    val sectorEditions: List<SectorEdition> = emptyList(),
    val regions: List<CanadianRegion> = emptyList()
)

data class KnowledgeUiState(
    val isLoading: Boolean = true,
    val industries: List<KnowledgeIndustrySummary> = emptyList(),
    val selectedDomainSlug: String? = null,
    val selectedDomainDetail: KnowledgeDomainDetail? = null,
    val isLoadingDomain: Boolean = false
)

data class AdvisoriesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val incidents: List<IncidentItem> = emptyList(),
    val vendorAdvisories: List<VendorAdvisoryItem> = emptyList(),
    val breaches: List<BreachAdvisoryItem> = emptyList(),
    val entitiesIndex: EntityIndexSummary? = null,
    val litigationFeed: LitigationFeedSummary? = null,
    val breachSearchQuery: String = "",
    val selectedBreachCategory: String? = null,
    val canadianOnlyBreaches: Boolean = false,
    val isFromCache: Boolean = false,
    val errorMessage: String? = null
) {
    val filteredBreaches: List<BreachAdvisoryItem>
        get() = breaches.filter { item ->
            val q = breachSearchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.organization.contains(q, ignoreCase = true) ||
                item.source.contains(q, ignoreCase = true) ||
                item.summary.contains(q, ignoreCase = true)
            val cat = selectedBreachCategory
            val matchesCat = cat == null ||
                item.verification.contains(cat, ignoreCase = true) ||
                item.category.contains(cat, ignoreCase = true) ||
                item.source.contains(cat, ignoreCase = true) ||
                item.title.contains(cat, ignoreCase = true)
            val matchesCa = !canadianOnlyBreaches || item.isCanadian
            matchesQuery && matchesCat && matchesCa
        }
}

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

data class PayloadInspectorState(
    val isOpen: Boolean = false,
    val title: String = "",
    val url: String = "",
    val isLoading: Boolean = false,
    val rawPayload: String = "",
    val fetchedAtMs: Long = 0L,
    val errorMessage: String? = null
)

data class RegionCheckUiState(
    val isChecking: Boolean = true,
    val result: RegionCheckResult = RegionCheckResult(),
    val isDismissedForSession: Boolean = false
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

    private val _sectorsState = MutableStateFlow(SectorsUiState())
    val sectorsState: StateFlow<SectorsUiState> = _sectorsState.asStateFlow()

    private val _knowledgeState = MutableStateFlow(KnowledgeUiState())
    val knowledgeState: StateFlow<KnowledgeUiState> = _knowledgeState.asStateFlow()

    private val _advisoriesState = MutableStateFlow(AdvisoriesUiState())
    val advisoriesState: StateFlow<AdvisoriesUiState> = _advisoriesState.asStateFlow()

    private val _probeLabState = MutableStateFlow(ProbeLabUiState())
    val probeLabState: StateFlow<ProbeLabUiState> = _probeLabState.asStateFlow()

    private val _inspectorState = MutableStateFlow(PayloadInspectorState())
    val inspectorState: StateFlow<PayloadInspectorState> = _inspectorState.asStateFlow()

    private val _regionCheckState = MutableStateFlow(RegionCheckUiState())
    val regionCheckState: StateFlow<RegionCheckUiState> = _regionCheckState.asStateFlow()

    init {
        hydrateFromCacheAndRefresh()
        checkCanadianRegion()
    }

    private fun hydrateFromCacheAndRefresh() {
        viewModelScope.launch {
            container.repository.getCachedStatusSnapshot()?.let { cached ->
                _dashboardState.update { it.copy(isLoading = false, snapshot = cached) }
                if (cached.vendorAdvisories.isNotEmpty()) {
                    _advisoriesState.update { it.copy(vendorAdvisories = cached.vendorAdvisories) }
                }
            }
            container.repository.getCachedNetworkHealth()?.let { cachedNet ->
                _networkState.update { it.copy(isLoading = false, networkHealth = cachedNet) }
            }
            container.repository.getCachedAtlasDataset()?.let { cachedAtlas ->
                _networkState.update { it.copy(atlasDataset = cachedAtlas) }
            }
            val (cachedSectors, cachedRegions) = container.repository.getCachedSectorsAndRegions()
            if (cachedSectors.isNotEmpty() || cachedRegions.isNotEmpty()) {
                _sectorsState.update {
                    it.copy(isLoading = false, sectorEditions = cachedSectors, regions = cachedRegions)
                }
            }
            val (cachedInc, cachedBreaches) = container.repository.getCachedAdvisoriesAndIncidents()
            val (cachedEntities, cachedLit) = container.repository.getCachedEntitiesAndLitigation()
            if (cachedInc.isNotEmpty() || cachedBreaches.isNotEmpty() || cachedEntities != null || cachedLit != null) {
                _advisoriesState.update {
                    it.copy(
                        isLoading = false,
                        incidents = cachedInc,
                        breaches = cachedBreaches,
                        entitiesIndex = cachedEntities,
                        litigationFeed = cachedLit,
                        isFromCache = true
                    )
                }
            }
            val cachedKb = container.repository.getCachedKnowledgebaseRegistry()
            if (cachedKb.isNotEmpty()) {
                _knowledgeState.update { it.copy(isLoading = false, industries = cachedKb) }
            }

            val baseUrl = container.preferencesRepository.preferencesFlow.first().customBaseUrl
            refreshAll(baseUrlOverride = baseUrl)
        }
    }

    fun refreshAll(baseUrlOverride: String? = null) {
        val url = baseUrlOverride ?: preferences.value.customBaseUrl
        refreshDashboard(url)
        refreshNetwork(url)
        refreshAdvisories(url)
        refreshPagesDatasets()
    }

    fun refreshPagesDatasets() {
        viewModelScope.launch {
            val (sectors, regions) = container.repository.fetchSectorsAndRegions()
            _sectorsState.update {
                it.copy(
                    isLoading = false,
                    sectorEditions = if (sectors.isNotEmpty()) sectors else it.sectorEditions,
                    regions = if (regions.isNotEmpty()) regions else it.regions
                )
            }
        }
        viewModelScope.launch {
            val atlas = container.repository.fetchAtlasDataset()
            if (atlas != null) {
                _networkState.update { it.copy(atlasDataset = atlas) }
            }
        }
        viewModelScope.launch {
            val (entities, lit) = container.repository.fetchEntitiesAndLitigation()
            _advisoriesState.update {
                it.copy(
                    entitiesIndex = entities ?: it.entitiesIndex,
                    litigationFeed = lit ?: it.litigationFeed
                )
            }
        }
        viewModelScope.launch {
            val industries = container.repository.fetchKnowledgebaseRegistry()
            _knowledgeState.update {
                it.copy(
                    isLoading = false,
                    industries = if (industries.isNotEmpty()) industries else it.industries
                )
            }
        }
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
                    if (snap.vendorAdvisories.isNotEmpty()) {
                        _advisoriesState.update { it.copy(vendorAdvisories = snap.vendorAdvisories) }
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
                    val statusSnap = _dashboardState.value.snapshot
                    val statusIncidents = statusSnap?.activeIncidents.orEmpty()
                    val mergedIncidents = (statusIncidents + incidents).distinctBy { it.id }
                    val incidentVendorAdvisories = mergedIncidents
                        .filter { it.source == "vendor_advisory" }
                        .map { inc ->
                            VendorAdvisoryItem(
                                id = inc.id,
                                serviceSlug = inc.serviceId,
                                vendorName = inc.serviceName,
                                title = inc.title,
                                summary = inc.summary,
                                status = inc.severity,
                                publishedAt = inc.updatedAt.ifBlank { inc.startedAt },
                                url = inc.url,
                                regionNote = if (inc.caImpacted) "Canada" else "Global",
                                caImpacted = inc.caImpacted
                            )
                        }
                    val vendors = (statusSnap?.vendorAdvisories.orEmpty() + incidentVendorAdvisories)
                        .distinctBy { it.id }
                    _advisoriesState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            incidents = mergedIncidents,
                            vendorAdvisories = if (vendors.isNotEmpty()) vendors else it.vendorAdvisories,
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
        _dashboardState.update { it.copy(selectedCategory = category, selectedSectorSlug = null) }
    }

    fun selectSectorSlug(slug: String?) {
        _dashboardState.update { it.copy(selectedSectorSlug = slug, selectedCategory = null) }
    }

    fun toggleIssuesOnly() {
        _dashboardState.update { it.copy(issuesOnly = !it.issuesOnly) }
    }

    fun togglePinnedOnly() {
        _dashboardState.update { it.copy(pinnedOnly = !it.pinnedOnly) }
    }

    fun selectTimeframe(timeframe: HistoryTimeframe) {
        _dashboardState.update { it.copy(selectedTimeframe = timeframe) }
    }

    fun updateSearchQuery(query: String) {
        _dashboardState.update { it.copy(searchQuery = query) }
    }

    fun updateAsnSearchQuery(query: String) {
        _networkState.update { it.copy(asnSearchQuery = query) }
    }

    fun selectAsnTier(tier: String?) {
        _networkState.update { it.copy(selectedAsnTier = tier) }
    }

    fun updateBreachSearchQuery(query: String) {
        _advisoriesState.update { it.copy(breachSearchQuery = query) }
    }

    fun selectBreachCategory(category: String?) {
        _advisoriesState.update { it.copy(selectedBreachCategory = category) }
    }

    fun toggleCanadianOnlyBreaches() {
        _advisoriesState.update { it.copy(canadianOnlyBreaches = !it.canadianOnlyBreaches) }
    }

    fun findServiceById(serviceId: String): MonitoredService? =
        _dashboardState.value.snapshot?.services?.firstOrNull { it.id == serviceId }

    // --- Knowledgebase Domain Loader ---

    fun openKnowledgeDomain(slug: String) {
        viewModelScope.launch {
            _knowledgeState.update {
                it.copy(selectedDomainSlug = slug, isLoadingDomain = true, selectedDomainDetail = null)
            }
            val detail = container.repository.fetchKnowledgeDomainDetail(slug)
            _knowledgeState.update {
                it.copy(isLoadingDomain = false, selectedDomainDetail = detail)
            }
        }
    }

    fun closeKnowledgeDomain() {
        _knowledgeState.update {
            it.copy(selectedDomainSlug = null, selectedDomainDetail = null, isLoadingDomain = false)
        }
    }

    // --- Watchlist & BYOS Custom Edition (eyeeh.ca ?watch= parity) ---

    fun togglePinService(serviceId: String) {
        viewModelScope.launch {
            container.preferencesRepository.togglePinnedService(serviceId)
        }
    }

    fun setPinnedServices(ids: Set<String>) {
        viewModelScope.launch {
            container.preferencesRepository.setPinnedServices(ids)
        }
    }

    fun clearWatchlist() {
        viewModelScope.launch {
            container.preferencesRepository.clearPinnedServices()
            _dashboardState.update { it.copy(pinnedOnly = false) }
        }
    }

    fun buildWatchlistShareUrl(): String {
        val ids = preferences.value.pinnedServiceIds.sorted()
        return if (ids.isEmpty()) {
            UserPreferences.WEB_BASE_URL
        } else {
            "${UserPreferences.WEB_BASE_URL}/?watch=${ids.joinToString(",")}"
        }
    }

    fun importWatchlistFromInput(rawInput: String): Int {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return 0
        val extracted = runCatching {
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                val uri = Uri.parse(trimmed)
                uri.getQueryParameter("watch")
                    ?: uri.getQueryParameter("watchlist")
                    ?: uri.getQueryParameter("pin")
                    ?: ""
            } else {
                trimmed.substringAfter("watch=", trimmed)
            }
        }.getOrDefault(trimmed)

        val safeIdRegex = Regex("^[A-Za-z0-9][A-Za-z0-9_-]{0,63}$")
        val ids = extracted.split(",", " ", ";")
            .map { it.trim() }
            .filter { safeIdRegex.matches(it) }
            .distinct()
            .take(64)
            .toSet()

        if (ids.isEmpty()) return 0
        viewModelScope.launch {
            val merged = preferences.value.pinnedServiceIds + ids
            container.preferencesRepository.setPinnedServices(merged)
        }
        return ids.size
    }

    fun probePinnedWatchlist() {
        val pinnedIds = preferences.value.pinnedServiceIds
        val targets = _dashboardState.value.snapshot?.services.orEmpty()
            .filter { it.id in pinnedIds }
        if (targets.isEmpty() || _probeLabState.value.isRunningBatch) return
        viewModelScope.launch {
            _probeLabState.update {
                it.copy(
                    isRunningBatch = true,
                    batchCompletedCount = 0,
                    batchTotalCount = targets.size
                )
            }
            targets.forEachIndexed { idx, svc ->
                _dashboardState.update {
                    it.copy(
                        activeProbingServiceId = svc.id,
                        activeProbeStep = ProbeProgressStep("Probing ${svc.nameEn}", 0.5f)
                    )
                }
                val result = container.probeEngine.probeService(svc, LocalProbeType.FULL_SUITE)
                container.repository.saveProbeResult(result)
                _probeLabState.update {
                    it.copy(batchCompletedCount = idx + 1, latestResult = result)
                }
            }
            _dashboardState.update { it.copy(activeProbingServiceId = null, activeProbeStep = null) }
            _probeLabState.update { it.copy(isRunningBatch = false) }
        }
    }

    fun probeSectorLocally(category: ServiceCategory) {
        val targets = _dashboardState.value.snapshot?.services.orEmpty()
            .filter { it.category == category }
        if (targets.isEmpty() || _probeLabState.value.isRunningBatch) return
        probeServicesBatch(targets)
    }

    fun probeSectorEditionLocally(edition: SectorEdition) {
        val allServices = _dashboardState.value.snapshot?.services.orEmpty()
        val slugSet = edition.allServiceSlugs.toSet()
        val targets = allServices.filter { it.id in slugSet || edition.slug in it.sectorTags }
            .take(10)
        if (targets.isEmpty() || _probeLabState.value.isRunningBatch) return
        probeServicesBatch(targets)
    }

    private fun probeServicesBatch(targets: List<MonitoredService>) {
        viewModelScope.launch {
            _probeLabState.update {
                it.copy(
                    isRunningBatch = true,
                    batchCompletedCount = 0,
                    batchTotalCount = targets.size
                )
            }
            targets.forEachIndexed { idx, svc ->
                _dashboardState.update {
                    it.copy(
                        activeProbingServiceId = svc.id,
                        activeProbeStep = ProbeProgressStep("Probing ${svc.nameEn}", (idx + 1).toFloat() / targets.size)
                    )
                }
                val result = container.probeEngine.probeService(svc, LocalProbeType.FULL_SUITE)
                container.repository.saveProbeResult(result)
                _probeLabState.update {
                    it.copy(batchCompletedCount = idx + 1, latestResult = result)
                }
            }
            _dashboardState.update { it.copy(activeProbingServiceId = null, activeProbeStep = null) }
            _probeLabState.update { it.copy(isRunningBatch = false) }
        }
    }

    fun probeHostDirect(label: String, hostOrUrl: String) {
        if (_probeLabState.value.isRunningProbe) return
        viewModelScope.launch {
            _probeLabState.update {
                it.copy(
                    targetInput = hostOrUrl,
                    isRunningProbe = true,
                    progressStep = ProbeProgressStep("Probing $label...", 0.25f)
                )
            }
            val result = container.probeEngine.runProbe(
                serviceName = label,
                probeType = LocalProbeType.FULL_SUITE,
                rawTarget = hostOrUrl,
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

    // --- Live Payload Inspector (JSON & RSS/Atom feeds parity) ---

    fun inspectEndpoint(title: String, cacheKey: String, path: String) {
        val baseUrl = preferences.value.customBaseUrl.trimEnd('/')
        val fullUrl = "$baseUrl$path"
        viewModelScope.launch {
            _inspectorState.value = PayloadInspectorState(
                isOpen = true,
                title = title,
                url = fullUrl,
                isLoading = true
            )
            container.repository.fetchRawEndpointPayload(baseUrl, cacheKey, path).fold(
                onSuccess = { (body, fetchedMs) ->
                    _inspectorState.update {
                        it.copy(
                            isLoading = false,
                            rawPayload = body,
                            fetchedAtMs = fetchedMs,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _inspectorState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Fetch failed"
                        )
                    }
                }
            )
        }
    }

    fun dismissInspector() {
        _inspectorState.update { it.copy(isOpen = false) }
    }

    // --- Local Probes ---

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
        viewModelScope.launch { container.repository.deleteProbeRecord(id) }
    }

    fun clearProbeHistory() {
        viewModelScope.launch {
            container.repository.clearProbeHistory()
            _probeLabState.update { it.copy(latestResult = null) }
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch { container.repository.clearCache() }
    }

    // --- Settings ---

    fun toggleLanguage() {
        val next = if (preferences.value.language == AppLanguage.EN) AppLanguage.FR else AppLanguage.EN
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { container.preferencesRepository.setLanguage(language) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { container.preferencesRepository.setThemeMode(mode) }
    }

    fun setUseUtcTime(useUtc: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setUseUtcTime(useUtc) }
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
        viewModelScope.launch { container.preferencesRepository.setNotifyOnDegraded(notify) }
    }

    fun setAlertsWatchlistOnly(watchlistOnly: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAlertsWatchlistOnly(watchlistOnly) }
    }

    fun setRegionNoticeEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setRegionNoticeEnabled(enabled) }
    }

    fun checkCanadianRegion(resetDismissal: Boolean = false) {
        viewModelScope.launch {
            _regionCheckState.update {
                it.copy(
                    isChecking = true,
                    isDismissedForSession = if (resetDismissal) false else it.isDismissedForSession
                )
            }
            val result = container.canadianRegionChecker.checkRegion()
            _regionCheckState.update {
                it.copy(
                    isChecking = false,
                    result = result
                )
            }
        }
    }

    fun dismissRegionNotice() {
        _regionCheckState.update { it.copy(isDismissedForSession = true) }
    }

    fun setCustomBaseUrl(url: String): Boolean {
        val trimmed = url.trim()
        val normalized = if (trimmed.isEmpty()) {
            UserPreferences.DEFAULT_BASE_URL
        } else {
            SafeUriOpener.normalizeValidBaseUrl(trimmed) ?: return false
        }
        viewModelScope.launch {
            if (container.preferencesRepository.setCustomBaseUrl(normalized)) {
                refreshAll(baseUrlOverride = normalized)
            }
        }
        return true
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EyeEhViewModel(container) as T
        }
    }
}
