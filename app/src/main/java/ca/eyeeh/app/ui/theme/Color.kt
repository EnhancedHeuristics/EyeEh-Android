package ca.eyeeh.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Crisp Canadian Telemetry
val CrimsonLight = Color(0xFFC81D25)
val OnCrimsonLight = Color(0xFFFFFFFF)
val CrimsonContainerLight = Color(0xFFFFDAD8)
val OnCrimsonContainerLight = Color(0xFF410004)

val SlateSecondaryLight = Color(0xFF334155)
val OnSlateSecondaryLight = Color(0xFFFFFFFF)
val SlateSecondaryContainerLight = Color(0xFFE2E8F0)
val OnSlateSecondaryContainerLight = Color(0xFF0F172A)

val TealTertiaryLight = Color(0xFF0F766E)
val OnTealTertiaryLight = Color(0xFFFFFFFF)
val TealTertiaryContainerLight = Color(0xFFCCFBF1)
val OnTealTertiaryContainerLight = Color(0xFF042F2E)

val CanvasLight = Color(0xFFF4F6F9)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFE8EDF3)
val OnSurfaceLight = Color(0xFF0F172A)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)
val OutlineVariantLight = Color(0xFFE2E8F0)

// Dark Palette — Deep Slate NOC Telemetry
val CrimsonDark = Color(0xFFFF6B73)
val OnCrimsonDark = Color(0xFF560008)
val CrimsonContainerDark = Color(0xFF7D1017)
val OnCrimsonContainerDark = Color(0xFFFFDAD8)

val SlateSecondaryDark = Color(0xFF94A3B8)
val OnSlateSecondaryDark = Color(0xFF0F172A)
val SlateSecondaryContainerDark = Color(0xFF1E293B)
val OnSlateSecondaryContainerDark = Color(0xFFE2E8F0)

val TealTertiaryDark = Color(0xFF5EEAD4)
val OnTealTertiaryDark = Color(0xFF042F2E)
val TealTertiaryContainerDark = Color(0xFF115E59)
val OnTealTertiaryContainerDark = Color(0xFFCCFBF1)

val CanvasDark = Color(0xFF0D1117)
val SurfaceDark = Color(0xFF161B22)
val SurfaceVariantDark = Color(0xFF21262D)
val OnSurfaceDark = Color(0xFFF0F6FC)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF364152)
val OutlineVariantDark = Color(0xFF252D38)

@Immutable
data class StatusPalette(
    val operational: Color,
    val operationalContainer: Color,
    val degraded: Color,
    val degradedContainer: Color,
    val partialOutage: Color,
    val partialOutageContainer: Color,
    val majorOutage: Color,
    val majorOutageContainer: Color,
    val maintenance: Color,
    val maintenanceContainer: Color,
    val unknown: Color,
    val unknownContainer: Color,
    val waterfallDns: Color,
    val waterfallTcp: Color,
    val waterfallTls: Color,
    val waterfallTtfb: Color
)

val LightStatusPalette = StatusPalette(
    operational = Color(0xFF0E9F6E),
    operationalContainer = Color(0xFFD1FAE5),
    degraded = Color(0xFFB45309),
    degradedContainer = Color(0xFFFEF3C7),
    partialOutage = Color(0xFFC2410C),
    partialOutageContainer = Color(0xFFFFEDD5),
    majorOutage = Color(0xFFDC2626),
    majorOutageContainer = Color(0xFFFEE2E2),
    maintenance = Color(0xFF4338CA),
    maintenanceContainer = Color(0xFFE0E7FF),
    unknown = Color(0xFF475569),
    unknownContainer = Color(0xFFE2E8F0),
    waterfallDns = Color(0xFF0284C7),
    waterfallTcp = Color(0xFFD97706),
    waterfallTls = Color(0xFF7C3AED),
    waterfallTtfb = Color(0xFF059669)
)

val DarkStatusPalette = StatusPalette(
    operational = Color(0xFF34D399),
    operationalContainer = Color(0xFF064E3B),
    degraded = Color(0xFFFBBF24),
    degradedContainer = Color(0xFF78350F),
    partialOutage = Color(0xFFFB923C),
    partialOutageContainer = Color(0xFF7C2D12),
    majorOutage = Color(0xFFF87171),
    majorOutageContainer = Color(0xFF7F1D1D),
    maintenance = Color(0xFF818CF8),
    maintenanceContainer = Color(0xFF312E81),
    unknown = Color(0xFF94A3B8),
    unknownContainer = Color(0xFF1E293B),
    waterfallDns = Color(0xFF38BDF8),
    waterfallTcp = Color(0xFFFBBF24),
    waterfallTls = Color(0xFFA78BFA),
    waterfallTtfb = Color(0xFF34D399)
)

val LocalStatusPalette = staticCompositionLocalOf { LightStatusPalette }
