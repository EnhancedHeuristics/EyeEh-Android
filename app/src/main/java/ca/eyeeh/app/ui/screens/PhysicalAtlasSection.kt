package ca.eyeeh.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.eyeeh.app.data.model.AtlasDataset
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle

enum class AtlasCategoryTab {
    FACILITIES,
    NETWORKS,
    GRIDS,
    CORRIDORS,
    SATELLITES
}

fun LazyListScope.physicalAtlasItems(
    atlas: AtlasDataset?,
    selectedTab: AtlasCategoryTab,
    searchQuery: String,
    strings: AppStrings,
    onSelectTab: (AtlasCategoryTab) -> Unit,
    onSearchChange: (String) -> Unit
) {
    if (atlas == null) {
        item(key = "atlas_empty") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = if (strings.isFrench) {
                        "Chargement de l'Atlas physique canadien (centres de données, câbles sous-marins, réseaux électriques propres, satellites)..."
                    } else {
                        "Loading Canadian Physical Digital Infrastructure Atlas (data centres, submarine cables, clean grids, satellites)..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        return
    }

    item(key = "atlas_summary_card") {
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
                    text = if (strings.isFrench) "Atlas physique numérique du Canada" else "Canadian Physical Infrastructure Atlas",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AtlasKpiPill(
                        label = if (strings.isFrench) "Centres" else "Facilities",
                        value = atlas.facilitiesTotal.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    AtlasKpiPill(
                        label = if (strings.isFrench) "Câbles/Fibre" else "Cables/Fibre",
                        value = atlas.physicalNetworksTotal.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    AtlasKpiPill(
                        label = if (strings.isFrench) "Grilles" else "Grids",
                        value = atlas.gridProfiles.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    AtlasKpiPill(
                        label = "Satellites",
                        value = atlas.satellitesTotal.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            if (strings.isFrench) "Rechercher ville, province (ON, QC...), opérateur..."
                            else "Search city, province (ON, QC...), operator..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("atlas_physical_search")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        AtlasCategoryTab.FACILITIES to (if (strings.isFrench) "Centres (${atlas.facilities.size})" else "Data Centres (${atlas.facilities.size})"),
                        AtlasCategoryTab.NETWORKS to (if (strings.isFrench) "Câbles & Fibre (${atlas.physicalNetworks.size})" else "Cables & Fibre (${atlas.physicalNetworks.size})"),
                        AtlasCategoryTab.GRIDS to (if (strings.isFrench) "Énergie propre (${atlas.gridProfiles.size})" else "Clean Grids (${atlas.gridProfiles.size})"),
                        AtlasCategoryTab.CORRIDORS to (if (strings.isFrench) "Corridors (${atlas.corridors.size})" else "Corridors (${atlas.corridors.size})"),
                        AtlasCategoryTab.SATELLITES to (if (strings.isFrench) "Satellites (${atlas.satellites.size})" else "Satellites (${atlas.satellites.size})")
                    )
                    items(tabs) { (tab, label) ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("atlas_subtab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }

    val q = searchQuery.trim()
    when (selectedTab) {
        AtlasCategoryTab.FACILITIES -> {
            val list = atlas.facilities.filter {
                q.isEmpty() ||
                    it.name.contains(q, true) ||
                    it.operator.contains(q, true) ||
                    it.city.contains(q, true) ||
                    it.province.equals(q, true) ||
                    it.category.contains(q, true)
            }.take(60)
            items(list, key = { "fac_${it.id}" }) { f ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = f.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            AtlasBadge(f.province)
                        }
                        Text(
                            text = listOf(f.operator, f.city, f.category.replace("_", " "))
                                .filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = buildString {
                                append(f.status.replace("_", " ").uppercase())
                                f.powerMw?.let { append(" • ${it} MW") }
                            },
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        AtlasCategoryTab.NETWORKS -> {
            val list = atlas.physicalNetworks.filter {
                q.isEmpty() ||
                    it.name.contains(q, true) ||
                    it.operator.contains(q, true) ||
                    it.routeEn.contains(q, true) ||
                    it.provinces.any { p -> p.equals(q, true) }
            }
            items(list, key = { "pnet_${it.id}" }) { n ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = n.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            AtlasBadge(n.category.replace("_", " "))
                        }
                        if (n.operator.isNotBlank()) {
                            Text(n.operator, style = MonoSmallStyle, color = MaterialTheme.colorScheme.primary)
                        }
                        val route = if (strings.isFrench && n.routeFr.isNotBlank()) n.routeFr else n.routeEn
                        if (route.isNotBlank()) {
                            Text(route, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        AtlasCategoryTab.GRIDS -> {
            val list = atlas.gridProfiles.filter {
                q.isEmpty() || it.province.equals(q, true) || it.nameEn.contains(q, true) || it.gridOperator.contains(q, true)
            }
            items(list, key = { "grid_${it.province}" }) { g ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${g.province} — ${if (strings.isFrench && g.nameFr.isNotBlank()) g.nameFr else g.nameEn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            AtlasBadge(g.cleanShareLabel.ifBlank { g.province })
                        }
                        Text(g.gridOperator, style = MonoSmallStyle, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (strings.isFrench && g.mixFr.isNotBlank()) g.mixFr else g.mixEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AtlasCategoryTab.CORRIDORS -> {
            items(atlas.corridors, key = { "cor_${it.id}" }) { c ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (strings.isFrench && c.titleFr.isNotBlank()) c.titleFr else c.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (c.metrics.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(c.metrics) { (k, v) ->
                                    AtlasBadge("$k: $v")
                                }
                            }
                        }
                        Text(
                            text = if (strings.isFrench && c.summaryFr.isNotBlank()) c.summaryFr else c.summaryEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AtlasCategoryTab.SATELLITES -> {
            val list = atlas.satellites.filter {
                q.isEmpty() || it.name.contains(q, true) || it.operator.contains(q, true) || it.orbit.contains(q, true)
            }
            items(list, key = { "sat_${it.id}" }) { s ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            AtlasBadge(s.orbit.ifBlank { "ORBIT" })
                        }
                        Text(
                            text = listOf(s.operator, s.orbitDetail, s.ownership.replace("_", " "))
                                .filter { it.isNotBlank() }.joinToString(" • "),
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
private fun AtlasKpiPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MonoMetricStyle, color = MaterialTheme.colorScheme.primary, maxLines = 1)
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
private fun AtlasBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    ) {
        Text(
            text = text,
            style = MonoSmallStyle,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
