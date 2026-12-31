package ca.eyeeh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import ca.eyeeh.app.R
import ca.eyeeh.app.data.model.AsnHealthItem
import ca.eyeeh.app.data.model.DnssecPosture
import ca.eyeeh.app.data.model.IxpHealthItem
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.probe.CaDnssecLocalCheck
import ca.eyeeh.app.ui.components.OfflineCacheBanner
import ca.eyeeh.app.ui.components.StatusBadgePill
import ca.eyeeh.app.ui.components.formatRelativeTime
import ca.eyeeh.app.ui.theme.LocalStatusPalette
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle
import ca.eyeeh.app.ui.viewmodel.NetworkUiState
import kotlin.math.hypot

private data class AtlasHubNode(
    val code: String,
    val name: String,
    val city: String,
    val province: String,
    val xFrac: Float,
    val yFrac: Float,
    val probeHost: String
)

private val CanadianAtlasHubs = listOf(
    AtlasHubNode("VANIX", "Vancouver Internet Exchange", "Vancouver", "BC", 0.11f, 0.62f, "vanix.ca"),
    AtlasHubNode("YYCIX", "Calgary Internet Exchange", "Calgary", "AB", 0.25f, 0.56f, "yycix.ca"),
    AtlasHubNode("YEGIX", "Edmonton Internet Exchange", "Edmonton", "AB", 0.28f, 0.36f, "yegix.ca"),
    AtlasHubNode("YWGIX", "Winnipeg Internet Exchange", "Winnipeg", "MB", 0.46f, 0.60f, "mbix.ca"),
    AtlasHubNode("TORIX", "Toronto Internet Exchange", "Toronto", "ON", 0.67f, 0.72f, "www.torix.ca"),
    AtlasHubNode("OTTIX", "Ottawa / CIRA Core", "Ottawa", "ON", 0.74f, 0.56f, "www.cira.ca"),
    AtlasHubNode("QIX", "Quebec Internet Exchange", "Montréal", "QC", 0.81f, 0.50f, "qix.ca"),
    AtlasHubNode("HFXIX", "Halifax Atlantic Exchange", "Halifax", "NS", 0.92f, 0.62f, "hfxix.ca")
)

private val AtlasBackboneEdges = listOf(
    0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 4 to 6, 6 to 7
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkBgpScreen(
    state: NetworkUiState,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onAsnSearchChange: (String) -> Unit,
    onSelectAsnTier: (String?) -> Unit,
    onRunLocalCaDnssec: () -> Unit,
    onProbeAtlasHub: (label: String, host: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_canada_network_hero)
    } else {
        null
    }
    var selectedHubCode by remember { mutableStateOf("TORIX") }
    var atlasMode by remember { mutableStateOf(0) } // 0 = Network & BGP, 1 = Physical Atlas
    var physicalSubTab by remember { mutableStateOf(AtlasCategoryTab.FACILITIES) }
    var physicalSearch by remember { mutableStateOf("") }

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
                item(key = "atlas_mode_toggle") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = atlasMode == 0,
                            onClick = { atlasMode = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("atlas_mode_network")
                        ) {
                            Text(if (strings.isFrench) "Réseau & BGP (CA)" else "Network & BGP", maxLines = 1)
                        }
                        SegmentedButton(
                            selected = atlasMode == 1,
                            onClick = { atlasMode = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("atlas_mode_physical")
                        ) {
                            Text(if (strings.isFrench) "Atlas physique" else "Physical Atlas", maxLines = 1)
                        }
                    }
                }

                item(key = "atlas_interactive_map") {
                    CanadianAtlasMapCard(
                        ixps = state.networkHealth?.ixps.orEmpty(),
                        selectedHubCode = selectedHubCode,
                        previewPainter = previewPainter,
                        strings = strings,
                        onSelectHub = { selectedHubCode = it },
                        onProbeHub = onProbeAtlasHub
                    )
                }

                if (atlasMode == 1) {
                    physicalAtlasItems(
                        atlas = state.atlasDataset,
                        selectedTab = physicalSubTab,
                        searchQuery = physicalSearch,
                        strings = strings,
                        onSelectTab = { physicalSubTab = it },
                        onSearchChange = { physicalSearch = it }
                    )
                } else {
                    if (state.networkHealth?.isFromCache == true || state.networkHealth?.isRegionalPreview == true) {
                        item(key = "network_cache_banner") {
                            OfflineCacheBanner(
                                fetchedAtMs = state.networkHealth.fetchedAtEpochMs,
                                strings = strings,
                                isRegionalPreview = state.networkHealth.isRegionalPreview,
                                generatedAt = state.networkHealth.generatedAt
                            )
                        }
                    }

                    // Local .ca DNSSEC diagnostic card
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
                                        LocalDnssecCheckRow(check = check, isFrench = strings.isFrench)
                                    }
                                }
                            }
                        }
                    }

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
                                    val aggAlgs = net.caDnssec.dnssecAlgorithms?.takeIf { it.isNotEmpty() }
                                    if (aggAlgs != null) {
                                        Text(
                                            text = aggAlgs.joinToString(" • ") {
                                                DnssecPosture.formatAlgorithmSummary(it, strings.isFrench)
                                            },
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        net.caDnssec.dnssecPosture?.let { posture ->
                                            Text(
                                                text = "DNSSEC: ${DnssecPosture.humanPostureLabel(posture, strings.isFrench)}",
                                                style = MonoSmallStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (net.dnsResolvers.isNotEmpty()) {
                                        HorizontalDivider()
                                        net.dnsResolvers.forEach { res ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(res.label, style = MaterialTheme.typography.labelLarge)
                                                    Text(
                                                        text = buildString {
                                                            append(res.provider)
                                                            res.latencyMs?.let { append(" • ${it}ms") }
                                                            res.dnssecAd?.let { append(if (it) " • AD=1" else " • AD=0") }
                                                            res.dnssecAlgorithms?.takeIf { it.isNotEmpty() }?.let { algs ->
                                                                append(" • ")
                                                                append(
                                                                    algs.joinToString(", ") {
                                                                        DnssecPosture.formatAlgorithmSummary(it, strings.isFrench)
                                                                    }
                                                                )
                                                            } ?: res.dnssecPosture?.let { posture ->
                                                                append(" • ")
                                                                append(DnssecPosture.humanPostureLabel(posture, strings.isFrench))
                                                            }
                                                        },
                                                        style = MonoSmallStyle,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                StatusBadgePill(status = res.status, strings = strings)
                                            }
                                        }
                                    }
                                    if (net.vendorDns.isNotEmpty()) {
                                        HorizontalDivider()
                                        val okDns = net.vendorDns.count { it.status == ServiceStatus.OPERATIONAL }
                                        val signed = net.vendorDns.count { it.dnssecAd == true }
                                        Text(
                                            text = "Vendor DoH DNS: $okDns/${net.vendorDns.size} healthy • $signed DNSSEC-signed",
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "${strings.updatedLabel}: ${formatRelativeTime(net.fetchedAtEpochMs, strings.isFrench)}",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (net.ripeAtlas.onlineProbesCa != null || net.countryStats != null) {
                            item(key = "ripe_atlas_card") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                            Text(
                                                text = strings.ripeAtlasTitle,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            StatusBadgePill(status = net.ripeAtlas.status, strings = strings)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(strings.onlineProbesLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = buildString {
                                                        append(net.ripeAtlas.onlineProbesCa?.toString() ?: "—")
                                                        net.ripeAtlas.totalProbesCa?.let { append(" / $it") }
                                                    },
                                                    style = MonoMetricStyle,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Anchors", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = net.ripeAtlas.anchorsConnected?.toString() ?: "—",
                                                    style = MonoMetricStyle,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("CA ASNs (RIS)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = net.countryStats?.asnsRis?.toString() ?: net.asns.size.toString(),
                                                    style = MonoMetricStyle,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        net.countryStats?.let { cs ->
                                            Text(
                                                text = "Canada BGP: ${cs.v4PrefixesRis ?: "—"} IPv4 prefixes • ${cs.v6PrefixesRis ?: "—"} IPv6 prefixes",
                                                style = MonoSmallStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (net.events.isNotEmpty()) {
                            item(key = "net_events_card") {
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
                                            text = if (strings.isFrench) "Événements réseau récents (${net.events.size})" else "Recent Network Events (${net.events.size})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        net.events.take(5).forEachIndexed { idx, ev ->
                                            if (idx > 0) HorizontalDivider()
                                            Text(
                                                text = "${ev.entityName} (${ev.source.uppercase()}) • ${ev.title}",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            if (ev.summary.isNotBlank()) {
                                                Text(
                                                    text = ev.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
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
                                        placeholder = { Text("ASN / ISP / Province (e.g. AS812, Rogers, ON)") },
                                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("asn_search_input")
                                    )
                                    val tiers = listOf(
                                        null to strings.filterAll,
                                        "national" to "National",
                                        "regional" to "Regional",
                                        "independent" to "Independent",
                                        "satellite_infra" to "Satellite / Infra"
                                    )
                                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(tiers) { (tierKey, label) ->
                                            androidx.compose.material3.FilterChip(
                                                selected = state.selectedAsnTier == tierKey,
                                                onClick = { onSelectAsnTier(tierKey) },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }

                            val filteredAsns = net.asns.filter { asn ->
                                val q = state.asnSearchQuery.trim()
                                val matchesQ = q.isEmpty() ||
                                    asn.asn.contains(q, ignoreCase = true) ||
                                    asn.name.contains(q, ignoreCase = true) ||
                                    asn.region.contains(q, ignoreCase = true) ||
                                    asn.provinces.any { it.equals(q, ignoreCase = true) }
                                val matchesTier = state.selectedAsnTier == null ||
                                    asn.tier.equals(state.selectedAsnTier, ignoreCase = true)
                                matchesQ && matchesTier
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
                                ) { CircularProgressIndicator() }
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
                }

                item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CanadianAtlasMapCard(
    ixps: List<IxpHealthItem>,
    selectedHubCode: String,
    previewPainter: androidx.compose.ui.graphics.painter.Painter?,
    strings: AppStrings,
    onSelectHub: (String) -> Unit,
    onProbeHub: (label: String, host: String) -> Unit
) {
    val palette = LocalStatusPalette.current
    val selectedHub = CanadianAtlasHubs.firstOrNull { it.code == selectedHubCode } ?: CanadianAtlasHubs[4]
    val liveMatch = ixps.firstOrNull { ixp ->
        ixp.id.contains(selectedHub.code, ignoreCase = true) ||
            ixp.name.contains(selectedHub.code, ignoreCase = true) ||
            ixp.city.contains(selectedHub.city.take(4), ignoreCase = true)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_canada_network_hero,
                    contentDescription = "Canadian backbone topology map",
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
                                listOf(Color(0x9E0D1117), Color(0xDC0D1117))
                            )
                        )
                )

                // Interactive trans-Canadian IXP & backbone node canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("atlas_interactive_canvas")
                        .pointerInput(ixps) {
                            detectTapGestures { tap ->
                                val nearest = CanadianAtlasHubs.minByOrNull { hub ->
                                    hypot(
                                        tap.x - hub.xFrac * size.width,
                                        tap.y - hub.yFrac * size.height
                                    )
                                }
                                if (nearest != null) {
                                    onSelectHub(nearest.code)
                                }
                            }
                        }
                ) {
                    val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    AtlasBackboneEdges.forEach { (aIdx, bIdx) ->
                        val a = CanadianAtlasHubs[aIdx]
                        val b = CanadianAtlasHubs[bIdx]
                        drawLine(
                            color = Color(0x9934D399),
                            start = Offset(a.xFrac * size.width, a.yFrac * size.height),
                            end = Offset(b.xFrac * size.width, b.yFrac * size.height),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = dashed
                        )
                    }

                    CanadianAtlasHubs.forEach { hub ->
                        val center = Offset(hub.xFrac * size.width, hub.yFrac * size.height)
                        val match = ixps.firstOrNull {
                            it.id.contains(hub.code, ignoreCase = true) ||
                                it.name.contains(hub.code, ignoreCase = true)
                        }
                        val nodeColor = when (match?.status) {
                            ServiceStatus.MAJOR_OUTAGE -> palette.majorOutage
                            ServiceStatus.PARTIAL_OUTAGE -> palette.partialOutage
                            ServiceStatus.DEGRADED -> palette.degraded
                            else -> palette.operational
                        }
                        val isSelected = hub.code == selectedHub.code
                        if (isSelected) {
                            drawCircle(
                                color = Color(0xFFFF6B73).copy(alpha = 0.35f),
                                radius = 16.dp.toPx(),
                                center = center
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                        drawCircle(
                            color = nodeColor,
                            radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
                            center = center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = strings.atlasMapTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.tapNodeHint,
                        style = MonoSmallStyle,
                        color = Color(0xFFCBD5E1)
                    )
                }

                // Hub label badges strip at bottom of map
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("VANIX", "YYCIX", "YWGIX", "TORIX", "QIX", "HFXIX").forEach { code ->
                        val active = code == selectedHub.code
                        Text(
                            text = code,
                            style = MonoSmallStyle,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) Color(0xFFFF6B73) else Color(0xCCCBD5E1)
                        )
                    }
                }
            }

            // Selected Atlas Hub detail footer
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedHub.code} — ${selectedHub.name}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = buildString {
                                append("${selectedHub.city}, ${selectedHub.province}")
                                liveMatch?.peersCount?.let { append(" • $it peers") }
                                liveMatch?.latencyMs?.let { append(" • ${it}ms") }
                            },
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadgePill(
                        status = liveMatch?.status ?: ServiceStatus.OPERATIONAL,
                        strings = strings
                    )
                }

                FilledTonalButton(
                    onClick = { onProbeHub("${selectedHub.code} (${selectedHub.city})", selectedHub.probeHost) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("probe_atlas_hub_${selectedHub.code}")
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.probeLocally}: ${selectedHub.probeHost}")
                }
            }
        }
    }
}

@Composable
private fun LocalDnssecCheckRow(check: CaDnssecLocalCheck, isFrench: Boolean = false) {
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
        if (check.dnssecAlgorithms.isNotEmpty()) {
            val postureColor = when (check.dnssecPosture) {
                DnssecPosture.PQC_READY, DnssecPosture.CNSA_INTERIM_COMPLIANT -> palette.operational
                DnssecPosture.PRE_2028_DEPRECATED, DnssecPosture.TRANSITIONAL -> palette.degraded
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = check.dnssecAlgorithms.joinToString(" • ") {
                    DnssecPosture.formatAlgorithmSummary(it, isFrench)
                },
                style = MonoSmallStyle,
                color = postureColor,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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
