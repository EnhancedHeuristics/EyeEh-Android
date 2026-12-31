package ca.eyeeh.app.data.remote

import ca.eyeeh.app.data.model.AsnHealthItem
import ca.eyeeh.app.data.model.BreachAdvisoryItem
import ca.eyeeh.app.data.model.CaCountryStats
import ca.eyeeh.app.data.model.CaDnssecHealth
import ca.eyeeh.app.data.model.CanadianNetworkHealth
import ca.eyeeh.app.data.model.DnsResolverHealth
import ca.eyeeh.app.data.model.DnssecAlgorithmEntry
import ca.eyeeh.app.data.model.DnssecPosture
import ca.eyeeh.app.data.model.IncidentItem
import ca.eyeeh.app.data.model.IxpHealthItem
import ca.eyeeh.app.data.model.MonitoredService
import ca.eyeeh.app.data.model.NetworkEventItem
import ca.eyeeh.app.data.model.RipeAtlasSummary
import ca.eyeeh.app.data.model.ServiceCategory
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.data.model.StatusSnapshot
import ca.eyeeh.app.data.model.TickEntry
import ca.eyeeh.app.data.model.VendorAdvisoryItem
import ca.eyeeh.app.data.model.VendorDnsHealth
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * Exact-schema + resilient parser for EyeEh's Cloudflare R2 static JSON data plane
 * (`https://data.eyeeh.ca/v1/<endpoint>.json`).
 */
object EyeEhJsonParser {

    data class CatalogMeta(
        val id: String,
        val nameEn: String? = null,
        val nameFr: String? = null,
        val categoryRaw: String? = null,
        val adapter: String? = null,
        val probeUrl: String? = null,
        val oidcUrl: String? = null,
        val vendorUrl: String? = null,
        val probeMethod: String? = null,
        val canadianFocus: String? = null,
        val summaryEn: String? = null,
        val summaryFr: String? = null,
        val sectorTags: List<String> = emptyList(),
        val caCloudRegions: List<String> = emptyList(),
        val hasVendorAdvisoryFeed: Boolean = false
    )

    fun parseCatalog(rawJson: String?): Map<String, CatalogMeta> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val result = mutableMapOf<String, CatalogMeta>()
            val root = parseRootObjectOrWrap(rawJson)
            val entries = extractObjectEntries(root, listOf("services", "catalog", "items", "monitors"))
            entries.forEach { (fallbackId, obj) ->
                val id = obj.optStringAny("slug", "id", "key", "service_id", "serviceId")
                    ?.takeIf { it.isNotBlank() } ?: fallbackId
                if (id.isNotBlank()) {
                    val (nameEn, nameFr) = extractBilingual(obj, "display_name", "name", "title", "label")
                    val (descEn, descFr) = extractBilingual(obj, "canadian_focus", "description", "summary", "notes")
                    val probeObj = obj.optJSONObject("probe") ?: obj.optJSONObject("check")
                    val probeUrl = obj.optStringAny(
                        "probe_endpoint", "probe_url", "probeUrl", "endpoint", "target_url", "targetUrl", "check_url", "url"
                    ) ?: probeObj?.optStringAny("url", "endpoint", "target", "uri")
                    val oidcUrl = obj.optStringAny("oidc_url", "oidcUrl", "oidc_discovery", "well_known")
                        ?: probeObj?.optStringAny("oidc_url", "oidcUrl", "discovery_url")
                        ?: probeUrl?.takeIf { it.contains("openid-configuration", ignoreCase = true) }
                    val vendorUrl = obj.optStringAny(
                        "official_status_url", "vendor_url", "vendorUrl", "status_page", "statusPage", "status_url", "homepage"
                    )
                    val probeMethod = obj.optStringAny("probe_type", "probeType", "method", "check_type")
                        ?: probeObj?.optStringAny("type", "kind", "method")
                    result[id] = CatalogMeta(
                        id = id,
                        nameEn = nameEn,
                        nameFr = nameFr,
                        categoryRaw = obj.optStringAny("category", "sector", "group", "category_id", "categoryId"),
                        adapter = obj.optStringAny("adapter"),
                        probeUrl = probeUrl,
                        oidcUrl = oidcUrl,
                        vendorUrl = vendorUrl,
                        probeMethod = probeMethod,
                        canadianFocus = obj.optStringAny("canadian_focus"),
                        summaryEn = descEn,
                        summaryFr = descFr,
                        sectorTags = obj.optStringList("sector_tags"),
                        caCloudRegions = obj.optStringList("ca_cloud_regions"),
                        hasVendorAdvisoryFeed = obj.optBoolean("has_vendor_advisory_feed", false)
                    )
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun parseHistoryUptimeMap(rawJson: String?): Map<String, Pair<Double?, List<TickEntry>>> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val map = mutableMapOf<String, Pair<Double?, List<TickEntry>>>()
            val root = parseRootObjectOrWrap(rawJson)
            val entries = extractObjectEntries(root, listOf("services", "history", "items", "rollups"))
            entries.forEach { (fallbackId, obj) ->
                val id = obj.optStringAny("slug", "id", "service_id", "serviceId")
                    ?.takeIf { it.isNotBlank() } ?: fallbackId
                val uptime = obj.optDoubleAny(
                    "uptime_24h_pct", "uptime_90d_pct", "uptime_pct", "uptimePct", "uptime", "availability", "availability_pct"
                )
                val ticks = parseTicks(
                    obj.optJSONArrayAny("bars_24h", "days", "ticks", "hours", "points", "buckets", "slots", "history")
                )
                if (id.isNotBlank()) {
                    map[id] = uptime to ticks
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun parseStatusSnapshot(
        statusJson: String,
        catalogMap: Map<String, CatalogMeta>,
        history24h: Map<String, Pair<Double?, List<TickEntry>>>,
        history90d: Map<String, Pair<Double?, List<TickEntry>>>,
        fetchedAtEpochMs: Long,
        isFromCache: Boolean,
        isRegionalPreview: Boolean = false
    ): StatusSnapshot {
        val root = parseRootObjectOrWrap(statusJson)
        val generatedAt = root.optStringAny("generated_at", "generatedAt", "updated_at", "updatedAt", "timestamp")
            ?: ""
        val caImpactedCount = root.optIntAny("ca_impacted_count", "caImpactedCount") ?: 0

        val categoryLabels = mutableMapOf<String, String>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val catObj = arr.optJSONObject(i) ?: continue
                val id = catObj.optStringAny("id", "key", "slug") ?: continue
                val label = extractBilingual(catObj, "name", "label", "title").first ?: id
                categoryLabels[id] = label
            }
        }

        val rootIncidents = parseIncidentsArray(
            root.optJSONArrayAny("active_incidents", "activeIncidents", "incidents"),
            defaultActive = true
        )
        val collectedIncidents = mutableListOf<IncidentItem>().apply { addAll(rootIncidents) }
        val collectedVendors = mutableListOf<VendorAdvisoryItem>().apply {
            addAll(
                parseVendorAdvisories(
                    root.optJSONArrayAny("vendor_advisories", "vendorAdvisories", "advisories", "vendor_feeds", "vendorFeeds")
                )
            )
        }

        val rawServiceEntries = extractObjectEntries(root, listOf("services", "checks", "monitors", "items"))
        val services = rawServiceEntries.mapNotNull { (fallbackId, obj) ->
            val id = obj.optStringAny("slug", "id", "key", "service_id", "serviceId")
                ?.takeIf { it.isNotBlank() } ?: fallbackId
            if (id.isBlank()) return@mapNotNull null

            val meta = catalogMap[id]
            val (parsedEn, parsedFr) = extractBilingual(obj, "display_name", "name", "title", "label")
            val nameEn = parsedEn?.takeIf { it.isNotBlank() } ?: meta?.nameEn ?: humanizeSlug(id)
            val nameFr = parsedFr?.takeIf { it.isNotBlank() } ?: meta?.nameFr ?: nameEn

            val catRaw = obj.optStringAny("category", "sector", "group", "category_id", "categoryId")
                ?: meta?.categoryRaw
                ?: ""
            val resolvedCatLabel = categoryLabels[catRaw] ?: catRaw
            val category = ServiceCategory.fromRaw(resolvedCatLabel.ifBlank { "$nameEn $id" })

            val adapter = obj.optStringAny("adapter") ?: meta?.adapter ?: "platform_probe"
            val isLinkOnly = adapter.equals("official_link_only", ignoreCase = true)

            val statusRaw = obj.optStringAny("status", "state", "health", "current_status", "currentStatus")
            var status = ServiceStatus.fromRaw(statusRaw)
            if (isLinkOnly && status == ServiceStatus.UNKNOWN) {
                status = ServiceStatus.SEE_VENDOR
            }

            val statusDetail = obj.optStringAny("status_detail", "statusDetail") ?: ""
            val canadianFocus = obj.optStringAny("canadian_focus", "canadianFocus") ?: meta?.canadianFocus.orEmpty()
            val latency = obj.optIntAny("latency_ms", "latencyMs", "latency", "response_time_ms", "responseTimeMs", "rtt_ms")
            val httpCode = obj.optIntAny("http_status", "httpStatus", "status_code", "statusCode", "code")

            val inlineTicks = parseTicks(
                obj.optJSONArrayAny("bars_24h", "ticks", "ticks_24h", "ticks24h", "history", "sparkline")
            )
            val ticks24h = if (inlineTicks.isNotEmpty()) inlineTicks else history24h[id]?.second.orEmpty()
            val inline90d = parseTicks(obj.optJSONArrayAny("days", "ticks_90d", "ticks90d", "history_90d", "days_90"))
            val ticks90d = if (inline90d.isNotEmpty()) inline90d else history90d[id]?.second.orEmpty()

            val uptime24h = obj.optDoubleAny("uptime_24h_pct", "uptime_24h", "uptime24h", "uptime_pct", "uptimePct")
                ?: history24h[id]?.first
                ?: computeUptimeFromTicks(ticks24h)
            val uptime90d = obj.optDoubleAny("uptime_90d_pct", "uptime_90d", "uptime90d")
                ?: history90d[id]?.first
                ?: computeUptimeFromTicks(ticks90d)

            val probeObj = obj.optJSONObject("probe")
            val rawProbeUrl = obj.optStringAny("probe_endpoint", "probe_url", "probeUrl", "endpoint", "target_url", "targetUrl", "url")
                ?: probeObj?.optStringAny("url", "endpoint", "target")
                ?: meta?.probeUrl
                ?: KnownProbeTargets.resolveUrl(id, nameEn)
            val rawOidcUrl = obj.optStringAny("oidc_url", "oidcUrl", "oidc_discovery")
                ?: probeObj?.optStringAny("oidc_url", "discovery_url")
                ?: meta?.oidcUrl
                ?: rawProbeUrl?.takeIf { it.contains("openid-configuration", ignoreCase = true) }
                ?: KnownProbeTargets.resolveOidcUrl(id, nameEn)

            val networkObj = obj.optJSONObject("network")
            val networkHost = networkObj?.optJSONArray("service_hosts")?.optString(0)?.takeIf { it.isNotBlank() }
            val probeHost = extractHost(rawProbeUrl)
                ?: extractHost(rawOidcUrl)
                ?: networkHost
                ?: obj.optStringAny("host", "hostname", "domain")
                ?: KnownProbeTargets.resolveHost(id, nameEn)

            val probeMethod = obj.optStringAny("probe_type", "probeType", "method")
                ?: meta?.probeMethod
                ?: if (isLinkOnly) "LINK ONLY" else if (rawOidcUrl != null) "OIDC / HTTPS" else "HTTPS"

            val vendorUrl = obj.optStringAny(
                "official_status_url", "vendor_url", "vendorUrl", "status_page", "statusPage", "status_url"
            ) ?: meta?.vendorUrl

            val (sumEn, sumFr) = extractBilingual(obj, "summary", "message", "note", "description")

            // Parse service-scoped active_incidents (includes both platform_probe and vendor_advisory!)
            val serviceActiveIncidents = parseIncidentsArray(
                obj.optJSONArrayAny("active_incidents", "activeIncidents"),
                defaultActive = true,
                fallbackSlug = id,
                fallbackServiceName = nameEn
            )
            collectedIncidents.addAll(serviceActiveIncidents)
            serviceActiveIncidents.filter { it.source == "vendor_advisory" }.forEach { inc ->
                collectedVendors.add(
                    VendorAdvisoryItem(
                        id = inc.id,
                        serviceSlug = id,
                        vendorName = nameEn,
                        title = inc.title,
                        summary = inc.summary,
                        status = inc.severity,
                        publishedAt = inc.updatedAt.ifBlank { inc.startedAt },
                        url = inc.url ?: vendorUrl,
                        regionNote = if (inc.caImpacted) "Canada" else "Global",
                        caImpacted = inc.caImpacted
                    )
                )
            }

            val assessmentObj = obj.optJSONObject("assessment")
            val confidenceLevel = assessmentObj?.optStringAny("confidence_level", "confidenceLevel")
            val suspectedCause = assessmentObj?.optStringAny("suspected_cause", "suspectedCause")

            val sectorTags = obj.optStringList("sector_tags").ifEmpty { meta?.sectorTags.orEmpty() }
            val caCloudRegions = obj.optStringList("ca_cloud_regions").ifEmpty { meta?.caCloudRegions.orEmpty() }
            val hasVendorFeed = obj.optBoolean("has_vendor_advisory_feed", meta?.hasVendorAdvisoryFeed ?: false)
            val advisoriesCount = obj.optIntAny("active_advisories_count")
                ?: serviceActiveIncidents.count { it.source == "vendor_advisory" }

            // If still UNKNOWN but ticks show operational history and latency is present, infer accurately
            if (status == ServiceStatus.UNKNOWN && !isLinkOnly) {
                val latestKnownTick = ticks24h.lastOrNull { it.status != ServiceStatus.UNKNOWN }
                if (latestKnownTick != null) {
                    status = latestKnownTick.status
                }
            }

            val relatedIncidents = serviceActiveIncidents.size.takeIf { it > 0 }
                ?: rootIncidents.count {
                    it.serviceId.equals(id, ignoreCase = true) ||
                        it.serviceName.equals(nameEn, ignoreCase = true)
                }

            MonitoredService(
                id = id,
                nameEn = nameEn,
                nameFr = nameFr,
                category = category,
                rawCategoryLabel = resolvedCatLabel,
                status = status,
                statusDetail = statusDetail,
                canadianFocus = canadianFocus,
                adapter = adapter,
                latencyMs = latency,
                httpStatus = httpCode,
                probeMethod = probeMethod.replace("_", " ").uppercase(),
                probeTargetUrl = rawProbeUrl,
                probeHost = probeHost,
                oidcDiscoveryUrl = rawOidcUrl,
                vendorStatusUrl = vendorUrl,
                summaryEn = sumEn ?: statusDetail.ifBlank { canadianFocus }.ifBlank { meta?.summaryEn.orEmpty() },
                summaryFr = sumFr ?: statusDetail.ifBlank { canadianFocus }.ifBlank { meta?.summaryFr.orEmpty() },
                ticks24h = ticks24h,
                ticks90d = ticks90d,
                uptime24hPct = uptime24h,
                uptime90dPct = uptime90d,
                activeIncidentCount = relatedIncidents,
                activeAdvisoriesCount = advisoriesCount,
                hasVendorAdvisoryFeed = hasVendorFeed,
                sectorTags = sectorTags,
                caCloudRegions = caCloudRegions,
                confidenceLevel = confidenceLevel,
                suspectedCause = suspectedCause
            )
        }.sortedWith(compareByDescending<MonitoredService> { it.status.severity }.thenBy { it.nameEn })

        val overallRaw = root.optStringAny("global_status", "overall_status", "overallStatus", "overall", "status", "summary_status")
        val overallStatus = if (!overallRaw.isNullOrBlank() && !overallRaw.equals("unknown", ignoreCase = true)) {
            ServiceStatus.fromRaw(overallRaw)
        } else {
            services.filter { !it.isLinkOnly && it.status != ServiceStatus.UNKNOWN }
                .maxByOrNull { it.status.severity }?.status ?: ServiceStatus.OPERATIONAL
        }

        return StatusSnapshot(
            generatedAt = generatedAt,
            fetchedAtEpochMs = fetchedAtEpochMs,
            isFromCache = isFromCache,
            isRegionalPreview = isRegionalPreview,
            overallStatus = overallStatus,
            services = services,
            activeIncidents = collectedIncidents.distinctBy { it.id },
            vendorAdvisories = collectedVendors.distinctBy { it.id },
            caImpactedCount = caImpactedCount
        )
    }

    fun parseIncidents(rawJson: String?): List<IncidentItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.startsWith("[")) {
                parseIncidentsArray(JSONArray(trimmed), defaultActive = false)
            } else {
                val root = JSONObject(trimmed)
                val active = parseIncidentsArray(
                    root.optJSONArrayAny("active", "active_incidents", "activeIncidents"),
                    defaultActive = true
                )
                val recent = parseIncidentsArray(
                    root.optJSONArrayAny("incidents", "recent", "history", "items"),
                    defaultActive = false
                )
                (active + recent).distinctBy { it.id }
            }
        }.getOrDefault(emptyList())
    }

    fun parseBreaches(rawJson: String?): List<BreachAdvisoryItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val trimmed = rawJson.trim()
            val arr = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArrayAny("breaches", "advisories", "items", "entries", "alerts") ?: JSONArray()
            }
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optStringAny("breach_id", "id", "guid", "slug", "cve", "reference") ?: "breach_$i"
                    val title = obj.optStringAny("title", "headline", "name", "subject") ?: continue
                    val org = obj.optStringAny("entity_name", "organization", "entity", "victim", "vendor", "affected") ?: ""
                    val domain = obj.optStringAny("domain")
                    val source = obj.optStringAny("source", "feed", "publisher", "agency") ?: "CCCS / OIPC"
                    val severity = obj.optStringAny("severity", "level", "impact", "priority") ?: "Advisory"
                    val published = obj.optStringAny("breach_date", "reported_at", "published_at", "publishedAt", "date", "disclosed_at") ?: ""
                    val summary = obj.optStringAny("ai_summary", "summary", "description", "details", "notes") ?: ""
                    val url = obj.optStringAny("reference_url", "url", "link", "source_url")
                    val verification = obj.optStringAny("verification") ?: "cyber_advisory"
                    val sector = obj.optStringAny("sector", "category", "type", "kind") ?: verification
                    val isCanadian = obj.optNullableBoolean("is_canadian", "isCanadian") ?: true
                    val pwnCount = obj.optLongAny("pwn_count", "pwnCount")
                    val dataClasses = obj.optStringList("data_classes")
                    val corroborated = obj.optStringList("corroborated_by")
                    add(
                        BreachAdvisoryItem(
                            id = id,
                            title = title,
                            organization = org,
                            domain = domain,
                            source = source,
                            severity = severity,
                            publishedAt = published,
                            summary = summary,
                            url = url,
                            category = sector,
                            verification = verification,
                            isCanadian = isCanadian,
                            pwnCount = pwnCount,
                            dataClasses = dataClasses,
                            corroboratedBy = corroborated
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseNetworkCa(
        rawJson: String,
        fetchedAtEpochMs: Long,
        isFromCache: Boolean,
        isRegionalPreview: Boolean = false
    ): CanadianNetworkHealth {
        val root = parseRootObjectOrWrap(rawJson)
        val generatedAt = root.optStringAny("generated_at", "generatedAt", "updated_at", "timestamp") ?: ""

        // 1. Networks / 40 Canadian ISP ASNs
        val asnEntries = extractObjectEntries(root, listOf("networks", "asns", "bgp", "isps", "providers"))
        val asns = asnEntries.mapNotNull { (fallbackKey, obj) ->
            val asnVal = obj.optStringAny("asn", "as_number", "asNumber", "number") ?: fallbackKey
            val asnNum = asnVal.filter { it.isDigit() }.toIntOrNull()
            val cleanAsn = if (asnVal.startsWith("AS", ignoreCase = true)) asnVal.uppercase() else "AS$asnVal"
            val name = obj.optStringAny("name", "holder", "provider", "isp", "label") ?: cleanAsn
            val tier = obj.optStringAny("tier") ?: "independent"
            val region = obj.optStringAny("region") ?: "Canada"
            val provinces = obj.optStringList("provinces")
            val announced = obj.optNullableBoolean("announced")
            val v4Prefixes = obj.optIntAny("v4_prefixes_ris", "prefixes", "announced_prefixes", "announcedPrefixes", "ipv4_prefixes")
            val v6Prefixes = obj.optIntAny("v6_prefixes_ris", "ipv6_prefixes")
            val seeingV4 = obj.optIntAny("ris_peers_v4_seeing")
            val totalV4 = obj.optIntAny("ris_peers_v4_total")
            val computedVisibility = if (seeingV4 != null && totalV4 != null && totalV4 > 0) {
                (seeingV4.toDouble() / totalV4.toDouble()) * 100.0
            } else {
                obj.optDoubleAny("visibility_pct", "visibilityPct", "visibility", "ris_visibility", "score")
            }
            val iodaDelta = obj.optDoubleAny("ioda_bgp_delta_pct")
            val atlasConnected = obj.optIntAny("atlas_probes_connected")

            var status = ServiceStatus.fromRaw(obj.optStringAny("status", "state", "health"))
            // Avoid stuck UNKNOWN when RIPEstat/IODA confirms the ASN is announced and visible
            if (status == ServiceStatus.UNKNOWN && (announced == true || (v4Prefixes != null && v4Prefixes > 0))) {
                status = ServiceStatus.OPERATIONAL
            }
            val anomaly = obj.optBoolean("anomaly", false) ||
                obj.optBoolean("ioda_anomaly", false) ||
                (iodaDelta != null && iodaDelta <= -15.0) ||
                status.isIssue
            val notes = obj.optStringAny("status_detail", "notes", "summary", "message") ?: ""
            AsnHealthItem(
                asn = cleanAsn,
                asnNumber = asnNum,
                name = name,
                tier = tier,
                region = region,
                provinces = provinces,
                status = status,
                visibilityPct = computedVisibility,
                announcedPrefixes = v4Prefixes,
                v6Prefixes = v6Prefixes,
                iodaBgpDeltaPct = iodaDelta,
                atlasProbesConnected = atlasConnected,
                anomalyDetected = anomaly,
                source = "RIPEstat / IODA / Atlas",
                notes = notes
            )
        }.sortedWith(compareByDescending<AsnHealthItem> { it.status.severity }.thenBy { it.name })

        // 2. PeeringDB Canadian IXPs (active exchange entries default to OPERATIONAL, never stuck UNKNOWN)
        val ixpEntries = extractObjectEntries(root, listOf("ixps", "exchanges", "ixp", "internet_exchanges"))
        val ixps = ixpEntries.map { (fallbackKey, obj) ->
            val id = obj.optStringAny("id", "code", "slug") ?: fallbackKey
            val name = obj.optStringAny("name", "label", "short_name") ?: id.uppercase()
            val city = obj.optStringAny("city", "location", "metro", "region") ?: "Canada"
            val peers = obj.optIntAny("net_count", "peers", "members", "participants", "networks")
            val latency = obj.optIntAny("latency_ms", "latencyMs", "rtt_ms")
            val website = obj.optStringAny("website", "url")
            val rawStatus = obj.optStringAny("status", "state", "health")
            val status = if (rawStatus != null) {
                ServiceStatus.fromRaw(rawStatus)
            } else {
                // PeeringDB directory returns live active Canadian IXPs without a status string
                ServiceStatus.OPERATIONAL
            }
            IxpHealthItem(
                id = id,
                name = name,
                city = city,
                status = status,
                peersCount = peers,
                latencyMs = latency,
                website = website
            )
        }

        // 3. DoH .ca DNSSEC Resolvers (`dns_resolvers` array in live network-ca.json!)
        val resolversArr = root.optJSONArray("dns_resolvers")
        val dnsResolvers = buildList {
            if (resolversArr != null) {
                for (i in 0 until resolversArr.length()) {
                    val obj = resolversArr.optJSONObject(i) ?: continue
                    val key = obj.optStringAny("key", "resolver_key") ?: "res_$i"
                    val label = obj.optStringAny("label", "provider") ?: key
                    val provider = obj.optStringAny("provider") ?: label
                    val protocol = obj.optStringAny("protocol") ?: "doh_json"
                    val targetQname = obj.optStringAny("target_qname") ?: "ca"
                    val latencyMs = obj.optIntAny("latency_ms")
                    val dnsStatus = obj.optIntAny("dns_status")
                    val ad = obj.optNullableBoolean("dnssec_ad", "ad")
                    val answerCount = obj.optIntAny("answer_count")
                    val detail = obj.optStringAny("status_detail") ?: ""
                    val checkedAt = obj.optStringAny("checked_at") ?: generatedAt
                    val dnssecAlgs = parseDnssecAlgorithms(obj.optJSONArray("dnssec_algorithms"))
                    val dnssecPosture = obj.optStringAny("dnssec_posture")
                        ?.let { DnssecPosture.fromCode(it) }
                        ?: dnssecAlgs?.takeIf { it.isNotEmpty() }?.let { list ->
                            DnssecPosture.classifyAlgorithms(list.map { it.algorithm })
                        }
                    var status = ServiceStatus.fromRaw(obj.optStringAny("status", "state"))
                    if (status == ServiceStatus.UNKNOWN && dnsStatus == 0) {
                        status = ServiceStatus.OPERATIONAL
                    }
                    add(
                        DnsResolverHealth(
                            key = key,
                            label = label,
                            provider = provider,
                            protocol = protocol,
                            targetQname = targetQname,
                            status = status,
                            latencyMs = latencyMs,
                            dnsStatus = dnsStatus,
                            dnssecAd = ad,
                            answerCount = answerCount,
                            statusDetail = detail,
                            checkedAt = checkedAt,
                            dnssecAlgorithms = dnssecAlgs,
                            dnssecPosture = dnssecPosture
                        )
                    )
                }
            }
        }

        // Derive aggregate .ca DNSSEC status from `dns_resolvers` (or legacy `dnssec` object)
        val legacyDnsObj = root.optJSONObject("dnssec")
            ?: root.optJSONObject("ca_dnssec")
            ?: root.optJSONObject("dns")
            ?: root.optJSONObject("ca_dns")
        val caDnssec = if (dnsResolvers.isNotEmpty()) {
            val healthyCount = dnsResolvers.count { it.status == ServiceStatus.OPERATIONAL }
            val adValidAny = dnsResolvers.any { it.dnssecAd == true }
            val adValidAll = dnsResolvers.filter { it.dnssecAd != null }.let { list ->
                list.isNotEmpty() && list.all { it.dnssecAd == true }
            }
            val aggStatus = when {
                healthyCount == dnsResolvers.size -> ServiceStatus.OPERATIONAL
                healthyCount > 0 -> ServiceStatus.DEGRADED
                dnsResolvers.any { it.status.isIssue } -> ServiceStatus.MAJOR_OUTAGE
                else -> ServiceStatus.OPERATIONAL
            }
            val avgLat = dnsResolvers.mapNotNull { it.latencyMs }.takeIf { it.isNotEmpty() }?.average()?.toInt()
            val mergedAlgorithms = mergeDnssecAlgorithms(dnsResolvers.flatMap { it.dnssecAlgorithms.orEmpty() })
            val aggPosture = if (mergedAlgorithms.isNotEmpty()) {
                DnssecPosture.classifyAlgorithms(mergedAlgorithms.map { it.algorithm })
            } else {
                dnsResolvers.mapNotNull { it.dnssecPosture }.firstOrNull()
            }
            CaDnssecHealth(
                status = aggStatus,
                adValidated = if (dnsResolvers.any { it.dnssecAd != null }) adValidAll || adValidAny else null,
                rrsigValid = if (dnsResolvers.any { it.dnssecAd != null }) adValidAny else null,
                checkedAt = dnsResolvers.firstNotNullOfOrNull { it.checkedAt.takeIf(String::isNotBlank) } ?: generatedAt,
                notes = "$healthyCount/${dnsResolvers.size} DoH resolvers healthy" +
                    (avgLat?.let { " • avg ${it} ms" } ?: ""),
                dnssecAlgorithms = mergedAlgorithms.takeIf { it.isNotEmpty() },
                dnssecPosture = aggPosture
            )
        } else if (legacyDnsObj != null) {
            val legacyAlgs = parseDnssecAlgorithms(legacyDnsObj.optJSONArray("dnssec_algorithms"))
            val legacyPosture = legacyDnsObj.optStringAny("dnssec_posture")
                ?.let { DnssecPosture.fromCode(it) }
                ?: legacyAlgs?.takeIf { it.isNotEmpty() }?.let { list ->
                    DnssecPosture.classifyAlgorithms(list.map { it.algorithm })
                }
            CaDnssecHealth(
                status = ServiceStatus.fromRaw(legacyDnsObj.optStringAny("status", "state", "health")),
                adValidated = legacyDnsObj.optNullableBoolean("ad", "ad_flag", "dnssec_valid", "valid", "validated"),
                rrsigValid = legacyDnsObj.optNullableBoolean("rrsig_valid", "rrsigValid", "ds_present", "signed"),
                checkedAt = legacyDnsObj.optStringAny("checked_at", "checkedAt", "timestamp") ?: generatedAt,
                notes = legacyDnsObj.optStringAny("notes", "summary", "message") ?: "",
                dnssecAlgorithms = legacyAlgs,
                dnssecPosture = legacyPosture
            )
        } else {
            CaDnssecHealth(
                status = ServiceStatus.UNKNOWN,
                adValidated = null,
                rrsigValid = null,
                checkedAt = generatedAt,
                notes = ""
            )
        }

        // 4. Vendor DNSSEC Health (`vendor_dns`)
        val vendorDnsArr = root.optJSONArray("vendor_dns")
        val vendorDns = buildList {
            if (vendorDnsArr != null) {
                for (i in 0 until vendorDnsArr.length()) {
                    val obj = vendorDnsArr.optJSONObject(i) ?: continue
                    val slug = obj.optStringAny("slug") ?: continue
                    val host = obj.optStringAny("host") ?: slug
                    val resolver = obj.optStringAny("resolver") ?: "cf_1111"
                    var status = ServiceStatus.fromRaw(obj.optStringAny("status"))
                    val dnsCode = obj.optIntAny("dns_status")
                    if (status == ServiceStatus.UNKNOWN && dnsCode == 0) status = ServiceStatus.OPERATIONAL
                    add(
                        VendorDnsHealth(
                            slug = slug,
                            host = host,
                            resolver = resolver,
                            status = status,
                            dnssecAd = obj.optNullableBoolean("dnssec_ad"),
                            latencyMs = obj.optIntAny("latency_ms"),
                            answerCount = obj.optIntAny("answer_count")
                        )
                    )
                }
            }
        }

        // 5. Active / Recent Network Events (`events`)
        val eventsArr = root.optJSONArray("events")
        val events = buildList {
            if (eventsArr != null) {
                for (i in 0 until eventsArr.length()) {
                    val obj = eventsArr.optJSONObject(i) ?: continue
                    val id = obj.optStringAny("event_id", "id") ?: "ev_$i"
                    val title = obj.optStringAny("title") ?: continue
                    add(
                        NetworkEventItem(
                            id = id,
                            source = obj.optStringAny("source", "datasource") ?: "IODA",
                            entityType = obj.optStringAny("entity_type") ?: "country",
                            entityCode = obj.optStringAny("entity_code") ?: "CA",
                            entityName = obj.optStringAny("entity_name") ?: "Canada",
                            title = title,
                            summary = obj.optStringAny("summary") ?: "",
                            severity = obj.optStringAny("severity") ?: "medium",
                            startedAt = obj.optStringAny("started_at") ?: "",
                            endedAt = obj.optStringAny("ended_at"),
                            url = obj.optStringAny("reference_url", "url")
                        )
                    )
                }
            }
        }

        // 6. Country Stats (`country_stats`)
        val csObj = root.optJSONObject("country_stats")
        val countryStats = csObj?.let {
            CaCountryStats(
                asnsRis = it.optIntAny("asns_ris"),
                asnsStats = it.optIntAny("asns_stats"),
                v4PrefixesRis = it.optIntAny("v4_prefixes_ris"),
                v6PrefixesRis = it.optIntAny("v6_prefixes_ris"),
                statsDate = it.optStringAny("stats_date")
            )
        }

        // 7. RIPE Atlas CA Summary (`atlas_summary` in live network-ca.json!)
        val atlasObj = root.optJSONObject("atlas_summary")
            ?: root.optJSONObject("ripe_atlas")
            ?: root.optJSONObject("ripeAtlas")
            ?: root.optJSONObject("atlas")
        val ripeAtlas = if (atlasObj != null) {
            val connected = atlasObj.optIntAny(
                "connected_total", "connected", "online_probes", "onlineProbes", "connected_probes", "active_probes", "online", "count"
            )
            val disconnected = atlasObj.optIntAny("disconnected_total", "disconnected")
            val anchors = atlasObj.optIntAny("anchors_connected", "anchors")
            val total = atlasObj.optIntAny("total_probes", "totalProbes", "total")
                ?: if (connected != null && disconnected != null) connected + disconnected else null
            val topAsnsCount = atlasObj.optJSONArray("top_asns")?.length()
                ?: atlasObj.optIntAny("asns", "connected_asns", "unique_asns", "asn_count")
            val rawStatus = atlasObj.optStringAny("status", "state", "health")
            val derivedStatus = if (rawStatus != null) {
                ServiceStatus.fromRaw(rawStatus)
            } else if (connected != null && connected > 0) {
                ServiceStatus.OPERATIONAL
            } else {
                ServiceStatus.UNKNOWN
            }
            val notes = atlasObj.optStringAny("notes", "summary", "message")
                ?: anchors?.let { "$it RIPE Atlas anchors connected across Canada" }.orEmpty()
            RipeAtlasSummary(
                onlineProbesCa = connected,
                totalProbesCa = total,
                disconnectedProbesCa = disconnected,
                anchorsConnected = anchors,
                connectedAsns = topAsnsCount,
                medianRttMs = atlasObj.optDoubleAny("median_rtt_ms", "medianRttMs", "avg_rtt_ms", "rtt_ms"),
                status = derivedStatus,
                notes = notes
            )
        } else {
            RipeAtlasSummary()
        }

        return CanadianNetworkHealth(
            generatedAt = generatedAt,
            fetchedAtEpochMs = fetchedAtEpochMs,
            isFromCache = isFromCache,
            isRegionalPreview = isRegionalPreview,
            asns = asns,
            ixps = ixps,
            caDnssec = caDnssec,
            dnsResolvers = dnsResolvers,
            vendorDns = vendorDns,
            events = events,
            countryStats = countryStats,
            ripeAtlas = ripeAtlas
        )
    }

    private fun parseDnssecAlgorithms(arr: JSONArray?): List<DnssecAlgorithmEntry>? {
        if (arr == null) return null
        val rawEntries = buildList {
            for (i in 0 until arr.length()) {
                when (val item = arr.opt(i)) {
                    is JSONObject -> {
                        val alg = item.optInt("algorithm", -1)
                        if (alg in 0..255) {
                            val mnemonic = item.optStringAny("mnemonic")
                                ?: DnssecPosture.algorithmMnemonic(alg)
                            val posture = item.optStringAny("posture")
                                ?.let { DnssecPosture.fromCode(it) }
                                ?: DnssecPosture.classifyAlgorithm(alg)
                            val rrTypes = item.optStringList("rr_types")
                            add(
                                DnssecAlgorithmEntry(
                                    algorithm = alg,
                                    mnemonic = mnemonic,
                                    posture = posture,
                                    rrTypes = rrTypes
                                )
                            )
                        }
                    }
                    is Number -> {
                        val alg = item.toInt()
                        if (alg in 0..255) {
                            add(
                                DnssecAlgorithmEntry(
                                    algorithm = alg,
                                    mnemonic = DnssecPosture.algorithmMnemonic(alg),
                                    posture = DnssecPosture.classifyAlgorithm(alg)
                                )
                            )
                        }
                    }
                }
            }
        }
        return mergeDnssecAlgorithms(rawEntries)
    }

    private fun mergeDnssecAlgorithms(entries: List<DnssecAlgorithmEntry>): List<DnssecAlgorithmEntry> {
        if (entries.isEmpty()) return emptyList()
        val byAlg = sortedMapOf<Int, MutableSet<String>>()
        val mnemonicByAlg = mutableMapOf<Int, String>()
        val postureByAlg = mutableMapOf<Int, DnssecPosture>()
        for (entry in entries) {
            if (entry.algorithm !in 0..255) continue
            val rrSet = byAlg.getOrPut(entry.algorithm) { sortedSetOf() }
            rrSet.addAll(entry.rrTypes)
            mnemonicByAlg.putIfAbsent(entry.algorithm, entry.mnemonic)
            postureByAlg.putIfAbsent(entry.algorithm, entry.posture)
        }
        return byAlg.entries.map { (alg, rrSet) ->
            DnssecAlgorithmEntry(
                algorithm = alg,
                mnemonic = mnemonicByAlg[alg] ?: DnssecPosture.algorithmMnemonic(alg),
                posture = postureByAlg[alg] ?: DnssecPosture.classifyAlgorithm(alg),
                rrTypes = rrSet.toList()
            )
        }
    }

    private fun parseVendorAdvisories(arr: JSONArray?): List<VendorAdvisoryItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optStringAny("id", "incident_id", "guid", "slug", "vendor_id") ?: "va_$i"
                val vendor = obj.optStringAny("vendor", "vendor_name", "vendorName", "service", "provider", "source") ?: "Vendor"
                val title = obj.optStringAny("title", "headline", "name", "summary", "message") ?: continue
                val summary = obj.optStringAny("summary", "description", "details", "body") ?: ""
                val status = ServiceStatus.fromRaw(obj.optStringAny("status", "severity", "impact", "state"))
                val published = obj.optStringAny("published_at", "publishedAt", "updated_at", "updatedAt", "date") ?: ""
                val url = obj.optStringAny("url", "link", "status_url", "vendor_url")
                val region = obj.optStringAny("region", "scope", "canada_impact") ?: ""
                add(
                    VendorAdvisoryItem(
                        id = id,
                        serviceSlug = obj.optStringAny("slug", "service_id"),
                        vendorName = vendor,
                        title = title,
                        summary = summary,
                        status = status,
                        publishedAt = published,
                        url = url,
                        regionNote = region
                    )
                )
            }
        }
    }

    private fun parseIncidentsArray(
        arr: JSONArray?,
        defaultActive: Boolean,
        fallbackSlug: String? = null,
        fallbackServiceName: String? = null
    ): List<IncidentItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optStringAny("incident_id", "id", "slug", "guid") ?: "inc_$i"
                val title = obj.optStringAny("title", "name", "headline", "summary") ?: continue
                val serviceId = obj.optStringAny("slug", "service_id", "serviceId", "service") ?: fallbackSlug
                val serviceName = obj.optStringAny("service_name", "serviceName", "vendor", "component")
                    ?: fallbackServiceName
                    ?: serviceId?.let { humanizeSlug(it) }
                    ?: "Canadian Service"
                val summary = obj.optStringAny("summary", "description", "body", "message", "latest_update") ?: ""
                val stateLabel = obj.optStringAny("status", "state", "phase") ?: if (defaultActive) "Active" else "Resolved"
                val severity = ServiceStatus.fromRaw(
                    obj.optStringAny("impact", "severity", "level", "service_status") ?: stateLabel
                )
                val source = obj.optStringAny("source") ?: "platform_probe"
                val startedAt = obj.optStringAny("started_at", "startedAt", "created_at", "createdAt", "date") ?: ""
                val updatedAt = obj.optStringAny("updated_at", "updatedAt", "resolved_at", "resolvedAt") ?: startedAt
                val url = obj.optStringAny("vendor_url", "url", "link", "shortlink")
                val resolved = stateLabel.equals("resolved", ignoreCase = true) ||
                    stateLabel.equals("closed", ignoreCase = true) ||
                    obj.optStringAny("resolved_at", "resolvedAt")?.isNotBlank() == true
                val caImpacted = obj.optNullableBoolean("ca_impacted") ?: true
                val aiObj = obj.optJSONObject("ai_analysis")
                add(
                    IncidentItem(
                        id = id,
                        serviceId = serviceId,
                        serviceName = serviceName,
                        title = title,
                        summary = summary,
                        severity = severity,
                        stateLabel = stateLabel,
                        source = source,
                        startedAt = startedAt,
                        updatedAt = updatedAt,
                        url = url,
                        isActive = if (resolved) false else (defaultActive || obj.optBoolean("active", false)),
                        caImpacted = caImpacted,
                        aiSummary = aiObj?.optStringAny("summary"),
                        likelyLayer = aiObj?.optStringAny("likely_layer"),
                        confidenceLevel = obj.optStringAny("confidence_level"),
                        suspectedCause = obj.optStringAny("suspected_cause")
                    )
                )
            }
        }
    }

    private fun parseTicks(arr: JSONArray?): List<TickEntry> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.opt(i)
                when (item) {
                    is JSONObject -> {
                        val ts = item.optStringAny("hour", "utc_day", "t", "ts", "timestamp", "date", "bucket") ?: "$i"
                        val status = ServiceStatus.fromRaw(item.optStringAny("status", "s", "state", "health", "worst_status"))
                        val lat = item.optIntAny("avg_latency_ms", "latency_ms", "latencyMs", "latency", "l", "ms")
                        val uptime = item.optDoubleAny("uptime_pct", "uptimePct")
                        val checks = item.optIntAny("checks_total") ?: 0
                        add(
                            TickEntry(
                                timestamp = ts,
                                status = status,
                                latencyMs = lat,
                                uptimePct = uptime,
                                checksTotal = checks
                            )
                        )
                    }
                    is String -> {
                        add(TickEntry(timestamp = "$i", status = ServiceStatus.fromRaw(item)))
                    }
                    is Number -> {
                        val code = item.toInt()
                        val st = when (code) {
                            0 -> ServiceStatus.UNKNOWN
                            1 -> ServiceStatus.OPERATIONAL
                            2 -> ServiceStatus.DEGRADED
                            3 -> ServiceStatus.PARTIAL_OUTAGE
                            4 -> ServiceStatus.MAJOR_OUTAGE
                            else -> ServiceStatus.OPERATIONAL
                        }
                        add(TickEntry(timestamp = "$i", status = st))
                    }
                }
            }
        }
    }

    private fun computeUptimeFromTicks(ticks: List<TickEntry>): Double? {
        val known = ticks.filter { it.status != ServiceStatus.UNKNOWN && it.status != ServiceStatus.SEE_VENDOR }
        if (known.isEmpty()) return null
        val ok = known.count { it.status == ServiceStatus.OPERATIONAL || it.status == ServiceStatus.MAINTENANCE }
        return (ok.toDouble() / known.size.toDouble()) * 100.0
    }

    private fun parseRootObjectOrWrap(rawJson: String): JSONObject {
        val trimmed = rawJson.trim()
        return if (trimmed.startsWith("[")) {
            JSONObject().put("items", JSONArray(trimmed))
        } else {
            JSONObject(trimmed)
        }
    }

    private fun extractObjectEntries(root: JSONObject, keys: List<String>): List<Pair<String, JSONObject>> {
        for (key in keys) {
            val value = root.opt(key) ?: continue
            when (value) {
                is JSONArray -> {
                    val out = mutableListOf<Pair<String, JSONObject>>()
                    for (i in 0 until value.length()) {
                        value.optJSONObject(i)?.let { out.add("$i" to it) }
                    }
                    if (out.isNotEmpty()) return out
                }
                is JSONObject -> {
                    val out = mutableListOf<Pair<String, JSONObject>>()
                    val iter = value.keys()
                    while (iter.hasNext()) {
                        val k = iter.next()
                        value.optJSONObject(k)?.let { out.add(k to it) }
                    }
                    if (out.isNotEmpty()) return out
                }
            }
        }
        return emptyList()
    }

    private fun extractBilingual(obj: JSONObject, vararg keys: String): Pair<String?, String?> {
        for (base in keys) {
            val nested = obj.optJSONObject(base)
            if (nested != null) {
                val en = nested.optStringAny("en", "en_CA", "en-CA")
                val fr = nested.optStringAny("fr", "fr_CA", "fr-CA")
                if (!en.isNullOrBlank() || !fr.isNullOrBlank()) return en to fr
            }
            val enDirect = obj.optStringAny("${base}_en", "${base}En", base)
            val frDirect = obj.optStringAny("${base}_fr", "${base}Fr")
            if (!enDirect.isNullOrBlank() || !frDirect.isNullOrBlank()) {
                return enDirect to frDirect
            }
        }
        return null to null
    }

    private fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val normalized = if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                url
            } else {
                "https://$url"
            }
            URI(normalized).host?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun humanizeSlug(slug: String): String =
        slug.replace("-", " ").replace("_", " ").split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
}

internal fun JSONObject.optStringAny(vararg keys: String): String? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            if (v is String && v.isNotBlank()) return v.trim()
            if (v is Number) return v.toString()
        }
    }
    return null
}

internal fun JSONObject.optIntAny(vararg keys: String): Int? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            when (v) {
                is Number -> return v.toInt()
                is String -> v.toIntOrNull()?.let { return it }
            }
        }
    }
    return null
}

internal fun JSONObject.optLongAny(vararg keys: String): Long? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            when (v) {
                is Number -> return v.toLong()
                is String -> v.toLongOrNull()?.let { return it }
            }
        }
    }
    return null
}

internal fun JSONObject.optDoubleAny(vararg keys: String): Double? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            when (v) {
                is Number -> return v.toDouble()
                is String -> v.toDoubleOrNull()?.let { return it }
            }
        }
    }
    return null
}

internal fun JSONObject.optNullableBoolean(vararg keys: String): Boolean? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            if (v is Boolean) return v
            if (v is Number) return v.toInt() != 0
            if (v is String) {
                if (v.equals("true", ignoreCase = true) || v == "1") return true
                if (v.equals("false", ignoreCase = true) || v == "0") return false
            }
        }
    }
    return null
}

internal fun JSONObject.optJSONArrayAny(vararg keys: String): JSONArray? {
    for (k in keys) {
        val arr = optJSONArray(k)
        if (arr != null) return arr
    }
    return null
}

internal fun JSONObject.optStringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return buildList {
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotBlank()) add(s)
        }
    }
}

internal fun JSONObject.optIntList(key: String): List<Int> {
    val arr = optJSONArray(key) ?: return emptyList()
    return buildList {
        for (i in 0 until arr.length()) {
            val v = arr.opt(i)
            when (v) {
                is Number -> add(v.toInt())
                is String -> v.toIntOrNull()?.let { add(it) }
            }
        }
    }
}

/**
 * Real, direct public platform / API / OIDC probe endpoints used ONLY when a live catalog entry
 * omits an explicit probe URL so on-device local probes can test the real endpoint directly.
 */
object KnownProbeTargets {
    private data class Target(val url: String, val oidcUrl: String? = null)

    private val lookup = listOf(
        "microsoft" to Target("https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration", "https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration"),
        "m365" to Target("https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration", "https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration"),
        "entra" to Target("https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration", "https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration"),
        "azure" to Target("https://management.azure.com/metadata/endpoints?api-version=2020-01-01"),
        "google" to Target("https://accounts.google.com/.well-known/openid-configuration", "https://accounts.google.com/.well-known/openid-configuration"),
        "okta" to Target("https://www.okta.com/"),
        "cloudflare" to Target("https://1.1.1.1/cdn-cgi/trace"),
        "github" to Target("https://api.github.com/zen"),
        "aws" to Target("https://health.aws.amazon.com/"),
        "slack" to Target("https://slack.com/api/api.test"),
        "zoom" to Target("https://zoom.us/"),
        "shopify" to Target("https://www.shopify.com/"),
        "stripe" to Target("https://api.stripe.com/healthcheck"),
        "moneris" to Target("https://www.moneris.com/"),
        "square" to Target("https://connect.squareup.com/"),
        "interac" to Target("https://www.interac.ca/"),
        "quickbooks" to Target("https://quickbooks.intuit.com/ca/"),
        "intuit" to Target("https://accounts.intuit.com/"),
        "xero" to Target("https://identity.xero.com/.well-known/openid-configuration", "https://identity.xero.com/.well-known/openid-configuration"),
        "adp" to Target("https://www.adp.ca/"),
        "dayforce" to Target("https://www.dayforce.com/"),
        "rogers" to Target("https://www.rogers.com/"),
        "bell" to Target("https://www.bell.ca/"),
        "telus" to Target("https://www.telus.com/"),
        "videotron" to Target("https://videotron.com/"),
        "canada post" to Target("https://www.canadapost-postescanada.ca/"),
        "canadapost" to Target("https://www.canadapost-postescanada.ca/"),
        "purolator" to Target("https://www.purolator.com/"),
        "fedex" to Target("https://www.fedex.com/"),
        "ups" to Target("https://www.ups.com/"),
        "cra" to Target("https://www.canada.ca/"),
        "canada" to Target("https://www.canada.ca/"),
        "cira" to Target("https://www.cira.ca/"),
        "eyeeh" to Target("https://data.eyeeh.ca/v1/status.json")
    )

    fun resolveUrl(id: String, name: String): String? {
        val hay = "$id $name".lowercase()
        return lookup.firstOrNull { hay.contains(it.first) }?.second?.url
    }

    fun resolveOidcUrl(id: String, name: String): String? {
        val hay = "$id $name".lowercase()
        return lookup.firstOrNull { hay.contains(it.first) }?.second?.oidcUrl
    }

    fun resolveHost(id: String, name: String): String? {
        val url = resolveUrl(id, name) ?: return null
        return runCatching { URI(url).host }.getOrNull()
    }
}
