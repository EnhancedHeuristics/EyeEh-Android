package com.example.data.remote

import com.example.data.model.AsnHealthItem
import com.example.data.model.BreachAdvisoryItem
import com.example.data.model.CaDnssecHealth
import com.example.data.model.CanadianNetworkHealth
import com.example.data.model.IncidentItem
import com.example.data.model.IxpHealthItem
import com.example.data.model.MonitoredService
import com.example.data.model.RipeAtlasSummary
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceStatus
import com.example.data.model.StatusSnapshot
import com.example.data.model.TickEntry
import com.example.data.model.VendorAdvisoryItem
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * Schema-resilient defensive parser for EyeEh's Cloudflare R2 static JSON data plane
 * (`https://data.eyeeh.ca/v1/<endpoint>.json`). Handles snake_case/camelCase variations, array or
 * map-keyed collections, and optional nested bilingual fields cleanly without crashing.
 */
object EyeEhJsonParser {

    data class CatalogMeta(
        val id: String,
        val nameEn: String? = null,
        val nameFr: String? = null,
        val categoryRaw: String? = null,
        val probeUrl: String? = null,
        val oidcUrl: String? = null,
        val vendorUrl: String? = null,
        val probeMethod: String? = null,
        val summaryEn: String? = null,
        val summaryFr: String? = null
    )

    fun parseCatalog(rawJson: String?): Map<String, CatalogMeta> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val result = mutableMapOf<String, CatalogMeta>()
            val root = parseRootObjectOrWrap(rawJson)
            val entries = extractObjectEntries(root, listOf("services", "catalog", "items", "monitors"))
            entries.forEach { (fallbackId, obj) ->
                val id = obj.optStringAny("id", "slug", "key", "service_id", "serviceId")
                    ?.takeIf { it.isNotBlank() } ?: fallbackId
                if (id.isNotBlank()) {
                    val (nameEn, nameFr) = extractBilingual(obj, "name", "title", "label")
                    val (descEn, descFr) = extractBilingual(obj, "description", "summary", "notes")
                    val probeObj = obj.optJSONObject("probe") ?: obj.optJSONObject("check")
                    val probeUrl = obj.optStringAny("probe_url", "probeUrl", "endpoint", "target_url", "targetUrl", "check_url", "url")
                        ?: probeObj?.optStringAny("url", "endpoint", "target", "uri")
                    val oidcUrl = obj.optStringAny("oidc_url", "oidcUrl", "oidc_discovery", "well_known")
                        ?: probeObj?.optStringAny("oidc_url", "oidcUrl", "discovery_url")
                    val vendorUrl = obj.optStringAny("vendor_url", "vendorUrl", "status_page", "statusPage", "status_url", "homepage")
                    val probeMethod = obj.optStringAny("probe_type", "probeType", "method", "check_type")
                        ?: probeObj?.optStringAny("type", "kind", "method")
                    result[id] = CatalogMeta(
                        id = id,
                        nameEn = nameEn,
                        nameFr = nameFr,
                        categoryRaw = obj.optStringAny("category", "sector", "group", "category_id", "categoryId"),
                        probeUrl = probeUrl,
                        oidcUrl = oidcUrl,
                        vendorUrl = vendorUrl,
                        probeMethod = probeMethod,
                        summaryEn = descEn,
                        summaryFr = descFr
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
                val id = obj.optStringAny("id", "service_id", "serviceId", "slug")
                    ?.takeIf { it.isNotBlank() } ?: fallbackId
                val uptime = obj.optDoubleAny("uptime_pct", "uptimePct", "uptime", "availability", "availability_pct")
                val ticks = parseTicks(
                    obj.optJSONArrayAny("ticks", "hours", "days", "points", "buckets", "slots", "history")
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
        isFromCache: Boolean
    ): StatusSnapshot {
        val root = parseRootObjectOrWrap(statusJson)
        val generatedAt = root.optStringAny("generated_at", "generatedAt", "updated_at", "updatedAt", "timestamp")
            ?: ""

        // Build category label lookup if present in root
        val categoryLabels = mutableMapOf<String, String>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val catObj = arr.optJSONObject(i) ?: continue
                val id = catObj.optStringAny("id", "key", "slug") ?: continue
                val label = extractBilingual(catObj, "name", "label", "title").first ?: id
                categoryLabels[id] = label
            }
        }

        val activeIncidents = parseIncidentsArray(
            root.optJSONArrayAny("active_incidents", "activeIncidents", "incidents"),
            defaultActive = true
        )
        val vendorAdvisories = parseVendorAdvisories(
            root.optJSONArrayAny("vendor_advisories", "vendorAdvisories", "advisories", "vendor_feeds", "vendorFeeds")
        )

        val rawServiceEntries = extractObjectEntries(root, listOf("services", "checks", "monitors", "items"))
        val services = rawServiceEntries.mapNotNull { (fallbackId, obj) ->
            val id = obj.optStringAny("id", "slug", "key", "service_id", "serviceId")
                ?.takeIf { it.isNotBlank() } ?: fallbackId
            if (id.isBlank()) return@mapNotNull null

            val meta = catalogMap[id]
            val (parsedEn, parsedFr) = extractBilingual(obj, "name", "title", "label")
            val nameEn = parsedEn?.takeIf { it.isNotBlank() } ?: meta?.nameEn ?: humanizeSlug(id)
            val nameFr = parsedFr?.takeIf { it.isNotBlank() } ?: meta?.nameFr ?: nameEn

            val catRaw = obj.optStringAny("category", "sector", "group", "category_id", "categoryId")
                ?: meta?.categoryRaw
                ?: ""
            val resolvedCatLabel = categoryLabels[catRaw] ?: catRaw
            val category = ServiceCategory.fromRaw(resolvedCatLabel.ifBlank { "$nameEn $id" })

            val statusRaw = obj.optStringAny("status", "state", "health", "current_status", "currentStatus")
            val status = ServiceStatus.fromRaw(statusRaw)

            val latency = obj.optIntAny("latency_ms", "latencyMs", "latency", "response_time_ms", "responseTimeMs", "rtt_ms")
            val httpCode = obj.optIntAny("http_status", "httpStatus", "status_code", "statusCode", "code")

            val inlineTicks = parseTicks(obj.optJSONArrayAny("ticks", "ticks_24h", "ticks24h", "history", "sparkline"))
            val ticks24h = if (inlineTicks.isNotEmpty()) inlineTicks else history24h[id]?.second.orEmpty()
            val inline90d = parseTicks(obj.optJSONArrayAny("ticks_90d", "ticks90d", "history_90d", "days_90"))
            val ticks90d = if (inline90d.isNotEmpty()) inline90d else history90d[id]?.second.orEmpty()

            val uptime24h = obj.optDoubleAny("uptime_24h", "uptime24h", "uptime_pct", "uptimePct")
                ?: history24h[id]?.first
                ?: computeUptimeFromTicks(ticks24h)
            val uptime90d = obj.optDoubleAny("uptime_90d", "uptime90d")
                ?: history90d[id]?.first
                ?: computeUptimeFromTicks(ticks90d)

            val probeObj = obj.optJSONObject("probe")
            val rawProbeUrl = obj.optStringAny("probe_url", "probeUrl", "endpoint", "target_url", "targetUrl", "url")
                ?: probeObj?.optStringAny("url", "endpoint", "target")
                ?: meta?.probeUrl
                ?: KnownProbeTargets.resolveUrl(id, nameEn)
            val rawOidcUrl = obj.optStringAny("oidc_url", "oidcUrl", "oidc_discovery")
                ?: probeObj?.optStringAny("oidc_url", "discovery_url")
                ?: meta?.oidcUrl
                ?: KnownProbeTargets.resolveOidcUrl(id, nameEn)
            val probeHost = extractHost(rawProbeUrl)
                ?: extractHost(rawOidcUrl)
                ?: obj.optStringAny("host", "hostname", "domain")
                ?: KnownProbeTargets.resolveHost(id, nameEn)

            val probeMethod = obj.optStringAny("probe_type", "probeType", "method")
                ?: meta?.probeMethod
                ?: if (rawOidcUrl != null) "OIDC / HTTPS" else "HTTPS"

            val vendorUrl = obj.optStringAny("vendor_url", "vendorUrl", "status_page", "statusPage", "status_url")
                ?: meta?.vendorUrl

            val (sumEn, sumFr) = extractBilingual(obj, "summary", "message", "note", "description")
            val relatedIncidents = activeIncidents.count {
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
                latencyMs = latency,
                httpStatus = httpCode,
                probeMethod = probeMethod.uppercase(),
                probeTargetUrl = rawProbeUrl,
                probeHost = probeHost,
                oidcDiscoveryUrl = rawOidcUrl,
                vendorStatusUrl = vendorUrl,
                summaryEn = sumEn ?: meta?.summaryEn.orEmpty(),
                summaryFr = sumFr ?: meta?.summaryFr.orEmpty(),
                ticks24h = ticks24h,
                ticks90d = ticks90d,
                uptime24hPct = uptime24h,
                uptime90dPct = uptime90d,
                activeIncidentCount = relatedIncidents
            )
        }.sortedWith(compareByDescending<MonitoredService> { it.status.severity }.thenBy { it.nameEn })

        val overallRaw = root.optStringAny("overall_status", "overallStatus", "overall", "status", "summary_status")
        val overallStatus = if (!overallRaw.isNullOrBlank()) {
            ServiceStatus.fromRaw(overallRaw)
        } else {
            services.maxByOrNull { it.status.severity }?.status ?: ServiceStatus.UNKNOWN
        }

        return StatusSnapshot(
            generatedAt = generatedAt,
            fetchedAtEpochMs = fetchedAtEpochMs,
            isFromCache = isFromCache,
            overallStatus = overallStatus,
            services = services,
            activeIncidents = activeIncidents,
            vendorAdvisories = vendorAdvisories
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
                    val id = obj.optStringAny("id", "guid", "slug", "cve", "reference") ?: "breach_$i"
                    val title = obj.optStringAny("title", "headline", "name", "subject") ?: continue
                    val org = obj.optStringAny("organization", "entity", "victim", "vendor", "affected") ?: ""
                    val source = obj.optStringAny("source", "feed", "publisher", "agency") ?: "CCCS / OIPC"
                    val severity = obj.optStringAny("severity", "level", "impact", "priority") ?: "Advisory"
                    val published = obj.optStringAny("published_at", "publishedAt", "date", "disclosed_at", "created_at") ?: ""
                    val summary = obj.optStringAny("summary", "description", "details", "notes") ?: ""
                    val url = obj.optStringAny("url", "link", "reference_url", "source_url")
                    val category = obj.optStringAny("category", "type", "kind") ?: "Breach / Advisory"
                    add(
                        BreachAdvisoryItem(
                            id = id,
                            title = title,
                            organization = org,
                            source = source,
                            severity = severity,
                            publishedAt = published,
                            summary = summary,
                            url = url,
                            category = category
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseNetworkCa(
        rawJson: String,
        fetchedAtEpochMs: Long,
        isFromCache: Boolean
    ): CanadianNetworkHealth {
        val root = parseRootObjectOrWrap(rawJson)
        val generatedAt = root.optStringAny("generated_at", "generatedAt", "updated_at", "timestamp") ?: ""

        val asnEntries = extractObjectEntries(root, listOf("asns", "networks", "bgp", "isps", "providers"))
        val asns = asnEntries.mapNotNull { (fallbackKey, obj) ->
            val asnVal = obj.optStringAny("asn", "as_number", "asNumber", "number") ?: fallbackKey
            val cleanAsn = if (asnVal.startsWith("AS", ignoreCase = true)) asnVal.uppercase() else "AS$asnVal"
            val name = obj.optStringAny("name", "holder", "provider", "isp", "label") ?: cleanAsn
            val status = ServiceStatus.fromRaw(obj.optStringAny("status", "state", "health"))
            val visibility = obj.optDoubleAny("visibility_pct", "visibilityPct", "visibility", "ris_visibility", "score")
            val prefixes = obj.optIntAny("prefixes", "announced_prefixes", "announcedPrefixes", "ipv4_prefixes")
            val anomaly = obj.optBoolean("anomaly", false) ||
                obj.optBoolean("ioda_anomaly", false) ||
                status.isIssue
            val source = obj.optStringAny("source", "telemetry_source") ?: "RIPEstat / IODA"
            val notes = obj.optStringAny("notes", "summary", "message") ?: ""
            AsnHealthItem(
                asn = cleanAsn,
                name = name,
                status = status,
                visibilityPct = visibility,
                announcedPrefixes = prefixes,
                anomalyDetected = anomaly,
                source = source,
                notes = notes
            )
        }.sortedWith(compareByDescending<AsnHealthItem> { it.status.severity }.thenBy { it.name })

        val ixpEntries = extractObjectEntries(root, listOf("ixps", "exchanges", "ixp", "internet_exchanges"))
        val ixps = ixpEntries.map { (fallbackKey, obj) ->
            val id = obj.optStringAny("id", "code", "slug") ?: fallbackKey
            val name = obj.optStringAny("name", "label", "short_name") ?: id.uppercase()
            val city = obj.optStringAny("city", "location", "metro", "region") ?: "Canada"
            val status = ServiceStatus.fromRaw(obj.optStringAny("status", "state", "health"))
            val peers = obj.optIntAny("peers", "members", "participants", "networks")
            val latency = obj.optIntAny("latency_ms", "latencyMs", "rtt_ms")
            IxpHealthItem(
                id = id,
                name = name,
                city = city,
                status = status,
                peersCount = peers,
                latencyMs = latency
            )
        }

        val dnsObj = root.optJSONObject("dnssec")
            ?: root.optJSONObject("ca_dnssec")
            ?: root.optJSONObject("dns")
            ?: root.optJSONObject("ca_dns")
        val caDnssec = if (dnsObj != null) {
            CaDnssecHealth(
                status = ServiceStatus.fromRaw(dnsObj.optStringAny("status", "state", "health")),
                adValidated = dnsObj.optNullableBoolean("ad", "ad_flag", "dnssec_valid", "valid", "validated"),
                rrsigValid = dnsObj.optNullableBoolean("rrsig_valid", "rrsigValid", "ds_present", "signed"),
                checkedAt = dnsObj.optStringAny("checked_at", "checkedAt", "timestamp") ?: generatedAt,
                notes = dnsObj.optStringAny("notes", "summary", "message") ?: ""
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

        val atlasObj = root.optJSONObject("ripe_atlas")
            ?: root.optJSONObject("ripeAtlas")
            ?: root.optJSONObject("atlas")
        val ripeAtlas = if (atlasObj != null) {
            RipeAtlasSummary(
                onlineProbesCa = atlasObj.optIntAny("online_probes", "onlineProbes", "connected_probes", "active_probes", "online", "count"),
                totalProbesCa = atlasObj.optIntAny("total_probes", "totalProbes", "total", "registered_probes"),
                connectedAsns = atlasObj.optIntAny("asns", "connected_asns", "unique_asns", "asn_count"),
                medianRttMs = atlasObj.optDoubleAny("median_rtt_ms", "medianRttMs", "avg_rtt_ms", "rtt_ms"),
                status = ServiceStatus.fromRaw(atlasObj.optStringAny("status", "state", "health")),
                notes = atlasObj.optStringAny("notes", "summary", "message") ?: ""
            )
        } else {
            RipeAtlasSummary()
        }

        return CanadianNetworkHealth(
            generatedAt = generatedAt,
            fetchedAtEpochMs = fetchedAtEpochMs,
            isFromCache = isFromCache,
            asns = asns,
            ixps = ixps,
            caDnssec = caDnssec,
            ripeAtlas = ripeAtlas
        )
    }

    private fun parseVendorAdvisories(arr: JSONArray?): List<VendorAdvisoryItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optStringAny("id", "guid", "slug", "vendor_id") ?: "va_$i"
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

    private fun parseIncidentsArray(arr: JSONArray?, defaultActive: Boolean): List<IncidentItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optStringAny("id", "incident_id", "slug", "guid") ?: "inc_$i"
                val title = obj.optStringAny("title", "name", "headline", "summary") ?: continue
                val serviceId = obj.optStringAny("service_id", "serviceId", "service")
                val serviceName = obj.optStringAny("service_name", "serviceName", "vendor", "component")
                    ?: serviceId?.let { humanizeSlug(it) }
                    ?: "Canadian Service"
                val summary = obj.optStringAny("summary", "description", "body", "message", "latest_update") ?: ""
                val stateLabel = obj.optStringAny("status", "state", "phase") ?: if (defaultActive) "Active" else "Resolved"
                val severity = ServiceStatus.fromRaw(
                    obj.optStringAny("severity", "impact", "level", "service_status") ?: stateLabel
                )
                val startedAt = obj.optStringAny("started_at", "startedAt", "created_at", "createdAt", "date") ?: ""
                val updatedAt = obj.optStringAny("updated_at", "updatedAt", "resolved_at", "resolvedAt") ?: startedAt
                val url = obj.optStringAny("url", "link", "vendor_url", "shortlink")
                val resolved = stateLabel.equals("resolved", ignoreCase = true) ||
                    stateLabel.equals("closed", ignoreCase = true) ||
                    obj.optStringAny("resolved_at", "resolvedAt")?.isNotBlank() == true
                add(
                    IncidentItem(
                        id = id,
                        serviceId = serviceId,
                        serviceName = serviceName,
                        title = title,
                        summary = summary,
                        severity = severity,
                        stateLabel = stateLabel,
                        startedAt = startedAt,
                        updatedAt = updatedAt,
                        url = url,
                        isActive = if (resolved) false else (defaultActive || obj.optBoolean("active", false))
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
                        val ts = item.optStringAny("t", "ts", "timestamp", "hour", "date", "bucket") ?: "$i"
                        val status = ServiceStatus.fromRaw(item.optStringAny("s", "status", "state", "health"))
                        val lat = item.optIntAny("l", "latency_ms", "latencyMs", "latency", "ms")
                        add(TickEntry(timestamp = ts, status = status, latencyMs = lat))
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
        val known = ticks.filter { it.status != ServiceStatus.UNKNOWN }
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
            val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            URI(normalized).host?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun humanizeSlug(slug: String): String =
        slug.replace("-", " ").replace("_", " ").split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
}

private fun JSONObject.optStringAny(vararg keys: String): String? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            if (v is String && v.isNotBlank()) return v.trim()
            if (v is Number) return v.toString()
        }
    }
    return null
}

private fun JSONObject.optIntAny(vararg keys: String): Int? {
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

private fun JSONObject.optDoubleAny(vararg keys: String): Double? {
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

private fun JSONObject.optNullableBoolean(vararg keys: String): Boolean? {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = opt(k)
            if (v is Boolean) return v
            if (v is String) {
                if (v.equals("true", ignoreCase = true) || v == "1") return true
                if (v.equals("false", ignoreCase = true) || v == "0") return false
            }
        }
    }
    return null
}

private fun JSONObject.optJSONArrayAny(vararg keys: String): JSONArray? {
    for (k in keys) {
        val arr = optJSONArray(k)
        if (arr != null) return arr
    }
    return null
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
