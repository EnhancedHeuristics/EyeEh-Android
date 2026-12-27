package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LocalProbeResult
import com.example.data.model.MonitoredService
import com.example.data.model.ServiceCategory
import com.example.data.model.StatusSnapshot
import com.example.i18n.AppStrings
import com.example.probe.NetworkTransportInfo
import com.example.ui.components.OfflineCacheBanner
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.TransportPill
import com.example.ui.components.UptimeTicksSparkbar
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.statusColor
import com.example.ui.theme.LocalStatusPalette
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.DashboardUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusDashboardScreen(
    state: DashboardUiState,
    transport: NetworkTransportInfo,
    latestProbeByServiceId: Map<String, LocalProbeResult>,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onToggleIssuesOnly: () -> Unit,
    onSearchChange: (String) -> Unit,
    onServiceClick: (String) -> Unit,
    onQuickProbeService: (MonitoredService) -> Unit,
    onOpenProbeLab: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    val filtered = state.filteredServices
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
                                strings = strings
                            )
                        }

                        if (snapshot.isFromCache) {
                            item(key = "offline_banner") {
                                OfflineCacheBanner(
                                    fetchedAtMs = snapshot.fetchedAtEpochMs,
                                    strings = strings
                                )
                            }
                        }

                        item(key = "search_bar") {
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
                        }

                        item(key = "filter_chips") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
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
                                item(key = "chip_all") {
                                    FilterChip(
                                        selected = state.selectedCategory == null,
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
                                    latestLocalProbe = latestProbeByServiceId[service.id],
                                    isProbingThis = state.activeProbingServiceId == service.id,
                                    probeProgress = if (state.activeProbingServiceId == service.id) state.activeProbeStep?.fraction else null,
                                    strings = strings,
                                    onClick = { onServiceClick(service.id) },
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
private fun DashboardHeroCard(
    snapshot: StatusSnapshot,
    transport: NetworkTransportInfo,
    strings: AppStrings
) {
    val palette = LocalStatusPalette.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_network_hero_1798393432993)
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
                model = R.drawable.img_network_hero_1798393432993,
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
                        text = "${strings.liveFeedBadge} • ${strings.updatedLabel} ${formatRelativeTime(snapshot.fetchedAtEpochMs, strings.isFrench)}",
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
    latestLocalProbe: LocalProbeResult?,
    isProbingThis: Boolean,
    probeProgress: Float?,
    strings: AppStrings,
    onClick: () -> Unit,
    onProbeClick: () -> Unit
) {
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
                verticalAlignment = Alignment.Top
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
                Spacer(Modifier.width(8.dp))
                StatusBadgePill(status = service.status, strings = strings)
            }

            UptimeTicksSparkbar(
                ticks = service.ticks24h,
                fallbackStatus = service.status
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
                    service.uptime24hPct?.let { pct ->
                        Text(
                            text = String.format("%.2f%%", pct),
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
