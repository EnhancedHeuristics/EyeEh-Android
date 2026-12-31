package ca.eyeeh.app.ui.screens

import android.Manifest
import android.os.Build
import ca.eyeeh.app.BuildConfig
import ca.eyeeh.app.util.SafeUriOpener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.eyeeh.app.data.model.AppLanguage
import ca.eyeeh.app.data.model.AppThemeMode
import ca.eyeeh.app.data.model.BreachAdvisoryItem
import ca.eyeeh.app.data.model.IncidentItem
import ca.eyeeh.app.data.model.UserPreferences
import ca.eyeeh.app.data.model.VendorAdvisoryItem
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.probe.RegionCheckStatus
import ca.eyeeh.app.ui.components.StatusBadgePill
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle
import ca.eyeeh.app.ui.viewmodel.AdvisoriesUiState
import ca.eyeeh.app.ui.viewmodel.RegionCheckUiState
import ca.eyeeh.app.worker.OutageNotificationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvisoriesScreen(
    state: AdvisoriesUiState,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onBreachSearchChange: (String) -> Unit,
    onSelectBreachCategory: (String?) -> Unit,
    onToggleCanadianOnlyBreaches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var legalSubTab by remember { mutableIntStateOf(0) }
    var entitySearch by remember { mutableStateOf("") }
    var impactedEntitiesOnly by remember { mutableStateOf(false) }
    var litigationSearch by remember { mutableStateOf("") }
    var showReportBreachDialog by remember { mutableStateOf(false) }

    if (showReportBreachDialog) {
        ReportBreachTipDialog(
            strings = strings,
            onDismiss = { showReportBreachDialog = false }
        )
    }

    val kevOrRansomCount = state.breaches.count { b ->
        b.verification.contains("ransom", ignoreCase = true) ||
            b.verification.contains("cve", ignoreCase = true) ||
            b.source.contains("KEV", ignoreCase = true) ||
            b.category.contains("Ransom", ignoreCase = true) ||
            b.title.contains("Ransom", ignoreCase = true)
    }
    val topSources = state.breaches
        .groupingBy { it.source.ifBlank { "CCCS / OIPC" } }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(5)

    val openUrl: (String) -> Unit = { url ->
        SafeUriOpener.openExternalHttpsUrl(context, url)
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "intel_hero_summary") {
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
                                    text = strings.intelligenceHeroTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = { showReportBreachDialog = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("open_report_breach_button")
                                ) {
                                    Text(
                                        text = if (strings.isFrench) "Signaler" else "Report Breach",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            Text(
                                text = strings.intelligenceHeroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IntelStatBox(strings.activeIncidentsStat, state.incidents.size, Modifier.weight(1f))
                                IntelStatBox(strings.vendorFeedsStat, state.vendorAdvisories.size, Modifier.weight(1f))
                                IntelStatBox(strings.breachesStat, state.breaches.size, Modifier.weight(1f))
                                IntelStatBox(strings.kevRansomwareStat, kevOrRansomCount, Modifier.weight(1f))
                            }
                            if (topSources.isNotEmpty()) {
                                HorizontalDivider()
                                Text(
                                    text = strings.threatSourcesBreakdown,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val maxCount = topSources.maxOf { it.value }.coerceAtLeast(1)
                                topSources.forEach { (src, count) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = src,
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.width(104.dp)
                                        )
                                        LinearProgressIndicator(
                                            progress = { count.toFloat() / maxCount.toFloat() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                        )
                                        Text(
                                            text = count.toString(),
                                            style = MonoSmallStyle,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "advisories_tabs") {
                    val entityLegalCount = (state.entitiesIndex?.entities?.size ?: 0) + (state.litigationFeed?.cases?.size ?: 0)
                    val tabs = listOf(
                        Triple(0, "${strings.activeIncidentsTab} (${state.incidents.size})", "tab_incidents"),
                        Triple(1, "${strings.vendorAdvisoriesTab} (${state.vendorAdvisories.size})", "tab_vendors"),
                        Triple(2, "${strings.breachesAdvisoriesTab} (${state.breaches.size})", "tab_breaches"),
                        Triple(
                            3,
                            if (strings.isFrench) "Entités & Juridique ($entityLegalCount)" else "Entities & Legal ($entityLegalCount)",
                            "tab_entities_legal"
                        )
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tabs, key = { it.first }) { (idx, label, tag) ->
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }

                if (state.isLoading && state.incidents.isEmpty() && state.breaches.isEmpty() && state.vendorAdvisories.isEmpty()) {
                    item(key = "adv_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else when (selectedTab) {
                    0 -> {
                        if (state.incidents.isEmpty()) {
                            item(key = "no_incidents") {
                                AdvisoryEmptyCard(
                                    icon = Icons.Outlined.WarningAmber,
                                    message = strings.noActiveIncidents
                                )
                            }
                        } else {
                            items(state.incidents, key = { it.id }) { incident ->
                                IncidentCard(
                                    incident = incident,
                                    strings = strings,
                                    onOpenUrl = openUrl
                                )
                            }
                        }
                    }

                    1 -> {
                        if (state.vendorAdvisories.isEmpty()) {
                            item(key = "no_vendors") {
                                AdvisoryEmptyCard(
                                    icon = Icons.Outlined.Campaign,
                                    message = strings.noVendorAdvisories
                                )
                            }
                        } else {
                            items(state.vendorAdvisories, key = { it.id }) { advisory ->
                                VendorAdvisoryCard(
                                    advisory = advisory,
                                    strings = strings,
                                    onOpenUrl = openUrl
                                )
                            }
                        }
                    }

                    2 -> {
                        item(key = "breach_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = state.breachSearchQuery,
                                    onValueChange = onBreachSearchChange,
                                    placeholder = { Text(strings.searchBreachesHint) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (state.breachSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onBreachSearchChange("") }) {
                                                Icon(Icons.Outlined.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("breach_search_input")
                                )
                                val breachCats = listOf(
                                    null to strings.filterAll,
                                    "confirmed_breach" to (if (strings.isFrench) "Confirmée" else "Confirmed"),
                                    "data_leak" to (if (strings.isFrench) "Fuite" else "Data Leak"),
                                    "ransomware" to "Ransomware",
                                    "cyber_advisory" to (if (strings.isFrench) "Avis CCCS" else "Advisory"),
                                    "exploited_cve" to "CISA KEV"
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "breach_ca_only") {
                                        FilterChip(
                                            selected = state.canadianOnlyBreaches,
                                            onClick = onToggleCanadianOnlyBreaches,
                                            label = { Text(if (strings.isFrench) "Canada seulement" else "Canada Only") },
                                            modifier = Modifier.testTag("breach_canadian_only_chip")
                                        )
                                    }
                                    items(breachCats) { (catKey, label) ->
                                        FilterChip(
                                            selected = state.selectedBreachCategory == catKey,
                                            onClick = { onSelectBreachCategory(catKey) },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("breach_filter_${catKey ?: "all"}")
                                        )
                                    }
                                }
                            }
                        }

                        val filteredBreaches = state.filteredBreaches
                        if (filteredBreaches.isEmpty()) {
                            item(key = "no_breaches") {
                                AdvisoryEmptyCard(
                                    icon = Icons.Outlined.Security,
                                    message = strings.noBreachesFound
                                )
                            }
                        } else {
                            items(filteredBreaches, key = { it.id }) { breach ->
                                BreachCard(
                                    breach = breach,
                                    strings = strings,
                                    onOpenUrl = openUrl
                                )
                            }
                        }
                    }

                    else -> {
                        item(key = "entities_legal_subtoggle") {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = legalSubTab == 0,
                                    onClick = { legalSubTab = 0 },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    modifier = Modifier.testTag("subtab_entity_index")
                                ) {
                                    Text(
                                        text = "${if (strings.isFrench) "Index Entités" else "Entity Index"} (${state.entitiesIndex?.entities?.size ?: 0})",
                                        maxLines = 1
                                    )
                                }
                                SegmentedButton(
                                    selected = legalSubTab == 1,
                                    onClick = { legalSubTab = 1 },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    modifier = Modifier.testTag("subtab_litigation_feed")
                                ) {
                                    Text(
                                        text = "${if (strings.isFrench) "Juridique & Lois" else "Legal & Bills"} (${state.litigationFeed?.cases?.size ?: 0})",
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (legalSubTab == 0) {
                            entityIndexItems(
                                summary = state.entitiesIndex,
                                searchQuery = entitySearch,
                                impactedOnly = impactedEntitiesOnly,
                                strings = strings,
                                onSearchChange = { entitySearch = it },
                                onToggleImpactedOnly = { impactedEntitiesOnly = !impactedEntitiesOnly },
                                onOpenUrl = openUrl
                            )
                        } else {
                            litigationFeedItems(
                                feed = state.litigationFeed,
                                searchQuery = litigationSearch,
                                strings = strings,
                                onSearchChange = { litigationSearch = it },
                                onOpenUrl = openUrl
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
private fun IntelStatBox(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value.toString(),
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VendorAdvisoryCard(
    advisory: VendorAdvisoryItem,
    strings: AppStrings,
    onOpenUrl: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = advisory.vendorName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadgePill(status = advisory.status, strings = strings)
            }
            Text(
                text = advisory.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (advisory.summary.isNotBlank()) {
                Text(
                    text = advisory.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOf(advisory.regionNote, advisory.publishedAt).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                advisory.url?.let { url ->
                    TextButton(onClick = { onOpenUrl(url) }) {
                        Text(strings.openSourceLink)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisoryEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IncidentCard(
    incident: IncidentItem,
    strings: AppStrings,
    onOpenUrl: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = incident.serviceName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadgePill(status = incident.severity, strings = strings)
            }
            Text(
                text = incident.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (incident.summary.isNotBlank()) {
                Text(
                    text = incident.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!incident.aiSummary.isNullOrBlank() || !incident.suspectedCause.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val meta = listOfNotNull(
                            incident.likelyLayer?.takeIf { it.isNotBlank() }?.let { "Layer: $it" },
                            incident.confidenceLevel?.takeIf { it.isNotBlank() }?.let { "Confidence: $it" }
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MonoSmallStyle,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        incident.aiSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        incident.suspectedCause?.takeIf { it.isNotBlank() }?.let { cause ->
                            Text(
                                text = "${if (strings.isFrench) "Cause probable" else "Suspected cause"}: $cause",
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOf(incident.stateLabel, incident.updatedAt).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                incident.url?.let { url ->
                    TextButton(onClick = { onOpenUrl(url) }) {
                        Text(strings.openSourceLink)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BreachCard(
    breach: BreachAdvisoryItem,
    strings: AppStrings,
    onOpenUrl: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = listOfNotNull(
                        breach.source.ifBlank { null },
                        if (breach.isCanadian) "CA" else null
                    ).joinToString(" • "),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = breach.verification.replace("_", " ").uppercase(),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = breach.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val orgMeta = listOfNotNull(
                breach.organization.ifBlank { null },
                breach.domain?.ifBlank { null },
                breach.pwnCount?.takeIf { it > 0 }?.let { count ->
                    "${String.format("%,d", count)} ${if (strings.isFrench) "comptes" else "records"}"
                }
            ).joinToString(" • ")
            if (orgMeta.isNotBlank()) {
                Text(
                    text = orgMeta,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (breach.summary.isNotBlank()) {
                Text(
                    text = breach.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (breach.dataClasses.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(breach.dataClasses.take(6)) { cls ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = cls,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (breach.corroboratedBy.isNotEmpty()) {
                Text(
                    text = "${if (strings.isFrench) "Corroboré par" else "Corroborated by"}: ${breach.corroboratedBy.joinToString(", ")}",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = breach.publishedAt.ifBlank { breach.category },
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                breach.url?.let { url ->
                    TextButton(onClick = { onOpenUrl(url) }) {
                        Text(strings.openSourceLink)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    regionCheckState: RegionCheckUiState,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenFeedsApi: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetUseUtcTime: (Boolean) -> Unit,
    onSetAlertsEnabled: (Boolean) -> Unit,
    onSetPollInterval: (Long) -> Unit,
    onSetNotifyDegraded: (Boolean) -> Unit,
    onSetAlertsWatchlistOnly: (Boolean) -> Unit,
    onSetRegionNoticeEnabled: (Boolean) -> Unit,
    onRecheckRegion: () -> Unit,
    onSaveBaseUrl: (String) -> Unit,
    onClearCache: () -> Unit,
    onClearProbeHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var urlDraft by remember(preferences.customBaseUrl) { mutableStateOf(preferences.customBaseUrl) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            strings = strings,
            onOpenWebPrivacy = {
                SafeUriOpener.openExternalHttpsUrl(context, "https://eyeeh.ca/privacy/")
            },
            onDismiss = { showPrivacyDialog = false }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetAlertsEnabled(true)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (strings.isFrench) {
                        "Autorisation de notification refusée."
                    } else {
                        "Notification permission was denied."
                    }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "feeds_api_shortcut") {
                    FilledTonalButton(
                        onClick = onOpenFeedsApi,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_feeds_api_button")
                    ) {
                        Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.feedsApiTitle)
                    }
                }

                item(key = "lang_card") {
                    SettingsSectionCard(title = strings.languageSection) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = preferences.language == AppLanguage.EN,
                                onClick = { onSetLanguage(AppLanguage.EN) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("lang_en_button")
                            ) { Text("English (CA)") }
                            SegmentedButton(
                                selected = preferences.language == AppLanguage.FR,
                                onClick = { onSetLanguage(AppLanguage.FR) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("lang_fr_button")
                            ) { Text("Français (CA)") }
                        }
                    }
                }

                item(key = "theme_card") {
                    SettingsSectionCard(title = strings.appearanceSection) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = listOf(
                                AppThemeMode.SYSTEM to strings.themeSystem,
                                AppThemeMode.LIGHT to strings.themeLight,
                                AppThemeMode.DARK to strings.themeDark
                            )
                            modes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                                    modifier = Modifier.testTag("theme_${mode.code}_button")
                                ) { Text(label) }
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = strings.timeDisplaySection,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = preferences.useUtcTime,
                                onClick = { onSetUseUtcTime(true) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("time_utc_button")
                            ) { Text(strings.utcTimeLabel) }
                            SegmentedButton(
                                selected = !preferences.useUtcTime,
                                onClick = { onSetUseUtcTime(false) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("time_local_button")
                            ) { Text(strings.localTimeLabel) }
                        }
                    }
                }

                item(key = "alerts_card") {
                    SettingsSectionCard(title = strings.alertsSection) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.enableOutageAlerts,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.enableOutageAlertsDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.alertsEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable) {
                                        onSetAlertsEnabled(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !OutageNotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetAlertsEnabled(true)
                                    }
                                },
                                modifier = Modifier.testTag("alerts_enabled_switch")
                            )
                        }

                        if (preferences.alertsEnabled) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.includeDegradedAlerts,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = preferences.notifyOnDegraded,
                                    onCheckedChange = onSetNotifyDegraded,
                                    modifier = Modifier.testTag("alerts_degraded_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.alertsWatchlistOnlyLabel} (${preferences.pinnedServiceIds.size})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = preferences.alertsWatchlistOnly,
                                    onCheckedChange = onSetAlertsWatchlistOnly,
                                    modifier = Modifier.testTag("alerts_watchlist_only_switch")
                                )
                            }

                            Text(
                                text = strings.checkIntervalLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val intervals = listOf(15L to "15m", 30L to "30m", 60L to "1h", 360L to "6h")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(intervals) { (mins, label) ->
                                    FilterChip(
                                        selected = preferences.pollIntervalMinutes == mins,
                                        onClick = { onSetPollInterval(mins) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("interval_${mins}m_chip")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "region_check_card") {
                    SettingsSectionCard(
                        title = if (strings.isFrench) "Vérification régionale (Canada)" else "Canadian Region Check"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isFrench) {
                                        "Afficher l'avis hors Canada"
                                    } else {
                                        "Show Outside-Canada Notice"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (strings.isFrench) {
                                        "Vérification sans permission GPS via Cloudflare edge. Les vérifications automatisées Google Play sont automatiquement exemptées."
                                    } else {
                                        "Zero-permission edge check via Cloudflare trace. Google Play automated checks and test labs are automatically exempted."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.regionNoticeEnabled,
                                onCheckedChange = onSetRegionNoticeEnabled,
                                modifier = Modifier.testTag("region_notice_enabled_switch")
                            )
                        }

                        HorizontalDivider()

                        val res = regionCheckState.result
                        val statusText = when (res.status) {
                            RegionCheckStatus.CHECKING ->
                                if (strings.isFrench) "Vérification en cours…" else "Checking region…"
                            RegionCheckStatus.IN_CANADA ->
                                if (strings.isFrench) "Vérifié : Canada (CA)" else "Verified: Canada (CA)"
                            RegionCheckStatus.OUTSIDE_CANADA ->
                                if (strings.isFrench) {
                                    "Hors Canada détecté (${res.detectedCountryCode ?: "?"})"
                                } else {
                                    "Outside Canada detected (${res.detectedCountryCode ?: "?"})"
                                }
                            RegionCheckStatus.EXEMPT_GOOGLE_CHECK ->
                                if (strings.isFrench) {
                                    "Exemption Google / test automatisé active"
                                } else {
                                    "Google / Automated Review Exemption Active"
                                }
                            RegionCheckStatus.UNVERIFIED ->
                                if (strings.isFrench) "Non vérifié (hors ligne)" else "Unverified (offline)"
                        }
                        Text(
                            text = statusText,
                            style = MonoSmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val detailLine = listOfNotNull(
                            res.source.ifBlank { null },
                            res.edgeColo?.let { "POP: $it" },
                            res.exemptionReason?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (detailLine.isNotBlank()) {
                            Text(
                                text = detailLine,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onRecheckRegion,
                            enabled = !regionCheckState.isChecking,
                            modifier = Modifier.testTag("settings_recheck_region_button")
                        ) {
                            Text(if (strings.isFrench) "Revérifier la région" else "Re-check Canadian Region")
                        }
                    }
                }

                item(key = "endpoint_card") {
                    SettingsSectionCard(title = strings.backendEndpointSection) {
                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = { urlDraft = it },
                            label = { Text(strings.baseUrlLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("base_url_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val trimmed = urlDraft.trim()
                                    val valid = trimmed.isEmpty() || SafeUriOpener.normalizeValidBaseUrl(trimmed) != null
                                    if (valid) {
                                        onSaveBaseUrl(trimmed)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (strings.isFrench) "Point de terminaison mis à jour." else "Endpoint updated."
                                            )
                                        }
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (strings.isFrench) {
                                                    "URL invalide : utilisez une adresse HTTPS valide (ex. https://data.eyeeh.ca)."
                                                } else {
                                                    "Invalid URL: please enter a valid HTTPS origin (e.g. https://data.eyeeh.ca)."
                                                }
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("save_base_url_button")
                            ) { Text(strings.saveUrl) }
                            OutlinedButton(
                                onClick = {
                                    urlDraft = UserPreferences.DEFAULT_BASE_URL
                                    onSaveBaseUrl(UserPreferences.DEFAULT_BASE_URL)
                                },
                                modifier = Modifier.testTag("reset_base_url_button")
                            ) { Text(strings.resetDefaultUrl) }
                        }
                    }
                }

                item(key = "storage_card") {
                    SettingsSectionCard(title = strings.storageSection) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onClearCache()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (strings.isFrench) "Cache hors ligne vidé." else "Offline cache cleared."
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("clear_cache_button")
                            ) { Text(strings.clearOfflineCache) }

                            OutlinedButton(
                                onClick = {
                                    onClearProbeHistory()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (strings.isFrench) "Historique des sondes effacé." else "Probe history cleared."
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_clear_probes_button")
                            ) { Text(strings.clearProbeLogs) }
                        }
                        Text(
                            text = strings.aboutEyeEhNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item(key = "privacy_and_disclosures_card") {
                    SettingsSectionCard(
                        title = if (strings.isFrench) {
                            "Confidentialité & Avis d'indépendance"
                        } else {
                            "Privacy & Independence Disclosures"
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Policy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (strings.isFrench) {
                                    "EyeEh est un outil indépendant de surveillance d'état exploité par Enhanced Heuristics. Il n'est affilié ni approuvé par le gouvernement du Canada, aucun gouvernement provincial ou territorial, l'ACEI (CIRA), le CPVP/CAI/OIPC, le CCCS, aucune banque, aucun réseau de paiement (Interac/Moneris) ni aucun fournisseur répertorié. L'application ne traite aucune transaction bancaire ou gouvernementale."
                                } else {
                                    "EyeEh is an independent status and observability tool operated by Enhanced Heuristics. It is not affiliated with, endorsed by, or representing the Government of Canada, any provincial or territorial government, CIRA, OPC/CAI/OIPC, CCCS, any bank or payment processor (Interac/Moneris), or any listed vendor. This app does not process financial, banking, or official government transactions."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                        Text(
                            text = if (strings.isFrench) {
                                "Aucune donnée personnelle collectée, aucun compte requis, aucune publicité et aucune permission GPS. Toutes les préférences et sondes locales restent sur votre appareil."
                            } else {
                                "No personal data collected, no user account required, no advertising SDKs, and no GPS location permissions. All preferences and local probe logs stay on your device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showPrivacyDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_privacy_policy_button")
                            ) {
                                Text(
                                    text = if (strings.isFrench) "Politique de confidentialité" else "Privacy Policy",
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    SafeUriOpener.openExternalHttpsUrl(context, "https://eyeeh.ca/")
                                },
                                modifier = Modifier.testTag("settings_open_eyeeh_web_button")
                            ) {
                                Text("eyeeh.ca", maxLines = 1)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                        HorizontalDivider()
                        Text(
                            text = "EyeEh v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID} • Apache-2.0",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    SafeUriOpener.openExternalHttpsUrl(context, "https://github.com/EnhancedHeuristics/EyeEh-Android")
                                },
                                modifier = Modifier.testTag("settings_open_github_button")
                            ) {
                                Text("GitHub (EnhancedHeuristics)")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            TextButton(
                                onClick = {
                                    SafeUriOpener.openSupportEmail(
                                        context,
                                        "security@enhancedheuristics.ca",
                                        "EyeEh Android v${BuildConfig.VERSION_NAME} Feedback"
                                    )
                                },
                                modifier = Modifier.testTag("settings_contact_security_button")
                            ) {
                                Text("security@enhancedheuristics.ca")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyPolicyDialog(
    strings: AppStrings,
    onOpenWebPrivacy: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Policy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (strings.isFrench) "Politique de confidentialité — EyeEh" else "EyeEh Privacy Policy")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (strings.isFrench) {
                        "• Aucune collecte de données personnelles : EyeEh ne demande ni compte, ni courriel, ni nom, ni identifiant publicitaire."
                    } else {
                        "• Zero personal data collection: EyeEh requires no account, email, name, or advertising ID."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = if (strings.isFrench) {
                        "• Stockage local uniquement : Vos services épinglés, préférences et résultats de sondes locales sont enregistrés uniquement sur votre appareil (effaçables dans Paramètres)."
                    } else {
                        "• On-device storage only: Your pinned watchlist, preferences, and local probe logs are stored locally on your device and can be cleared anytime in Settings."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = if (strings.isFrench) {
                        "• Requêtes réseau transparentes : L'application télécharge les flux JSON publics depuis data.eyeeh.ca et eyeeh.ca, effectue une trace Cloudflare sans GPS pour la vérification régionale optionnelle, et exécute les sondes locales HTTPS/DNS/TCP uniquement vers les cibles demandées."
                    } else {
                        "• Transparent network requests: The app fetches public JSON feeds from data.eyeeh.ca and eyeeh.ca, performs a zero-permission Cloudflare edge trace for the optional Canadian region notice, and runs local HTTPS/DNS/TCP probes only against requested endpoints."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = if (strings.isFrench) {
                        "• Indépendance : EyeEh est un projet indépendant (Enhanced Heuristics) sans affiliation gouvernementale ou bancaire."
                    } else {
                        "• Independence: EyeEh is an independent observability project (Enhanced Heuristics) with no government, banking, or vendor affiliation."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_dialog_close_button")
            ) {
                Text(if (strings.isFrench) "Fermer" else "Close")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onOpenWebPrivacy()
                    onDismiss()
                },
                modifier = Modifier.testTag("privacy_dialog_open_web_button")
            ) {
                Text(if (strings.isFrench) "Ouvrir sur eyeeh.ca" else "Open on eyeeh.ca")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
            }
        }
    )
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}
