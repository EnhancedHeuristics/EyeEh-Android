package ca.eyeeh.app.data.model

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
                normalized in setOf(
                    "operational", "operating", "active", "up", "ok", "healthy", "normal",
                    "pass", "passing", "online", "green", "none"
                ) -> OPERATIONAL
                normalized in setOf(
                    "degraded", "degraded_performance", "slow", "warn", "warning",
                    "minor", "yellow", "investigating", "monitoring"
                ) -> DEGRADED
                normalized in setOf(
                    "partial", "partial_outage", "partial_disruption", "orange", "moderate"
                ) -> PARTIAL_OUTAGE
                normalized in setOf(
                    "major", "major_outage", "outage", "down", "critical", "fail",
                    "failing", "offline", "red", "high"
                ) -> MAJOR_OUTAGE
                normalized in setOf(
                    "maintenance", "under_maintenance", "scheduled_maintenance", "blue", "planned"
                ) -> MAINTENANCE
                normalized in setOf(
                    "see_vendor", "link_only", "official_link_only", "vendor", "check_vendor", "external"
                ) -> SEE_VENDOR
                normalized in setOf("no_data", "unknown", "awaiting", "pending", "") -> UNKNOWN
                normalized.contains("major") || (normalized.contains("outage") && !normalized.contains("partial")) -> MAJOR_OUTAGE
                normalized.contains("partial") -> PARTIAL_OUTAGE
                normalized.contains("degrad") || normalized.contains("warn") || normalized.contains("slow") -> DEGRADED
                normalized.contains("maint") -> MAINTENANCE
                normalized.contains("vendor") || normalized.contains("link_only") -> SEE_VENDOR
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
    val latencyMs: Int? = null,
    val uptimePct: Double? = null,
    val checksTotal: Int = 0
)

data class MonitoredService(
    val id: String,
    val nameEn: String,
    val nameFr: String,
    val category: ServiceCategory,
    val rawCategoryLabel: String = "",
    val status: ServiceStatus,
    val statusDetail: String = "",
    val canadianFocus: String = "",
    val adapter: String = "platform_probe",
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
    val activeIncidentCount: Int = 0,
    val activeAdvisoriesCount: Int = 0,
    val hasVendorAdvisoryFeed: Boolean = false,
    val sectorTags: List<String> = emptyList(),
    val caCloudRegions: List<String> = emptyList(),
    val confidenceLevel: String? = null,
    val suspectedCause: String? = null
) {
    val isLinkOnly: Boolean get() = adapter.equals("official_link_only", ignoreCase = true)
    fun localizedName(isFrench: Boolean): String = if (isFrench && nameFr.isNotBlank()) nameFr else nameEn
    fun localizedSummary(isFrench: Boolean): String =
        (if (isFrench && summaryFr.isNotBlank()) summaryFr else summaryEn)
            .ifBlank { statusDetail.ifBlank { canadianFocus } }
}

enum class HistoryTimeframe {
    HOURS_24,
    DAYS_90
}

data class VendorAdvisoryItem(
    val id: String,
    val serviceSlug: String? = null,
    val vendorName: String,
    val title: String,
    val summary: String,
    val status: ServiceStatus,
    val publishedAt: String,
    val url: String? = null,
    val regionNote: String = "",
    val caImpacted: Boolean = true
)

data class IncidentItem(
    val id: String,
    val serviceId: String?,
    val serviceName: String,
    val title: String,
    val summary: String,
    val severity: ServiceStatus,
    val stateLabel: String,
    val source: String = "platform_probe",
    val startedAt: String,
    val updatedAt: String,
    val url: String? = null,
    val isActive: Boolean = false,
    val caImpacted: Boolean = true,
    val aiSummary: String? = null,
    val likelyLayer: String? = null,
    val confidenceLevel: String? = null,
    val suspectedCause: String? = null
)

data class BreachAdvisoryItem(
    val id: String,
    val title: String,
    val organization: String,
    val domain: String? = null,
    val source: String,
    val severity: String,
    val publishedAt: String,
    val summary: String,
    val url: String? = null,
    val category: String = "Advisory",
    val verification: String = "cyber_advisory",
    val isCanadian: Boolean = true,
    val pwnCount: Long? = null,
    val dataClasses: List<String> = emptyList(),
    val corroboratedBy: List<String> = emptyList()
)

data class StatusSnapshot(
    val generatedAt: String,
    val fetchedAtEpochMs: Long,
    val isFromCache: Boolean,
    val isRegionalPreview: Boolean = false,
    val overallStatus: ServiceStatus,
    val services: List<MonitoredService>,
    val activeIncidents: List<IncidentItem>,
    val vendorAdvisories: List<VendorAdvisoryItem> = emptyList(),
    val caImpactedCount: Int = 0
) {
    val operationalCount: Int get() = services.count { it.status == ServiceStatus.OPERATIONAL }
    val degradedCount: Int get() = services.count { it.status == ServiceStatus.DEGRADED }
    val outageCount: Int get() = services.count { it.status == ServiceStatus.PARTIAL_OUTAGE || it.status == ServiceStatus.MAJOR_OUTAGE }
    val maintenanceCount: Int get() = services.count { it.status == ServiceStatus.MAINTENANCE }
}

data class AsnHealthItem(
    val asn: String,
    val asnNumber: Int? = null,
    val name: String,
    val tier: String = "independent",
    val region: String = "Canada",
    val provinces: List<String> = emptyList(),
    val status: ServiceStatus,
    val visibilityPct: Double? = null,
    val announcedPrefixes: Int? = null,
    val v6Prefixes: Int? = null,
    val iodaBgpDeltaPct: Double? = null,
    val atlasProbesConnected: Int? = null,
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
    val latencyMs: Int? = null,
    val website: String? = null
)

data class DnsResolverHealth(
    val key: String,
    val label: String,
    val provider: String,
    val protocol: String,
    val targetQname: String,
    val status: ServiceStatus,
    val latencyMs: Int? = null,
    val dnsStatus: Int? = null,
    val dnssecAd: Boolean? = null,
    val answerCount: Int? = null,
    val statusDetail: String = "",
    val checkedAt: String = "",
    val dnssecAlgorithms: List<DnssecAlgorithmEntry>? = null,
    val dnssecPosture: DnssecPosture? = null
)

enum class DnssecPosture(val code: String) {
    PQC_READY("pqc_ready"),
    CNSA_INTERIM_COMPLIANT("cnsa_interim_compliant"),
    TRANSITIONAL("transitional"),
    PRE_2028_DEPRECATED("pre_2028_deprecated"),
    UNKNOWN("unknown");

    companion object {
        fun fromCode(raw: String?): DnssecPosture =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: UNKNOWN

        fun classifyAlgorithm(algorithm: Int): DnssecPosture = when (algorithm) {
            13, 15, 1, 3, 5, 6, 7, 12 -> PRE_2028_DEPRECATED
            14, 16 -> CNSA_INTERIM_COMPLIANT
            8, 10 -> TRANSITIONAL
            else -> UNKNOWN
        }

        fun classifyAlgorithms(algorithms: List<Int>): DnssecPosture {
            val valid = algorithms.filter { it in 0..255 }.distinct()
            if (valid.isEmpty()) return UNKNOWN
            val classes = valid.map { classifyAlgorithm(it) }
            return when {
                PRE_2028_DEPRECATED in classes -> PRE_2028_DEPRECATED
                TRANSITIONAL in classes -> TRANSITIONAL
                CNSA_INTERIM_COMPLIANT in classes -> CNSA_INTERIM_COMPLIANT
                classes.all { it == PQC_READY } -> PQC_READY
                else -> UNKNOWN
            }
        }

        fun algorithmMnemonic(algorithm: Int): String = when (algorithm) {
            1 -> "RSAMD5"
            3 -> "DSA"
            5 -> "RSASHA1"
            6 -> "DSA-NSEC3-SHA1"
            7 -> "RSASHA1-NSEC3-SHA1"
            8 -> "RSASHA256"
            10 -> "RSASHA512"
            12 -> "ECC-GOST"
            13 -> "ECDSAP256SHA256"
            14 -> "ECDSAP384SHA384"
            15 -> "ED25519"
            16 -> "ED448"
            else -> "ALG-$algorithm"
        }

        fun humanPostureLabel(posture: DnssecPosture, isFrench: Boolean = false): String = if (isFrench) {
            when (posture) {
                PQC_READY -> "Prêt PQC"
                CNSA_INTERIM_COMPLIANT -> "Intérimaire P-384 / CNSA"
                TRANSITIONAL -> "Transitionnel"
                PRE_2028_DEPRECATED -> "Transition pré-2028"
                UNKNOWN -> "Inconnu"
            }
        } else {
            when (posture) {
                PQC_READY -> "PQC Ready"
                CNSA_INTERIM_COMPLIANT -> "P-384 Interim"
                TRANSITIONAL -> "Transitional"
                PRE_2028_DEPRECATED -> "Pre-2028 Transition"
                UNKNOWN -> "Unknown"
            }
        }

        fun formatAlgorithmSummary(entry: DnssecAlgorithmEntry, isFrench: Boolean = false): String {
            val postureLabel = when (entry.algorithm) {
                14 -> if (isFrench) "Intérimaire P-384" else "P-384 Interim"
                else -> humanPostureLabel(entry.posture, isFrench)
            }
            return "Alg ${entry.algorithm} ${entry.mnemonic} ($postureLabel)"
        }
    }
}

data class DnssecAlgorithmEntry(
    val algorithm: Int,
    val mnemonic: String,
    val posture: DnssecPosture,
    val rrTypes: List<String> = emptyList()
)

data class VendorDnsHealth(
    val slug: String,
    val host: String,
    val resolver: String,
    val status: ServiceStatus,
    val dnssecAd: Boolean? = null,
    val latencyMs: Int? = null,
    val answerCount: Int? = null
)

data class NetworkEventItem(
    val id: String,
    val source: String,
    val entityType: String,
    val entityCode: String,
    val entityName: String,
    val title: String,
    val summary: String,
    val severity: String,
    val startedAt: String,
    val endedAt: String? = null,
    val url: String? = null
)

data class CaCountryStats(
    val asnsRis: Int? = null,
    val asnsStats: Int? = null,
    val v4PrefixesRis: Int? = null,
    val v6PrefixesRis: Int? = null,
    val statsDate: String? = null
)

data class CaDnssecHealth(
    val status: ServiceStatus,
    val adValidated: Boolean?,
    val rrsigValid: Boolean?,
    val checkedAt: String = "",
    val notes: String = "",
    val dnssecAlgorithms: List<DnssecAlgorithmEntry>? = null,
    val dnssecPosture: DnssecPosture? = null
)

data class RipeAtlasSummary(
    val onlineProbesCa: Int? = null,
    val totalProbesCa: Int? = null,
    val disconnectedProbesCa: Int? = null,
    val anchorsConnected: Int? = null,
    val connectedAsns: Int? = null,
    val medianRttMs: Double? = null,
    val status: ServiceStatus = ServiceStatus.UNKNOWN,
    val notes: String = ""
)

data class CanadianNetworkHealth(
    val generatedAt: String,
    val fetchedAtEpochMs: Long,
    val isFromCache: Boolean,
    val isRegionalPreview: Boolean = false,
    val asns: List<AsnHealthItem>,
    val ixps: List<IxpHealthItem>,
    val caDnssec: CaDnssecHealth,
    val dnsResolvers: List<DnsResolverHealth> = emptyList(),
    val vendorDns: List<VendorDnsHealth> = emptyList(),
    val events: List<NetworkEventItem> = emptyList(),
    val countryStats: CaCountryStats? = null,
    val ripeAtlas: RipeAtlasSummary = RipeAtlasSummary()
)

// --- Pages Static Datasets (100% eyeeh.ca parity) ---

data class ByosServicePreset(
    val slug: String,
    val displayName: String,
    val category: String,
    val focusEn: String,
    val focusFr: String,
    val probeEndpoint: String?,
    val officialStatusUrl: String?,
    val isLinkOnly: Boolean
)

data class SectorEdition(
    val slug: String,
    val code: String,
    val order: Int,
    val nameEn: String,
    val nameFr: String,
    val taglineEn: String,
    val taglineFr: String,
    val descriptionEn: String,
    val descriptionFr: String,
    val slaTargetPct: Double? = null,
    val latencyBudgetMs: Int? = null,
    val regulatorySummaryEn: String = "",
    val regulatorySummaryFr: String = "",
    val frameworks: List<String> = emptyList(),
    val criticalSlugs: List<String> = emptyList(),
    val highSlugs: List<String> = emptyList(),
    val supportingSlugs: List<String> = emptyList(),
    val priorityAsns: List<Int> = emptyList(),
    val priorityIxps: List<String> = emptyList(),
    val byosPresets: List<ByosServicePreset> = emptyList(),
    val kbSlug: String? = null,
    val kbTitleEn: String? = null,
    val kbTitleFr: String? = null
) {
    val allServiceSlugs: List<String> get() = (criticalSlugs + highSlugs + supportingSlugs).distinct()
    fun localizedName(isFrench: Boolean): String = if (isFrench && nameFr.isNotBlank()) nameFr else nameEn
    fun localizedTagline(isFrench: Boolean): String = if (isFrench && taglineFr.isNotBlank()) taglineFr else taglineEn
}

data class CanadianRegion(
    val code: String,
    val kind: String,
    val nameEn: String,
    val nameFr: String,
    val capitalEn: String,
    val capitalFr: String,
    val primaryAsns: List<Int> = emptyList()
) {
    fun localizedName(isFrench: Boolean): String = if (isFrench && nameFr.isNotBlank()) nameFr else nameEn
}

data class AtlasFacility(
    val id: String,
    val operator: String,
    val name: String,
    val province: String,
    val city: String,
    val metro: String,
    val category: String,
    val status: String,
    val powerMw: Double? = null,
    val website: String? = null
)

data class AtlasPhysicalNetwork(
    val id: String,
    val name: String,
    val category: String,
    val operator: String,
    val provinces: List<String> = emptyList(),
    val routeEn: String = "",
    val routeFr: String = "",
    val status: String = "operating"
)

data class AtlasGridProfile(
    val province: String,
    val nameEn: String,
    val nameFr: String,
    val gridOperator: String,
    val cleanShareLabel: String,
    val mixEn: String,
    val mixFr: String,
    val coolingEn: String,
    val coolingFr: String
)

data class AtlasCorridor(
    val id: String,
    val titleEn: String,
    val titleFr: String,
    val provinces: List<String>,
    val summaryEn: String,
    val summaryFr: String,
    val metrics: List<Pair<String, String>> = emptyList()
)

data class AtlasSatellite(
    val id: String,
    val name: String,
    val operator: String,
    val ownership: String,
    val orbit: String,
    val orbitDetail: String,
    val missionCategory: String,
    val status: String
)

data class AtlasDataset(
    val snapshotDate: String = "",
    val facilitiesTotal: Int = 0,
    val provincesCovered: Int = 13,
    val physicalNetworksTotal: Int = 0,
    val satellitesTotal: Int = 0,
    val facilities: List<AtlasFacility> = emptyList(),
    val physicalNetworks: List<AtlasPhysicalNetwork> = emptyList(),
    val gridProfiles: List<AtlasGridProfile> = emptyList(),
    val corridors: List<AtlasCorridor> = emptyList(),
    val satellites: List<AtlasSatellite> = emptyList()
)

data class EntityIndexItem(
    val id: String,
    val name: String,
    val legalName: String,
    val type: String,
    val sector: String,
    val jurisdiction: String,
    val domain: String? = null,
    val registrySource: String = "",
    val standing: String = "",
    val impactScore: Int = 0,
    val breachCount: Int = 0,
    val advisoryCount: Int = 0,
    val litigationCount: Int = 0,
    val verificationUrl: String? = null
)

data class EntityIndexSummary(
    val snapshotDate: String = "",
    val totalEntities: Int = 0,
    val publishedEntities: Int = 0,
    val impactedEntities: Int = 0,
    val totalImpacts: Int = 0,
    val entities: List<EntityIndexItem> = emptyList()
)

data class LitigationCaseItem(
    val id: String,
    val courtName: String,
    val jurisdiction: String,
    val citation: String,
    val title: String,
    val summary: String,
    val publishedAt: String,
    val topicTags: List<String> = emptyList(),
    val sourceUrl: String? = null,
    val canliiUrl: String? = null
)

data class LitigationFeedSummary(
    val snapshotDate: String = "",
    val totalCases: Int = 0,
    val sourcesActive: Int = 0,
    val complianceNote: String = "",
    val cases: List<LitigationCaseItem> = emptyList()
)

data class KnowledgeIndustrySummary(
    val slug: String,
    val sectorSlug: String,
    val code: String,
    val kind: String,
    val titleEn: String,
    val titleFr: String,
    val taglineEn: String,
    val taglineFr: String
) {
    fun localizedTitle(isFrench: Boolean): String = if (isFrench && titleFr.isNotBlank()) titleFr else titleEn
    fun localizedTagline(isFrench: Boolean): String = if (isFrench && taglineFr.isNotBlank()) taglineFr else taglineEn
}

data class KnowledgeHighlight(
    val stat: String,
    val label: String,
    val detail: String
)

data class KnowledgeEntryItem(
    val title: String,
    val subtitle: String,
    val detail: String,
    val badge: String = "",
    val url: String? = null
)

data class KnowledgeDomainDetail(
    val slug: String,
    val titleEn: String,
    val titleFr: String,
    val subtitleEn: String,
    val subtitleFr: String,
    val editionLabel: String,
    val executiveLead: String,
    val highlights: List<KnowledgeHighlight> = emptyList(),
    val sections: List<Pair<String, List<KnowledgeEntryItem>>> = emptyList()
)

// --- Local Probes & Preferences ---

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
    val errorMessage: String? = null,
    val dnssecAlgorithms: List<DnssecAlgorithmEntry>? = null,
    val dnssecPosture: DnssecPosture? = null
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
    val regionNoticeEnabled: Boolean = true,
    val pinnedServiceIds: Set<String> = emptySet(),
    val customBaseUrl: String = DEFAULT_BASE_URL
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://data.eyeeh.ca"
        const val WEB_BASE_URL = "https://eyeeh.ca"
        const val GITHUB_STATIC_FALLBACK_BASE = "https://raw.githubusercontent.com/EnhancedHeuristics/EyeEh/main/site"
        const val INTAKE_BASE_URL = "https://intake.eyeeh.ca"
    }
}
