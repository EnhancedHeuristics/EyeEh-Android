package ca.eyeeh.app

import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.data.remote.EyeEhJsonParser
import ca.eyeeh.app.data.remote.EyeEhPagesJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EyeEhJsonParserTest {

    @Test
    fun `status json parses global_status, official_link_only, bars_24h, and vendor advisories without UNKNOWN`() {
        val statusJson = """
            {
              "generated_at": "2026-06-01T12:00:00Z",
              "global_status": "degraded",
              "ca_impacted_count": 1,
              "services": [
                {
                  "slug": "microsoft-365",
                  "display_name": "Microsoft 365",
                  "category": "productivity",
                  "adapter": "platform_probe",
                  "status": "operational",
                  "status_detail": "OIDC + Graph API healthy",
                  "canadian_focus": "Canada Central / East",
                  "latency_ms": 48,
                  "uptime_24h_pct": 99.98,
                  "probe_endpoint": "https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration",
                  "official_status_url": "https://status.cloud.microsoft",
                  "sector_tags": ["banking", "government"],
                  "ca_cloud_regions": ["Canada Central", "Canada East"],
                  "bars_24h": [
                    {"hour": "2026-06-01T10:00Z", "status": "operational", "avg_latency_ms": 45, "uptime_pct": 100.0},
                    {"hour": "2026-06-01T11:00Z", "status": "degraded", "avg_latency_ms": 180, "uptime_pct": 96.0}
                  ],
                  "active_incidents": [
                    {
                      "id": "adv-1",
                      "title": "Exchange Online delay in Canada East",
                      "source": "vendor_advisory",
                      "severity": "degraded",
                      "state": "investigating",
                      "updated_at": "2026-06-01T11:45:00Z",
                      "url": "https://status.cloud.microsoft"
                    }
                  ]
                },
                {
                  "slug": "interac-etransfer",
                  "display_name": "Interac e-Transfer",
                  "category": "payments",
                  "adapter": "official_link_only",
                  "status": "link_only",
                  "official_status_url": "https://www.interac.ca",
                  "bars_24h": [
                    {"hour": "2026-06-01T11:00Z", "status": "link_only"}
                  ]
                }
              ]
            }
        """.trimIndent()

        val history90dJson = """
            {
              "services": {
                "microsoft-365": {
                  "uptime_90d_pct": 99.95,
                  "days": [
                    {"utc_day": "2026-05-30", "status": "operational", "avg_latency_ms": 42, "uptime_pct": 100.0},
                    {"utc_day": "2026-05-31", "status": "operational", "avg_latency_ms": 46, "uptime_pct": 100.0}
                  ]
                }
              }
            }
        """.trimIndent()

        val history90d = EyeEhJsonParser.parseHistoryUptimeMap(history90dJson)
        val snapshot = EyeEhJsonParser.parseStatusSnapshot(
            statusJson = statusJson,
            catalogMap = emptyMap(),
            history24h = emptyMap(),
            history90d = history90d,
            fetchedAtEpochMs = 1700000000000L,
            isFromCache = false
        )

        assertEquals(ServiceStatus.DEGRADED, snapshot.overallStatus)
        assertEquals(2, snapshot.services.size)

        val m365 = snapshot.services.first { it.id == "microsoft-365" }
        assertEquals(ServiceStatus.OPERATIONAL, m365.status)
        assertEquals(2, m365.ticks24h.size)
        assertEquals(ServiceStatus.DEGRADED, m365.ticks24h[1].status)
        assertEquals(2, m365.ticks90d.size)
        assertEquals(99.95, m365.uptime90dPct ?: 0.0, 0.001)
        assertEquals(listOf("banking", "government"), m365.sectorTags)
        assertEquals(1, snapshot.vendorAdvisories.size)
        assertEquals("Exchange Online delay in Canada East", snapshot.vendorAdvisories.first().title)

        val interac = snapshot.services.first { it.id == "interac-etransfer" }
        assertEquals(ServiceStatus.SEE_VENDOR, interac.status)
        assertNotEquals(ServiceStatus.UNKNOWN, interac.status)
        assertTrue(interac.isLinkOnly)
    }

    @Test
    fun `network-ca json parses dns_resolvers, atlas_summary, networks, ixps without status, events, and country_stats`() {
        val networkJson = """
            {
              "generated_at": "2026-06-01T12:00:00Z",
              "dns_resolvers": [
                {
                  "key": "cira_protected",
                  "label": "CIRA Canadian Shield",
                  "provider": "CIRA",
                  "protocol": "DoH",
                  "target_qname": "ca",
                  "status": "operational",
                  "latency_ms": 24,
                  "dns_status": 0,
                  "dnssec_ad": true,
                  "answer_count": 4,
                  "checked_at": "2026-06-01T11:59:00Z"
                },
                {
                  "key": "cloudflare_doh",
                  "label": "Cloudflare 1.1.1.1",
                  "provider": "Cloudflare",
                  "protocol": "DoH",
                  "target_qname": "eyeeh.ca",
                  "status": "operational",
                  "latency_ms": 18,
                  "dns_status": 0,
                  "dnssec_ad": true,
                  "answer_count": 2
                }
              ],
              "vendor_dns": [
                {"slug": "eyeeh", "host": "eyeeh.ca", "resolver": "cira", "status": "operational", "dnssec_ad": true, "latency_ms": 22}
              ],
              "atlas_summary": {
                "connected": 182,
                "total": 240,
                "disconnected": 58,
                "anchors_connected": 12,
                "connected_asns": 45
              },
              "country_stats": {
                "asns_ris": 1620,
                "v4_prefixes_ris": 14800,
                "v6_prefixes_ris": 4100
              },
              "networks": [
                {
                  "asn": 812,
                  "name": "Rogers Communications",
                  "tier": "national",
                  "provinces": ["ON", "NB", "NL"],
                  "status": "operational",
                  "announced": true,
                  "v4_prefixes_ris": 842,
                  "ris_peers_v4_seeing": 298,
                  "ris_peers_v4_total": 300,
                  "ioda_bgp_delta_pct": 0.1,
                  "atlas_probes_connected": 29
                }
              ],
              "ixps": [
                {
                  "id": "torix",
                  "name": "TorIX",
                  "city": "Toronto",
                  "net_count": 275,
                  "website": "https://www.torix.ca"
                }
              ],
              "events": [
                {
                  "id": "ev-1",
                  "source": "IODA",
                  "entity_type": "asn",
                  "entity_code": "AS812",
                  "entity_name": "Rogers",
                  "title": "Minor prefix shift",
                  "severity": "info",
                  "started_at": "2026-06-01T09:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val net = EyeEhJsonParser.parseNetworkCa(networkJson, 1700000000000L, false)

        assertEquals(ServiceStatus.OPERATIONAL, net.caDnssec.status)
        assertEquals(true, net.caDnssec.adValidated)
        assertEquals(2, net.dnsResolvers.size)
        assertEquals(1, net.vendorDns.size)

        assertEquals(ServiceStatus.OPERATIONAL, net.ripeAtlas.status)
        assertEquals(182, net.ripeAtlas.onlineProbesCa)
        assertEquals(12, net.ripeAtlas.anchorsConnected)

        assertNotNull(net.countryStats)
        assertEquals(1620, net.countryStats?.asnsRis)

        assertEquals(1, net.asns.size)
        assertEquals(ServiceStatus.OPERATIONAL, net.asns.first().status)
        assertEquals(842, net.asns.first().announcedPrefixes)
        assertEquals("national", net.asns.first().tier)

        assertEquals(1, net.ixps.size)
        assertEquals(ServiceStatus.OPERATIONAL, net.ixps.first().status)
        assertEquals(275, net.ixps.first().peersCount)

        assertEquals(1, net.events.size)
    }

    @Test
    fun `breaches json parses pwn_count, data_classes, verification, and is_canadian`() {
        val breachesJson = """
            {
              "breaches": [
                {
                  "breach_id": "br-001",
                  "entity_name": "Maple Corp",
                  "title": "Maple Corp Customer Portal Exposure",
                  "domain": "maplecorp.ca",
                  "source": "HIBP",
                  "verification": "confirmed_breach",
                  "is_canadian": true,
                  "pwn_count": 42000,
                  "breach_date": "2026-04-12",
                  "data_classes": ["Email addresses", "Phone numbers"],
                  "corroborated_by": ["OPC", "CCCS"],
                  "reference_url": "https://eyeeh.ca/breaches/"
                }
              ]
            }
        """.trimIndent()

        val breaches = EyeEhJsonParser.parseBreaches(breachesJson)
        assertEquals(1, breaches.size)
        val b = breaches.first()
        assertEquals("br-001", b.id)
        assertEquals("Maple Corp", b.organization)
        assertTrue(b.isCanadian)
        assertEquals(42000L, b.pwnCount)
        assertEquals("confirmed_breach", b.verification)
        assertEquals(2, b.dataClasses.size)
        assertEquals(listOf("OPC", "CCCS"), b.corroboratedBy)
    }

    @Test
    fun `pages static datasets parse sectors, regions, atlas, entities, litigation, and knowledgebase`() {
        val sectorsJson = """
            {
              "sectors": [
                {
                  "slug": "banking",
                  "code": "FIN",
                  "order": 1,
                  "name_en": "Banking & Payments",
                  "name_fr": "Banques et paiements",
                  "tagline_en": "OSFI B-13 & Interac resilience",
                  "regulatory": {"sla_target_pct": 99.99, "latency_budget_ms": 150, "frameworks": [{"code": "OSFI B-13", "name_en": "Technology and Cyber Risk Management"}, "PIPEDA"]},
                  "service_tiers": {"critical": ["interac-etransfer"], "high": ["microsoft-365"]},
                  "knowledgebase": {"url": "/knowledge/banking/", "title_en": "Banking Playbook"}
                }
              ]
            }
        """.trimIndent()
        val sectors = EyeEhPagesJsonParser.parseSectors(sectorsJson)
        assertEquals(1, sectors.size)
        assertEquals("banking", sectors.first().kbSlug)
        assertEquals(listOf("OSFI B-13", "PIPEDA"), sectors.first().frameworks)

        val regionsJson = """
            {"regions":[{"code":"ON","kind":"province","name_en":"Ontario","name_fr":"Ontario","capital_en":"Toronto","primary_asns":[812,577]}]}
        """.trimIndent()
        val regions = EyeEhPagesJsonParser.parseRegionsCa(regionsJson)
        assertEquals(1, regions.size)
        assertEquals("ON", regions.first().code)

        val atlasJson = """
            {
              "snapshot_date": "2026-05-01",
              "facilities": [{"id":"fac-1","operator":"Equinix","name":"TR2","province":"ON","city":"Toronto","category":"colocation","status":"operating","power_mw":15.5}],
              "physical_networks": [{"id":"net-1","name":"Hibernia Express","category":"submarine_cable","operator":"EXA","provinces":["NS"],"status":"operating"}],
              "grid_profiles": [{"province":"QC","name_en":"Québec","grid_operator":"Hydro-Québec","clean_share_label":"99% Hydro"}],
              "corridors": [{"id":"cor-1","title_en":"Québec–Windsor Corridor","provinces":["QC","ON"],"summary_en":"Primary spine"}],
              "satellites": [{"id":"sat-1","name":"Telesat Lightspeed","operator":"Telesat","ownership":"Canadian","orbit":"LEO","status":"planned"}]
            }
        """.trimIndent()
        val atlas = EyeEhPagesJsonParser.parseAtlas(atlasJson)
        assertNotNull(atlas)
        assertEquals(1, atlas?.facilities?.size)
        assertEquals(1, atlas?.physicalNetworks?.size)
        assertEquals(1, atlas?.gridProfiles?.size)
        assertEquals(1, atlas?.corridors?.size)
        assertEquals(1, atlas?.satellites?.size)

        val entitiesJson = """
            {"summary":{"total_entities":200,"impacted_entities":12,"total_impacts":18},"entities":[{"id":"ent-1","name":"Example Bank","sector":"banking","jurisdiction":"CA-FED","impact_score":4,"breach_count":1,"litigation_count":1}]}
        """.trimIndent()
        val entities = EyeEhPagesJsonParser.parseEntitiesIndex(entitiesJson)
        assertNotNull(entities)
        assertEquals(200, entities?.totalEntities)
        assertEquals(1, entities?.entities?.size)

        val litJson = """
            {"summary":{"total_cases":42,"sources_active":7},"cases":[{"id":"case-1","court_name":"OPC","jurisdiction":"CA-FED","citation":"2026 PIPEDA 1","title":"Finding on Telecom Safeguards","published_at":"2026-04-01","topic_tags":["PIPEDA","Safeguards"]}]}
        """.trimIndent()
        val lit = EyeEhPagesJsonParser.parseLitigationFeed(litJson)
        assertNotNull(lit)
        assertEquals(42, lit?.totalCases)
        assertEquals(1, lit?.cases?.size)

        val kbJson = """
            {"industries":[{"slug":"defence","sector_slug":"defence","code":"DEF","kind":"regulated","title_en":"Canadian Defence & ITAR","title_fr":"Défense canadienne","tagline_en":"CGP & CMMC"}]}
        """.trimIndent()
        val kbs = EyeEhPagesJsonParser.parseKnowledgebaseRegistry(kbJson)
        assertEquals(1, kbs.size)
        assertFalse(kbs.first().titleEn.isBlank())
    }
}
