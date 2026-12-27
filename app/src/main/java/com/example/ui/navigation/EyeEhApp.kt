package com.example.ui.navigation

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
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.BilingualStrings
import com.example.ui.screens.AdvisoriesScreen
import com.example.ui.screens.NetworkBgpScreen
import com.example.ui.screens.ProbeLabScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatusDashboardScreen
import com.example.ui.viewmodel.EyeEhViewModel
import kotlinx.serialization.Serializable

@Serializable
object StatusRoute

@Serializable
object ProbesRoute

@Serializable
object NetworkRoute

@Serializable
object AdvisoriesRoute

@Serializable
object SettingsRoute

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
        route = ProbesRoute,
        label = { it.navProbes },
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        tag = "nav_probes"
    ),
    TopLevelDestination(
        route = NetworkRoute,
        label = { it.navNetwork },
        selectedIcon = Icons.Filled.Dns,
        unselectedIcon = Icons.Outlined.Dns,
        tag = "nav_network"
    ),
    TopLevelDestination(
        route = AdvisoriesRoute,
        label = { it.navAdvisories },
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        tag = "nav_advisories"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EyeEhApp(viewModel: EyeEhViewModel) {
    val navController = rememberNavController()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val transport by viewModel.transportInfo.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val advisoriesState by viewModel.advisoriesState.collectAsStateWithLifecycle()
    val probeLabState by viewModel.probeLabState.collectAsStateWithLifecycle()
    val probeHistory by viewModel.probeHistory.collectAsStateWithLifecycle()
    val latestProbeByServiceId by viewModel.latestProbeByServiceId.collectAsStateWithLifecycle()

    val strings = BilingualStrings.forLanguage(preferences.language)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val isTopLevel = currentDest == null ||
        currentDest.hasRoute(StatusRoute::class) ||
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
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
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
                                label = { Text(dest.label(strings)) },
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
                                label = { Text(dest.label(strings)) },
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
                            transport = transport,
                            latestProbeByServiceId = latestProbeByServiceId,
                            strings = strings,
                            onRefresh = { viewModel.refreshDashboard() },
                            onSelectCategory = viewModel::selectCategory,
                            onToggleIssuesOnly = viewModel::toggleIssuesOnly,
                            onSearchChange = viewModel::updateSearchQuery,
                            onServiceClick = { id -> navController.navigate(ServiceDetailRoute(id)) },
                            onQuickProbeService = { svc -> viewModel.probeServiceLocally(svc) },
                            onOpenProbeLab = { navigateTopLevel(ProbesRoute) }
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
                            onRefresh = { viewModel.refreshNetwork() },
                            onAsnSearchChange = viewModel::updateAsnSearchQuery,
                            onRunLocalCaDnssec = viewModel::runLocalCaDnssecChecks
                        )
                    }

                    composable<AdvisoriesRoute> {
                        AdvisoriesScreen(
                            state = advisoriesState,
                            strings = strings,
                            onRefresh = { viewModel.refreshAdvisories() }
                        )
                    }

                    composable<ServiceDetailRoute> { entry ->
                        val route = entry.toRoute<ServiceDetailRoute>()
                        val service = viewModel.findServiceById(route.serviceId)
                        val serviceProbes = probeHistory.filter { it.serviceId == route.serviceId }
                        ServiceDetailScreen(
                            service = service,
                            serviceProbeHistory = serviceProbes,
                            isProbing = dashboardState.activeProbingServiceId == route.serviceId,
                            probeStep = if (dashboardState.activeProbingServiceId == route.serviceId) dashboardState.activeProbeStep else null,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onRunLocalProbe = { svc, type -> viewModel.probeServiceLocally(svc, type) }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onSetLanguage = viewModel::setLanguage,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetAlertsEnabled = viewModel::setAlertsEnabled,
                            onSetPollInterval = viewModel::setPollIntervalMinutes,
                            onSetNotifyDegraded = viewModel::setNotifyOnDegraded,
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
