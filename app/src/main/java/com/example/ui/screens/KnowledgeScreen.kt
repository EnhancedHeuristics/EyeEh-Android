package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.data.model.KnowledgeDomainDetail
import com.example.data.model.KnowledgeIndustrySummary
import com.example.data.model.MonitoredService
import com.example.i18n.AppStrings
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.KnowledgeUiState
import kotlinx.coroutines.launch

private data class KnowledgeArticle(
    val id: String,
    val tag: String,
    val titleEn: String,
    val titleFr: String,
    val summaryEn: String,
    val summaryFr: String,
    val bulletsEn: List<String>,
    val bulletsFr: List<String>
)

private val KnowledgeArticles = listOf(
    KnowledgeArticle(
        id = "direct_probe_methodology",
        tag = "METHODOLOGY",
        titleEn = "Direct API & OIDC Probing vs. Vendor Status Pages",
        titleFr = "Sondes directes API & OIDC c. pages d'état fournisseurs",
        summaryEn = "Why EyeEh probes real authentication, API, and BGP endpoints instead of trusting self-reported vendor status pages.",
        summaryFr = "Pourquoi EyeEh interroge de vrais points d'authentification, d'API et BGP plutôt que des pages marketing.",
        bulletsEn = listOf(
            "Vendor status pages frequently lag real outages by 15–45 minutes during login or token-issuance failures.",
            "EyeEh verifies live OIDC discovery (.well-known/openid-configuration), platform APIs, and RIPEstat/IODA BGP visibility.",
            "On Android, local probes add a second vantage point directly from your Wi-Fi or Canadian cellular ISP to separate local faults from national outages."
        ),
        bulletsFr = listOf(
            "Les pages d'état des fournisseurs accusent souvent un retard de 15 à 45 minutes lors de pannes d'authentification.",
            "EyeEh vérifie la découverte OIDC (.well-known/openid-configuration), les API réelles et la visibilité BGP RIPEstat/IODA.",
            "Sur Android, les sondes locales ajoutent un deuxième point de vue depuis votre Wi-Fi ou FSI mobile canadien."
        )
    ),
    KnowledgeArticle(
        id = "local_vs_national_triage",
        tag = "PLAYBOOK",
        titleEn = "Local vs. Canada-Wide Outage Triage Playbook",
        titleFr = "Guide de triage : panne locale c. panne nationale",
        summaryEn = "Step-by-step troubleshooting using EyeEh's side-by-side Local vs. Backend comparison verdicts.",
        summaryFr = "Dépannage étape par étape à l'aide des verdicts comparatifs Local c. Dorsal EyeEh.",
        bulletsEn = listOf(
            "LOCAL ISSUE SUSPECTED (Global Up + Local Down): Check if System DNS failed while DoH succeeded (ISP resolver outage), inspect VPN split-tunneling, or test over cellular vs. Wi-Fi.",
            "WIDESPREAD OUTAGE CONFIRMED (Global Down + Local Down): Activate vendor failover (e.g., offline POS mode, backup carrier) and track updates in the Intelligence tab.",
            "EDGE VARIANCE (Global Down + Local Up): Service may be recovering regionally or experiencing Canadian IXP-specific routing asymmetry."
        ),
        bulletsFr = listOf(
            "PROBLÈME LOCAL SUSPECTÉ (Dorsal sain + Local en échec) : Vérifiez si le DNS système échoue alors que DoH réussit (panne DNS du FSI), testez sans VPN ou basculez Wi-Fi / cellulaire.",
            "PANNE GÉNÉRALISÉE CONFIRMÉE (Dorsal et Local en échec) : Activez le plan de relève et suivez l'onglet Renseignement.",
            "VARIANCE LOCALE (Dorsal en panne + Local sain) : Rétablissement progressif ou routage asymétrique sur un IXP canadien."
        )
    ),
    KnowledgeArticle(
        id = "ca_privacy_breach_law",
        tag = "COMPLIANCE • CA",
        titleEn = "Canadian Breach Reporting: PIPEDA, Québec Law 25 & OIPC",
        titleFr = "Déclaration des fuites au Canada : LPRPDE, Loi 25 & OIPC",
        summaryEn = "Key breach notification obligations for Canadian organizations monitoring the EyeEh Breaches & CCCS tracker.",
        summaryFr = "Obligations clés de déclaration d'incidents de confidentialité pour les organisations canadiennes.",
        bulletsEn = listOf(
            "PIPEDA (Federal — OPC): Organizations must report breaches posing a Real Risk of Significant Harm (RROSH) to the OPC and affected individuals as soon as feasible, and keep breach records for 24 months.",
            "Québec Law 25 (CAI): Mandatory prompt notification to the Commission d'accès à l'information (CAI) and affected persons for any confidentiality incident presenting a risk of serious injury, plus an internal incident register.",
            "Alberta PIPA (OIPC AB): Written notice to the Commissioner without unreasonable delay when a real risk of significant harm exists.",
            "CCCS (Canadian Centre for Cyber Security): Report active ransomware, critical infrastructure targeting, or exploited KEV vulnerabilities for national situational awareness."
        ),
        bulletsFr = listOf(
            "LPRPDE (Fédéral — CPVP) : Déclaration obligatoire dès que possible au Commissariat et aux personnes touchées en cas de risque réel de préjudice grave, avec registre conservé 24 mois.",
            "Loi 25 du Québec (CAI) : Avis diligent à la Commission d'accès à l'information (CAI) et aux personnes concernées en cas de risque de préjudice sérieux, et tenue d'un registre des incidents.",
            "PIPA Alberta (OIPC AB) : Avis écrit sans délai déraisonnable au commissaire en cas de risque réel de préjudice grave.",
            "CCCS (Centre canadien pour la cybersécurité) : Signalement des rançongiciels et vulnérabilités KEV exploitées."
        )
    ),
    KnowledgeArticle(
        id = "ca_pos_telecom_resilience",
        tag = "RESILIENCE",
        titleEn = "Canadian POS, Payments & Dual-ISP BGP Resilience",
        titleFr = "Résilience PDV, paiements et double FSI BGP au Canada",
        summaryEn = "Hardening retail POS (Interac, Moneris, Square) and office networks against major Canadian carrier outages.",
        summaryFr = "Renforcer les terminaux PDV (Interac, Moneris, Square) et réseaux d'affaires contre les pannes de télécoms.",
        bulletsEn = listOf(
            "Avoid single-carrier dependence: pair diverse physical last-mile & upstream ASNs (e.g., cable Rogers AS812 + fiber Bell AS577 or Telus AS852, plus an independent LTE/5G failover SIM).",
            "Do not use the same carrier for primary broadband and cellular POS backup—BGP core outages often impact both wireline and wireless on the same ASN.",
            "Configure dual recursive DNS resolvers (e.g., CIRA Canadian Shield + Cloudflare 1.1.1.1) and verify .ca DNSSEC AD=1 regularly in the Atlas tab."
        ),
        bulletsFr = listOf(
            "Évitez la dépendance à un seul fournisseur : combinez des ASN distincts (ex. Rogers AS812 + fibre Bell AS577 ou Telus AS852, avec relève LTE/5G sur un autre opérateur).",
            "N'utilisez pas le même opérateur pour la connexion principale et la carte SIM de secours des terminaux PDV.",
            "Configurez des résolveurs DNS redondants (ex. Bouclier canadien de l'ACEI + 1.1.1.1) et validez DNSSEC .ca (AD=1) dans l'onglet Atlas."
        )
    ),
    KnowledgeArticle(
        id = "ca_dnssec_cira",
        tag = "DNS & .CA",
        titleEn = ".ca DNSSEC, CIRA Registry & DoH Validation Explained",
        titleFr = "DNSSEC .ca, registre ACEI (CIRA) et validation DoH",
        summaryEn = "Understanding AD=1 flags, RRSIG chains, and why EyeEh verifies both local ISP DNS and DNS-over-HTTPS.",
        summaryFr = "Comprendre le drapeau AD=1, les chaînes RRSIG et pourquoi EyeEh compare le DNS local au DoH.",
        bulletsEn = listOf(
            "The AD (Authenticated Data) flag = 1 confirms the cryptographic chain of trust from the DNS root through .ca (CIRA) to the target domain.",
            "A domain can return NOERROR via DoH while failing on your phone's System DNS—an immediate fingerprint of a broken local ISP or corporate DNS resolver.",
            "Use EyeEh's Atlas tab to run live on-device .ca, eyeeh.ca, cira.ca, and canada.ca DNSSEC verification anytime."
        ),
        bulletsFr = listOf(
            "Le drapeau AD (Authenticated Data) = 1 confirme la chaîne de confiance cryptographique depuis la racine DNS jusqu'au domaine .ca via l'ACEI (CIRA).",
            "Un domaine qui répond en DoH mais échoue sur le DNS système indique directement un problème du résolveur de votre FSI ou réseau local.",
            "Utilisez l'onglet Atlas pour lancer une vérification DNSSEC locale en direct sur .ca, eyeeh.ca, cira.ca et canada.ca."
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeScreen(
    knowledgeState: KnowledgeUiState,
    services: List<MonitoredService>,
    pinnedServiceIds: Set<String>,
    baseUrl: String,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenDomain: (String) -> Unit,
    onCloseDomain: () -> Unit,
    onSaveCustomWatchlist: (Set<String>) -> Unit,
    onOpenApiFeedsInspector: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Regulated KBs, 1 = Playbooks, 2 = BYOS & Badges
    var searchQuery by remember { mutableStateOf("") }
    var expandedIds by remember { mutableStateOf(setOf("direct_probe_methodology", "local_vs_national_triage")) }
    var byosSelectedSlugs by remember(pinnedServiceIds) { mutableStateOf(pinnedServiceIds) }
    var byosSearch by remember { mutableStateOf("") }

    // If a specific regulated-industry KB domain is open, handle Android Back by closing the domain view first.
    val isViewingDomain = knowledgeState.selectedDomainSlug != null
    BackHandler(enabled = isViewingDomain) {
        onCloseDomain()
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isViewingDomain) {
                            knowledgeState.selectedDomainDetail?.let {
                                if (strings.isFrench && it.titleFr.isNotBlank()) it.titleFr else it.titleEn
                            } ?: knowledgeState.selectedDomainSlug.orEmpty()
                        } else {
                            strings.navKnowledge
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isViewingDomain) onCloseDomain() else onBack()
                        },
                        modifier = Modifier.testTag("knowledge_back_button")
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
            if (isViewingDomain) {
                KnowledgeDomainReader(
                    detail = knowledgeState.selectedDomainDetail,
                    isLoading = knowledgeState.isLoadingDomain,
                    slug = knowledgeState.selectedDomainSlug.orEmpty(),
                    strings = strings,
                    onOpenUrl = openUrl
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "knowledge_hero") {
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
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.knowledgeHeroTitle,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Text(
                                    text = strings.knowledgeHeroSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(
                                    onClick = onOpenApiFeedsInspector,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("knowledge_open_api_feeds_button")
                                ) {
                                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.openApiFeedsInspector)
                                }
                            }
                        }
                    }

                    item(key = "knowledge_tabs") {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                                modifier = Modifier.testTag("kb_tab_domains")
                            ) {
                                Text(
                                    text = "${if (strings.isFrench) "Secteurs" else "Industries"} (${knowledgeState.industries.size})",
                                    maxLines = 1
                                )
                            }
                            SegmentedButton(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                                modifier = Modifier.testTag("kb_tab_playbooks")
                            ) {
                                Text(
                                    text = if (strings.isFrench) "Guides" else "Guides",
                                    maxLines = 1
                                )
                            }
                            SegmentedButton(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                                modifier = Modifier.testTag("kb_tab_byos")
                            ) {
                                Text("BYOS & SVG", maxLines = 1)
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            if (knowledgeState.isLoading && knowledgeState.industries.isEmpty()) {
                                item(key = "kb_domains_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            } else if (knowledgeState.industries.isEmpty()) {
                                item(key = "kb_domains_empty") {
                                    Text(
                                        text = if (strings.isFrench) {
                                            "Base de connaissances réglementée non encore chargée."
                                        } else {
                                            "Regulated-industry knowledgebases are loading from eyeeh.ca."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                items(knowledgeState.industries, key = { "kb_${it.slug}" }) { industry ->
                                    KnowledgeIndustryCard(
                                        industry = industry,
                                        strings = strings,
                                        onClick = { onOpenDomain(industry.slug) }
                                    )
                                }
                            }
                        }

                        1 -> {
                            item(key = "knowledge_search") {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text(strings.searchKnowledgeHint) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Outlined.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("knowledge_search_input")
                                )
                            }

                            val filtered = KnowledgeArticles.filter { article ->
                                val q = searchQuery.trim()
                                q.isEmpty() ||
                                    article.titleEn.contains(q, ignoreCase = true) ||
                                    article.titleFr.contains(q, ignoreCase = true) ||
                                    article.summaryEn.contains(q, ignoreCase = true) ||
                                    article.summaryFr.contains(q, ignoreCase = true) ||
                                    article.tag.contains(q, ignoreCase = true) ||
                                    article.bulletsEn.any { it.contains(q, ignoreCase = true) } ||
                                    article.bulletsFr.any { it.contains(q, ignoreCase = true) }
                            }

                            items(filtered, key = { it.id }) { article ->
                                val expanded = article.id in expandedIds
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("knowledge_card_${article.id}")
                                        .clickable {
                                            expandedIds = if (expanded) expandedIds - article.id else expandedIds + article.id
                                        },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = article.tag,
                                                style = MonoSmallStyle,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Icon(
                                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = if (expanded) "Collapse" else "Expand",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (strings.isFrench) article.titleFr else article.titleEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (strings.isFrench) article.summaryFr else article.summaryEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        AnimatedVisibility(visible = expanded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                                val bullets = if (strings.isFrench) article.bulletsFr else article.bulletsEn
                                                bullets.forEach { bullet ->
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Text(
                                                            text = "•",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = bullet,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            byosBuilderItems(
                                services = services,
                                selectedSlugs = byosSelectedSlugs,
                                searchQuery = byosSearch,
                                baseUrl = baseUrl,
                                strings = strings,
                                onSearchChange = { byosSearch = it },
                                onToggleSlug = { slug ->
                                    byosSelectedSlugs = if (slug in byosSelectedSlugs) {
                                        byosSelectedSlugs - slug
                                    } else {
                                        byosSelectedSlugs + slug
                                    }
                                },
                                onApplyWatchlist = { ids ->
                                    onSaveCustomWatchlist(ids)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (strings.isFrench) {
                                                "Liste personnalisée enregistrée (${ids.size} services)."
                                            } else {
                                                "Custom watchlist saved (${ids.size} services)."
                                            }
                                        )
                                    }
                                },
                                onCopyText = { label, text ->
                                    copyToClipboard(context, label, text)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (strings.isFrench) "$label copié dans le presse-papiers." else "$label copied to clipboard."
                                        )
                                    }
                                },
                                onShareText = { subject, text ->
                                    sharePlainText(context, subject, text)
                                }
                            )
                        }
                    }

                    item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun KnowledgeIndustryCard(
    industry: KnowledgeIndustrySummary,
    strings: AppStrings,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("kb_industry_${industry.slug}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOf(industry.code, industry.kind).filter { it.isNotBlank() }.joinToString(" • ").uppercase(),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (strings.isFrench) "Ouvrir →" else "Open →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = industry.localizedTitle(strings.isFrench),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (industry.localizedTagline(strings.isFrench).isNotBlank()) {
                Text(
                    text = industry.localizedTagline(strings.isFrench),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KnowledgeDomainReader(
    detail: KnowledgeDomainDetail?,
    isLoading: Boolean,
    slug: String,
    strings: AppStrings,
    onOpenUrl: (String) -> Unit
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = "kb-$slug.json",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (detail == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = if (strings.isFrench) {
                        "Impossible de charger kb-$slug.json hors ligne."
                    } else {
                        "Could not load kb-$slug.json right now."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(onClick = { onOpenUrl("https://eyeeh.ca/knowledge/$slug/") }) {
                    Text(if (strings.isFrench) "Ouvrir sur eyeeh.ca" else "Open on eyeeh.ca")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "kb_detail_hero") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (detail.editionLabel.isNotBlank()) {
                        Text(
                            text = detail.editionLabel.uppercase(),
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (strings.isFrench && detail.titleFr.isNotBlank()) detail.titleFr else detail.titleEn,
                        style = MaterialTheme.typography.titleLarge
                    )
                    val subtitle = if (strings.isFrench && detail.subtitleFr.isNotBlank()) detail.subtitleFr else detail.subtitleEn
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (detail.executiveLead.isNotBlank()) {
                        HorizontalDivider()
                        Text(
                            text = detail.executiveLead,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(onClick = { onOpenUrl("https://eyeeh.ca/knowledge/${detail.slug}/") }) {
                        Text(if (strings.isFrench) "Ouvrir le dossier complet sur eyeeh.ca" else "Open full reference on eyeeh.ca")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        if (detail.highlights.isNotEmpty()) {
            item(key = "kb_highlights") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    detail.highlights.forEach { hl ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hl.stat,
                                        style = MonoMetricStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = hl.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (hl.detail.isNotBlank()) {
                                    Text(
                                        text = hl.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        detail.sections.forEachIndexed { secIdx, (sectionTitle, entries) ->
            item(key = "kb_sec_hdr_$secIdx") {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(entries.size, key = { idx -> "kb_sec_${secIdx}_$idx" }) { idx ->
                val entry = entries[idx]
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.badge.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = entry.badge,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (entry.subtitle.isNotBlank()) {
                            Text(
                                text = entry.subtitle,
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (entry.detail.isNotBlank()) {
                            Text(
                                text = entry.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        entry.url?.let { url ->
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

        item(key = "kb_detail_pad") { Spacer(Modifier.height(16.dp)) }
    }
}
