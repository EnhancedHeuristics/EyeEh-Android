package ca.eyeeh.app.data.remote

import ca.eyeeh.app.data.model.AtlasCorridor
import ca.eyeeh.app.data.model.AtlasDataset
import ca.eyeeh.app.data.model.AtlasFacility
import ca.eyeeh.app.data.model.AtlasGridProfile
import ca.eyeeh.app.data.model.AtlasPhysicalNetwork
import ca.eyeeh.app.data.model.AtlasSatellite
import ca.eyeeh.app.data.model.ByosServicePreset
import ca.eyeeh.app.data.model.CanadianRegion
import ca.eyeeh.app.data.model.EntityIndexItem
import ca.eyeeh.app.data.model.EntityIndexSummary
import ca.eyeeh.app.data.model.KnowledgeDomainDetail
import ca.eyeeh.app.data.model.KnowledgeEntryItem
import ca.eyeeh.app.data.model.KnowledgeHighlight
import ca.eyeeh.app.data.model.KnowledgeIndustrySummary
import ca.eyeeh.app.data.model.LitigationCaseItem
import ca.eyeeh.app.data.model.LitigationFeedSummary
import ca.eyeeh.app.data.model.SectorEdition
import org.json.JSONArray
import org.json.JSONObject

/**
 * Parser for EyeEh's static Cloudflare Pages JSON datasets (`https://eyeeh.ca/assets/data/`):
 * sectors, Canadian regions, Physical Infrastructure Atlas, Entity Impact Index,
 * Legal & Litigation Feed, and Regulated-Industry Knowledgebases.
 */
object EyeEhPagesJsonParser {

    private fun parseFrameworkLabels(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                when (val item = arr.opt(i)) {
                    is JSONObject -> {
                        val label = item.optStringAny("code", "short_name", "name_en", "name", "title")
                        if (!label.isNullOrBlank()) add(label)
                    }
                    is String -> {
                        val s = item.trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
        }
    }

    fun parseSectors(rawJson: String?): List<SectorEdition> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("sectors") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val slug = obj.optStringAny("slug") ?: continue
                    val reg = obj.optJSONObject("regulatory")
                    val tiers = obj.optJSONObject("service_tiers")
                    val kb = obj.optJSONObject("knowledgebase")
                    val kbUrl = kb?.optStringAny("url")
                    val kbSlug = kbUrl?.trim('/')?.substringAfterLast('/')
                    val byosArr = obj.optJSONArray("byos_presets")
                    val byos = buildList {
                        if (byosArr != null) {
                            for (j in 0 until byosArr.length()) {
                                val p = byosArr.optJSONObject(j) ?: continue
                                val pSlug = p.optStringAny("slug") ?: continue
                                val adapter = p.optStringAny("adapter") ?: "platform_probe"
                                add(
                                    ByosServicePreset(
                                        slug = pSlug,
                                        displayName = p.optStringAny("display_name", "name") ?: pSlug,
                                        category = p.optStringAny("category") ?: "",
                                        focusEn = p.optStringAny("canadian_focus_en", "notes_en") ?: "",
                                        focusFr = p.optStringAny("canadian_focus_fr", "notes_fr") ?: "",
                                        probeEndpoint = p.optStringAny("probe_endpoint")
                                            ?: p.optJSONObject("probe_config")?.optStringAny("url"),
                                        officialStatusUrl = p.optStringAny("official_status_url"),
                                        isLinkOnly = adapter.equals("official_link_only", ignoreCase = true)
                                    )
                                )
                            }
                        }
                    }
                    add(
                        SectorEdition(
                            slug = slug,
                            code = obj.optStringAny("code") ?: slug.take(2).uppercase(),
                            order = obj.optInt("order", i + 1),
                            nameEn = obj.optStringAny("name_en") ?: slug,
                            nameFr = obj.optStringAny("name_fr") ?: obj.optStringAny("name_en") ?: slug,
                            taglineEn = obj.optStringAny("tagline_en") ?: "",
                            taglineFr = obj.optStringAny("tagline_fr") ?: obj.optStringAny("tagline_en") ?: "",
                            descriptionEn = obj.optStringAny("description_en") ?: "",
                            descriptionFr = obj.optStringAny("description_fr") ?: obj.optStringAny("description_en") ?: "",
                            slaTargetPct = reg?.optDoubleAny("sla_target_pct"),
                            latencyBudgetMs = reg?.optIntAny("latency_budget_ms"),
                            regulatorySummaryEn = reg?.optStringAny("summary_en") ?: "",
                            regulatorySummaryFr = reg?.optStringAny("summary_fr") ?: "",
                            frameworks = parseFrameworkLabels(reg?.optJSONArray("frameworks")),
                            criticalSlugs = tiers?.optStringList("critical").orEmpty(),
                            highSlugs = tiers?.optStringList("high").orEmpty(),
                            supportingSlugs = tiers?.optStringList("supporting").orEmpty(),
                            priorityAsns = obj.optIntList("priority_asns"),
                            priorityIxps = obj.optStringList("priority_ixps"),
                            byosPresets = byos,
                            kbSlug = kbSlug,
                            kbTitleEn = kb?.optStringAny("title_en"),
                            kbTitleFr = kb?.optStringAny("title_fr")
                        )
                    )
                }
            }.sortedBy { it.order }
        }.getOrDefault(emptyList())
    }

    fun parseRegionsCa(rawJson: String?): List<CanadianRegion> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("regions") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val code = obj.optStringAny("code") ?: continue
                    add(
                        CanadianRegion(
                            code = code,
                            kind = obj.optStringAny("kind") ?: "province",
                            nameEn = obj.optStringAny("name_en") ?: code,
                            nameFr = obj.optStringAny("name_fr") ?: obj.optStringAny("name_en") ?: code,
                            capitalEn = obj.optStringAny("capital_en") ?: "",
                            capitalFr = obj.optStringAny("capital_fr") ?: obj.optStringAny("capital_en") ?: "",
                            primaryAsns = obj.optIntList("primary_asns")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseAtlas(rawJson: String?): AtlasDataset? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val summary = root.optJSONObject("summary")

            val facilities = buildList {
                val arr = root.optJSONArray("facilities")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            AtlasFacility(
                                id = obj.optStringAny("id") ?: "fac_$i",
                                operator = obj.optStringAny("operator") ?: "",
                                name = obj.optStringAny("name") ?: continue,
                                province = obj.optStringAny("province") ?: "CA",
                                city = obj.optStringAny("city") ?: "",
                                metro = obj.optStringAny("metro") ?: "",
                                category = obj.optStringAny("category") ?: "colocation",
                                status = obj.optStringAny("status") ?: "operating",
                                powerMw = obj.optDoubleAny("power_mw"),
                                website = obj.optStringAny("website", "url")
                            )
                        )
                    }
                }
            }

            val networks = buildList {
                val arr = root.optJSONArray("physical_networks")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            AtlasPhysicalNetwork(
                                id = obj.optStringAny("id") ?: "pnet_$i",
                                name = obj.optStringAny("name") ?: continue,
                                category = obj.optStringAny("category") ?: "fibre",
                                operator = obj.optStringAny("operator") ?: "",
                                provinces = obj.optStringList("provinces"),
                                routeEn = obj.optStringAny("route_or_endpoints_en", "summary_en") ?: "",
                                routeFr = obj.optStringAny("route_or_endpoints_fr", "summary_fr") ?: "",
                                status = obj.optStringAny("status") ?: "operating"
                            )
                        )
                    }
                }
            }

            val grids = buildList {
                val arr = root.optJSONArray("grid_profiles")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            AtlasGridProfile(
                                province = obj.optStringAny("province") ?: continue,
                                nameEn = obj.optStringAny("name_en") ?: "",
                                nameFr = obj.optStringAny("name_fr") ?: "",
                                gridOperator = obj.optStringAny("grid_operator") ?: "",
                                cleanShareLabel = obj.optStringAny("clean_share_label") ?: "",
                                mixEn = obj.optStringAny("generation_mix_en") ?: "",
                                mixFr = obj.optStringAny("generation_mix_fr") ?: "",
                                coolingEn = obj.optStringAny("cooling_advantage_en") ?: "",
                                coolingFr = obj.optStringAny("cooling_advantage_fr") ?: ""
                            )
                        )
                    }
                }
            }

            val corridors = buildList {
                val arr = root.optJSONArray("corridors")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val metricsArr = obj.optJSONArray("metrics")
                        val metrics = buildList {
                            if (metricsArr != null) {
                                for (j in 0 until metricsArr.length()) {
                                    val m = metricsArr.optJSONObject(j) ?: continue
                                    val lbl = m.optStringAny("label_en") ?: continue
                                    val valStr = m.optStringAny("value") ?: continue
                                    add(lbl to valStr)
                                }
                            }
                        }
                        add(
                            AtlasCorridor(
                                id = obj.optStringAny("id") ?: "cor_$i",
                                titleEn = obj.optStringAny("title_en") ?: continue,
                                titleFr = obj.optStringAny("title_fr") ?: obj.optStringAny("title_en") ?: "",
                                provinces = obj.optStringList("provinces"),
                                summaryEn = obj.optStringAny("summary_en") ?: "",
                                summaryFr = obj.optStringAny("summary_fr") ?: "",
                                metrics = metrics
                            )
                        )
                    }
                }
            }

            val satellites = buildList {
                val arr = root.optJSONArray("satellites")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            AtlasSatellite(
                                id = obj.optStringAny("id") ?: "sat_$i",
                                name = obj.optStringAny("name") ?: continue,
                                operator = obj.optStringAny("operator") ?: "",
                                ownership = obj.optStringAny("ownership") ?: "",
                                orbit = obj.optStringAny("orbit") ?: "",
                                orbitDetail = obj.optStringAny("orbit_detail") ?: "",
                                missionCategory = obj.optStringAny("mission_category") ?: "",
                                status = obj.optStringAny("status") ?: "operating"
                            )
                        )
                    }
                }
            }

            AtlasDataset(
                snapshotDate = root.optStringAny("snapshot_date") ?: "",
                facilitiesTotal = summary?.optIntAny("facilities_total") ?: facilities.size,
                provincesCovered = summary?.optIntAny("provinces_covered") ?: 13,
                physicalNetworksTotal = summary?.optIntAny("physical_networks_total") ?: networks.size,
                satellitesTotal = summary?.optIntAny("satellites_total") ?: satellites.size,
                facilities = facilities,
                physicalNetworks = networks,
                gridProfiles = grids,
                corridors = corridors,
                satellites = satellites
            )
        }.getOrNull()
    }

    fun parseEntitiesIndex(rawJson: String?): EntityIndexSummary? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val summary = root.optJSONObject("summary")
            val arr = root.optJSONArray("entities") ?: JSONArray()
            val entities = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optStringAny("id") ?: "ent_$i"
                    val name = obj.optStringAny("name") ?: continue
                    add(
                        EntityIndexItem(
                            id = id,
                            name = name,
                            legalName = obj.optStringAny("legal_name") ?: "",
                            type = obj.optStringAny("type") ?: "",
                            sector = obj.optStringAny("sector") ?: "",
                            jurisdiction = obj.optStringAny("jurisdiction") ?: "CA",
                            domain = obj.optStringAny("domain"),
                            registrySource = obj.optStringAny("registry_source") ?: "",
                            standing = obj.optStringAny("standing") ?: "",
                            impactScore = obj.optInt("impact_score", 0),
                            breachCount = obj.optInt("breach_count", 0),
                            advisoryCount = obj.optInt("advisory_count", 0),
                            litigationCount = obj.optInt("litigation_count", 0),
                            verificationUrl = obj.optStringAny("verification_url")
                        )
                    )
                }
            }
            EntityIndexSummary(
                snapshotDate = root.optStringAny("snapshot_date") ?: "",
                totalEntities = summary?.optIntAny("total_entities") ?: entities.size,
                publishedEntities = summary?.optIntAny("published_entities") ?: entities.size,
                impactedEntities = summary?.optIntAny("impacted_entities") ?: entities.count { it.impactScore > 0 },
                totalImpacts = summary?.optIntAny("total_impacts") ?: 0,
                entities = entities
            )
        }.getOrNull()
    }

    fun parseLitigationFeed(rawJson: String?): LitigationFeedSummary? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val summary = root.optJSONObject("summary")
            val arr = root.optJSONArray("cases") ?: JSONArray()
            val cases = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optStringAny("id") ?: "case_$i"
                    val title = obj.optStringAny("title") ?: continue
                    add(
                        LitigationCaseItem(
                            id = id,
                            courtName = obj.optStringAny("court_name") ?: "",
                            jurisdiction = obj.optStringAny("jurisdiction") ?: "CA",
                            citation = obj.optStringAny("citation") ?: "",
                            title = title,
                            summary = obj.optStringAny("summary") ?: "",
                            publishedAt = obj.optStringAny("decision_date", "published_at") ?: "",
                            topicTags = obj.optStringList("topic_tags"),
                            sourceUrl = obj.optStringAny("source_url"),
                            canliiUrl = obj.optStringAny("canlii_url")
                        )
                    )
                }
            }
            LitigationFeedSummary(
                snapshotDate = root.optStringAny("snapshot_date") ?: "",
                totalCases = summary?.optIntAny("total_cases") ?: cases.size,
                sourcesActive = summary?.optIntAny("sources_active") ?: 0,
                complianceNote = root.optStringAny("compliance_note") ?: "",
                cases = cases
            )
        }.getOrNull()
    }

    fun parseKnowledgebaseRegistry(rawJson: String?): List<KnowledgeIndustrySummary> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("industries") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val slug = obj.optStringAny("slug") ?: continue
                    add(
                        KnowledgeIndustrySummary(
                            slug = slug,
                            sectorSlug = obj.optStringAny("sector_slug") ?: "all",
                            code = obj.optStringAny("code") ?: slug.take(2).uppercase(),
                            kind = obj.optStringAny("kind") ?: "sector",
                            titleEn = obj.optStringAny("title_en") ?: slug,
                            titleFr = obj.optStringAny("title_fr") ?: obj.optStringAny("title_en") ?: slug,
                            taglineEn = obj.optStringAny("tagline_en") ?: "",
                            taglineFr = obj.optStringAny("tagline_fr") ?: obj.optStringAny("tagline_en") ?: ""
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseKnowledgeDomainDetail(rawJson: String?): KnowledgeDomainDetail? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val slug = root.optStringAny("slug") ?: return null
            val brief = root.optJSONObject("executive_brief")
            val lead = brief?.optStringAny("lead") ?: ""
            val highlights = buildList {
                val hArr = brief?.optJSONArray("highlights")
                if (hArr != null) {
                    for (i in 0 until hArr.length()) {
                        val h = hArr.optJSONObject(i) ?: continue
                        add(
                            KnowledgeHighlight(
                                stat = h.optStringAny("stat") ?: "",
                                label = h.optStringAny("label") ?: "",
                                detail = h.optStringAny("detail") ?: ""
                            )
                        )
                    }
                }
            }

            val sections = mutableListOf<Pair<String, List<KnowledgeEntryItem>>>()

            fun addSection(title: String, arrKey: String, mapper: (JSONObject) -> KnowledgeEntryItem?) {
                val arr = root.optJSONArray(arrKey) ?: return
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let(mapper)?.let { add(it) }
                    }
                }
                if (list.isNotEmpty()) sections.add(title to list)
            }

            addSection("Core Compliance Modules", "core_modules") { o ->
                val t = o.optStringAny("title") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("authority") ?: "",
                    detail = o.optStringAny("summary", "why_it_matters") ?: "",
                    badge = o.optIntAny("number")?.let { "M$it" } ?: ""
                )
            }
            addSection("Corporate Registries", "corporate_registries") { o ->
                val t = o.optStringAny("registry_name", "name") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("jurisdiction_name", "authority") ?: "",
                    detail = o.optStringAny("authority", "notes", "summary") ?: "",
                    badge = o.optStringAny("jurisdiction_code") ?: "CA",
                    url = o.optStringAny("url", "search_url")
                )
            }
            addSection("Sector Licensing Registers", "sector_registers") { o ->
                val t = o.optStringAny("register_name", "name") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("regulator") ?: "",
                    detail = o.optStringAny("notes", "summary", "sector_slug") ?: "",
                    badge = o.optStringAny("jurisdiction") ?: "CA",
                    url = o.optStringAny("url")
                )
            }
            addSection("Approved Operators Snapshot", "approved_operators") { o ->
                val t = o.optStringAny("name") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("approval_program", "parent_or_operator") ?: "",
                    detail = o.optStringAny("notes", "sector_slug") ?: "",
                    badge = o.optStringAny("sector_slug") ?: "",
                    url = o.optStringAny("verification_url", "url")
                )
            }
            addSection("Public Funding Programs", "programs") { o ->
                val t = o.optStringAny("name") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("agency") ?: "",
                    detail = o.optStringAny("summary", "eligibility", "amount") ?: "",
                    badge = o.optStringAny("level", "instrument") ?: "",
                    url = o.optStringAny("url")
                )
            }
            addSection("Plain-English Jargon Translator", "translator") { o ->
                val t = o.optStringAny("jargon") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("ask_it") ?: "",
                    detail = o.optStringAny("plain_english") ?: ""
                )
            }
            addSection("Legal & Regulatory Matrix", "legal_matrix") { o ->
                val t = o.optStringAny("rule") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("authorities") ?: "",
                    detail = o.optStringAny("status") ?: "",
                    badge = o.optStringAny("status")?.take(16) ?: ""
                )
            }
            addSection("Enforcement Decisions & Precedents", "decisions") { o ->
                val t = o.optStringAny("name") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = listOfNotNull(o.optStringAny("date"), o.optStringAny("topic")).joinToString(" • "),
                    detail = o.optStringAny("summary") ?: ""
                )
            }
            addSection("Official Primary Sources", "sources") { o ->
                val t = o.optStringAny("title") ?: return@addSection null
                KnowledgeEntryItem(
                    title = t,
                    subtitle = o.optStringAny("authority", "category") ?: "",
                    detail = o.optStringAny("note", "category") ?: "",
                    url = o.optStringAny("url")
                )
            }

            KnowledgeDomainDetail(
                slug = slug,
                titleEn = root.optStringAny("title_en") ?: slug,
                titleFr = root.optStringAny("title_fr") ?: root.optStringAny("title_en") ?: slug,
                subtitleEn = root.optStringAny("subtitle_en") ?: "",
                subtitleFr = root.optStringAny("subtitle_fr") ?: root.optStringAny("subtitle_en") ?: "",
                editionLabel = root.optStringAny("edition_label") ?: "",
                executiveLead = lead,
                highlights = highlights,
                sections = sections
            )
        }.getOrNull()
    }
}
