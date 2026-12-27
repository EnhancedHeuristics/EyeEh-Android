package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Widgets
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
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalProbeResult
import com.example.data.model.MonitoredService
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceStatus
import com.example.i18n.AppStrings
import com.example.ui.components.OfflineCacheBanner
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.statusColor
import com.example.ui.theme.LocalStatusPalette
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.ProbeLabUiState

private data class SectorSummary(
    val category: ServiceCategory,
    val services: List<MonitoredService>,
    val worstStatus: ServiceStatus,
    val operationalCount: Int,
    val issuesCount: Int,
    val avgLatencyMs: Int?,
    val avgUptime24h: Double?,
    val localIssuesDetected: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectorsScreen(
    dashboardState: DashboardUiState,
    probeLabState: ProbeLabUiState,
    latestProbeByServiceId: Map<String, LocalProbeResult>,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onOpenSectorInStatus: (ServiceCategory) -> Unit,
    onProbeSector: (ServiceCategory) -> Unit,
    onOpenServiceDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = dashboardState.snapshot
    val services = snapshot?.services.orEmpty()

    val summaries = ServiceCategory.entries
        .mapNotNull { cat ->
            val list = services.filter { it.category == cat }
            if (list.isEmpty() && cat == ServiceCategory.OTHER) return@mapNotNull null
            if (list.isEmpty() && snapshot != null && services.isNotEmpty()) return@mapNotNull null
            val worst = list.maxByOrNull { it.status.severity }?.status ?: ServiceStatus.UNKNOWN
            val opCount = list.count { it.status == ServiceStatus.OPERATIONAL }
            val issueCount = list.count { it.status.isIssue }
            val latencies = list.mapNotNull { it.latencyMs }
            val uptimes = list.mapNotNull { it.uptime24hPct }
            val localIssues = list.count { svc ->
                latestProbeByServiceId[svc.id]?.localStatus?.isIssue == true
            }
            SectorSummary(
                category = cat,
                services = list,
                worstStatus = worst,
                operationalCount = opCount,
                issuesCount = issueCount,
                avgLatencyMs = latencies.takeIf { it.isNotEmpty() }?.average()?.toInt(),
                avgUptime24h = uptimes.takeIf { it.isNotEmpty() }?.average(),
                localIssuesDetected = localIssues
            )
        }
        .sortedByDescending { it.worstStatus.severity }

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "sectors_header") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.sectorsHeroTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.sectorsHeroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (probeLabState.isRunningBatch && probeLabState.batchTotalCount > 0) {
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = {
                                        probeLabState.batchCompletedCount.toFloat() / probeLabState.batchTotalCount.toFloat()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${strings.probingNow} ${probeLabState.batchCompletedCount}/${probeLabState.batchTotalCount}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (snapshot?.isFromCache == true) {
                    item(key = "sectors_offline_banner") {
                        OfflineCacheBanner(
                            fetchedAtMs = snapshot.fetchedAtEpochMs,
                            strings = strings
                        )
                    }
                }

                if (dashboardState.isLoading && snapshot == null) {
                    item(key = "sectors_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    items(summaries, key = { it.category.key }) { summary ->
                        SectorScorecard(
                            summary = summary,
                            isBatchRunning = probeLabState.isRunningBatch,
                            strings = strings,
                            onViewServices = { onOpenSectorInStatus(summary.category) },
                            onProbeSector = { onProbeSector(summary.category) },
                            onOpenService = onOpenServiceDetail
                        )
                    }
                }

                item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SectorScorecard(
    summary: SectorSummary,
    isBatchRunning: Boolean,
    strings: AppStrings,
    onViewServices: () -> Unit,
    onProbeSector: () -> Unit,
    onOpenService: (String) -> Unit
) {
    val palette = LocalStatusPalette.current
    val healthRatio = if (summary.services.isNotEmpty()) {
        summary.operationalCount.toFloat() / summary.services.size.toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sector_card_${summary.category.key}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sectorIcon(summary.category),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.categoryLabel(summary.category),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sectorBrief(summary.category, strings.isFrench),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                StatusBadgePill(status = summary.worstStatus, strings = strings)
            }

            // Sector health progress bar
            LinearProgressIndicator(
                progress = { healthRatio },
                color = if (summary.issuesCount == 0) palette.operational else statusColor(summary.worstStatus),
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
                SectorKpi(
                    label = strings.servicesCountLabel,
                    value = "${summary.operationalCount}/${summary.services.size}",
                    modifier = Modifier.weight(1f)
                )
                SectorKpi(
                    label = strings.avgUptimeLabel,
                    value = summary.avgUptime24h?.let { String.format("%.2f%%", it) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                SectorKpi(
                    label = strings.avgLatencyLabel,
                    value = summary.avgLatencyMs?.let { "${it} ms" } ?: "—",
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.services.isNotEmpty()) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    summary.services.take(4).forEach { svc ->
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
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(statusColor(svc.status))
                                )
                                Text(
                                    text = svc.localizedName(strings.isFrench),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = svc.latencyMs?.let { "${it}ms" } ?: strings.statusLabel(svc.status),
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (summary.services.size > 4) {
                        Text(
                            text = if (strings.isFrench) {
                                "+ ${summary.services.size - 4} autres services dans ce secteur"
                            } else {
                                "+ ${summary.services.size - 4} more services in this sector"
                            },
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onProbeSector,
                    enabled = !isBatchRunning && summary.services.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("probe_sector_${summary.category.key}")
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.probeSectorAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        if (summary.services.size == 1) {
                            onOpenService(summary.services.first().id)
                        } else {
                            onViewServices()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("view_sector_${summary.category.key}")
                ) {
                    Text(strings.viewServicesAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SectorKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MonoMetricStyle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun sectorIcon(category: ServiceCategory): ImageVector = when (category) {
    ServiceCategory.PRODUCTIVITY_CLOUD -> Icons.Outlined.CloudQueue
    ServiceCategory.NETWORK_SECURITY -> Icons.Outlined.Shield
    ServiceCategory.POS_PAYMENTS -> Icons.Outlined.PointOfSale
    ServiceCategory.ACCOUNTING_HR -> Icons.Outlined.AccountBalance
    ServiceCategory.TELECOM_ISP -> Icons.Outlined.Router
    ServiceCategory.SHIPPING_GOV -> Icons.Outlined.LocalShipping
    ServiceCategory.OTHER -> Icons.Outlined.Widgets
}

private fun sectorBrief(category: ServiceCategory, isFrench: Boolean): String = if (isFrench) {
    when (category) {
        ServiceCategory.PRODUCTIVITY_CLOUD -> "Identité OIDC, messagerie d'entreprise, collaboration et infonuagique"
        ServiceCategory.NETWORK_SECURITY -> "DNS, CDN, pare-feu, stockage infonuagique et sécurité physique"
        ServiceCategory.POS_PAYMENTS -> "Terminaux PDV canadiens, Interac, Moneris, Square et commerce en ligne"
        ServiceCategory.ACCOUNTING_HR -> "Plateformes canadiennes de paie, comptabilité et gestion RH"
        ServiceCategory.TELECOM_ISP -> "Dorsales BGP, routage ASN et connectivité des FSI canadiens"
        ServiceCategory.SHIPPING_GOV -> "Postes Canada, messageries et portails gouvernementaux canadiens"
        ServiceCategory.OTHER -> "Services d'infrastructure et plateformes surveillés"
    }
} else {
    when (category) {
        ServiceCategory.PRODUCTIVITY_CLOUD -> "OIDC identity providers, enterprise mail, collaboration & cloud suites"
        ServiceCategory.NETWORK_SECURITY -> "DNS edge, CDN, firewalls, cloud storage & physical security platforms"
        ServiceCategory.POS_PAYMENTS -> "Canadian retail POS, Interac, Moneris, Square & e-commerce gateways"
        ServiceCategory.ACCOUNTING_HR -> "Canadian payroll, accounting, tax & workforce platforms"
        ServiceCategory.TELECOM_ISP -> "Canadian ISP backbones, ASN BGP routing & regional carrier health"
        ServiceCategory.SHIPPING_GOV -> "Canada Post, parcel carriers & federal/provincial digital portals"
        ServiceCategory.OTHER -> "Additional monitored business infrastructure services"
    }
}
