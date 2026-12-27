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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.model.AsnHealthItem
import com.example.data.model.IxpHealthItem
import com.example.i18n.AppStrings
import com.example.probe.CaDnssecLocalCheck
import com.example.ui.components.OfflineCacheBanner
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalStatusPalette
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.NetworkUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkBgpScreen(
    state: NetworkUiState,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onAsnSearchChange: (String) -> Unit,
    onRunLocalCaDnssec: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_network_hero_1798393432993)
    } else {
        null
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "network_hero") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_network_hero_1798393432993,
                                contentDescription = "Canadian backbone topology",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xB30D1117), Color(0xF00D1117))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = strings.networkHeroTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.networkHeroSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (state.networkHealth?.isFromCache == true) {
                    item(key = "network_cache_banner") {
                        OfflineCacheBanner(
                            fetchedAtMs = state.networkHealth.fetchedAtEpochMs,
                            strings = strings
                        )
                    }
                }

                // Local .ca DNSSEC diagnostic card (always works directly from Android!)
                item(key = "local_dnssec_card") {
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.localCaDnssecResults,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Button(
                                onClick = onRunLocalCaDnssec,
                                enabled = !state.isRunningLocalDnssec,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("run_local_ca_dnssec_button")
                            ) {
                                if (state.isRunningLocalDnssec) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.probingNow)
                                } else {
                                    Icon(Icons.Outlined.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.runCaDnssecCheck)
                                }
                            }

                            if (state.localCaDnssecChecks.isNotEmpty()) {
                                state.localCaDnssecChecks.forEachIndexed { idx, check ->
                                    if (idx > 0) HorizontalDivider()
                                    LocalDnssecCheckRow(check = check)
                                }
                            }
                        }
                    }
                }

                // Backend .ca DNSSEC status from /v1/network-ca.json
                state.networkHealth?.let { net ->
                    item(key = "backend_dnssec") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.caDnssecBackendTitle,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    StatusBadgePill(status = net.caDnssec.status, strings = strings)
                                }
                                Text(
                                    text = buildString {
                                        append("AD=${net.caDnssec.adValidated ?: "—"} • RRSIG=${net.caDnssec.rrsigValid ?: "—"}")
                                        if (net.caDnssec.notes.isNotBlank()) append(" • ${net.caDnssec.notes}")
                                    },
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${strings.updatedLabel}: ${formatRelativeTime(net.fetchedAtEpochMs, strings.isFrench)}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (net.ixps.isNotEmpty()) {
                        item(key = "ixp_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "${strings.canadianIxpsTitle} (${net.ixps.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        items(net.ixps, key = { "ixp_${it.id}" }) { ixp ->
                            IxpHealthCard(ixp = ixp, strings = strings)
                        }
                    }

                    if (net.asns.isNotEmpty()) {
                        item(key = "asn_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "${strings.canadianAsnsTitle} (${net.asns.size})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                OutlinedTextField(
                                    value = state.asnSearchQuery,
                                    onValueChange = onAsnSearchChange,
                                    placeholder = { Text("ASN / ISP (e.g. AS812, Rogers, Bell)") },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("asn_search_input")
                                )
                            }
                        }

                        val filteredAsns = net.asns.filter { asn ->
                            val q = state.asnSearchQuery.trim()
                            q.isEmpty() ||
                                asn.asn.contains(q, ignoreCase = true) ||
                                asn.name.contains(q, ignoreCase = true)
                        }
                        items(filteredAsns, key = { "asn_${it.asn}_${it.name}" }) { asn ->
                            AsnHealthCard(asn = asn, strings = strings)
                        }
                    }
                } ?: run {
                    if (state.isLoading) {
                        item(key = "net_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (!state.errorMessage.isNullOrBlank()) {
                        item(key = "net_error") {
                            Text(
                                text = state.errorMessage,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LocalDnssecCheckRow(check: CaDnssecLocalCheck) {
    val palette = LocalStatusPalette.current
    val okColor = if (check.dohAdFlag == true) palette.operational else if (check.systemDnsOk) palette.degraded else palette.majorOutage
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = check.domain,
                style = MonoMetricStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${check.systemDnsMs}ms • ${if (check.dohAdFlag == true) "AD=1 ✓" else "AD=${check.dohAdFlag ?: "?"}"}",
                style = MonoSmallStyle,
                color = okColor,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = check.answerSummary,
            style = MonoSmallStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IxpHealthCard(ixp: IxpHealthItem, strings: AppStrings) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = ixp.name, style = MaterialTheme.typography.titleSmall)
                val details = listOfNotNull(
                    ixp.city.takeIf { it.isNotBlank() },
                    ixp.peersCount?.let { "$it peers" },
                    ixp.latencyMs?.let { "${it}ms" }
                ).joinToString(" • ")
                Text(
                    text = details,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadgePill(status = ixp.status, strings = strings)
        }
    }
}

@Composable
private fun AsnHealthCard(asn: AsnHealthItem, strings: AppStrings) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asn.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${asn.asn} • ${asn.source}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                StatusBadgePill(status = asn.status, strings = strings)
            }

            val stats = listOfNotNull(
                asn.visibilityPct?.let { String.format("Visibility %.1f%%", it) },
                asn.announcedPrefixes?.let { "$it prefixes" },
                if (asn.anomalyDetected) "BGP Anomaly" else null
            ).joinToString(" • ")
            if (stats.isNotBlank()) {
                Text(
                    text = stats,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (asn.notes.isNotBlank()) {
                Text(
                    text = asn.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
