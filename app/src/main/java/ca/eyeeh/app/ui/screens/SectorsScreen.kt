package ca.eyeeh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.eyeeh.app.data.model.AsnHealthItem
import ca.eyeeh.app.data.model.CanadianRegion
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.MonitoredService
import ca.eyeeh.app.data.model.SectorEdition
import ca.eyeeh.app.data.model.ServiceCategory
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.ui.components.OfflineCacheBanner
import ca.eyeeh.app.ui.components.StatusBadgePill
import ca.eyeeh.app.ui.components.statusColor
import ca.eyeeh.app.ui.theme.LocalStatusPalette
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle
import ca.eyeeh.app.ui.viewmodel.DashboardUiState
import ca.eyeeh.app.ui.viewmodel.ProbeLabUiState
import ca.eyeeh.app.ui.viewmodel.SectorsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectorsScreen(
    dashboardState: DashboardUiState,
    sectorsState: SectorsUiState,
    canadianAsns: List<AsnHealthItem>,
    probeLabState: ProbeLabUiState,
    latestProbeByServiceId: Map<String, LocalProbeResult>,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onOpenSectorEditionInStatus: (String) -> Unit,
    onOpenCategoryInStatus: (ServiceCategory) -> Unit,
    onProbeSectorEdition: (SectorEdition) -> Unit,
    onProbeCategory: (ServiceCategory) -> Unit,
    onOpenKnowledgeDomain: (String) -> Unit,
    onOpenRegionInAtlas: (String) -> Unit,
    onOpenServiceDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = dashboardState.snapshot
    val services = snapshot?.services.orEmpty()
    val servicesById = remember(services) { services.associateBy { it.id } }
    val asnsByNumber = remember(canadianAsns) { canadianAsns.mapNotNull { a -> a.asnNumber?.let { it to a } }.toMap() }
    var selectedTab by remember { mutableIntStateOf(0) }

    PullToRefreshBox(
        isRefreshing = dashboardState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "sectors_hero") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.sectorsHeroTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (strings.isFrench) {
                                    "10 éditions sectorielles réglementées et les 13 provinces et territoires du Canada — avec cibles SLA, sondes locales par secteur et guides associés."
                                } else {
                                    "10 Canadian industry sector editions and all 13 provinces & territories — with SLA targets, one-tap local sector sweeps, and linked regulatory playbooks."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("sectors_tab_editions")
                                ) {
                                    Text(
                                        if (strings.isFrench) "10 Éditions (${sectorsState.sectorEditions.size.coerceAtLeast(6)})"
                                        else "10 Editions (${sectorsState.sectorEditions.size.coerceAtLeast(6)})",
                                        maxLines = 1
                                    )
                                }
                                SegmentedButton(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("sectors_tab_regions")
                                ) {
                                    Text(
                                        if (strings.isFrench) "13 Régions (${sectorsState.regions.size})"
                                        else "13 Regions (${sectorsState.regions.size})",
                                        maxLines = 1
                                    )
                                }
                            }
                            if (probeLabState.isRunningBatch && probeLabState.batchTotalCount > 0) {
                                LinearProgressIndicator(
                                    progress = { probeLabState.batchCompletedCount.toFloat() / probeLabState.batchTotalCount.toFloat() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${strings.runningBatch} ${probeLabState.batchCompletedCount}/${probeLabState.batchTotalCount}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (snapshot?.isFromCache == true || snapshot?.isRegionalPreview == true) {
                    item(key = "sectors_cache") {
                        OfflineCacheBanner(
                            fetchedAtMs = snapshot.fetchedAtEpochMs,
                            strings = strings,
                            isRegionalPreview = snapshot.isRegionalPreview,
                            generatedAt = snapshot.generatedAt
                        )
                    }
                }

                if (selectedTab == 0) {
                    if (sectorsState.sectorEditions.isNotEmpty()) {
                        items(sectorsState.sectorEditions, key = { it.slug }) { edition ->
                            val matchedServices = edition.allServiceSlugs.mapNotNull { servicesById[it] }
                                .ifEmpty { services.filter { edition.slug in it.sectorTags } }
                            SectorEditionCard(
                                edition = edition,
                                matchedServices = matchedServices,
                                latestProbeByServiceId = latestProbeByServiceId,
                                isBatchRunning = probeLabState.isRunningBatch,
                                strings = strings,
                                onViewServices = { onOpenSectorEditionInStatus(edition.slug) },
                                onProbeSector = { onProbeSectorEdition(edition) },
                                onOpenPlaybook = { edition.kbSlug?.let(onOpenKnowledgeDomain) },
                                onOpenServiceDetail = onOpenServiceDetail
                            )
                        }
                    } else if (dashboardState.isLoading && services.isEmpty()) {
                        item(key = "sectors_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(36.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                    } else {
                        // Fallback category cards while sectors.json loads
                        val fallbackCats = ServiceCategory.entries.filter { c -> services.any { it.category == c } }
                        items(fallbackCats, key = { it.key }) { cat ->
                            val list = services.filter { it.category == cat }
                            FallbackCategoryCard(
                                category = cat,
                                services = list,
                                isBatchRunning = probeLabState.isRunningBatch,
                                strings = strings,
                                onViewServices = { onOpenCategoryInStatus(cat) },
                                onProbeSector = { onProbeCategory(cat) }
                            )
                        }
                    }
                } else {
                    if (sectorsState.regions.isEmpty()) {
                        item(key = "regions_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                    } else {
                        items(sectorsState.regions, key = { it.code }) { region ->
                            val regionAsns = region.primaryAsns.mapNotNull { asnsByNumber[it] }
                                .ifEmpty { canadianAsns.filter { region.code in it.provinces } }
                            RegionJurisdictionCard(
                                region = region,
                                regionAsns = regionAsns,
                                strings = strings,
                                onOpenInAtlas = { onOpenRegionInAtlas(region.code) }
                            )
                        }
                    }
                }

                item(key = "sectors_bottom") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SectorEditionCard(
    edition: SectorEdition,
    matchedServices: List<MonitoredService>,
    latestProbeByServiceId: Map<String, LocalProbeResult>,
    isBatchRunning: Boolean,
    strings: AppStrings,
    onViewServices: () -> Unit,
    onProbeSector: () -> Unit,
    onOpenPlaybook: () -> Unit,
    onOpenServiceDetail: (String) -> Unit
) {
    val palette = LocalStatusPalette.current
    val polled = matchedServices.filter { !it.isLinkOnly }
    val opCount = polled.count { it.status == ServiceStatus.OPERATIONAL }
    val issueCount = polled.count { it.status.isIssue }
    val worstStatus = polled.maxByOrNull { it.status.severity }?.status
        ?: if (matchedServices.isNotEmpty()) ServiceStatus.OPERATIONAL else ServiceStatus.OPERATIONAL
    val healthRatio = if (polled.isEmpty()) 1f else opCount.toFloat() / polled.size.toFloat()
    val latencies = matchedServices.mapNotNull { it.latencyMs }
    val avgLatency = latencies.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val uptimes = matchedServices.mapNotNull { it.uptime24hPct }
    val avgUptime = uptimes.takeIf { it.isNotEmpty() }?.average()
    val localIssues = matchedServices.count { latestProbeByServiceId[it.id]?.localStatus?.isIssue == true }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sector_card_${edition.slug}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (issueCount > 0 || localIssues > 0) 1.5.dp else 1.dp,
            color = if (issueCount > 0) statusColor(worstStatus) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = edition.code,
                            style = MonoSmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = edition.localizedName(strings.isFrench),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${edition.criticalSlugs.size} critical • ${edition.allServiceSlugs.size} tracked" +
                                (edition.slaTargetPct?.let { " • SLA ${it}%" } ?: ""),
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                StatusBadgePill(status = worstStatus, strings = strings)
            }

            Text(
                text = edition.localizedTagline(strings.isFrench),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (edition.frameworks.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(edition.frameworks.take(5)) { fw ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = fw,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { healthRatio },
                color = if (issueCount > 0) statusColor(worstStatus) else palette.operational,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.avgUptimeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = avgUptime?.let { String.format("%.2f%%", it) } ?: "—",
                        style = MonoMetricStyle,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.avgLatencyLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = avgLatency?.let { "${it} ms" } ?: "—",
                        style = MonoMetricStyle,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("BYOS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${edition.byosPresets.size} presets",
                        style = MonoSmallStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (matchedServices.isNotEmpty()) {
                HorizontalDivider()
                matchedServices.take(3).forEach { svc ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = svc.localizedName(strings.isFrench),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onOpenServiceDetail(svc.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = svc.latencyMs?.let { "${it}ms" } ?: strings.statusLabel(svc.status),
                                style = MonoSmallStyle,
                                color = statusColor(svc.status)
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onProbeSector,
                    enabled = !isBatchRunning && matchedServices.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("probe_sector_${edition.slug}")
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.probeSectorAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onViewServices,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("view_sector_${edition.slug}")
                ) {
                    Text(strings.viewServicesAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (edition.kbSlug != null) {
                TextButton(
                    onClick = onOpenPlaybook,
                    modifier = Modifier.testTag("open_sector_kb_${edition.slug}")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.isFrench) {
                            edition.kbTitleFr ?: "Ouvrir le guide réglementaire"
                        } else {
                            edition.kbTitleEn ?: "Open Regulatory Playbook"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionJurisdictionCard(
    region: CanadianRegion,
    regionAsns: List<AsnHealthItem>,
    strings: AppStrings,
    onOpenInAtlas: () -> Unit
) {
    val worstStatus = regionAsns.maxByOrNull { it.status.severity }?.status ?: ServiceStatus.OPERATIONAL
    val opCount = regionAsns.count { it.status == ServiceStatus.OPERATIONAL }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("region_card_${region.code}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = region.code,
                            style = MonoSmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column {
                        Text(
                            text = region.localizedName(strings.isFrench),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${if (strings.isFrench) region.capitalFr else region.capitalEn} • ${region.primaryAsns.size} primary ASNs",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusBadgePill(status = worstStatus, strings = strings)
            }

            if (regionAsns.isNotEmpty()) {
                Text(
                    text = "$opCount/${regionAsns.size} ASNs operational • " +
                        regionAsns.take(4).joinToString(", ") { "${it.name} (${it.asn})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(
                onClick = onOpenInAtlas,
                modifier = Modifier.testTag("region_atlas_${region.code}")
            ) {
                Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (strings.isFrench) "Voir BGP & Atlas (${region.code})" else "Inspect ${region.code} BGP & Atlas")
            }
        }
    }
}

@Composable
private fun FallbackCategoryCard(
    category: ServiceCategory,
    services: List<MonitoredService>,
    isBatchRunning: Boolean,
    strings: AppStrings,
    onViewServices: () -> Unit,
    onProbeSector: () -> Unit
) {
    val worst = services.maxByOrNull { it.status.severity }?.status ?: ServiceStatus.OPERATIONAL
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.categoryLabel(category), style = MaterialTheme.typography.titleMedium)
                StatusBadgePill(status = worst, strings = strings)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onProbeSector, enabled = !isBatchRunning, modifier = Modifier.weight(1f)) {
                    Text(strings.probeSectorAction)
                }
                OutlinedButton(onClick = onViewServices, modifier = Modifier.weight(1f)) {
                    Text(strings.viewServicesAction)
                }
            }
        }
    }
}
