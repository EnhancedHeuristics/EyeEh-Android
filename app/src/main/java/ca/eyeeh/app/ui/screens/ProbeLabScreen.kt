package ca.eyeeh.app.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.probe.NetworkTransportInfo
import ca.eyeeh.app.probe.ProbeReportFormatter
import ca.eyeeh.app.ui.components.ComparisonVerdictCard
import ca.eyeeh.app.ui.components.LatencyWaterfallBar
import ca.eyeeh.app.ui.components.StatusBadgePill
import ca.eyeeh.app.ui.components.TransportPill
import ca.eyeeh.app.ui.components.formatRelativeTime
import ca.eyeeh.app.ui.components.statusColor
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle
import ca.eyeeh.app.ui.viewmodel.ProbeLabUiState

@Composable
fun ProbeLabScreen(
    state: ProbeLabUiState,
    transport: NetworkTransportInfo,
    history: List<LocalProbeResult>,
    strings: AppStrings,
    onTargetChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onSelectProbeType: (LocalProbeType) -> Unit,
    onRunCustomProbe: () -> Unit,
    onRunBatchSweep: () -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "lab_header") {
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
                                text = strings.customTargetTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TransportPill(transport = transport)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.targetInput,
                                onValueChange = onTargetChange,
                                label = { Text(strings.targetInputHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("probe_target_input")
                            )
                            OutlinedTextField(
                                value = state.portInput,
                                onValueChange = onPortChange,
                                label = { Text(strings.portLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .width(86.dp)
                                    .testTag("probe_port_input")
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val presets = listOf(
                                "eyeeh.ca" to "https://data.eyeeh.ca/v1/status.json",
                                "Entra OIDC" to "https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration",
                                "Google OIDC" to "https://accounts.google.com/.well-known/openid-configuration",
                                "CIRA .ca" to "cira.ca",
                                "Canada.ca" to "www.canada.ca"
                            )
                            items(presets) { (label, value) ->
                                AssistChip(
                                    onClick = { onTargetChange(value) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LocalProbeType.entries) { type ->
                                FilterChip(
                                    selected = state.selectedType == type,
                                    onClick = { onSelectProbeType(type) },
                                    label = { Text(strings.probeTypeLabel(type)) },
                                    modifier = Modifier.testTag("probe_type_chip_${type.code}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRunCustomProbe,
                                enabled = !state.isRunningProbe && !state.isRunningBatch && state.targetInput.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("execute_probe_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.isRunningProbe) {
                                        state.progressStep?.phaseLabel ?: strings.probingNow
                                    } else {
                                        strings.runProbeAction
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FilledTonalButton(
                                onClick = onRunBatchSweep,
                                enabled = !state.isRunningProbe && !state.isRunningBatch,
                                modifier = Modifier.testTag("run_batch_sweep_button")
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.isRunningBatch) {
                                        "${state.batchCompletedCount}/${state.batchTotalCount}"
                                    } else {
                                        strings.runBatchSweep
                                    },
                                    maxLines = 1
                                )
                            }
                        }

                        if (state.isRunningProbe && state.progressStep != null) {
                            LinearProgressIndicator(
                                progress = { state.progressStep.fraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (state.isRunningBatch && state.batchTotalCount > 0) {
                            LinearProgressIndicator(
                                progress = { state.batchCompletedCount.toFloat() / state.batchTotalCount.toFloat() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            state.latestResult?.let { latest ->
                item(key = "latest_probe_result") {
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = latest.serviceName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${latest.targetHost}:${latest.port}",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadgePill(status = latest.localStatus, strings = strings)
                            }

                            ComparisonVerdictCard(
                                verdict = latest.comparisonVerdict,
                                backendStatus = latest.backendStatus,
                                localStatus = latest.localStatus,
                                strings = strings
                            )

                            LatencyWaterfallBar(probe = latest, strings = strings)
                            HorizontalDivider()
                            ProbeDetailSpecsGrid(probe = latest, strings = strings)
                        }
                    }
                }
            }

            item(key = "history_section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.probeHistoryTitle} (${history.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (history.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    val report = ProbeReportFormatter.formatTextReport(
                                        results = history.take(25),
                                        isFrench = strings.isFrench
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "EyeEh Local Probe Report")
                                        putExtra(Intent.EXTRA_TEXT, report)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, strings.exportReport))
                                },
                                modifier = Modifier.testTag("export_probe_report_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = strings.exportReport, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.exportReport)
                            }
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("clear_probe_history_button")
                            ) {
                                Text(strings.clearHistory)
                            }
                        }
                    }
                }
            }

            if (history.isEmpty()) {
                item(key = "empty_history") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Radar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = strings.noProbesYetTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.noProbesYetBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(history, key = { it.id }) { record ->
                    ProbeHistoryRowCard(
                        record = record,
                        strings = strings,
                        onDelete = { onDeleteRecord(record.id) }
                    )
                }
            }

            item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ProbeHistoryRowCard(
    record: LocalProbeResult,
    strings: AppStrings,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("probe_history_item_${record.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = record.serviceName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = strings.probeTypeLabel(record.probeType),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "${strings.verdictLabel(record.comparisonVerdict)} • ${record.transportType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor(record.localStatus),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = listOfNotNull(
                    record.totalMs?.let { "${it}ms" },
                    record.httpStatusCode?.let { "HTTP $it" },
                    record.dohDnssecAd?.let { if (it) "DNSSEC AD=1" else "AD=0" },
                    formatRelativeTime(record.timestampMs, strings.isFrench)
                ).joinToString(" • ")
                Text(
                    text = metaParts,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_probe_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete probe record",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
