package ca.eyeeh.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ca.eyeeh.app.data.model.ComparisonVerdict
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.data.remote.EyeEhApiClient
import ca.eyeeh.app.data.remote.EyeEhJsonParser
import ca.eyeeh.app.probe.LocalProbeEngine
import ca.eyeeh.app.probe.NetworkTransportMonitor
import ca.eyeeh.app.util.SafeUriOpener
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityAndFallbackUnitTest {

    @Test
    fun `SafeUriOpener accepts valid https URLs and rejects unsafe schemes`() {
        assertEquals(
            "https://eyeeh.ca/privacy/",
            SafeUriOpener.parseSafeHttpsUrl("https://eyeeh.ca/privacy/")
        )
        assertEquals(
            "https://data.eyeeh.ca/v1/status.json",
            SafeUriOpener.parseSafeHttpsUrl("  https://data.eyeeh.ca/v1/status.json  ")
        )

        // Reject cleartext HTTP, intent injection, javascript, file, tel, credentials, and whitespace
        assertNull(SafeUriOpener.parseSafeHttpsUrl("http://eyeeh.ca/"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("javascript:alert(1)"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("intent://scan/#Intent;scheme=zxing;end"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("file:///etc/passwd"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("content://com.android.contacts/data"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("tel:+14373321211"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("https://user:pass@eyeeh.ca/"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl("https://eyeeh.ca/path with spaces"))
        assertNull(SafeUriOpener.parseSafeHttpsUrl(""))
        assertNull(SafeUriOpener.parseSafeHttpsUrl(null))
    }

    @Test
    fun `normalizeValidBaseUrl enforces https origin without query or fragment`() {
        assertEquals(
            "https://data.eyeeh.ca",
            SafeUriOpener.normalizeValidBaseUrl("https://data.eyeeh.ca/")
        )
        assertEquals(
            "https://status.example.ca/eyeeh",
            SafeUriOpener.normalizeValidBaseUrl("https://status.example.ca/eyeeh/")
        )
        assertNull(SafeUriOpener.normalizeValidBaseUrl("http://data.eyeeh.ca"))
        assertNull(SafeUriOpener.normalizeValidBaseUrl("https://data.eyeeh.ca/?q=1"))
        assertNull(SafeUriOpener.normalizeValidBaseUrl("https://data.eyeeh.ca/#frag"))
        assertNull(SafeUriOpener.normalizeValidBaseUrl("not a url"))
    }

    @Test
    fun `ComparisonVerdict evaluates local vs backend matrix accurately`() {
        assertEquals(
            ComparisonVerdict.BOTH_HEALTHY,
            ComparisonVerdict.evaluate(ServiceStatus.OPERATIONAL, ServiceStatus.OPERATIONAL)
        )
        assertEquals(
            ComparisonVerdict.LOCAL_ISSUE,
            ComparisonVerdict.evaluate(ServiceStatus.MAJOR_OUTAGE, ServiceStatus.OPERATIONAL)
        )
        assertEquals(
            ComparisonVerdict.WIDESPREAD_OUTAGE,
            ComparisonVerdict.evaluate(ServiceStatus.MAJOR_OUTAGE, ServiceStatus.MAJOR_OUTAGE)
        )
        assertEquals(
            ComparisonVerdict.EDGE_VARIANCE,
            ComparisonVerdict.evaluate(ServiceStatus.OPERATIONAL, ServiceStatus.DEGRADED)
        )
        assertEquals(
            ComparisonVerdict.LOCAL_ONLY,
            ComparisonVerdict.evaluate(ServiceStatus.OPERATIONAL, null)
        )
    }

    @Test
    fun `bundled bootstrap JSON snapshots parse cleanly for regional preview fallback`() {
        val bootstrapDir = listOf(
            File("src/main/assets/bootstrap"),
            File("app/src/main/assets/bootstrap")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Expected bundled bootstrap assets directory", bootstrapDir)

        val statusRaw = File(bootstrapDir!!, "status.json").readText(Charsets.UTF_8)
        val catalogRaw = File(bootstrapDir, "catalog.json").readText(Charsets.UTF_8)
        val networkRaw = File(bootstrapDir, "network-ca.json").readText(Charsets.UTF_8)
        val incidentsRaw = File(bootstrapDir, "incidents.json").readText(Charsets.UTF_8)
        val breachesRaw = File(bootstrapDir, "breaches.json").readText(Charsets.UTF_8)

        val catalogMap = EyeEhJsonParser.parseCatalog(catalogRaw)
        assertTrue("Expected >= 30 catalog services", catalogMap.size >= 30)

        val snapshot = EyeEhJsonParser.parseStatusSnapshot(
            statusJson = statusRaw,
            catalogMap = catalogMap,
            history24h = emptyMap(),
            history90d = emptyMap(),
            fetchedAtEpochMs = 0L,
            isFromCache = true,
            isRegionalPreview = true
        )
        assertTrue("Expected >= 30 status services", snapshot.services.size >= 30)
        assertTrue("Expected regional preview flag", snapshot.isRegionalPreview)

        val network = EyeEhJsonParser.parseNetworkCa(
            rawJson = networkRaw,
            fetchedAtEpochMs = 0L,
            isFromCache = true,
            isRegionalPreview = true
        )
        assertTrue("Expected >= 25 Canadian ASNs", network.asns.size >= 25)
        assertTrue("Expected Canadian IXPs", network.ixps.isNotEmpty())
        assertTrue("Expected regional preview flag on network", network.isRegionalPreview)

        // Ensure incidents and breaches parse without throwing
        EyeEhJsonParser.parseIncidents(incidentsRaw)
        val breaches = EyeEhJsonParser.parseBreaches(breachesRaw)
        assertTrue("Expected breach advisories in bootstrap snapshot", breaches.isNotEmpty())
    }

    @Test
    fun `LocalProbeEngine validates and encodes DoH query parameters and normalizes probe URLs`() {
        val valid = LocalProbeEngine.buildDoHQueryUrls("eyeeh.ca", "A")
        assertNotNull(valid)
        assertEquals(
            "https://cloudflare-dns.com/dns-query?name=eyeeh.ca&type=A&do=true",
            valid!![0]
        )
        assertEquals(
            "https://dns.google/resolve?name=eyeeh.ca&type=A&do=1",
            valid[1]
        )

        // Reject query/path injection attempts
        assertNull(LocalProbeEngine.buildDoHQueryUrls("eyeeh.ca&cd=1", "A"))
        assertNull(LocalProbeEngine.buildDoHQueryUrls("eyeeh.ca/path", "A"))
        assertNull(LocalProbeEngine.buildDoHQueryUrls("eyeeh.ca?foo=bar", "A"))
        assertNull(LocalProbeEngine.buildDoHQueryUrls("eyeeh.ca", "A&cd=1"))
        assertNull(LocalProbeEngine.buildDoHQueryUrls("", "A"))

        // Normalize mixed-case schemes, custom ports with paths, and reject unsafe/credentialed/malformed inputs
        assertEquals("https://eyeeh.ca/health", LocalProbeEngine.normalizeProbeUrl("Http://eyeeh.ca/health", 443))
        assertEquals("https://eyeeh.ca:8443/health", LocalProbeEngine.normalizeProbeUrl("eyeeh.ca/health", 8443))
        assertEquals("https://eyeeh.ca:9443/health", LocalProbeEngine.normalizeProbeUrl("eyeeh.ca:9443/health", 8443))
        assertEquals("https://[::1]:8443", LocalProbeEngine.normalizeProbeUrl("[::1]:8443", 443))
        assertEquals("https://invalid.invalid/", LocalProbeEngine.normalizeProbeUrl("javascript:alert(1)", 443))
        assertEquals("https://invalid.invalid/", LocalProbeEngine.normalizeProbeUrl("file:///etc/passwd", 443))
        assertEquals("https://invalid.invalid/", LocalProbeEngine.normalizeProbeUrl("https://user:pass@eyeeh.ca/", 443))
        assertEquals("https://invalid.invalid/", LocalProbeEngine.normalizeProbeUrl("https://eyeeh.ca/path with spaces", 443))
        assertEquals("https://invalid.invalid/", LocalProbeEngine.normalizeProbeUrl("https://", 443))
        assertEquals("https://invalid.invalid/", LocalProbeEngine.normalizeProbeUrl("", 443))
        assertNull(LocalProbeEngine.validateProbeUrl("javascript:alert(1)", 443))
        assertNull(LocalProbeEngine.validateProbeUrl("https://user:pass@eyeeh.ca/", 443))
        assertEquals("https://eyeeh.ca/health", LocalProbeEngine.validateProbeUrl("eyeeh.ca/health", 443))
    }

    @Test
    fun `LocalProbeEngine runProbe fails fast on invalid target without issuing network calls`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = LocalProbeEngine(NetworkTransportMonitor(context))
        val res = engine.runProbe(
            serviceName = "Bad Target",
            probeType = LocalProbeType.FULL_SUITE,
            rawTarget = "javascript:alert(1)"
        )
        assertEquals(ServiceStatus.MAJOR_OUTAGE, res.localStatus)
        assertEquals("Invalid target URL or hostname", res.errorMessage)
        assertNull(res.dnsMs)
        assertNull(res.tcpMs)
        assertNull(res.httpStatusCode)
    }

    @Test
    fun `EyeEhApiClient rejects non-HTTPS or credentialed base URLs`() = runBlocking {
        val client = EyeEhApiClient()
        assertTrue(client.fetchEndpoint("http://data.eyeeh.ca", "/v1/status.json").isFailure)
        assertTrue(client.fetchEndpoint("https://user:pass@data.eyeeh.ca", "/v1/status.json").isFailure)
        assertTrue(client.fetchEndpoint("https://data.eyeeh.ca/?q=1", "/v1/status.json").isFailure)
    }
}
