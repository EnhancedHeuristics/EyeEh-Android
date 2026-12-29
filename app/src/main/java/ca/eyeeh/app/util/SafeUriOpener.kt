package ca.eyeeh.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI

/**
 * Validates outbound URLs strictly to HTTPS before launching external Android Intents
 * or persisting user-configured BYOS data-plane origins.
 */
object SafeUriOpener {

    /**
     * Parses and validates an untrusted external URL string, permitting strictly `https://`
     * with a valid non-empty host and no embedded credentials.
     */
    fun parseSafeHttpsUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 2048) return null
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return null
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!parsed.scheme.equals("https", ignoreCase = true)) return null
        val host = parsed.host?.trim().orEmpty()
        if (host.isEmpty() || !parsed.userInfo.isNullOrEmpty()) return null
        return parsed.toASCIIString()
    }

    /**
     * Validates a user-configured BYOS base URL (must be https:// with a valid host and no query/fragment).
     */
    fun normalizeValidBaseUrl(raw: String?): String? {
        val safe = parseSafeHttpsUrl(raw) ?: return null
        val parsed = runCatching { URI(safe) }.getOrNull() ?: return null
        if (!parsed.rawQuery.isNullOrEmpty() || !parsed.rawFragment.isNullOrEmpty()) return null
        return safe.trimEnd('/')
    }

    /**
     * Opens a validated `https://` URL in an external browser activity, preventing
     * arbitrary scheme injection (`intent:`, `javascript:`, `file:`, `tel:`) and
     * ensuring the intent cannot loop back into EyeEh's own MainActivity.
     */
    fun openExternalHttpsUrl(context: Context, rawUrl: String?): Boolean {
        val safeUrl = parseSafeHttpsUrl(rawUrl) ?: return false
        val uri = Uri.parse(safeUrl)
        val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            val pm = context.packageManager
            val resolved = pm.resolveActivity(baseIntent, 0)
            if (resolved != null && resolved.activityInfo?.packageName == context.packageName) {
                // Avoid self-loop if Android resolves eyeeh.ca back to this app; pick an external browser.
                val browserProbe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org")).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
                val browserPkg = pm.resolveActivity(browserProbe, 0)?.activityInfo?.packageName
                if (!browserPkg.isNullOrBlank() && browserPkg != context.packageName) {
                    baseIntent.setPackage(browserPkg)
                }
            }
            context.startActivity(baseIntent)
            true
        }.getOrDefault(false)
    }

    /**
     * Opens a validated mailto link for explicit security/support contact actions.
     */
    fun openSupportEmail(context: Context, email: String, subject: String): Boolean {
        if (!email.contains("@") || email.any { it.isWhitespace() || it.isISOControl() }) return false
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
