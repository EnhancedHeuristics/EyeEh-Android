package ca.eyeeh.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import ca.eyeeh.app.data.model.MonitoredService
import ca.eyeeh.app.data.model.UserPreferences
import ca.eyeeh.app.data.remote.EyeEhApiClient
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.ui.components.StatusBadgePill
import ca.eyeeh.app.ui.theme.MonoSmallStyle

fun LazyListScope.byosBuilderItems(
    services: List<MonitoredService>,
    selectedSlugs: Set<String>,
    searchQuery: String,
    baseUrl: String,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onToggleSlug: (String) -> Unit,
    onApplyWatchlist: (Set<String>) -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    onShareText: (subject: String, text: String) -> Unit
) {
    val sortedSlugs = selectedSlugs.sorted()
    val watchUrl = if (sortedSlugs.isEmpty()) {
        UserPreferences.WEB_BASE_URL
    } else {
        "${UserPreferences.WEB_BASE_URL}/?watch=${sortedSlugs.joinToString(",")}"
    }
    val jsonExport = buildString {
        appendLine("{")
        appendLine("  \"schema\": \"eyeeh-custom-edition/v1\",")
        appendLine("  \"services\": [${sortedSlugs.joinToString(", ") { "\"$it\"" }}]")
        append("}")
    }

    item(key = "byos_header_card") {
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (strings.isFrench) "Édition personnalisée (BYOS) & Badges SVG" else "Custom Edition Builder (BYOS) & SVG Badges",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = if (strings.isFrench) {
                        "Sélectionnez vos services essentiels pour générer une liste épinglée, un lien partageable eyeeh.ca/?watch= ou des badges SVG en direct."
                    } else {
                        "Select your critical Canadian services to save as a custom watchlist, export a shareable eyeeh.ca/?watch= URL, or copy live SVG status badges."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = watchUrl,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onApplyWatchlist(selectedSlugs) },
                        enabled = selectedSlugs.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("byos_save_watchlist_button")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isFrench) "Appliquer (${selectedSlugs.size})" else "Save (${selectedSlugs.size})",
                            maxLines = 1
                        )
                    }
                    FilledTonalButton(
                        onClick = { onShareText("EyeEh Custom Edition", watchUrl) },
                        enabled = selectedSlugs.isNotEmpty(),
                        modifier = Modifier.testTag("byos_share_url_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (strings.isFrench) "Partager" else "Share")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyText("JSON", jsonExport) },
                        enabled = selectedSlugs.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("byos_copy_json_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isFrench) "Copier JSON" else "Copy JSON", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val badgeMarkdown = sortedSlugs.joinToString("\n") { slug ->
                                val url = EyeEhApiClient.statusBadgeUrl(baseUrl, slug)
                                "![$slug status]($url)"
                            }
                            onCopyText("SVG Badges", badgeMarkdown)
                        },
                        enabled = selectedSlugs.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("byos_copy_badges_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isFrench) "Badges SVG" else "SVG Badges", maxLines = 1)
                    }
                }
            }
        }
    }

    item(key = "byos_search_bar") {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(if (strings.isFrench) "Rechercher un service à inclure…" else "Search services to include…")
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
                .testTag("byos_search_input")
        )
    }

    val q = searchQuery.trim()
    val filtered = services.filter { svc ->
        q.isEmpty() ||
            svc.nameEn.contains(q, ignoreCase = true) ||
            svc.nameFr.contains(q, ignoreCase = true) ||
            svc.id.contains(q, ignoreCase = true) ||
            svc.rawCategoryLabel.contains(q, ignoreCase = true)
    }

    items(filtered, key = { "byos_${it.id}" }) { svc ->
        val checked = svc.id in selectedSlugs
        val badgeUrl = EyeEhApiClient.statusBadgeUrl(baseUrl, svc.id)
        ByosServiceRow(
            service = svc,
            checked = checked,
            badgeUrl = badgeUrl,
            strings = strings,
            onToggle = { onToggleSlug(svc.id) },
            onCopyBadge = {
                onCopyText(
                    svc.localizedName(strings.isFrench),
                    "![${svc.nameEn} status]($badgeUrl)"
                )
            }
        )
    }
}

@Composable
private fun ByosServiceRow(
    service: MonitoredService,
    checked: Boolean,
    badgeUrl: String,
    strings: AppStrings,
    onToggle: () -> Unit,
    onCopyBadge: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("byos_row_${service.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (checked) 1.5.dp else 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggle() }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service.localizedName(strings.isFrench),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${service.id} • ${strings.categoryLabel(service.category)}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadgePill(status = service.status, strings = strings)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badgeUrl,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onCopyBadge,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("byos_copy_badge_${service.id}")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SVG", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun sharePlainText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
