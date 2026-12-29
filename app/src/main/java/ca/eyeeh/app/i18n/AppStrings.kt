package ca.eyeeh.app.i18n

import ca.eyeeh.app.data.model.AppLanguage
import ca.eyeeh.app.data.model.ComparisonVerdict
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.data.model.ServiceCategory
import ca.eyeeh.app.data.model.ServiceStatus

data class AppStrings(
    val isFrench: Boolean,
    val appTagline: String,
    val navStatus: String,
    val navProbes: String,
    val navNetwork: String,
    val navAdvisories: String,
    val navSettings: String,
    val allSectors: String,
    val issuesOnly: String,
    val searchServicesHint: String,
    val refresh: String,
    val offlineCacheBanner: String,
    val regionalPreviewBanner: String,
    val regionalPreviewDesc: String,
    val liveFeedBadge: String,
    val updatedLabel: String,
    val operationalCountLabel: String,
    val degradedCountLabel: String,
    val outageCountLabel: String,
    val probeLocally: String,
    val probingNow: String,
    val runLocalProbe: String,
    val runBatchSweep: String,
    val runningBatch: String,
    val localVsBackend: String,
    val eyeehBackend: String,
    val thisDevice: String,
    val uptime24h: String,
    val uptime90d: String,
    val latencyLabel: String,
    val transportLabel: String,
    val customTargetTitle: String,
    val targetInputHint: String,
    val portLabel: String,
    val runProbeAction: String,
    val probeHistoryTitle: String,
    val exportReport: String,
    val clearHistory: String,
    val noProbesYetTitle: String,
    val noProbesYetBody: String,
    val networkHeroTitle: String,
    val networkHeroSubtitle: String,
    val runCaDnssecCheck: String,
    val localCaDnssecResults: String,
    val canadianAsnsTitle: String,
    val canadianIxpsTitle: String,
    val caDnssecBackendTitle: String,
    val activeIncidentsTab: String,
    val breachesAdvisoriesTab: String,
    val noActiveIncidents: String,
    val noBreachesFound: String,
    val openSourceLink: String,
    val settingsTitle: String,
    val languageSection: String,
    val appearanceSection: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val alertsSection: String,
    val enableOutageAlerts: String,
    val enableOutageAlertsDesc: String,
    val includeDegradedAlerts: String,
    val checkIntervalLabel: String,
    val backendEndpointSection: String,
    val baseUrlLabel: String,
    val saveUrl: String,
    val resetDefaultUrl: String,
    val storageSection: String,
    val clearOfflineCache: String,
    val clearProbeLogs: String,
    val retry: String,
    val backendUnavailableTitle: String,
    val backendUnavailableDesc: String,
    val openProbeLab: String,
    val serviceDetailsTitle: String,
    val vendorStatusPage: String,
    val timingWaterfallTitle: String,
    val dnssecLabel: String,
    val oidcLabel: String,
    val tcpSamplesLabel: String,
    val resolvedIpsLabel: String,
    val aboutEyeEhNote: String,
    val pinnedWatchlistTitle: String,
    val pinnedOnlyChip: String,
    val pinServiceDesc: String,
    val unpinServiceDesc: String,
    val shareWatchlistLink: String,
    val importWatchlistLink: String,
    val clearWatchlist: String,
    val probePinnedAction: String,
    val timeframe24h: String,
    val timeframe90d: String,
    val utcTimeLabel: String,
    val localTimeLabel: String,
    val timeDisplaySection: String,
    val alertsWatchlistOnlyLabel: String,
    val vendorAdvisoriesTab: String,
    val noVendorAdvisories: String,
    val searchBreachesHint: String,
    val filterAll: String,
    val ripeAtlasTitle: String,
    val onlineProbesLabel: String,
    val connectedAsnsLabel: String,
    val medianRttLabel: String,
    val feedsApiTitle: String,
    val jsonEndpointsSection: String,
    val rssAtomFeedsSection: String,
    val methodologySection: String,
    val statusLegendSection: String,
    val inspectPayload: String,
    val copyUrl: String,
    val copiedToast: String,
    val openFeed: String,
    val tapTickHint: String,
    val watchlistImportHint: String,
    val importAction: String,
    val cancelAction: String,
    val navSectors: String,
    val navAtlas: String,
    val navIntelligence: String,
    val navKnowledge: String,
    val sectorsHeroTitle: String,
    val sectorsHeroSubtitle: String,
    val probeSectorAction: String,
    val viewServicesAction: String,
    val avgLatencyLabel: String,
    val avgUptimeLabel: String,
    val servicesCountLabel: String,
    val atlasMapTitle: String,
    val atlasMapSubtitle: String,
    val tapNodeHint: String,
    val intelligenceHeroTitle: String,
    val intelligenceHeroSubtitle: String,
    val threatSourcesBreakdown: String,
    val activeIncidentsStat: String,
    val vendorFeedsStat: String,
    val breachesStat: String,
    val kevRansomwareStat: String,
    val knowledgeHeroTitle: String,
    val knowledgeHeroSubtitle: String,
    val searchKnowledgeHint: String,
    val openApiFeedsInspector: String,
    val guidesTab: String,
    val apiFeedsTab: String
) {
    fun statusLabel(status: ServiceStatus): String = if (isFrench) {
        when (status) {
            ServiceStatus.OPERATIONAL -> "Opérationnel"
            ServiceStatus.DEGRADED -> "Dégradé"
            ServiceStatus.PARTIAL_OUTAGE -> "Panne partielle"
            ServiceStatus.MAJOR_OUTAGE -> "Panne majeure"
            ServiceStatus.MAINTENANCE -> "Maintenance"
            ServiceStatus.SEE_VENDOR -> "Voir fournisseur"
            ServiceStatus.UNKNOWN -> "Inconnu"
        }
    } else {
        when (status) {
            ServiceStatus.OPERATIONAL -> "Operational"
            ServiceStatus.DEGRADED -> "Degraded"
            ServiceStatus.PARTIAL_OUTAGE -> "Partial Outage"
            ServiceStatus.MAJOR_OUTAGE -> "Major Outage"
            ServiceStatus.MAINTENANCE -> "Maintenance"
            ServiceStatus.SEE_VENDOR -> "See Vendor"
            ServiceStatus.UNKNOWN -> "Unknown"
        }
    }

    fun categoryLabel(category: ServiceCategory): String = if (isFrench) {
        when (category) {
            ServiceCategory.PRODUCTIVITY_CLOUD -> "Productivité, Cloud & Identité"
            ServiceCategory.NETWORK_SECURITY -> "Réseau, Stockage & Sécurité"
            ServiceCategory.POS_PAYMENTS -> "PDV, Paiements & E-Commerce"
            ServiceCategory.ACCOUNTING_HR -> "Comptabilité, Paie & RH"
            ServiceCategory.TELECOM_ISP -> "Télécoms & FSI Canadiens"
            ServiceCategory.SHIPPING_GOV -> "Expédition & Portails Gouv."
            ServiceCategory.OTHER -> "Autres Services"
        }
    } else {
        when (category) {
            ServiceCategory.PRODUCTIVITY_CLOUD -> "Productivity, Cloud & Identity"
            ServiceCategory.NETWORK_SECURITY -> "Network, Storage & Security"
            ServiceCategory.POS_PAYMENTS -> "Canadian POS & Payments"
            ServiceCategory.ACCOUNTING_HR -> "Accounting, Payroll & HR"
            ServiceCategory.TELECOM_ISP -> "Canadian Telecom & ISPs"
            ServiceCategory.SHIPPING_GOV -> "Shipping & Gov Portals"
            ServiceCategory.OTHER -> "Other Services"
        }
    }

    fun verdictLabel(verdict: ComparisonVerdict): String = if (isFrench) {
        when (verdict) {
            ComparisonVerdict.BOTH_HEALTHY -> "Sain (Local & Canada)"
            ComparisonVerdict.LOCAL_ISSUE -> "Problème local / FSI suspecté"
            ComparisonVerdict.WIDESPREAD_OUTAGE -> "Panne généralisée confirmée"
            ComparisonVerdict.EDGE_VARIANCE -> "Rétablissement / Variance locale"
            ComparisonVerdict.LOCAL_ONLY -> "Sonde locale uniquement"
        }
    } else {
        when (verdict) {
            ComparisonVerdict.BOTH_HEALTHY -> "Both Healthy"
            ComparisonVerdict.LOCAL_ISSUE -> "Local / ISP Issue Suspected"
            ComparisonVerdict.WIDESPREAD_OUTAGE -> "Widespread Outage Confirmed"
            ComparisonVerdict.EDGE_VARIANCE -> "Recovering / Edge Variance"
            ComparisonVerdict.LOCAL_ONLY -> "Local Probe Only"
        }
    }

    fun verdictExplanation(verdict: ComparisonVerdict): String = if (isFrench) {
        when (verdict) {
            ComparisonVerdict.BOTH_HEALTHY -> "EyeEh et votre appareil atteignent ce service normalement."
            ComparisonVerdict.LOCAL_ISSUE -> "EyeEh indique que le service fonctionne, mais votre connexion locale échoue — vérifiez votre Wi-Fi, VPN ou FSI."
            ComparisonVerdict.WIDESPREAD_OUTAGE -> "EyeEh et votre sonde locale confirment tous deux une perturbation."
            ComparisonVerdict.EDGE_VARIANCE -> "Votre appareil joint le service alors qu'EyeEh signale encore un incident."
            ComparisonVerdict.LOCAL_ONLY -> "Résultat mesuré directement depuis votre appareil sans statut dorsal associé."
        }
    } else {
        when (verdict) {
            ComparisonVerdict.BOTH_HEALTHY -> "Both EyeEh backend monitors and this device reach the service cleanly."
            ComparisonVerdict.LOCAL_ISSUE -> "EyeEh reports healthy globally, but your device probe failed — likely local Wi-Fi, VPN, carrier, or ISP DNS/routing."
            ComparisonVerdict.WIDESPREAD_OUTAGE -> "Both EyeEh backend telemetry and your local probe confirm a disruption."
            ComparisonVerdict.EDGE_VARIANCE -> "Your device reached the service while EyeEh still flags an issue or recovery."
            ComparisonVerdict.LOCAL_ONLY -> "Direct on-device diagnostic without a paired EyeEh backend record."
        }
    }

    fun probeTypeLabel(type: LocalProbeType): String = if (isFrench) {
        when (type) {
            LocalProbeType.FULL_SUITE -> "Suite complète"
            LocalProbeType.HTTPS_API -> "HTTPS / API"
            LocalProbeType.OIDC -> "OIDC"
            LocalProbeType.DNS_DNSSEC -> "DNS / DNSSEC"
            LocalProbeType.TCP_LATENCY -> "TCP RTT"
        }
    } else {
        when (type) {
            LocalProbeType.FULL_SUITE -> "Full Suite"
            LocalProbeType.HTTPS_API -> "HTTPS / API"
            LocalProbeType.OIDC -> "OIDC"
            LocalProbeType.DNS_DNSSEC -> "DNS / DNSSEC"
            LocalProbeType.TCP_LATENCY -> "TCP RTT"
        }
    }
}

object BilingualStrings {
    val english = AppStrings(
        isFrench = false,
        appTagline = "Canadian Infrastructure & Local Probe Telemetry",
        navStatus = "Status",
        navProbes = "Probes",
        navNetwork = "Network",
        navAdvisories = "Advisories",
        navSettings = "Settings",
        allSectors = "All Sectors",
        issuesOnly = "Issues Only",
        searchServicesHint = "Search Canadian services...",
        refresh = "Refresh",
        offlineCacheBanner = "Offline Cache • Showing last saved snapshot",
        regionalPreviewBanner = "Regional Preview Snapshot",
        regionalPreviewDesc = "Live data.eyeeh.ca feeds are Canada-only. Showing bundled Canadian snapshot; on-device Probe Lab remains live.",
        liveFeedBadge = "LIVE R2",
        updatedLabel = "Updated",
        operationalCountLabel = "Operational",
        degradedCountLabel = "Degraded",
        outageCountLabel = "Outages",
        probeLocally = "Probe Locally",
        probingNow = "Probing...",
        runLocalProbe = "Run Local Probe",
        runBatchSweep = "Run Canadian Sweep",
        runningBatch = "Running Sweep...",
        localVsBackend = "Local vs. EyeEh Backend",
        eyeehBackend = "EyeEh Backend",
        thisDevice = "This Device",
        uptime24h = "24h Uptime",
        uptime90d = "90d Uptime",
        latencyLabel = "Latency",
        transportLabel = "Transport",
        customTargetTitle = "On-Device Probe Lab",
        targetInputHint = "Host or URL (e.g. login.microsoftonline.com)",
        portLabel = "Port",
        runProbeAction = "Execute Probe",
        probeHistoryTitle = "Saved Local Probe History",
        exportReport = "Share Report",
        clearHistory = "Clear",
        noProbesYetTitle = "No local probes recorded yet",
        noProbesYetBody = "Run a direct HTTPS/OIDC, DNSSEC, or TCP check from your phone to compare against EyeEh's live telemetry.",
        networkHeroTitle = "Canadian Backbone & .ca DNSSEC",
        networkHeroSubtitle = "40+ Canadian ASNs, major IXPs, and .ca DNSSEC health from data.eyeeh.ca plus on-device DNSSEC checks.",
        runCaDnssecCheck = "Run Local .ca DNSSEC Check",
        localCaDnssecResults = "On-Device .ca DNS & DNSSEC Results",
        canadianAsnsTitle = "Canadian ISP & Backbone ASNs",
        canadianIxpsTitle = "Canadian Internet Exchanges (IXPs)",
        caDnssecBackendTitle = ".ca DNSSEC Health (EyeEh)",
        activeIncidentsTab = "Incidents",
        breachesAdvisoriesTab = "Breaches & CCCS",
        noActiveIncidents = "No active incidents reported across monitored Canadian services.",
        noBreachesFound = "No breach advisories loaded yet. Pull to refresh.",
        openSourceLink = "Open Source",
        settingsTitle = "Settings & Alerts",
        languageSection = "Language / Langue",
        appearanceSection = "Appearance",
        themeSystem = "System",
        themeLight = "Light",
        themeDark = "Dark",
        alertsSection = "Background Outage Monitoring",
        enableOutageAlerts = "Periodic Outage Alerts",
        enableOutageAlertsDesc = "Checks data.eyeeh.ca in the background via WorkManager and alerts on status changes.",
        includeDegradedAlerts = "Alert on Degraded performance",
        checkIntervalLabel = "Check interval",
        backendEndpointSection = "EyeEh Data Plane",
        baseUrlLabel = "R2 JSON Base URL",
        saveUrl = "Save",
        resetDefaultUrl = "Reset to data.eyeeh.ca",
        storageSection = "Offline Cache & Local Storage",
        clearOfflineCache = "Clear Offline Cache",
        clearProbeLogs = "Clear Saved Probe History",
        retry = "Retry",
        backendUnavailableTitle = "Unable to reach data.eyeeh.ca",
        backendUnavailableDesc = "Check your connection or run native local probes directly from your device to diagnose your network.",
        openProbeLab = "Open Probe Lab",
        serviceDetailsTitle = "Service Telemetry",
        vendorStatusPage = "Vendor Status Page",
        timingWaterfallTitle = "Local Timing Waterfall",
        dnssecLabel = "DoH DNSSEC",
        oidcLabel = "OIDC Discovery",
        tcpSamplesLabel = "TCP RTT Samples",
        resolvedIpsLabel = "Resolved IPs",
        aboutEyeEhNote = "Connected to TitanHold EyeEh public R2 data plane (data.eyeeh.ca/v1) with native Android local probe equivalents.",
        pinnedWatchlistTitle = "Pinned Watchlist",
        pinnedOnlyChip = "Pinned",
        pinServiceDesc = "Pin to watchlist",
        unpinServiceDesc = "Remove from watchlist",
        shareWatchlistLink = "Share Link",
        importWatchlistLink = "Import Link",
        clearWatchlist = "Clear",
        probePinnedAction = "Probe Pinned",
        timeframe24h = "24h",
        timeframe90d = "90d",
        utcTimeLabel = "UTC",
        localTimeLabel = "Local",
        timeDisplaySection = "Timestamp Reference",
        alertsWatchlistOnlyLabel = "Only alert for Pinned Watchlist services",
        vendorAdvisoriesTab = "Vendors",
        noVendorAdvisories = "No active vendor advisories currently reported.",
        searchBreachesHint = "Search breaches, CCCS, KEV, ransomware...",
        filterAll = "All",
        ripeAtlasTitle = "RIPE Atlas — Canadian Probes",
        onlineProbesLabel = "Online Probes",
        connectedAsnsLabel = "Canadian ASNs",
        medianRttLabel = "Median RTT",
        feedsApiTitle = "Feeds, API & Methodology",
        jsonEndpointsSection = "Public R2 JSON Endpoints (data.eyeeh.ca)",
        rssAtomFeedsSection = "RSS 2.0 & Atom Feeds",
        methodologySection = "Direct Probe Methodology & Privacy",
        statusLegendSection = "Operational Status Legend",
        inspectPayload = "Inspect",
        copyUrl = "Copy URL",
        copiedToast = "Copied to clipboard",
        openFeed = "Open",
        tapTickHint = "Tap any bar to inspect UTC window",
        watchlistImportHint = "Paste eyeeh.ca/?watch=... or comma-separated IDs",
        importAction = "Import",
        cancelAction = "Cancel",
        navSectors = "Sectors",
        navAtlas = "Atlas",
        navIntelligence = "Intel",
        navKnowledge = "Knowledge",
        sectorsHeroTitle = "Canadian Business Sectors",
        sectorsHeroSubtitle = "Live health scorecards, mean availability, latency, and direct sector-wide local probe sweeps across 10 Canadian sectors.",
        probeSectorAction = "Probe Sector",
        viewServicesAction = "View Services",
        avgLatencyLabel = "Avg Latency",
        avgUptimeLabel = "Avg 24h",
        servicesCountLabel = "Services",
        atlasMapTitle = "Canadian Backbone & IXP Atlas",
        atlasMapSubtitle = "Tap any Canadian Internet Exchange hub to inspect live peers, regional latency, and run a local reachability check.",
        tapNodeHint = "Tap an IXP node on the map",
        intelligenceHeroTitle = "Canadian Threat & Cyber Intelligence",
        intelligenceHeroSubtitle = "Live aggregation of service incidents, 23 official vendor feeds, and 10 Canadian breach, ransomware, CCCS, OIPC & KEV trackers.",
        threatSourcesBreakdown = "Feed & Source Distribution",
        activeIncidentsStat = "Incidents",
        vendorFeedsStat = "Vendors",
        breachesStat = "Breaches",
        kevRansomwareStat = "KEV / Ransom",
        knowledgeHeroTitle = "Knowledge Base & Playbooks",
        knowledgeHeroSubtitle = "Canadian IT resilience guides, local-vs-national outage triage, PIPEDA & Law 25 reference, probe methodology, and public R2 API.",
        searchKnowledgeHint = "Search guides, PIPEDA, DNSSEC, BGP...",
        openApiFeedsInspector = "API & Feeds Inspector",
        guidesTab = "Guides & Playbooks",
        apiFeedsTab = "API, Feeds & Legend"
    )

    val french = AppStrings(
        isFrench = true,
        appTagline = "Télémétrie canadienne & sondes locales",
        navStatus = "État",
        navProbes = "Sondes",
        navNetwork = "Réseau",
        navAdvisories = "Avis",
        navSettings = "Réglages",
        allSectors = "Tous les secteurs",
        issuesOnly = "Incidents seulement",
        searchServicesHint = "Rechercher un service canadien...",
        refresh = "Actualiser",
        offlineCacheBanner = "Cache hors ligne • Dernier instantané enregistré",
        regionalPreviewBanner = "Aperçu régional (instantané intégré)",
        regionalPreviewDesc = "Le flux en direct data.eyeeh.ca est réservé au Canada. Affichage de l'instantané intégré; les sondes locales restent actives.",
        liveFeedBadge = "R2 EN DIRECT",
        updatedLabel = "Mis à jour",
        operationalCountLabel = "Opérationnels",
        degradedCountLabel = "Dégradés",
        outageCountLabel = "Pannes",
        probeLocally = "Sonder localement",
        probingNow = "Sondage...",
        runLocalProbe = "Lancer sonde locale",
        runBatchSweep = "Balayage canadien",
        runningBatch = "Balayage en cours...",
        localVsBackend = "Local c. Dorsal EyeEh",
        eyeehBackend = "Dorsal EyeEh",
        thisDevice = "Cet appareil",
        uptime24h = "Dispo 24 h",
        uptime90d = "Dispo 90 j",
        latencyLabel = "Latence",
        transportLabel = "Réseau",
        customTargetTitle = "Laboratoire de sondes locales",
        targetInputHint = "Hôte ou URL (ex. login.microsoftonline.com)",
        portLabel = "Port",
        runProbeAction = "Exécuter la sonde",
        probeHistoryTitle = "Historique des sondes locales",
        exportReport = "Partager le rapport",
        clearHistory = "Effacer",
        noProbesYetTitle = "Aucune sonde locale enregistrée",
        noProbesYetBody = "Lancez un test HTTPS/OIDC, DNSSEC ou TCP depuis votre téléphone pour comparer avec la télémétrie EyeEh.",
        networkHeroTitle = "Dorsale canadienne & DNSSEC .ca",
        networkHeroSubtitle = "Plus de 40 ASN canadiens, IXP majeurs et santé DNSSEC .ca via data.eyeeh.ca plus sondes locales.",
        runCaDnssecCheck = "Vérifier DNSSEC .ca localement",
        localCaDnssecResults = "Résultats DNS & DNSSEC .ca locaux",
        canadianAsnsTitle = "ASN des FSI et dorsales canadiennes",
        canadianIxpsTitle = "Points d'échange Internet (IXP)",
        caDnssecBackendTitle = "Santé DNSSEC .ca (EyeEh)",
        activeIncidentsTab = "Incidents",
        breachesAdvisoriesTab = "Fuites & CCCS",
        noActiveIncidents = "Aucun incident actif signalé sur les services canadiens suivis.",
        noBreachesFound = "Aucun avis de fuite chargé. Glissez pour actualiser.",
        openSourceLink = "Ouvrir la source",
        settingsTitle = "Réglages & Alertes",
        languageSection = "Langue / Language",
        appearanceSection = "Apparence",
        themeSystem = "Système",
        themeLight = "Clair",
        themeDark = "Sombre",
        alertsSection = "Surveillance en arrière-plan",
        enableOutageAlerts = "Alertes de panne périodiques",
        enableOutageAlertsDesc = "Interroge data.eyeeh.ca en arrière-plan via WorkManager et alerte lors de changements d'état.",
        includeDegradedAlerts = "Alerter en cas de performance dégradée",
        checkIntervalLabel = "Intervalle de vérification",
        backendEndpointSection = "Plan de données EyeEh",
        baseUrlLabel = "URL de base JSON R2",
        saveUrl = "Enregistrer",
        resetDefaultUrl = "Rétablir data.eyeeh.ca",
        storageSection = "Cache hors ligne & Historique",
        clearOfflineCache = "Vider le cache hors ligne",
        clearProbeLogs = "Effacer l'historique des sondes",
        retry = "Réessayer",
        backendUnavailableTitle = "Impossible de joindre data.eyeeh.ca",
        backendUnavailableDesc = "Vérifiez votre connexion ou lancez des sondes locales directement depuis votre appareil.",
        openProbeLab = "Ouvrir le labo",
        serviceDetailsTitle = "Télémétrie du service",
        vendorStatusPage = "Page d'état du fournisseur",
        timingWaterfallTitle = "Décomposition temporelle locale",
        dnssecLabel = "DoH DNSSEC",
        oidcLabel = "Découverte OIDC",
        tcpSamplesLabel = "Échantillons RTT TCP",
        resolvedIpsLabel = "Adresses IP résolues",
        aboutEyeEhNote = "Connecté au plan de données public R2 EyeEh de TitanHold (data.eyeeh.ca/v1) avec sondes locales Android natives.",
        pinnedWatchlistTitle = "Liste de suivi épinglée",
        pinnedOnlyChip = "Épinglés",
        pinServiceDesc = "Épingler à la liste",
        unpinServiceDesc = "Retirer de la liste",
        shareWatchlistLink = "Partager le lien",
        importWatchlistLink = "Importer un lien",
        clearWatchlist = "Effacer",
        probePinnedAction = "Sonder épinglés",
        timeframe24h = "24 h",
        timeframe90d = "90 j",
        utcTimeLabel = "UTC",
        localTimeLabel = "Heure locale",
        timeDisplaySection = "Référence horaire",
        alertsWatchlistOnlyLabel = "Alerter uniquement pour la liste épinglée",
        vendorAdvisoriesTab = "Fournisseurs",
        noVendorAdvisories = "Aucun avis fournisseur actif pour le moment.",
        searchBreachesHint = "Rechercher fuites, CCCS, KEV, rançongiciels...",
        filterAll = "Tous",
        ripeAtlasTitle = "RIPE Atlas — Sondes canadiennes",
        onlineProbesLabel = "Sondes en ligne",
        connectedAsnsLabel = "ASN canadiens",
        medianRttLabel = "RTT médian",
        feedsApiTitle = "Flux, API & Méthodologie",
        jsonEndpointsSection = "Points de terminaison JSON R2 (data.eyeeh.ca)",
        rssAtomFeedsSection = "Flux RSS 2.0 & Atom",
        methodologySection = "Méthodologie des sondes & Confidentialité",
        statusLegendSection = "Légende des états opérationnels",
        inspectPayload = "Inspecter",
        copyUrl = "Copier l'URL",
        copiedToast = "Copié dans le presse-papiers",
        openFeed = "Ouvrir",
        tapTickHint = "Touchez une barre pour inspecter la fenêtre UTC",
        watchlistImportHint = "Collez eyeeh.ca/?watch=... ou des ID séparés par des virgules",
        importAction = "Importer",
        cancelAction = "Annuler",
        navSectors = "Secteurs",
        navAtlas = "Atlas",
        navIntelligence = "Rens.",
        navKnowledge = "Savoir",
        sectorsHeroTitle = "Secteurs d'affaires canadiens",
        sectorsHeroSubtitle = "Bilans de santé en direct, disponibilité moyenne, latence et balayages de sondes locales sur les 10 secteurs canadiens.",
        probeSectorAction = "Sonder le secteur",
        viewServicesAction = "Voir les services",
        avgLatencyLabel = "Latence moy.",
        avgUptimeLabel = "Dispo 24 h",
        servicesCountLabel = "Services",
        atlasMapTitle = "Atlas de la dorsale & IXP canadiens",
        atlasMapSubtitle = "Touchez un point d'échange canadien pour inspecter les pairs, la latence régionale et lancer une vérification locale.",
        tapNodeHint = "Touchez un nœud IXP sur la carte",
        intelligenceHeroTitle = "Renseignement cyber & menaces (CA)",
        intelligenceHeroSubtitle = "Agrégation en direct des incidents, 23 flux fournisseurs officiels et 10 flux canadiens de fuites, rançongiciels, CCCS, OIPC et KEV.",
        threatSourcesBreakdown = "Répartition par source",
        activeIncidentsStat = "Incidents",
        vendorFeedsStat = "Fournisseurs",
        breachesStat = "Fuites",
        kevRansomwareStat = "KEV / Rançon.",
        knowledgeHeroTitle = "Base de connaissances & guides",
        knowledgeHeroSubtitle = "Guides de résilience TI au Canada, triage panne locale c. nationale, LPRPDE & Loi 25, méthodologie et API R2 publique.",
        searchKnowledgeHint = "Rechercher guides, Loi 25, DNSSEC, BGP...",
        openApiFeedsInspector = "Inspecteur API & Flux",
        guidesTab = "Guides & manuels",
        apiFeedsTab = "API, Flux & Légende"
    )

    fun forLanguage(language: AppLanguage): AppStrings =
        if (language == AppLanguage.FR) french else english
}
