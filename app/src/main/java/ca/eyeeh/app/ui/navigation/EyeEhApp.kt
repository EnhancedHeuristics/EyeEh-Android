package ca.eyeeh.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ca.eyeeh.app.data.model.AppLanguage
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.i18n.BilingualStrings
import ca.eyeeh.app.ui.screens.AdvisoriesScreen
import ca.eyeeh.app.ui.screens.FeedsAndMethodologyScreen
import ca.eyeeh.app.ui.screens.KnowledgeScreen
import ca.eyeeh.app.ui.screens.NetworkBgpScreen
import ca.eyeeh.app.ui.screens.ProbeLabScreen
import ca.eyeeh.app.ui.screens.SectorsScreen
import ca.eyeeh.app.ui.screens.ServiceDetailScreen
import ca.eyeeh.app.ui.screens.SettingsScreen
import ca.eyeeh.app.ui.screens.StatusDashboardScreen
import ca.eyeeh.app.ui.viewmodel.EyeEhViewModel
import kotlinx.serialization.Serializable

@Serializable
object StatusRoute

@Serializable
object SectorsRoute

@Serializable
object ProbesRoute

@Serializable
object NetworkRoute

@Serializable
object AdvisoriesRoute

@Serializable
object KnowledgeRoute

@Serializable
object SettingsRoute

@Serializable
object FeedsApiRoute

@Serializable
data class ServiceDetailRoute(val serviceId: String)

private data class TopLevelDestination(
    val route: Any,
    val label: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(
        route = StatusRoute,
        label = { it.navStatus },
        selectedIcon = Icons.Filled.Radar,
        unselectedIcon = Icons.Outlined.Radar,
        tag = "nav_status"
    ),
    TopLevelDestination(
        route = SectorsRoute,
        label = { it.navSectors },
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        tag = "nav_sectors"
    ),
    TopLevelDestination(
        route = NetworkRoute,
        label = { it.navAtlas },
        selectedIcon = Icons.Filled.Public,
        unselectedIcon = Icons.Outlined.Public,
        tag = "nav_atlas"
    ),
    TopLevelDestination(
        route = AdvisoriesRoute,
        label = { it.navIntelligence },
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security,
        tag = "nav_intelligence"
    ),
    TopLevelDestination(
        route = ProbesRoute,
        label = { it.navProbes },
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        tag = "nav_probes"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EyeEhApp(viewModel: EyeEhViewModel) {
    val navController = rememberNavController()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val transport by viewModel.transportInfo.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val sectorsState by viewModel.sectorsState.collectAsStateWithLifecycle()
    val knowledgeState by viewModel.knowledgeState.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val advisoriesState by viewModel.advisoriesState.collectAsStateWithLifecycle()
    val probeLabState by viewModel.probeLabState.collectAsStateWithLifecycle()
    val probeHistory by viewModel.probeHistory.collectAsStateWithLifecycle()
    val latestProbeByServiceId by viewModel.latestProbeByServiceId.collectAsStateWithLifecycle()
    val inspectorState by viewModel.inspectorState.collectAsStateWithLifecycle()
    val regionCheckState by viewModel.regionCheckState.collectAsStateWithLifecycle()

    val strings = BilingualStrings.forLanguage(preferences.language)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val isTopLevel = currentDest == null ||
        currentDest.hasRoute(StatusRoute::class) ||
        currentDest.hasRoute(SectorsRoute::class) ||
        currentDest.hasRoute(ProbesRoute::class) ||
        currentDest.hasRoute(NetworkRoute::class) ||
        currentDest.hasRoute(AdvisoriesRoute::class)

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (isTopLevel) {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = "EyeEh",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        navigationIcon = {
                            TextButton(
                                onClick = { viewModel.toggleLanguage() },
                                modifier = Modifier.testTag("toggle_language_button")
                            ) {
                                Text(
                                    text = if (preferences.language == AppLanguage.EN) "FR" else "EN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { navController.navigate(KnowledgeRoute) },
                                modifier = Modifier.testTag("top_knowledge_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = strings.navKnowledge
                                )
                            }
                            IconButton(
                                onClick = { viewModel.refreshAll() },
                                modifier = Modifier.testTag("top_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = strings.refresh
                                )
                            }
                            IconButton(
                                onClick = { navController.navigate(SettingsRoute) },
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = strings.navSettings
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            },
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDest?.hasRoute(dest.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label(strings)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label(strings),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDest?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label(strings)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label(strings),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = StatusRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<StatusRoute> {
                        StatusDashboardScreen(
                            state = dashboardState,
                            regionCheckState = regionCheckState,
                            regionNoticeEnabled = preferences.regionNoticeEnabled,
                            transport = transport,
                            pinnedServiceIds = preferences.pinnedServiceIds,
                            useUtcTime = preferences.useUtcTime,
                            latestProbeByServiceId = latestProbeByServiceId,
                            strings = strings,
                            onRefresh = { viewModel.refreshDashboard() },
                            onDismissRegionNotice = viewModel::dismissRegionNotice,
                            onRecheckRegion = { viewModel.checkCanadianRegion(resetDismissal = true) },
                            onSelectCategory = viewModel::selectCategory,
                            onClearSectorSlug = { viewModel.selectSectorSlug(null) },
                            onToggleIssuesOnly = viewModel::toggleIssuesOnly,
                            onTogglePinnedOnly = viewModel::togglePinnedOnly,
                            onSelectTimeframe = viewModel::selectTimeframe,
                            onTogglePinService = viewModel::togglePinService,
                            onClearWatchlist = viewModel::clearWatchlist,
                            onShareWatchlistUrl = viewModel::buildWatchlistShareUrl,
                            onImportWatchlist = viewModel::importWatchlistFromInput,
                            onProbePinnedWatchlist = viewModel::probePinnedWatchlist,
                            onSearchChange = viewModel::updateSearchQuery,
                            onServiceClick = { id -> navController.navigate(ServiceDetailRoute(id)) },
                            onQuickProbeService = { svc -> viewModel.probeServiceLocally(svc) },
                            onOpenProbeLab = { navigateTopLevel(ProbesRoute) }
                        )
                    }

                    composable<SectorsRoute> {
                        SectorsScreen(
                            dashboardState = dashboardState,
                            sectorsState = sectorsState,
                            canadianAsns = networkState.networkHealth?.asns.orEmpty(),
                            probeLabState = probeLabState,
                            latestProbeByServiceId = latestProbeByServiceId,
                            strings = strings,
                            onRefresh = {
                                viewModel.refreshDashboard()
                                viewModel.refreshPagesDatasets()
                            },
                            onOpenSectorEditionInStatus = { slug ->
                                viewModel.selectSectorSlug(slug)
                                navigateTopLevel(StatusRoute)
                            },
                            onOpenCategoryInStatus = { category ->
                                viewModel.selectCategory(category)
                                navigateTopLevel(StatusRoute)
                            },
                            onProbeSectorEdition = { edition ->
                                viewModel.probeSectorEditionLocally(edition)
                            },
                            onProbeCategory = { category ->
                                viewModel.probeSectorLocally(category)
                            },
                            onOpenKnowledgeDomain = { kbSlug ->
                                viewModel.openKnowledgeDomain(kbSlug)
                                navController.navigate(KnowledgeRoute)
                            },
                            onOpenRegionInAtlas = { regionCode ->
                                viewModel.updateAsnSearchQuery(regionCode)
                                navigateTopLevel(NetworkRoute)
                            },
                            onOpenServiceDetail = { id ->
                                navController.navigate(ServiceDetailRoute(id))
                            }
                        )
                    }

                    composable<ProbesRoute> {
                        ProbeLabScreen(
                            state = probeLabState,
                            transport = transport,
                            history = probeHistory,
                            strings = strings,
                            onTargetChange = viewModel::updateProbeTarget,
                            onPortChange = viewModel::updateProbePort,
                            onSelectProbeType = viewModel::selectProbeType,
                            onRunCustomProbe = viewModel::runCustomProbe,
                            onRunBatchSweep = viewModel::runCanadianBatchSweep,
                            onDeleteRecord = viewModel::deleteProbeRecord,
                            onClearHistory = viewModel::clearProbeHistory
                        )
                    }

                    composable<NetworkRoute> {
                        NetworkBgpScreen(
                            state = networkState,
                            strings = strings,
                            onRefresh = {
                                viewModel.refreshNetwork()
                                viewModel.refreshPagesDatasets()
                            },
                            onAsnSearchChange = viewModel::updateAsnSearchQuery,
                            onSelectAsnTier = viewModel::selectAsnTier,
                            onRunLocalCaDnssec = viewModel::runLocalCaDnssecChecks,
                            onProbeAtlasHub = { label, host ->
                                viewModel.probeHostDirect(label, host)
                                navigateTopLevel(ProbesRoute)
                            }
                        )
                    }

                    composable<AdvisoriesRoute> {
                        AdvisoriesScreen(
                            state = advisoriesState,
                            strings = strings,
                            onRefresh = {
                                viewModel.refreshAdvisories()
                                viewModel.refreshPagesDatasets()
                            },
                            onBreachSearchChange = viewModel::updateBreachSearchQuery,
                            onSelectBreachCategory = viewModel::selectBreachCategory,
                            onToggleCanadianOnlyBreaches = viewModel::toggleCanadianOnlyBreaches
                        )
                    }

                    composable<KnowledgeRoute> {
                        KnowledgeScreen(
                            knowledgeState = knowledgeState,
                            services = dashboardState.snapshot?.services.orEmpty(),
                            pinnedServiceIds = preferences.pinnedServiceIds,
                            baseUrl = preferences.customBaseUrl,
                            strings = strings,
                            onBack = {
                                viewModel.closeKnowledgeDomain()
                                navController.popBackStack()
                            },
                            onOpenDomain = viewModel::openKnowledgeDomain,
                            onCloseDomain = viewModel::closeKnowledgeDomain,
                            onSaveCustomWatchlist = viewModel::setPinnedServices,
                            onOpenApiFeedsInspector = { navController.navigate(FeedsApiRoute) }
                        )
                    }

                    composable<ServiceDetailRoute> { entry ->
                        val route = entry.toRoute<ServiceDetailRoute>()
                        val service = viewModel.findServiceById(route.serviceId)
                        val serviceProbes = probeHistory.filter { it.serviceId == route.serviceId }
                        ServiceDetailScreen(
                            service = service,
                            isPinned = route.serviceId in preferences.pinnedServiceIds,
                            baseUrl = preferences.customBaseUrl,
                            serviceProbeHistory = serviceProbes,
                            isProbing = dashboardState.activeProbingServiceId == route.serviceId,
                            probeStep = if (dashboardState.activeProbingServiceId == route.serviceId) dashboardState.activeProbeStep else null,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onTogglePin = viewModel::togglePinService,
                            onRunLocalProbe = { svc, type -> viewModel.probeServiceLocally(svc, type) }
                        )
                    }

                    composable<FeedsApiRoute> {
                        FeedsAndMethodologyScreen(
                            baseUrl = preferences.customBaseUrl,
                            inspectorState = inspectorState,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onInspectEndpoint = viewModel::inspectEndpoint,
                            onDismissInspector = viewModel::dismissInspector
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            regionCheckState = regionCheckState,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onOpenFeedsApi = { navController.navigate(FeedsApiRoute) },
                            onSetLanguage = viewModel::setLanguage,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetUseUtcTime = viewModel::setUseUtcTime,
                            onSetAlertsEnabled = viewModel::setAlertsEnabled,
                            onSetPollInterval = viewModel::setPollIntervalMinutes,
                            onSetNotifyDegraded = viewModel::setNotifyOnDegraded,
                            onSetAlertsWatchlistOnly = viewModel::setAlertsWatchlistOnly,
                            onSetRegionNoticeEnabled = viewModel::setRegionNoticeEnabled,
                            onRecheckRegion = { viewModel.checkCanadianRegion(resetDismissal = true) },
                            onSaveBaseUrl = viewModel::setCustomBaseUrl,
                            onClearCache = viewModel::clearOfflineCache,
                            onClearProbeHistory = viewModel::clearProbeHistory
                        )
                    }
                }
            }
        }
    }
}
