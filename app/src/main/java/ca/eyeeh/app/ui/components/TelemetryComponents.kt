package ca.eyeeh.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.eyeeh.app.data.model.ComparisonVerdict
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.data.model.TickEntry
import ca.eyeeh.app.i18n.AppStrings
import ca.eyeeh.app.probe.NetworkTransportInfo
import ca.eyeeh.app.ui.theme.LocalStatusPalette
import ca.eyeeh.app.ui.theme.MonoMetricStyle
import ca.eyeeh.app.ui.theme.MonoSmallStyle
import ca.eyeeh.app.ui.theme.StatusPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun statusColor(status: ServiceStatus): Color {
    val p = LocalStatusPalette.current
    return when (status) {
        ServiceStatus.OPERATIONAL -> p.operational
        ServiceStatus.DEGRADED -> p.degraded
        ServiceStatus.PARTIAL_OUTAGE -> p.partialOutage
        ServiceStatus.MAJOR_OUTAGE -> p.majorOutage
        ServiceStatus.MAINTENANCE -> p.maintenance
        ServiceStatus.SEE_VENDOR, ServiceStatus.UNKNOWN -> p.unknown
    }
}

@Composable
fun statusContainerColor(status: ServiceStatus): Color {
    val p = LocalStatusPalette.current
    return when (status) {
        ServiceStatus.OPERATIONAL -> p.operationalContainer
        ServiceStatus.DEGRADED -> p.degradedContainer
        ServiceStatus.PARTIAL_OUTAGE -> p.partialOutageContainer
        ServiceStatus.MAJOR_OUTAGE -> p.majorOutageContainer
        ServiceStatus.MAINTENANCE -> p.maintenanceContainer
        ServiceStatus.SEE_VENDOR, ServiceStatus.UNKNOWN -> p.unknownContainer
    }
}

@Composable
fun StatusBadgePill(
    status: ServiceStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val fg = statusColor(status)
    val bg = statusContainerColor(status)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(fg)
        )
        Text(
            text = strings.statusLabel(status),
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransportPill(
    transport: NetworkTransportInfo,
    modifier: Modifier = Modifier
) {
    val palette = LocalStatusPalette.current
    val fg = if (transport.isConnected) palette.operational else palette.majorOutage
    val bg = if (transport.isConnected) palette.operationalContainer else palette.majorOutageContainer
    val icon = when {
        !transport.isConnected -> Icons.Outlined.CloudOff
        transport.hasVpn -> Icons.Outlined.VpnKey
        transport.label.contains("Wi-Fi", ignoreCase = true) -> Icons.Outlined.Wifi
        else -> Icons.Outlined.SignalCellularAlt
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = transport.label,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = transport.label,
            style = MonoSmallStyle,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun OfflineCacheBanner(
    fetchedAtMs: Long,
    strings: AppStrings,
    isRegionalPreview: Boolean = false,
    generatedAt: String = "",
    modifier: Modifier = Modifier
) {
    val palette = LocalStatusPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (isRegionalPreview) MaterialTheme.colorScheme.secondaryContainer else palette.degradedContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isRegionalPreview) Icons.Rounded.Info else Icons.Outlined.CloudOff,
                contentDescription = if (isRegionalPreview) strings.regionalPreviewBanner else strings.offlineCacheBanner,
                tint = if (isRegionalPreview) MaterialTheme.colorScheme.onSecondaryContainer else palette.degraded,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRegionalPreview) strings.regionalPreviewBanner else strings.offlineCacheBanner,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isRegionalPreview) MaterialTheme.colorScheme.onSecondaryContainer else palette.degraded
                )
                Text(
                    text = if (isRegionalPreview) {
                        val stamp = generatedAt.take(16).replace("T", " ")
                        if (stamp.isNotBlank()) "${strings.regionalPreviewDesc} ($stamp UTC)" else strings.regionalPreviewDesc
                    } else {
                        "${strings.updatedLabel}: ${formatRelativeTime(fetchedAtMs, strings.isFrench)}"
                    },
                    style = MonoSmallStyle,
                    color = if (isRegionalPreview) {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                    } else {
                        palette.degraded.copy(alpha = 0.85f)
                    }
                )
            }
        }
    }
}

@Composable
fun UptimeTicksSparkbar(
    ticks: List<TickEntry>,
    fallbackStatus: ServiceStatus,
    maxBars: Int = 24,
    selectedIndex: Int? = null,
    onTickSelected: ((Int, TickEntry) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalStatusPalette.current
    val resolvedTicks = if (ticks.isNotEmpty()) {
        ticks.takeLast(maxBars)
    } else {
        List(maxBars.coerceAtMost(30)) { TickEntry(timestamp = "$it", status = fallbackStatus) }
    }
    val selectionColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (onTickSelected != null) 28.dp else 18.dp)
            .then(
                if (onTickSelected != null) {
                    Modifier.pointerInput(resolvedTicks) {
                        detectTapGestures { offset ->
                            val count = resolvedTicks.size.coerceAtLeast(1)
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * count)
                                .toInt()
                                .coerceIn(0, count - 1)
                            onTickSelected(idx, resolvedTicks[idx])
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val count = resolvedTicks.size.coerceAtLeast(1)
        val gap = if (count > 40) 1.dp.toPx() else 3.dp.toPx()
        val totalGap = gap * (count - 1)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(1.5f)
        val corner = CornerRadius(if (count > 40) 1.dp.toPx() else 3.dp.toPx())

        resolvedTicks.forEachIndexed { idx, entry ->
            val isSelected = selectedIndex == idx
            val color = palette.colorFor(entry.status)
            val left = idx * (barWidth + gap)
            val barHeight = when (entry.status) {
                ServiceStatus.OPERATIONAL -> size.height
                ServiceStatus.DEGRADED -> size.height * 0.72f
                ServiceStatus.PARTIAL_OUTAGE -> size.height * 0.55f
                ServiceStatus.MAJOR_OUTAGE -> size.height * 0.42f
                else -> size.height * 0.65f
            }
            drawRoundRect(
                color = if (isSelected) selectionColor else color,
                topLeft = Offset(left, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = corner
            )
        }
    }
}

@Composable
fun LatencyWaterfallBar(
    probe: LocalProbeResult,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalStatusPalette.current
    val dns = (probe.dnsMs ?: 0L).coerceAtLeast(0L)
    val tcp = (probe.tcpMs ?: 0L).coerceAtLeast(0L)
    val tls = (probe.tlsMs ?: 0L).coerceAtLeast(0L)
    val ttfb = (probe.ttfbMs ?: 0L).coerceAtLeast(0L)
    val sum = (dns + tcp + tls + ttfb).coerceAtLeast(1L).toFloat()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.timingWaterfallTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            probe.totalMs?.let { total ->
                Text(
                    text = "${total} ms",
                    style = MonoMetricStyle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            var x = 0f
            val segments = listOf(
                dns to palette.waterfallDns,
                tcp to palette.waterfallTcp,
                tls to palette.waterfallTls,
                ttfb to palette.waterfallTtfb
            )
            segments.forEach { (ms, color) ->
                if (ms > 0L) {
                    val w = (ms / sum) * size.width
                    drawRect(
                        color = color,
                        topLeft = Offset(x, 0f),
                        size = Size(w.coerceAtLeast(4f), size.height)
                    )
                    x += w
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TimingLegendItem("DNS", probe.dnsMs, palette.waterfallDns)
            TimingLegendItem("TCP", probe.tcpMs, palette.waterfallTcp)
            TimingLegendItem("TLS", probe.tlsMs, palette.waterfallTls)
            TimingLegendItem("TTFB", probe.ttfbMs, palette.waterfallTtfb)
        }
    }
}

@Composable
private fun TimingLegendItem(label: String, ms: Long?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label ${ms?.let { "${it}ms" } ?: "—"}",
            style = MonoSmallStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ComparisonVerdictCard(
    verdict: ComparisonVerdict,
    backendStatus: ServiceStatus?,
    localStatus: ServiceStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalStatusPalette.current
    val (accent, bg, icon) = when (verdict) {
        ComparisonVerdict.BOTH_HEALTHY -> Triple(palette.operational, palette.operationalContainer, Icons.Rounded.CheckCircle)
        ComparisonVerdict.LOCAL_ISSUE -> Triple(palette.partialOutage, palette.partialOutageContainer, Icons.Rounded.Warning)
        ComparisonVerdict.WIDESPREAD_OUTAGE -> Triple(palette.majorOutage, palette.majorOutageContainer, Icons.Rounded.Error)
        ComparisonVerdict.EDGE_VARIANCE -> Triple(palette.degraded, palette.degradedContainer, Icons.Rounded.Info)
        ComparisonVerdict.LOCAL_ONLY -> Triple(palette.maintenance, palette.maintenanceContainer, Icons.Rounded.Info)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(bg.copy(alpha = 0.65f))
            .border(1.dp, accent.copy(alpha = 0.35f), MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = strings.verdictLabel(verdict),
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = strings.verdictLabel(verdict),
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = strings.verdictExplanation(verdict),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.eyeehBackend,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusBadgePill(
                    status = backendStatus ?: ServiceStatus.UNKNOWN,
                    strings = strings
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.thisDevice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusBadgePill(
                    status = localStatus,
                    strings = strings
                )
            }
        }
    }
}

private fun StatusPalette.colorFor(status: ServiceStatus): Color = when (status) {
    ServiceStatus.OPERATIONAL -> operational
    ServiceStatus.DEGRADED -> degraded
    ServiceStatus.PARTIAL_OUTAGE -> partialOutage
    ServiceStatus.MAJOR_OUTAGE -> majorOutage
    ServiceStatus.MAINTENANCE -> maintenance
    ServiceStatus.SEE_VENDOR, ServiceStatus.UNKNOWN -> unknown
}

fun formatRelativeTime(epochMs: Long, isFrench: Boolean): String {
    if (epochMs <= 0L) return "—"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> if (isFrench) "à l'instant" else "just now"
        diffSec < 3600 -> {
            val mins = diffSec / 60
            if (isFrench) "il y a ${mins} min" else "${mins}m ago"
        }
        diffSec < 86400 -> {
            val hrs = diffSec / 3600
            if (isFrench) "il y a ${hrs} h" else "${hrs}h ago"
        }
        else -> {
            SimpleDateFormat("MMM d, HH:mm", if (isFrench) Locale.CANADA_FRENCH else Locale.CANADA)
                .format(Date(epochMs))
        }
    }
}

fun formatClockTimestamp(epochMs: Long, useUtc: Boolean): String {
    if (epochMs <= 0L) return "—"
    val fmt = SimpleDateFormat(if (useUtc) "HH:mm:ss 'UTC'" else "HH:mm:ss", Locale.US).apply {
        if (useUtc) timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(epochMs))
}
