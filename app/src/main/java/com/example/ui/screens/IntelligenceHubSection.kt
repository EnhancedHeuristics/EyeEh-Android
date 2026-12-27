package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EntityIndexItem
import com.example.data.model.EntityIndexSummary
import com.example.data.model.LitigationCaseItem
import com.example.data.model.LitigationFeedSummary
import com.example.i18n.AppStrings
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoSmallStyle

fun LazyListScope.entityIndexItems(
    summary: EntityIndexSummary?,
    searchQuery: String,
    impactedOnly: Boolean,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onToggleImpactedOnly: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    if (summary == null) {
        item(key = "entities_empty_loading") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (strings.isFrench) "Index des entités canadiennes" else "Canadian Entity Impact Index",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (strings.isFrench) {
                            "Tirez vers le bas pour charger entities-index.json depuis eyeeh.ca."
                        } else {
                            "Pull down to refresh entities-index.json from eyeeh.ca."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    item(key = "entities_summary_card") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (strings.isFrench) "Index d'impact des entités" else "Canadian Entity Impact Index",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (summary.snapshotDate.isNotBlank()) {
                            Text(
                                text = "Snapshot ${summary.snapshotDate}",
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IntelMetricPill(
                        label = if (strings.isFrench) "Total" else "Entities",
                        value = summary.totalEntities.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    IntelMetricPill(
                        label = if (strings.isFrench) "Touchées" else "Impacted",
                        value = summary.impactedEntities.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    IntelMetricPill(
                        label = if (strings.isFrench) "Impacts" else "Total Impacts",
                        value = summary.totalImpacts.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            if (strings.isFrench) "Filtrer par nom, secteur ou province…"
                            else "Filter entities by name, sector, or province…"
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
                        .testTag("entities_search_input")
                )
                FilterChip(
                    selected = impactedOnly,
                    onClick = onToggleImpactedOnly,
                    label = {
                        Text(if (strings.isFrench) "Avec incidents seulement" else "With recorded impacts only")
                    },
                    modifier = Modifier.testTag("entities_impacted_only_chip")
                )
            }
        }
    }

    val q = searchQuery.trim()
    val filtered = summary.entities.filter { item ->
        val matchesImpact = !impactedOnly || item.impactScore > 0 || item.breachCount > 0 || item.litigationCount > 0 || item.advisoryCount > 0
        val matchesQuery = q.isEmpty() ||
            item.name.contains(q, ignoreCase = true) ||
            item.legalName.contains(q, ignoreCase = true) ||
            item.sector.contains(q, ignoreCase = true) ||
            item.jurisdiction.contains(q, ignoreCase = true) ||
            (item.domain?.contains(q, ignoreCase = true) == true)
        matchesImpact && matchesQuery
    }.take(60)

    if (filtered.isEmpty()) {
        item(key = "entities_no_match") {
            Text(
                text = if (strings.isFrench) "Aucune entité trouvée." else "No matching Canadian entities.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
    } else {
        items(filtered, key = { "ent_${it.id}" }) { entity ->
            EntityIndexCard(
                entity = entity,
                strings = strings,
                onOpenUrl = onOpenUrl
            )
        }
    }
}

@Composable
private fun EntityIndexCard(
    entity: EntityIndexItem,
    strings: AppStrings,
    onOpenUrl: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entity_card_${entity.id}"),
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
                Text(
                    text = entity.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (entity.impactScore > 0) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (strings.isFrench) "Score ${entity.impactScore}" else "Impact ${entity.impactScore}",
                        style = MonoSmallStyle,
                        fontWeight = FontWeight.Bold,
                        color = if (entity.impactScore > 0) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (entity.legalName.isNotBlank() && !entity.legalName.equals(entity.name, ignoreCase = true)) {
                Text(
                    text = entity.legalName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = listOfNotNull(
                    entity.sector.ifBlank { null },
                    entity.jurisdiction.ifBlank { null },
                    entity.standing.ifBlank { null },
                    entity.domain?.ifBlank { null }
                ).joinToString(" • "),
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (strings.isFrench) "Fuites" else "Breaches"}: ${entity.breachCount}  •  " +
                        "${if (strings.isFrench) "Avis" else "Advisories"}: ${entity.advisoryCount}  •  " +
                        "${if (strings.isFrench) "Litiges" else "Legal"}: ${entity.litigationCount}",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary
                )
                entity.verificationUrl?.let { url ->
                    TextButton(onClick = { onOpenUrl(url) }) {
                        Text(if (strings.isFrench) "Registre" else "Verify")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

fun LazyListScope.litigationFeedItems(
    feed: LitigationFeedSummary?,
    searchQuery: String,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    if (feed == null) {
        item(key = "litigation_empty_loading") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (strings.isFrench) "Décisions & projets de loi (Vie privée)" else "Privacy Decisions & Bills Feed",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (strings.isFrench) {
                            "Tirez vers le bas pour charger litigation-feed.json depuis eyeeh.ca."
                        } else {
                            "Pull down to refresh litigation-feed.json from eyeeh.ca."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    item(key = "litigation_summary_card") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (strings.isFrench) "Veille juridique & réglementaire" else "Legal, OIPC & Legislative Feed",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${feed.totalCases} ${if (strings.isFrench) "dossiers" else "cases"} • ${feed.sourcesActive} ${if (strings.isFrench) "sources actives" else "active sources"}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (feed.complianceNote.isNotBlank()) {
                    Text(
                        text = feed.complianceNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            if (strings.isFrench) "Filtrer OPC, CAI, IPC, CanLII, projets de loi…"
                            else "Filter OPC, CAI, IPC, CanLII, bills…"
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
                        .testTag("litigation_search_input")
                )
            }
        }
    }

    val q = searchQuery.trim()
    val filtered = feed.cases.filter { c ->
        q.isEmpty() ||
            c.title.contains(q, ignoreCase = true) ||
            c.courtName.contains(q, ignoreCase = true) ||
            c.jurisdiction.contains(q, ignoreCase = true) ||
            c.citation.contains(q, ignoreCase = true) ||
            c.summary.contains(q, ignoreCase = true) ||
            c.topicTags.any { it.contains(q, ignoreCase = true) }
    }.take(60)

    if (filtered.isEmpty()) {
        item(key = "litigation_no_match") {
            Text(
                text = if (strings.isFrench) "Aucune décision correspondante." else "No matching decisions or bills.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
    } else {
        items(filtered, key = { "lit_${it.id}" }) { item ->
            LitigationCaseCard(
                caseItem = item,
                strings = strings,
                onOpenUrl = onOpenUrl
            )
        }
    }
}

@Composable
private fun LitigationCaseCard(
    caseItem: LitigationCaseItem,
    strings: AppStrings,
    onOpenUrl: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("litigation_card_${caseItem.id}"),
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
                    text = listOf(caseItem.courtName, caseItem.jurisdiction).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (caseItem.publishedAt.isNotBlank()) {
                    Text(
                        text = caseItem.publishedAt.take(10),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = caseItem.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (caseItem.citation.isNotBlank()) {
                Text(
                    text = caseItem.citation,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (caseItem.summary.isNotBlank()) {
                Text(
                    text = caseItem.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (caseItem.topicTags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(caseItem.topicTags.take(5)) { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = tag,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                caseItem.canliiUrl?.let { url ->
                    TextButton(onClick = { onOpenUrl(url) }) {
                        Text("CanLII")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
                caseItem.sourceUrl?.let { url ->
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
private fun IntelMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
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
fun ReportBreachTipDialog(
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var entityName by remember { mutableStateOf("") }
    var sector by remember { mutableStateOf("") }
    var jurisdiction by remember { mutableStateOf("CA-FED") }
    var sourceUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (strings.isFrench) "Signaler une fuite canadienne" else "Report a Canadian Breach"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (strings.isFrench) {
                                "N'incluez JAMAIS de renseignements personnels (NAS, RAMQ, numéros de carte ou mots de passe). Soumettez uniquement des faits publics ou des avis officiels."
                            } else {
                                "NEVER submit PII (SIN, OHIP/RAMQ, card numbers, or passwords). Include only public breach notices or verifiable entity details."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                OutlinedTextField(
                    value = entityName,
                    onValueChange = { entityName = it },
                    label = { Text(if (strings.isFrench) "Organisation touchée" else "Affected Entity") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("breach_report_entity_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sector,
                        onValueChange = { sector = it },
                        label = { Text(if (strings.isFrench) "Secteur" else "Sector") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = jurisdiction,
                        onValueChange = { jurisdiction = it },
                        label = { Text(if (strings.isFrench) "Province / Jur." else "Jurisdiction") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text(if (strings.isFrench) "Lien officiel / avis (optionnel)" else "Official Notice URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    text = if (strings.isFrench) {
                        "La soumission finale passe par le portail SHA-256 Proof-of-Work d'EyeEh (eyeeh.ca/breaches/report/)."
                    } else {
                        "Final submission opens EyeEh's SHA-256 Proof-of-Work intake portal (eyeeh.ca/breaches/report/)."
                    },
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = Uri.parse("https://eyeeh.ca/breaches/report/").buildUpon().apply {
                        if (entityName.isNotBlank()) appendQueryParameter("entity", entityName.trim())
                        if (sector.isNotBlank()) appendQueryParameter("sector", sector.trim())
                        if (jurisdiction.isNotBlank()) appendQueryParameter("jurisdiction", jurisdiction.trim())
                        if (sourceUrl.isNotBlank()) appendQueryParameter("source", sourceUrl.trim())
                    }.build()
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("breach_report_submit_portal_button")
            ) {
                Text(if (strings.isFrench) "Ouvrir le portail" else "Open Intake Portal")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}
