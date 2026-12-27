package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HistoryTimeframe
import com.example.data.model.LocalProbeResult
import com.example.data.model.LocalProbeType
import com.example.data.model.MonitoredService
import com.example.data.model.TickEntry
import com.example.data.remote.EyeEhApiClient
import com.example.i18n.AppStrings
import kotlinx.coroutines.launch
import com.example.probe.ProbeProgressStep
import com.example.ui.components.ComparisonVerdictCard
import com.example.ui.components.LatencyWaterfallBar
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.UptimeTicksSparkbar
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.statusColor
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoSmallStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetailScreen(
    service: MonitoredService?,
    isPinned: Boolean,
    baseUrl: String,
    serviceProbeHistory: List<LocalProbeResult>,
    isProbing: Boolean,
    probeStep: ProbeProgressStep?,
    strings: AppStrings,
    onBack: () -> Unit,
    onTogglePin: (String) -> Unit,
    onRunLocalProbe: (MonitoredService, LocalProbeType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedProbeType by remember { mutableStateOf(LocalProbeType.FULL_SUITE) }
    var timeframe by remember { mutableStateOf(HistoryTimeframe.HOURS_24) }
    var inspectedTick by remember(timeframe) { mutableStateOf<Pair<Int, TickEntry>?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = service?.localizedName(strings.isFrench) ?: strings.serviceDetailsTitle,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("service_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (service != null) {
                        IconButton(
                            onClick = { onTogglePin(service.id) },
                            modifier = Modifier.testTag("detail_pin_button")
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) strings.unpinServiceDesc else strings.pinServiceDesc,
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (service == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (strings.isFrench) "Service introuvable." else "Service not found.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            return@Scaffold
        }

        val latestProbe = serviceProbeHistory.firstOrNull()
        val activeTicks = if (timeframe == HistoryTimeframe.DAYS_90 && service.ticks90d.isNotEmpty()) {
            service.ticks90d
        } else {
            service.ticks24h
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "overview_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = strings.categoryLabel(service.category),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusBadgePill(status = service.status, strings = strings)
                            }

                            val desc = service.localizedSummary(strings.isFrench)
                            if (desc.isNotBlank()) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KpiTile(
                                    label = strings.uptime24h,
                                    value = service.uptime24hPct?.let { String.format("%.2f%%", it) } ?: "—",
                                    modifier = Modifier.weight(1f)
                                )
                                KpiTile(
                                    label = strings.uptime90d,
                                    value = service.uptime90dPct?.let { String.format("%.2f%%", it) } ?: "—",
                                    modifier = Modifier.weight(1f)
                                )
                                KpiTile(
                                    label = strings.latencyLabel,
                                    value = service.latencyMs?.let { "${it} ms" } ?: "—",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.tapTickHint,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SingleChoiceSegmentedButtonRow {
                                    SegmentedButton(
                                        selected = timeframe == HistoryTimeframe.HOURS_24,
                                        onClick = { timeframe = HistoryTimeframe.HOURS_24 },
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                        modifier = Modifier.testTag("detail_timeframe_24h")
                                    ) { Text(strings.timeframe24h) }
                                    SegmentedButton(
                                        selected = timeframe == HistoryTimeframe.DAYS_90,
                                        onClick = { timeframe = HistoryTimeframe.DAYS_90 },
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                        modifier = Modifier.testTag("detail_timeframe_90d")
                                    ) { Text(strings.timeframe90d) }
                                }
                            }

                            UptimeTicksSparkbar(
                                ticks = activeTicks,
                                fallbackStatus = service.status,
                                maxBars = if (timeframe == HistoryTimeframe.DAYS_90) 90 else 24,
                                selectedIndex = inspectedTick?.first,
                                onTickSelected = { idx, entry -> inspectedTick = idx to entry }
                            )

                            inspectedTick?.let { (_, tick) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "UTC: ${tick.timestamp}",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = buildString {
                                            append(strings.statusLabel(tick.status))
                                            tick.latencyMs?.let { append(" • ${it}ms") }
                                        },
                                        style = MonoSmallStyle,
                                        color = statusColor(tick.status),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            service.probeTargetUrl?.let { target ->
                                Text(
                                    text = "${service.probeMethod} • $target",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val diagMeta = listOfNotNull(
                                service.confidenceLevel?.takeIf { it.isNotBlank() }?.let { "Confidence: $it" },
                                service.suspectedCause?.takeIf { it.isNotBlank() }?.let { "Cause: $it" },
                                if (service.caCloudRegions.isNotEmpty()) "CA Regions: ${service.caCloudRegions.joinToString(", ")}" else null
                            ).joinToString(" • ")
                            if (diagMeta.isNotBlank()) {
                                Text(
                                    text = diagMeta,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                service.vendorStatusUrl?.let { vendorUrl ->
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vendorUrl)))
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("open_vendor_status_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.vendorStatusPage, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val badgeUrl = EyeEhApiClient.statusBadgeUrl(baseUrl, service.id)
                                        copyToClipboard(
                                            context,
                                            "EyeEh SVG Badge",
                                            "![${service.nameEn} status]($badgeUrl)"
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (strings.isFrench) "Badge SVG copié." else "SVG status badge markdown copied."
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("copy_service_svg_badge_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("SVG Badge", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                item(key = "local_probe_controls") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.localVsBackend,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(LocalProbeType.entries) { type ->
                                    FilterChip(
                                        selected = selectedProbeType == type,
                                        onClick = { selectedProbeType = type },
                                        label = { Text(strings.probeTypeLabel(type)) },
                                        modifier = Modifier.testTag("detail_probe_type_${type.code}")
                                    )
                                }
                            }

                            Button(
                                onClick = { onRunLocalProbe(service, selectedProbeType) },
                                enabled = !isProbing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_run_local_probe_button")
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isProbing) "${strings.probingNow} ${probeStep?.phaseLabel.orEmpty()}" else strings.runLocalProbe)
                            }

                            if (isProbing && probeStep != null) {
                                LinearProgressIndicator(
                                    progress = { probeStep.fraction },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (latestProbe != null) {
                                ComparisonVerdictCard(
                                    verdict = latestProbe.comparisonVerdict,
                                    backendStatus = latestProbe.backendStatus,
                                    localStatus = latestProbe.localStatus,
                                    strings = strings
                                )
                                LatencyWaterfallBar(probe = latestProbe, strings = strings)

                                HorizontalDivider()

                                ProbeDetailSpecsGrid(probe = latestProbe, strings = strings)
                            }
                        }
                    }
                }

                if (serviceProbeHistory.size > 1) {
                    item(key = "history_header") {
                        Text(
                            text = strings.probeHistoryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(serviceProbeHistory.drop(1), key = { it.id }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${strings.probeTypeLabel(item.probeType)} • ${item.transportType}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "${strings.verdictLabel(item.comparisonVerdict)} • ${formatRelativeTime(item.timestampMs, strings.isFrench)}",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.totalMs?.let { "${it}ms" } ?: "—",
                                    style = MonoMetricStyle,
                                    color = statusColor(item.localStatus),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMetricStyle,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ProbeDetailSpecsGrid(probe: LocalProbeResult, strings: AppStrings) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        probe.httpStatusCode?.let { code ->
            SpecRow("HTTP / TLS", "$code ${probe.tlsVersion ?: ""}".trim())
        }
        probe.dohDnssecAd?.let { ad ->
            SpecRow(strings.dnssecLabel, "${if (ad) "AD=1 (Validated)" else "AD=0"} • ${probe.dohAnswerSummary.orEmpty()}")
        }
        probe.oidcValid?.let { ok ->
            SpecRow(strings.oidcLabel, "${if (ok) "Valid" else "Invalid"} • ${probe.oidcIssuer ?: "—"}")
        }
        if (probe.tcpSamplesMs.isNotEmpty()) {
            SpecRow(strings.tcpSamplesLabel, probe.tcpSamplesMs.joinToString(" / ") { "${it}ms" })
        }
        if (probe.resolvedIps.isNotEmpty()) {
            SpecRow(strings.resolvedIpsLabel, probe.resolvedIps.take(3).joinToString(", "))
        }
        SpecRow(strings.transportLabel, "${probe.transportType} • ${formatRelativeTime(probe.timestampMs, strings.isFrench)}")
        probe.errorMessage?.let { err ->
            Text(
                text = err,
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(124.dp)
        )
        Text(
            text = value,
            style = MonoSmallStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
