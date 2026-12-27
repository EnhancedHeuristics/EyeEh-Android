package com.example.data.model

enum class ServiceStatus(val severity: Int) {
    OPERATIONAL(0),
    MAINTENANCE(1),
    DEGRADED(2),
    PARTIAL_OUTAGE(3),
    MAJOR_OUTAGE(4),
    SEE_VENDOR(1),
    UNKNOWN(0);

    val isIssue: Boolean
        get() = this == DEGRADED || this == PARTIAL_OUTAGE || this == MAJOR_OUTAGE

    companion object {
        fun fromRaw(raw: String?): ServiceStatus {
            val normalized = raw?.trim()?.lowercase()?.replace("-", "_")?.replace(" ", "_") ?: return UNKNOWN
            return when {
                normalized in setOf("operational", "up", "ok", "healthy", "normal", "pass", "passing", "online", "green") -> OPERATIONAL
                normalized in setOf("degraded", "degraded_performance", "slow", "warn", "warning", "minor", "yellow") -> DEGRADED
                normalized in setOf("partial", "partial_outage", "partial_disruption", "orange") -> PARTIAL_OUTAGE
                normalized in setOf("major", "major_outage", "outage", "down", "critical", "fail", "failing", "offline", "red") -> MAJOR_OUTAGE
                normalized in setOf("maintenance", "under_maintenance", "scheduled_maintenance", "blue") -> MAINTENANCE
                normalized in setOf("see_vendor", "vendor", "check_vendor", "external") -> SEE_VENDOR
                normalized.contains("major") || normalized.contains("outage") && !normalized.contains("partial") -> MAJOR_OUTAGE
                normalized.contains("partial") -> PARTIAL_OUTAGE
                normalized.contains("degrad") || normalized.contains("warn") -> DEGRADED
                normalized.contains("maint") -> MAINTENANCE
                normalized.contains("vendor") -> SEE_VENDOR
                normalized.contains("oper") || normalized.contains("health") -> OPERATIONAL
                else -> UNKNOWN
            }
        }
    }
}

enum class ServiceCategory(val key: String) {
    PRODUCTIVITY_CLOUD("productivity_cloud"),
    NETWORK_SECURITY("network_security"),
    POS_PAYMENTS("pos_payments"),
    ACCOUNTING_HR("accounting_hr"),
    TELECOM_ISP("telecom_isp"),
    SHIPPING_GOV("shipping_gov"),
    OTHER("other");

    companion object {
        fun fromRaw(raw: String?): ServiceCategory {
            val s = raw?.trim()?.lowercase() ?: return OTHER
            return when {
                s.contains("product") || s.contains("cloud") || s.contains("identity") || s.contains("saas") || s.contains("collab") -> PRODUCTIVITY_CLOUD
                s.contains("network") || s.contains("storage") || s.contains("security") || s.contains("dns") || s.contains("cdn") -> NETWORK_SECURITY
                s.contains("pos") || s.contains("pay") || s.contains("commerce") || s.contains("bank") || s.contains("retail") -> POS_PAYMENTS
                s.contains("account") || s.contains("payroll") || s.contains("hr") || s.contains("finance") || s.contains("tax") -> ACCOUNTING_HR
                s.contains("telecom") || s.contains("isp") || s.contains("carrier") || s.contains("backbone") || s.contains("bgp") -> TELECOM_ISP
                s.contains("ship") || s.contains("logist") || s.contains("gov") || s.contains("post") || s.contains("public") || s.contains("cra") -> SHIPPING_GOV
                else -> OTHER
            }
        }
    }
}

data class TickEntry(
    val timestamp: String,
    val status: ServiceStatus,
    val latencyMs: Int? = null
)

data class MonitoredService(
    val id: String,
    val nameEn: String,
    val nameFr: String,
    val category: ServiceCategory,
    val rawCategoryLabel: String = "",
    val status: ServiceStatus,
    val latencyMs: Int? = null,
    val httpStatus: Int? = null,
    val probeMethod: String = "HTTPS",
    val probeTargetUrl: String? = null,
    val probeHost: String? = null,
    val oidcDiscoveryUrl: String? = null,
    val vendorStatusUrl: String? = null,
    val summaryEn: String = "",
    val summaryFr: String = "",
    val ticks24h: List<TickEntry> = emptyList(),
    val ticks90d: List<TickEntry> = emptyList(),
    val uptime24hPct: Double? = null,
    val uptime90dPct: Double? = null,
    val activeIncidentCount: Int = 0
) {
    fun localizedName(isFrench: Boolean): String = if (isFrench && nameFr.isNotBlank()) nameFr else nameEn
    fun localizedSummary(isFrench: Boolean): String = if (isFrench && summaryFr.isNotBlank()) summaryFr else summaryEn
}

enum class HistoryTimeframe {
    HOURS_24,
    DAYS_90
}

data class VendorAdvisoryItem(
    val id: String,
    val vendorName: String,
    val title: String,
    val summary: String,
    val status: ServiceStatus,
    val publishedAt: String,
    val url: String? = null,
    val regionNote: String = ""
)

data class IncidentItem(
    val id: String,
    val serviceId: String?,
    val serviceName: String,
    val title: String,
    val summary: String,
    val severity: ServiceStatus,
    val stateLabel: String,
    val startedAt: String,
    val updatedAt: String,
    val url: String? = null,
    val isActive: Boolean = false
)

data class BreachAdvisoryItem(
    val id: String,
    val title: String,
    val organization: String,
    val source: String,
    val severity: String,
    val publishedAt: String,
    val summary: String,
    val url: String? = null,
    val category: String = "Advisory"
)

data class StatusSnapshot(
    val generatedAt: String,
    val fetchedAtEpochMs: Long,
    val isFromCache: Boolean,
    val overallStatus: ServiceStatus,
    val services: List<MonitoredService>,
    val activeIncidents: List<IncidentItem>,
    val vendorAdvisories: List<VendorAdvisoryItem> = emptyList()
) {
    val operationalCount: Int get() = services.count { it.status == ServiceStatus.OPERATIONAL }
    val degradedCount: Int get() = services.count { it.status == ServiceStatus.DEGRADED }
    val outageCount: Int get() = services.count { it.status == ServiceStatus.PARTIAL_OUTAGE || it.status == ServiceStatus.MAJOR_OUTAGE }
    val maintenanceCount: Int get() = services.count { it.status == ServiceStatus.MAINTENANCE }
}

data class AsnHealthItem(
    val asn: String,
    val name: String,
    val status: ServiceStatus,
    val visibilityPct: Double? = null,
    val announcedPrefixes: Int? = null,
    val anomalyDetected: Boolean = false,
    val source: String = "RIPEstat / IODA",
    val notes: String = ""
)

data class IxpHealthItem(
    val id: String,
    val name: String,
    val city: String,
    val status: ServiceStatus,
    val peersCount: Int? = null,
    val latencyMs: Int? = null
)

data class CaDnssecHealth(
    val status: ServiceStatus,
    val adValidated: Boolean?,
    val rrsigValid: Boolean?,
    val checkedAt: String = "",
    val notes: String = ""
)

data class RipeAtlasSummary(
    val onlineProbesCa: Int? = null,
    val totalProbesCa: Int? = null,
    val connectedAsns: Int? = null,
    val medianRttMs: Double? = null,
    val status: ServiceStatus = ServiceStatus.UNKNOWN,
    val notes: String = ""
)

data class CanadianNetworkHealth(
    val generatedAt: String,
    val fetchedAtEpochMs: Long,
    val isFromCache: Boolean,
    val asns: List<AsnHealthItem>,
    val ixps: List<IxpHealthItem>,
    val caDnssec: CaDnssecHealth,
    val ripeAtlas: RipeAtlasSummary = RipeAtlasSummary()
)

enum class LocalProbeType(val code: String) {
    FULL_SUITE("FULL_SUITE"),
    HTTPS_API("HTTPS_API"),
    OIDC("OIDC"),
    DNS_DNSSEC("DNS_DNSSEC"),
    TCP_LATENCY("TCP_LATENCY");

    companion object {
        fun fromCode(code: String): LocalProbeType =
            entries.firstOrNull { it.code == code } ?: FULL_SUITE
    }
}

enum class ComparisonVerdict(val code: String) {
    BOTH_HEALTHY("BOTH_HEALTHY"),
    LOCAL_ISSUE("LOCAL_ISSUE"),
    WIDESPREAD_OUTAGE("WIDESPREAD_OUTAGE"),
    EDGE_VARIANCE("EDGE_VARIANCE"),
    LOCAL_ONLY("LOCAL_ONLY");

    companion object {
        fun fromCode(code: String): ComparisonVerdict =
            entries.firstOrNull { it.code == code } ?: LOCAL_ONLY

        fun evaluate(local: ServiceStatus, backend: ServiceStatus?): ComparisonVerdict {
            if (backend == null || backend == ServiceStatus.UNKNOWN || backend == ServiceStatus.SEE_VENDOR) {
                return LOCAL_ONLY
            }
            val localOk = local == ServiceStatus.OPERATIONAL
            val backendOk = backend == ServiceStatus.OPERATIONAL || backend == ServiceStatus.MAINTENANCE
            return when {
                localOk && backendOk -> BOTH_HEALTHY
                !localOk && backendOk -> LOCAL_ISSUE
                !localOk && !backendOk -> WIDESPREAD_OUTAGE
                else -> EDGE_VARIANCE
            }
        }
    }
}

data class LocalProbeResult(
    val id: Long = 0,
    val serviceId: String? = null,
    val serviceName: String,
    val probeType: LocalProbeType,
    val targetUrl: String,
    val targetHost: String,
    val port: Int = 443,
    val timestampMs: Long = System.currentTimeMillis(),
    val transportType: String = "Unknown",
    val dnsMs: Long? = null,
    val tcpMs: Long? = null,
    val tlsMs: Long? = null,
    val ttfbMs: Long? = null,
    val totalMs: Long? = null,
    val httpStatusCode: Int? = null,
    val tlsVersion: String? = null,
    val resolvedIps: List<String> = emptyList(),
    val systemDnsSuccess: Boolean = false,
    val dohDnssecAd: Boolean? = null,
    val dohAnswerSummary: String? = null,
    val oidcValid: Boolean? = null,
    val oidcIssuer: String? = null,
    val tcpSamplesMs: List<Long> = emptyList(),
    val localStatus: ServiceStatus,
    val backendStatus: ServiceStatus? = null,
    val comparisonVerdict: ComparisonVerdict,
    val errorMessage: String? = null
)

enum class AppLanguage(val code: String) {
    EN("en"),
    FR("fr");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code.equals("fr", ignoreCase = true)) FR else EN
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode = when (code?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useUtcTime: Boolean = true,
    val alertsEnabled: Boolean = false,
    val pollIntervalMinutes: Long = 30L,
    val notifyOnDegraded: Boolean = true,
    val alertsWatchlistOnly: Boolean = false,
    val pinnedServiceIds: Set<String> = emptySet(),
    val customBaseUrl: String = DEFAULT_BASE_URL
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://data.eyeeh.ca"
        const val WEB_BASE_URL = "https://eyeeh.ca"
    }
}
