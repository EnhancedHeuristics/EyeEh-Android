package ca.eyeeh.app

import ca.eyeeh.app.data.model.ComparisonVerdict
import ca.eyeeh.app.data.model.DnssecAlgorithmEntry
import ca.eyeeh.app.data.model.DnssecPosture
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.data.remote.EyeEhJsonParser
import ca.eyeeh.app.probe.LocalProbeEngine
import ca.eyeeh.app.probe.ProbeReportFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DnssecPostureUnitTest {

    @Test
    fun `parses DoH JSON type 48 DNSKEY token 2 and type 46 RRSIG token 1 and classifies posture`() {
        val mixedJson = """
            {
              "Status": 0,
              "AD": true,
              "Answer": [
                {"name": "ca.", "type": 48, "data": "257 3 13 mdsswUyr3DPW132mOi8V9xESWE8jTo0dxCjjnopKl+GqJxpVXckHAeF+KkxLbxILfDLUT0rAK9iUzy1L53eKGQ=="},
                {"name": "ca.", "type": 48, "data": "256 3 14 oJMRESz5E4gYzS/q6XDrvU1qMPYIjCWzJaOau8XNEZeqCYKD5ar0IRd8KqXXFJkqmVfRvMGPmM1x8fGAa2XhSA=="},
                {"name": "ca.", "type": 46, "data": "DNSKEY 13 1 86400 20261231000000 20261215000000 12345 ca. sig=="},
                {"name": "ca.", "type": 46, "data": "DNSKEY 15 1 86400 20261231000000 20261215000000 12346 ca. sig=="},
                {"name": "ca.", "type": 48, "data": "malformed"},
                {"name": "ca.", "type": 46, "data": "DNSKEY notnum"}
              ]
            }
        """.trimIndent()

        val mixed = LocalProbeEngine.parseDoHDnssecJson(mixedJson, "DNSKEY")
        assertEquals(true, mixed.adFlag)
        assertEquals(0, mixed.rcode)
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, mixed.posture)
        assertEquals(3, mixed.algorithms.size)
        assertEquals(listOf("DNSKEY", "RRSIG"), mixed.algorithms[0].rrTypes)
        assertEquals(13, mixed.algorithms[0].algorithm)
        assertEquals("ECDSAP256SHA256", mixed.algorithms[0].mnemonic)
        assertEquals(14, mixed.algorithms[1].algorithm)
        assertEquals(DnssecPosture.CNSA_INTERIM_COMPLIANT, mixed.algorithms[1].posture)
        assertEquals(15, mixed.algorithms[2].algorithm)
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, mixed.algorithms[2].posture)
        assertTrue(mixed.summary.contains("Alg 13 ECDSAP256SHA256 (Pre-2028 Transition)"))
        assertTrue(mixed.summary.contains("Alg 14 ECDSAP384SHA384 (P-384 Interim)"))

        val p384Json = """
            {
              "Status": 0,
              "AD": true,
              "Answer": [
                {"name": "eyeeh.ca.", "type": 1, "data": "198.51.100.10"},
                {"name": "eyeeh.ca.", "type": 46, "data": "A 14 2 300 20261231000000 20261215000000 54321 eyeeh.ca. sig=="}
              ]
            }
        """.trimIndent()
        val p384 = LocalProbeEngine.parseDoHDnssecJson(p384Json, "A")
        assertEquals(DnssecPosture.CNSA_INTERIM_COMPLIANT, p384.posture)
        assertEquals(1, p384.algorithms.size)
        assertEquals(14, p384.algorithms[0].algorithm)
        assertEquals(listOf("RRSIG"), p384.algorithms[0].rrTypes)
        assertTrue(p384.summary.contains("Alg 14 ECDSAP384SHA384 (P-384 Interim)"))
    }

    @Test
    fun `classifies RSA transitional and P-384 or ED448 interim vs pre-2028 algorithms`() {
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, DnssecPosture.classifyAlgorithm(13))
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, DnssecPosture.classifyAlgorithm(15))
        assertEquals(DnssecPosture.CNSA_INTERIM_COMPLIANT, DnssecPosture.classifyAlgorithm(14))
        assertEquals(DnssecPosture.CNSA_INTERIM_COMPLIANT, DnssecPosture.classifyAlgorithm(16))
        assertEquals(DnssecPosture.TRANSITIONAL, DnssecPosture.classifyAlgorithm(8))
        assertEquals(DnssecPosture.TRANSITIONAL, DnssecPosture.classifyAlgorithm(10))
        assertEquals(DnssecPosture.UNKNOWN, DnssecPosture.classifyAlgorithm(250))

        assertEquals(DnssecPosture.UNKNOWN, DnssecPosture.classifyAlgorithms(emptyList()))
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, DnssecPosture.classifyAlgorithms(listOf(13, 14)))
        assertEquals(DnssecPosture.TRANSITIONAL, DnssecPosture.classifyAlgorithms(listOf(8, 14)))
        assertEquals(DnssecPosture.CNSA_INTERIM_COMPLIANT, DnssecPosture.classifyAlgorithms(listOf(14, 16)))
    }

    @Test
    fun `network-ca parser handles additive dnssec_algorithms and dnssec_posture plus null fallback`() {
        val withPosture = """
            {
              "generated_at": "2026-12-31T12:00:00Z",
              "dns_resolvers": [
                {
                  "key": "cira_shield",
                  "label": "CIRA Canadian Shield",
                  "provider": "CIRA",
                  "protocol": "doh_wire",
                  "target_qname": "ca",
                  "status": "operational",
                  "latency_ms": 20,
                  "dns_status": 0,
                  "dnssec_ad": true,
                  "answer_count": 2,
                  "dnssec_posture": "cnsa_interim_compliant",
                  "dnssec_algorithms": [
                    {"algorithm": 14, "mnemonic": "ECDSAP384SHA384", "posture": "cnsa_interim_compliant", "rr_types": ["DNSKEY", "RRSIG"]}
                  ]
                },
                {
                  "key": "cf_1111",
                  "label": "Cloudflare 1.1.1.1",
                  "provider": "Cloudflare",
                  "protocol": "doh_json",
                  "target_qname": "ca",
                  "status": "operational",
                  "latency_ms": 8,
                  "dns_status": 0,
                  "dnssec_ad": true,
                  "answer_count": 2,
                  "dnssec_posture": "pre_2028_deprecated",
                  "dnssec_algorithms": [
                    {"algorithm": 13, "mnemonic": "ECDSAP256SHA256", "posture": "pre_2028_deprecated", "rr_types": ["DNSKEY"]}
                  ]
                }
              ],
              "networks": [],
              "ixps": []
            }
        """.trimIndent()

        val net = EyeEhJsonParser.parseNetworkCa(withPosture, 1700000000000L, false)
        assertEquals(2, net.dnsResolvers.size)
        assertEquals(DnssecPosture.CNSA_INTERIM_COMPLIANT, net.dnsResolvers[0].dnssecPosture)
        assertEquals(14, net.dnsResolvers[0].dnssecAlgorithms?.firstOrNull()?.algorithm)
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, net.dnsResolvers[1].dnssecPosture)
        assertEquals(DnssecPosture.PRE_2028_DEPRECATED, net.caDnssec.dnssecPosture)
        assertEquals(2, net.caDnssec.dnssecAlgorithms?.size)

        val withoutPosture = """
            {
              "generated_at": "2026-12-31T12:00:00Z",
              "dns_resolvers": [
                {
                  "key": "cf_1111",
                  "label": "Cloudflare 1.1.1.1",
                  "provider": "Cloudflare",
                  "protocol": "doh_json",
                  "target_qname": "ca",
                  "status": "operational",
                  "dns_status": 0,
                  "dnssec_ad": true,
                  "answer_count": 2
                }
              ],
              "networks": [],
              "ixps": []
            }
        """.trimIndent()
        val legacyNet = EyeEhJsonParser.parseNetworkCa(withoutPosture, 1700000000000L, false)
        assertNull(legacyNet.dnsResolvers[0].dnssecPosture)
        assertNull(legacyNet.dnsResolvers[0].dnssecAlgorithms)
        assertNull(legacyNet.caDnssec.dnssecPosture)
        assertNull(legacyNet.caDnssec.dnssecAlgorithms)
    }

    @Test
    fun `ProbeReportFormatter includes DNSSEC algorithm posture summary when present`() {
        val result = LocalProbeResult(
            serviceName = "CIRA .ca",
            probeType = LocalProbeType.DNS_DNSSEC,
            targetUrl = "https://cira.ca/",
            targetHost = "cira.ca",
            localStatus = ServiceStatus.OPERATIONAL,
            comparisonVerdict = ComparisonVerdict.LOCAL_ONLY,
            dohDnssecAd = true,
            dohAnswerSummary = "NOERROR • AD=1 (DNSSEC)",
            dnssecAlgorithms = listOf(
                DnssecAlgorithmEntry(
                    algorithm = 14,
                    mnemonic = "ECDSAP384SHA384",
                    posture = DnssecPosture.CNSA_INTERIM_COMPLIANT,
                    rrTypes = listOf("DNSKEY")
                )
            ),
            dnssecPosture = DnssecPosture.CNSA_INTERIM_COMPLIANT
        )
        val report = ProbeReportFormatter.formatTextReport(listOf(result), isFrench = false)
        assertNotNull(report)
        assertTrue(report.contains("DNSSEC Algorithms: Alg 14 ECDSAP384SHA384 (P-384 Interim)"))
    }
}
