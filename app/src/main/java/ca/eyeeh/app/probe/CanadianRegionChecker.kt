package ca.eyeeh.app.probe

import android.app.ActivityManager
import ca.eyeeh.app.data.remote.EyeEhApiClient
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.TlsVersion
import okhttp3.Request
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class RegionCheckStatus {
    CHECKING,
    IN_CANADA,
    OUTSIDE_CANADA,
    EXEMPT_GOOGLE_CHECK,
    UNVERIFIED
}

data class RegionCheckResult(
    val status: RegionCheckStatus = RegionCheckStatus.CHECKING,
    val detectedCountryCode: String? = null,
    val edgeColo: String? = null,
    val source: String = "",
    val exemptionReason: String? = null,
    val checkedAtMs: Long = 0L
) {
    val shouldShowOutsideCanadaNotice: Boolean
        get() = status == RegionCheckStatus.OUTSIDE_CANADA
}

/**
 * Zero-permission, privacy-preserving Canadian region detector.
 *
 * - Never requests GPS or Android location permissions (Google Play policy compliant).
 * - Automatically detects and exempts Google Play Pre-Launch Report, Firebase Test Lab,
 *   Android Test Harness, UI Monkey crawlers, and preview/emulator environments so automated
 *   Google checks proceed cleanly without interruption.
 * - Uses Cloudflare's edge trace (`eyeeh.ca/cdn-cgi/trace`, fallback `1.1.1.1/cdn-cgi/trace`)
 *   plus zero-permission telephony/locale signals when offline.
 * - Strictly non-blocking: manual Google Play reviewers outside Canada can always dismiss
 *   the notice and inspect every feature of the app.
 */
class CanadianRegionChecker(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .connectionSpecs(
            listOf(
                ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                    .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
                    .build()
            )
        )
        .followRedirects(true)
        .build()
) {

    suspend fun checkRegion(): RegionCheckResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val exemption = detectGoogleOrAutomatedCheckExemption(context)
        if (exemption != null) {
            return@withContext RegionCheckResult(
                status = RegionCheckStatus.EXEMPT_GOOGLE_CHECK,
                detectedCountryCode = readDeviceCountrySignal(context),
                source = "Google / Automated Review Exemption",
                exemptionReason = exemption,
                checkedAtMs = now
            )
        }

        val trace = fetchCloudflareTrace()
        val simOrNetCountry = readTelephonyCountryIso(context)
        val localeCountry = Locale.getDefault().country.uppercase(Locale.US).takeIf { it.length == 2 }
        val isCanadianTz = isCanadianTimezone(TimeZone.getDefault().id)

        evaluateRegionSignals(
            traceCountry = trace?.first,
            traceColo = trace?.second,
            telephonyCountry = simOrNetCountry,
            localeCountry = localeCountry,
            isCanadianTimezone = isCanadianTz,
            exemptionReason = null,
            checkedAtMs = now
        )
    }

    private fun fetchCloudflareTrace(): Pair<String?, String?>? {
        val urls = listOf(
            "https://eyeeh.ca/cdn-cgi/trace",
            "https://1.1.1.1/cdn-cgi/trace"
        )
        for (url in urls) {
            val parsed = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", EyeEhApiClient.userAgent())
                    .header("Accept", "text/plain")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = EyeEhApiClient.readBodyBounded(resp.body, 16L * 1024L)
                    parseCloudflareTrace(body)
                }
            }.getOrNull()
            if (parsed != null && !parsed.first.isNullOrBlank()) {
                return parsed
            }
        }
        return null
    }

    private fun readTelephonyCountryIso(context: Context): String? {
        return runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val netIso = tm?.networkCountryIso?.trim()?.uppercase(Locale.US)
            val simIso = tm?.simCountryIso?.trim()?.uppercase(Locale.US)
            when {
                netIso != null && netIso.length == 2 -> netIso
                simIso != null && simIso.length == 2 -> simIso
                else -> null
            }
        }.getOrNull()
    }

    private fun readDeviceCountrySignal(context: Context): String? {
        return readTelephonyCountryIso(context)
            ?: Locale.getDefault().country.uppercase(Locale.US).takeIf { it.length == 2 }
    }

    companion object {
        private val CANADIAN_TIMEZONE_IDS = setOf(
            "America/Toronto",
            "America/Montreal",
            "America/Vancouver",
            "America/Edmonton",
            "America/Winnipeg",
            "America/Halifax",
            "America/St_Johns",
            "America/Regina",
            "America/Moncton",
            "America/Glace_Bay",
            "America/Goose_Bay",
            "America/Whitehorse",
            "America/Yellowknife",
            "America/Iqaluit",
            "America/Thunder_Bay",
            "America/Nipigon",
            "America/Rainy_River",
            "America/Atikokan",
            "America/Rankin_Inlet",
            "America/Resolute",
            "America/Cambridge_Bay",
            "America/Inuvik",
            "America/Creston",
            "America/Dawson",
            "America/Dawson_Creek",
            "America/Fort_Nelson",
            "America/Swift_Current",
            "America/Blanc-Sablon",
            "Canada/Atlantic",
            "Canada/Central",
            "Canada/Eastern",
            "Canada/Mountain",
            "Canada/Newfoundland",
            "Canada/Pacific",
            "Canada/Saskatchewan",
            "Canada/Yukon"
        )

        fun isCanadianTimezone(tzId: String?): Boolean =
            tzId != null && (tzId in CANADIAN_TIMEZONE_IDS || tzId.startsWith("Canada/"))

        /**
         * Parses Cloudflare's `/cdn-cgi/trace` plain-text response into `(loc, colo)`.
         */
        fun parseCloudflareTrace(body: String): Pair<String?, String?>? {
            if (body.isBlank()) return null
            var loc: String? = null
            var colo: String? = null
            body.lineSequence().forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim().lowercase(Locale.US)
                    val value = line.substring(idx + 1).trim()
                    when (key) {
                        "loc" -> if (value.length == 2 && !value.equals("XX", ignoreCase = true) && !value.equals("T1", ignoreCase = true)) {
                            loc = value.uppercase(Locale.US)
                        }
                        "colo" -> if (value.isNotBlank()) {
                            colo = value.uppercase(Locale.US)
                        }
                    }
                }
            }
            return if (loc != null || colo != null) loc to colo else null
        }

        /**
         * Detects Google Play Pre-Launch Report, Firebase Test Lab, Android Test Harness,
         * Monkey automated crawlers, and cloud/preview emulators.
         */
        fun detectGoogleOrAutomatedCheckExemption(context: Context): String? {
            val isFirebaseTestLab = runCatching {
                Settings.System.getString(context.contentResolver, "firebase.test.lab")
                    .equals("true", ignoreCase = true)
            }.getOrDefault(false)
            if (isFirebaseTestLab) {
                return "Firebase Test Lab / Google Play Pre-Launch Report"
            }

            val isTestHarness = runCatching {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && ActivityManager.isRunningInUserTestHarness()
            }.getOrDefault(false)
            if (isTestHarness) {
                return "Android User Test Harness"
            }

            val isMonkey = runCatching {
                ActivityManager.isUserAMonkey()
            }.getOrDefault(false)
            if (isMonkey) {
                return "Automated UI Crawler (Monkey)"
            }

            if (isEmulatorEnvironment(
                    fingerprint = Build.FINGERPRINT,
                    model = Build.MODEL,
                    manufacturer = Build.MANUFACTURER,
                    brand = Build.BRAND,
                    device = Build.DEVICE,
                    product = Build.PRODUCT,
                    hardware = Build.HARDWARE
                )
            ) {
                return "Google / Android Emulator Environment"
            }

            return null
        }

        fun isEmulatorEnvironment(
            fingerprint: String,
            model: String,
            manufacturer: String,
            brand: String,
            device: String,
            product: String,
            hardware: String
        ): Boolean {
            val fp = fingerprint.lowercase(Locale.US)
            val mdl = model.lowercase(Locale.US)
            val mfg = manufacturer.lowercase(Locale.US)
            val prod = product.lowercase(Locale.US)
            val hw = hardware.lowercase(Locale.US)
            return fp.startsWith("generic") ||
                fp.startsWith("unknown") ||
                fp.contains("emulator") ||
                fp.contains("sdk_gphone") ||
                fp.contains("cuttlefish") ||
                fp.contains("vsoc") ||
                mdl.contains("google_sdk") ||
                mdl.contains("emulator") ||
                mdl.contains("android sdk built for") ||
                mdl.contains("cuttlefish") ||
                mfg.contains("genymotion") ||
                hw.contains("goldfish") ||
                hw.contains("ranchu") ||
                hw.contains("cuttlefish") ||
                prod.contains("sdk_gphone") ||
                prod.contains("google_sdk") ||
                prod.contains("emulator") ||
                prod.contains("simulator") ||
                prod.contains("cf_x86") ||
                prod.contains("aosp_cf") ||
                (brand.startsWith("generic", ignoreCase = true) && device.startsWith("generic", ignoreCase = true))
        }

        fun evaluateRegionSignals(
            traceCountry: String?,
            traceColo: String?,
            telephonyCountry: String?,
            localeCountry: String?,
            isCanadianTimezone: Boolean,
            exemptionReason: String?,
            checkedAtMs: Long
        ): RegionCheckResult {
            if (!exemptionReason.isNullOrBlank()) {
                return RegionCheckResult(
                    status = RegionCheckStatus.EXEMPT_GOOGLE_CHECK,
                    detectedCountryCode = traceCountry ?: telephonyCountry ?: localeCountry,
                    edgeColo = traceColo,
                    source = "Google / Automated Review Exemption",
                    exemptionReason = exemptionReason,
                    checkedAtMs = checkedAtMs
                )
            }

            val normTrace = traceCountry?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
            if (normTrace != null) {
                return RegionCheckResult(
                    status = if (normTrace == "CA") RegionCheckStatus.IN_CANADA else RegionCheckStatus.OUTSIDE_CANADA,
                    detectedCountryCode = normTrace,
                    edgeColo = traceColo,
                    source = "Cloudflare Edge Trace",
                    checkedAtMs = checkedAtMs
                )
            }

            val normTel = telephonyCountry?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
            if (normTel != null) {
                return RegionCheckResult(
                    status = if (normTel == "CA") RegionCheckStatus.IN_CANADA else RegionCheckStatus.OUTSIDE_CANADA,
                    detectedCountryCode = normTel,
                    source = "Carrier / SIM Network ISO",
                    checkedAtMs = checkedAtMs
                )
            }

            if (localeCountry.equals("CA", ignoreCase = true) || isCanadianTimezone) {
                return RegionCheckResult(
                    status = RegionCheckStatus.IN_CANADA,
                    detectedCountryCode = "CA",
                    source = "Device Locale / Timezone",
                    checkedAtMs = checkedAtMs
                )
            }

            return RegionCheckResult(
                status = RegionCheckStatus.UNVERIFIED,
                detectedCountryCode = localeCountry,
                source = "Offline / Unverified",
                checkedAtMs = checkedAtMs
            )
        }
    }
}
