package ca.eyeeh.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import ca.eyeeh.app.R
import ca.eyeeh.app.data.model.HistoryTimeframe
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.MonitoredService
import ca.eyeeh.app.data.model.ServiceCategory
import ca.eyeeh.app.data.model.StatusSnapshot
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.probe.NetworkTransportInfo
import ca.eyeeh.app.ui.components.OfflineCacheBanner
import ca.eyeeh.app.ui.components.StatusBadgePill
import ca.eyeeh.app.ui.components.TransportPill
import ca.eyeeh.app.ui.components.UptimeTicksSparkbar
import ca.eyeeh.app.ui.components.formatClockTimestamp
import ca.eyeeh.app.ui.components.statusColor
import ca.eyeeh.app.ui.theme.LocalStatusPalette
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle
import ca.eyeeh.app.ui.viewmodel.DashboardUiState
import ca.eyeeh.app.ui.viewmodel.RegionCheckUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusDashboardScreen(
    state: DashboardUiState,
    regionCheckState: RegionCheckUiState,
    regionNoticeEnabled: Boolean,
    transport: NetworkTransportInfo,
    pinnedServiceIds: Set<String>,
    useUtcTime: Boolean,
    latestProbeByServiceId: Map<String, LocalProbeResult>,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onDismissRegionNotice: () -> Unit,
    onRecheckRegion: () -> Unit,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onClearSectorSlug: () -> Unit,
    onToggleIssuesOnly: () -> Unit,
    onTogglePinnedOnly: () -> Unit,
    onSelectTimeframe: (HistoryTimeframe) -> Unit,
    onTogglePinService: (String) -> Unit,
    onClearWatchlist: () -> Unit,
    onShareWatchlistUrl: () -> String,
    onImportWatchlist: (String) -> Int,
    onProbePinnedWatchlist: () -> Unit,
    onSearchChange: (String) -> Unit,
    onServiceClick: (String) -> Unit,
    onQuickProbeService: (MonitoredService) -> Unit,
    onOpenProbeLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importInput by remember { mutableStateOf("") }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(strings.importWatchlistLink) },
            text = {
                OutlinedTextField(
                    value = importInput,
                    onValueChange = { importInput = it },
                    placeholder = { Text(strings.watchlistImportHint) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watchlist_import_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportWatchlist(importInput)
                        importInput = ""
                        showImportDialog = false
                    },
                    modifier = Modifier.testTag("watchlist_import_confirm_button")
                ) { Text(strings.importAction) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                state.isLoading && state.snapshot == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "data.eyeeh.ca/v1/status.json",
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                state.snapshot == null -> {
                    BackendErrorEmptyState(
                        errorMessage = state.errorMessage,
                        strings = strings,
                        onRetry = onRefresh,
                        onOpenProbeLab = onOpenProbeLab
                    )
                }

                else -> {
                    val snapshot = state.snapshot
                    val pinnedServices = snapshot.services.filter { it.id in pinnedServiceIds }
                    val filtered = state.filteredServices(pinnedServiceIds)
                    val availableCategories = ServiceCategory.entries.filter { cat ->
                        snapshot.services.any { it.category == cat }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "hero") {
                            DashboardHeroCard(
                                snapshot = snapshot,
                                transport = transport,
                                useUtcTime = useUtcTime,
                                strings = strings
                            )
                        }

                        if (snapshot.isFromCache || snapshot.isRegionalPreview) {
                            item(key = "offline_banner") {
                                OfflineCacheBanner(
                                    fetchedAtMs = snapshot.fetchedAtEpochMs,
                                    strings = strings,
                                    isRegionalPreview = snapshot.isRegionalPreview,
                                    generatedAt = snapshot.generatedAt
                                )
                            }
                        }

                        if (regionNoticeEnabled &&
                            !regionCheckState.isDismissedForSession &&
                            regionCheckState.result.shouldShowOutsideCanadaNotice
                        ) {
                            item(key = "canadian_region_notice") {
                                CanadianRegionNoticeCard(
                                    regionState = regionCheckState,
                                    strings = strings,
                                    onRecheck = onRecheckRegion,
                                    onDismiss = onDismissRegionNotice
                                )
                            }
                        }

                        // Pinned Watchlist card (eyeeh.ca ?watch= parity)
                        item(key = "pinned_watchlist_card") {
                            PinnedWatchlistBarCard(
                                pinnedServices = pinnedServices,
                                strings = strings,
                                onOpenService = onServiceClick,
                                onProbePinned = onProbePinnedWatchlist,
                                onShareLink = {
                                    val shareUrl = onShareWatchlistUrl()
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "EyeEh Watchlist")
                                        putExtra(Intent.EXTRA_TEXT, shareUrl)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.shareWatchlistLink))
                                },
                                onImportClick = { showImportDialog = true },
                                onClear = onClearWatchlist
                            )
                        }

                        // Search + 24h / 90d timeframe selector
                        item(key = "search_and_timeframe") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = state.searchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = { Text(strings.searchServicesHint) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = strings.searchServicesHint
                                        )
                                    },
                                    trailingIcon = {
                                        if (state.searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { onSearchChange("") },
                                                modifier = Modifier.testTag("clear_search_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Clear,
                                                    contentDescription = "Clear search"
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("service_search_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${filtered.size} / ${snapshot.services.size} • ${if (useUtcTime) strings.utcTimeLabel else strings.localTimeLabel}",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SingleChoiceSegmentedButtonRow {
                                        SegmentedButton(
                                            selected = state.selectedTimeframe == HistoryTimeframe.HOURS_24,
                                            onClick = { onSelectTimeframe(HistoryTimeframe.HOURS_24) },
                                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                            modifier = Modifier.testTag("timeframe_24h_button")
                                        ) { Text(strings.timeframe24h) }
                                        SegmentedButton(
                                            selected = state.selectedTimeframe == HistoryTimeframe.DAYS_90,
                                            onClick = { onSelectTimeframe(HistoryTimeframe.DAYS_90) },
                                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                            modifier = Modifier.testTag("timeframe_90d_button")
                                        ) { Text(strings.timeframe90d) }
                                    }
                                }
                            }
                        }

                        item(key = "filter_chips") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                if (pinnedServiceIds.isNotEmpty()) {
                                    item(key = "chip_pinned") {
                                        FilterChip(
                                            selected = state.pinnedOnly,
                                            onClick = onTogglePinnedOnly,
                                            label = { Text("${strings.pinnedOnlyChip} (${pinnedServiceIds.size})") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.PushPin,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            modifier = Modifier.testTag("filter_pinned_only_chip")
                                        )
                                    }
                                }
                                item(key = "chip_issues") {
                                    FilterChip(
                                        selected = state.issuesOnly,
                                        onClick = onToggleIssuesOnly,
                                        label = { Text(strings.issuesOnly) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.WarningAmber,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("filter_issues_only_chip")
                                    )
                                }
                                if (state.selectedSectorSlug != null) {
                                    item(key = "chip_active_sector_edition") {
                                        FilterChip(
                                            selected = true,
                                            onClick = onClearSectorSlug,
                                            label = {
                                                Text(
                                                    "${if (strings.isFrench) "Édition" else "Edition"}: ${state.selectedSectorSlug}"
                                                )
                                            },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Clear,
                                                    contentDescription = "Clear edition filter",
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            modifier = Modifier.testTag("clear_active_sector_chip")
                                        )
                                    }
                                }
                                item(key = "chip_all") {
                                    FilterChip(
                                        selected = state.selectedCategory == null && state.selectedSectorSlug == null,
                                        onClick = { onSelectCategory(null) },
                                        label = { Text(strings.allSectors) },
                                        modifier = Modifier.testTag("filter_all_sectors_chip")
                                    )
                                }
                                items(availableCategories, key = { it.key }) { cat ->
                                    FilterChip(
                                        selected = state.selectedCategory == cat,
                                        onClick = {
                                            onSelectCategory(if (state.selectedCategory == cat) null else cat)
                                        },
                                        label = { Text(strings.categoryLabel(cat)) },
                                        modifier = Modifier.testTag("filter_sector_${cat.key}")
                                    )
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item(key = "empty_filtered") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Radar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = if (strings.isFrench) "Aucun service ne correspond aux filtres." else "No services match the current filters.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { service ->
                                ServiceStatusCard(
                                    service = service,
                                    timeframe = state.selectedTimeframe,
                                    isPinned = service.id in pinnedServiceIds,
                                    latestLocalProbe = latestProbeByServiceId[service.id],
                                    isProbingThis = state.activeProbingServiceId == service.id,
                                    probeProgress = if (state.activeProbingServiceId == service.id) state.activeProbeStep?.fraction else null,
                                    strings = strings,
                                    onClick = { onServiceClick(service.id) },
                                    onTogglePin = { onTogglePinService(service.id) },
                                    onProbeClick = { onQuickProbeService(service) }
                                )
                            }
                        }

                        item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CanadianRegionNoticeCard(
    regionState: RegionCheckUiState,
    strings: AppStrings,
    onRecheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val country = regionState.result.detectedCountryCode ?: "—"
    val colo = regionState.result.edgeColo
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("canadian_region_notice_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (strings.isFrench) {
                            "Avis de région — Service axé sur le Canada"
                        } else {
                            "Region Notice — Canada-Focused Service"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = listOfNotNull(country, colo).joinToString(" • "),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = if (strings.isFrench) {
                    "Votre connexion semble provenir de l'extérieur du Canada ($country). EyeEh est conçu pour les utilisateurs et réseaux canadiens : les sondes locales refléteront votre réseau actuel, mais l'accès reste entièrement disponible."
                } else {
                    "Your connection appears to be outside Canada ($country). EyeEh is built for Canadian users and networks—local device probes will reflect your current network route, while full dashboard access remains available."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onRecheck,
                    enabled = !regionState.isChecking,
                    modifier = Modifier.testTag("region_notice_recheck_button")
                ) {
                    Text(if (strings.isFrench) "Revérifier" else "Re-check")
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("region_notice_dismiss_button")
                ) {
                    Text(if (strings.isFrench) "Continuer" else "Continue")
                }
            }
        }
    }
}

@Composable
private fun PinnedWatchlistBarCard(
    pinnedServices: List<MonitoredService>,
    strings: AppStrings,
    onOpenService: (String) -> Unit,
    onProbePinned: () -> Unit,
    onShareLink: () -> Unit,
    onImportClick: () -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${strings.pinnedWatchlistTitle} (${pinnedServices.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onImportClick,
                        modifier = Modifier.testTag("import_watchlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = strings.importWatchlistLink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (pinnedServices.isNotEmpty()) {
                        IconButton(
                            onClick = onShareLink,
                            modifier = Modifier.testTag("share_watchlist_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.shareWatchlistLink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        TextButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("clear_watchlist_button")
                        ) {
                            Text(strings.clearWatchlist)
                        }
                    }
                }
            }

            if (pinnedServices.isEmpty()) {
                Text(
                    text = if (strings.isFrench) {
                        "Épinglez vos services essentiels ou importez un lien eyeeh.ca/?watch=... pour un suivi rapide."
                    } else {
                        "Pin critical services below or import an eyeeh.ca/?watch=... link for quick tracking and watchlist-only alerts."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pinnedServices, key = { "pin_${it.id}" }) { svc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clickable { onOpenService(svc.id) }
                                .testTag("pinned_pill_${svc.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(statusColor(svc.status))
                                )
                                Text(
                                    text = svc.localizedName(strings.isFrench),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onProbePinned,
                    modifier = Modifier.testTag("probe_pinned_watchlist_button")
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.probePinnedAction} (${pinnedServices.size})")
                }
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    snapshot: StatusSnapshot,
    transport: NetworkTransportInfo,
    useUtcTime: Boolean,
    strings: AppStrings
) {
    val palette = LocalStatusPalette.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_canada_network_hero)
    } else {
        null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_canada_network_hero,
                contentDescription = "Canadian network telemetry artwork",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEC0D1117),
                                Color(0xD80D1117),
                                Color(0x8A0D1117)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadgePill(status = snapshot.overallStatus, strings = strings)
                    TransportPill(transport = transport)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.appTagline,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (snapshot.isRegionalPreview) {
                            val stamp = snapshot.generatedAt.take(16).replace("T", " ")
                            "${strings.regionalPreviewBanner}${if (stamp.isNotBlank()) " • $stamp UTC" else ""}"
                        } else {
                            "${strings.liveFeedBadge} • ${strings.updatedLabel} ${formatClockTimestamp(snapshot.fetchedAtEpochMs, useUtcTime)}"
                        },
                        style = MonoSmallStyle,
                        color = Color(0xFFCBD5E1)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMetricPill(
                        count = snapshot.operationalCount,
                        label = strings.operationalCountLabel,
                        accent = palette.operational,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        count = snapshot.degradedCount,
                        label = strings.degradedCountLabel,
                        accent = palette.degraded,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        count = snapshot.outageCount,
                        label = strings.outageCountLabel,
                        accent = palette.majorOutage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    count: Int,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xA6161B22))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = count.toString(),
            style = MonoMetricStyle,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFE2E8F0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ServiceStatusCard(
    service: MonitoredService,
    timeframe: HistoryTimeframe,
    isPinned: Boolean,
    latestLocalProbe: LocalProbeResult?,
    isProbingThis: Boolean,
    probeProgress: Float?,
    strings: AppStrings,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onProbeClick: () -> Unit
) {
    val activeTicks = if (timeframe == HistoryTimeframe.DAYS_90 && service.ticks90d.isNotEmpty()) {
        service.ticks90d
    } else {
        service.ticks24h
    }
    val activeUptime = if (timeframe == HistoryTimeframe.DAYS_90) {
        service.uptime90dPct ?: service.uptime24hPct
    } else {
        service.uptime24hPct
    }
    val maxBars = if (timeframe == HistoryTimeframe.DAYS_90) 90 else 24

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_card_${service.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = service.localizedName(strings.isFrench),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.categoryLabel(service.category),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("pin_service_${service.id}")
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) strings.unpinServiceDesc else strings.pinServiceDesc,
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                StatusBadgePill(status = service.status, strings = strings)
            }

            UptimeTicksSparkbar(
                ticks = activeTicks,
                fallbackStatus = service.status,
                maxBars = maxBars
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    service.latencyMs?.let { lat ->
                        Text(
                            text = "${lat}ms",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    activeUptime?.let { pct ->
                        Text(
                            text = "${if (timeframe == HistoryTimeframe.DAYS_90) "90d" else "24h"} ${String.format("%.2f%%", pct)}",
                            style = MonoSmallStyle,
                            color = statusColor(service.status)
                        )
                    }
                    Text(
                        text = service.probeMethod,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = onProbeClick,
                    enabled = !isProbingThis,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("probe_service_${service.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = strings.probeLocally,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isProbingThis) strings.probingNow else strings.probeLocally,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (isProbingThis && probeProgress != null) {
                LinearProgressIndicator(
                    progress = { probeProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            if (latestLocalProbe != null) {
                val verdictColor = statusColor(latestLocalProbe.localStatus)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.thisDevice}: ${strings.verdictLabel(latestLocalProbe.comparisonVerdict)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = verdictColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    latestLocalProbe.totalMs?.let { ms ->
                        Text(
                            text = "${ms}ms • ${latestLocalProbe.transportType}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackendErrorEmptyState(
    errorMessage: String?,
    strings: AppStrings,
    onRetry: () -> Unit,
    onOpenProbeLab: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = strings.backendUnavailableTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.backendUnavailableDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = errorMessage,
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_backend_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.retry)
            }
            OutlinedButton(
                onClick = onOpenProbeLab,
                modifier = Modifier.testTag("open_probe_lab_fallback_button")
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.openProbeLab)
            }
        }
    }
}
