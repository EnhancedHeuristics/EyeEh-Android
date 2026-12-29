package ca.eyeeh.app

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import ca.eyeeh.app.probe.CanadianRegionChecker
import ca.eyeeh.app.probe.RegionCheckStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CanadianRegionCheckerTest {

    @Test
    fun `parses Cloudflare edge trace loc and colo cleanly`() {
        val sample = """
            fl=114f12
            h=eyeeh.ca
            ip=198.51.100.42
            ts=1735300000.123
            visit_scheme=https
            colo=YYZ
            loc=CA
            tls=TLSv1.3
        """.trimIndent()

        val parsed = CanadianRegionChecker.parseCloudflareTrace(sample)
        assertNotNull(parsed)
        assertEquals("CA", parsed?.first)
        assertEquals("YYZ", parsed?.second)
    }

    @Test
    fun `exempts Google Play Pre-Launch Report and Firebase Test Lab automatically`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.System.putString(context.contentResolver, "firebase.test.lab", "true")

        val reason = CanadianRegionChecker.detectGoogleOrAutomatedCheckExemption(context)
        assertNotNull(reason)
        assertTrue(reason!!.contains("Firebase Test Lab", ignoreCase = true))

        val evaluated = CanadianRegionChecker.evaluateRegionSignals(
            traceCountry = "US",
            traceColo = "IAD",
            telephonyCountry = "US",
            localeCountry = "US",
            isCanadianTimezone = false,
            exemptionReason = reason,
            checkedAtMs = 1700000000000L
        )
        assertEquals(RegionCheckStatus.EXEMPT_GOOGLE_CHECK, evaluated.status)
        assertFalse(evaluated.shouldShowOutsideCanadaNotice)
    }

    @Test
    fun `detects Google Android emulator and Cuttlefish environments as exempt`() {
        assertTrue(
            CanadianRegionChecker.isEmulatorEnvironment(
                fingerprint = "google/sdk_gphone64_x86_64/emu64xa:14/UE1A/123:userdebug/dev-keys",
                model = "sdk_gphone64_x86_64",
                manufacturer = "Google",
                brand = "google",
                device = "emu64xa",
                product = "sdk_gphone64_x86_64",
                hardware = "ranchu"
            )
        )
        assertFalse(
            CanadianRegionChecker.isEmulatorEnvironment(
                fingerprint = "google/panther/panther:14/AP2A/123:user/release-keys",
                model = "Pixel 7",
                manufacturer = "Google",
                brand = "google",
                device = "panther",
                product = "panther",
                hardware = "panther"
            )
        )
    }

    @Test
    fun `evaluates Canadian edge, non-Canadian edge, and offline fallbacks accurately`() {
        val inCanada = CanadianRegionChecker.evaluateRegionSignals(
            traceCountry = "CA",
            traceColo = "YUL",
            telephonyCountry = "CA",
            localeCountry = "CA",
            isCanadianTimezone = true,
            exemptionReason = null,
            checkedAtMs = 1700000000000L
        )
        assertEquals(RegionCheckStatus.IN_CANADA, inCanada.status)
        assertFalse(inCanada.shouldShowOutsideCanadaNotice)

        val outsideCanada = CanadianRegionChecker.evaluateRegionSignals(
            traceCountry = "US",
            traceColo = "SJC",
            telephonyCountry = "US",
            localeCountry = "US",
            isCanadianTimezone = false,
            exemptionReason = null,
            checkedAtMs = 1700000000000L
        )
        assertEquals(RegionCheckStatus.OUTSIDE_CANADA, outsideCanada.status)
        assertTrue(outsideCanada.shouldShowOutsideCanadaNotice)

        val offlineCanadian = CanadianRegionChecker.evaluateRegionSignals(
            traceCountry = null,
            traceColo = null,
            telephonyCountry = null,
            localeCountry = "CA",
            isCanadianTimezone = true,
            exemptionReason = null,
            checkedAtMs = 1700000000000L
        )
        assertEquals(RegionCheckStatus.IN_CANADA, offlineCanadian.status)

        val offlineUnknown = CanadianRegionChecker.evaluateRegionSignals(
            traceCountry = null,
            traceColo = null,
            telephonyCountry = null,
            localeCountry = "DE",
            isCanadianTimezone = false,
            exemptionReason = null,
            checkedAtMs = 1700000000000L
        )
        assertEquals(RegionCheckStatus.UNVERIFIED, offlineUnknown.status)
        assertFalse(offlineUnknown.shouldShowOutsideCanadaNotice)
    }
}
