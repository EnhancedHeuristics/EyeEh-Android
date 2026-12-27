package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ServiceStatus
import com.example.data.remote.EyeEhApiClient
import com.example.data.repository.EyeEhRepository
import com.example.i18n.AppStrings
import com.example.ui.components.StatusBadgePill
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.PayloadInspectorState
import kotlinx.coroutines.launch

private data class PublicEndpointSpec(
    val key: String,
    val title: String,
    val path: String,
    val descEn: String,
    val descFr: String
)

private val JsonEndpoints = listOf(
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_STATUS,
        title = "Status Snapshot",
        path = EyeEhApiClient.PATH_STATUS,
        descEn = "Primary snapshot with 24h ticks, active incidents, and vendor advisories",
        descFr = "Instantané principal avec ticks 24 h, incidents actifs et avis fournisseurs"
    ),
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_CATALOG,
        title = "Service Catalog",
        path = EyeEhApiClient.PATH_CATALOG,
        descEn = "Public definitions of 33 monitored Canadian business endpoints",
        descFr = "Définitions publiques des 33 services canadiens surveillés"
    ),
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_NETWORK_CA,
        title = "Canadian Network & BGP",
        path = EyeEhApiClient.PATH_NETWORK_CA,
        descEn = "26 Canadian ASNs (RIPEstat/IODA/RIPE Atlas), IXPs, and .ca DNSSEC",
        descFr = "26 ASN canadiens (RIPEstat/IODA/RIPE Atlas), IXP et DNSSEC .ca"
    ),
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_INCIDENTS,
        title = "Incidents History",
        path = EyeEhApiClient.PATH_INCIDENTS,
        descEn = "Recent sanitized service incidents and vendor disruptions",
        descFr = "Historique récent des incidents et perturbations fournisseurs"
    ),
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_BREACHES,
        title = "Breaches & Cyber Advisories",
        path = EyeEhApiClient.PATH_BREACHES,
        descEn = "10 structured feeds: Canadian data breaches, ransomware, CCCS, OIPC & KEV",
        descFr = "10 flux structurés : fuites canadiennes, rançongiciels, CCCS, OIPC et KEV"
    ),
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_HISTORY_24H,
        title = "24-Hour Rollup",
        path = EyeEhApiClient.PATH_HISTORY_24H,
        descEn = "Hourly coalesced UTC performance & availability rollups",
        descFr = "Agrégations horaires UTC de performance et disponibilité"
    ),
    PublicEndpointSpec(
        key = EyeEhRepository.KEY_HISTORY_90D,
        title = "90-Day Rollup",
        path = EyeEhApiClient.PATH_HISTORY_90D,
        descEn = "Daily UTC availability rollups across the trailing 90 days",
        descFr = "Agrégations quotidiennes UTC sur les 90 derniers jours"
    )
)

private val RssAtomFeeds = listOf(
    PublicEndpointSpec(
        key = "feed_atom",
        title = "Service Status Atom (RFC 4287)",
        path = "/feed.xml",
        descEn = "Plain-text service status and incident Atom feed",
        descFr = "Flux Atom texte brut des statuts et incidents"
    ),
    PublicEndpointSpec(
        key = "feed_rss",
        title = "Service Status RSS 2.0",
        path = "/rss.xml",
        descEn = "RSS 2.0 incident & vendor advisory feed for feed readers",
        descFr = "Flux RSS 2.0 des incidents et avis fournisseurs"
    ),
    PublicEndpointSpec(
        key = "feed_network",
        title = "Canadian Network RSS",
        path = "/network.xml",
        descEn = "BGP, IODA, and Canadian ASN anomaly alerts",
        descFr = "Alertes d'anomalies BGP, IODA et ASN canadiens"
    ),
    PublicEndpointSpec(
        key = "feed_breaches",
        title = "Breaches & Advisories RSS",
        path = "/breaches.xml",
        descEn = "Canadian breaches, ransomware claims, CCCS & KEV alerts",
        descFr = "Fuites canadiennes, rançongiciels, alertes CCCS et KEV"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedsAndMethodologyScreen(
    baseUrl: String,
    inspectorState: PayloadInspectorState,
    strings: AppStrings,
    onBack: () -> Unit,
    onInspectEndpoint: (title: String, cacheKey: String, path: String) -> Unit,
    onDismissInspector: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val cleanBase = baseUrl.trimEnd('/')

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        scope.launch { snackbarHostState.showSnackbar(strings.copiedToast) }
    }

    if (inspectorState.isOpen) {
        AlertDialog(
            onDismissRequest = onDismissInspector,
            title = {
                Column {
                    Text(inspectorState.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = inspectorState.url,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                when {
                    inspectorState.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    inspectorState.errorMessage != null -> {
                        Text(
                            text = inspectorState.errorMessage,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> {
                        val previewText = inspectorState.rawPayload.take(12000)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 380.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = previewText,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissInspector) {
                    Text("OK")
                }
            },
            dismissButton = {
                if (inspectorState.rawPayload.isNotBlank()) {
                    TextButton(
                        onClick = { copyToClipboard(inspectorState.title, inspectorState.rawPayload.take(50000)) }
                    ) {
                        Text(strings.copyUrl)
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.feedsApiTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("feeds_api_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "methodology_card") {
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.methodologySection,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = if (strings.isFrench) {
                                    "EyeEh effectue 32 sondes directes de plateformes, d'API et de découverte OIDC ainsi que la télémétrie BGP (ex. Rogers AS812), 23 flux officiels de fournisseurs et 10 flux de fuites/CCCS — sans se fier aux pages marketing. L'application Android complète ce plan de données R2 par des sondes natives locales (HTTPS/TLS, OIDC, DNS/DNSSEC .ca et TCP RTT) sans suivi ni compte requis (licence MIT — TitanHold/EyeEh)."
                                } else {
                                    "EyeEh runs 32 direct platform, API, and OIDC probes alongside BGP route telemetry (including Rogers AS812), 23 official vendor advisory feeds, and 10 breach/CCCS cyber feeds—never relying on marketing homepages. This Android app pairs that zero-tracking Cloudflare R2 data plane with native on-device HTTPS/TLS, OIDC, .ca DNSSEC, and TCP RTT probes under the MIT license (TitanHold/EyeEh)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "status_legend_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.statusLegendSection,
                                style = MaterialTheme.typography.titleMedium
                            )
                            ServiceStatus.entries.forEach { st ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadgePill(status = st, strings = strings)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = statusDescription(st, strings.isFrench),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "json_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.jsonEndpointsSection, style = MaterialTheme.typography.titleMedium)
                    }
                }

                items(JsonEndpoints, key = { it.key }) { spec ->
                    EndpointCard(
                        spec = spec,
                        fullUrl = "$cleanBase${spec.path}",
                        strings = strings,
                        onInspect = { onInspectEndpoint(spec.title, spec.key, spec.path) },
                        onCopy = { copyToClipboard(spec.title, "$cleanBase${spec.path}") },
                        onOpen = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$cleanBase${spec.path}")))
                            }
                        }
                    )
                }

                item(key = "rss_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.RssFeed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.rssAtomFeedsSection, style = MaterialTheme.typography.titleMedium)
                    }
                }

                items(RssAtomFeeds, key = { it.key }) { spec ->
                    EndpointCard(
                        spec = spec,
                        fullUrl = "$cleanBase${spec.path}",
                        strings = strings,
                        onInspect = { onInspectEndpoint(spec.title, spec.key, spec.path) },
                        onCopy = { copyToClipboard(spec.title, "$cleanBase${spec.path}") },
                        onOpen = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$cleanBase${spec.path}")))
                            }
                        }
                    )
                }

                item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun EndpointCard(
    spec: PublicEndpointSpec,
    fullUrl: String,
    strings: AppStrings,
    onInspect: () -> Unit,
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = spec.path,
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (strings.isFrench) spec.descFr else spec.descEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onInspect,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("inspect_${spec.key}")
                ) {
                    Text(strings.inspectPayload, style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("copy_${spec.key}")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.copyUrl)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onOpen,
                    modifier = Modifier.testTag("open_${spec.key}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = strings.openFeed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun statusDescription(status: ServiceStatus, isFrench: Boolean): String = if (isFrench) {
    when (status) {
        ServiceStatus.OPERATIONAL -> "Sonde directe et télémétrie normales"
        ServiceStatus.DEGRADED -> "Latence élevée ou dégradation détectée"
        ServiceStatus.PARTIAL_OUTAGE -> "Perturbation partielle ou régionale"
        ServiceStatus.MAJOR_OUTAGE -> "Interruption majeure ou échec des sondes"
        ServiceStatus.MAINTENANCE -> "Maintenance planifiée par le fournisseur"
        ServiceStatus.SEE_VENDOR -> "Consultez l'avis officiel du fournisseur"
        ServiceStatus.UNKNOWN -> "Aucune mesure récente disponible"
    }
} else {
    when (status) {
        ServiceStatus.OPERATIONAL -> "Direct probe & telemetry healthy"
        ServiceStatus.DEGRADED -> "Elevated latency or minor degradation"
        ServiceStatus.PARTIAL_OUTAGE -> "Partial or regional disruption"
        ServiceStatus.MAJOR_OUTAGE -> "Major outage or failing probes"
        ServiceStatus.MAINTENANCE -> "Scheduled vendor maintenance"
        ServiceStatus.SEE_VENDOR -> "Check official vendor advisory page"
        ServiceStatus.UNKNOWN -> "No recent telemetry available"
    }
}
