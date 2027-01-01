package ca.eyeeh.app.data.remote

import ca.eyeeh.app.BuildConfig
import ca.eyeeh.app.data.model.UserPreferences
import ca.eyeeh.app.util.SafeUriOpener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import okhttp3.TlsVersion
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class HttpStatusException(
    val code: Int,
    val url: String
) : IOException("HTTP $code for $url")

data class RawFetchResult(
    val body: String?,
    val etag: String?,
    val notModified: Boolean = false,
    val httpCode: Int = 200
)

class EyeEhApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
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
    suspend fun fetchEndpoint(
        baseUrl: String,
        path: String,
        cachedEtag: String? = null
    ): Result<RawFetchResult> = withContext(Dispatchers.IO) {
        val cleanBase = SafeUriOpener.normalizeValidBaseUrl(baseUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("Base URL must be a valid https:// origin"))
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        fetchAbsoluteUrl("$cleanBase$cleanPath", cachedEtag)
    }

    /**
     * Fetches a static Pages JSON asset from `https://eyeeh.ca/assets/data/...`, automatically
     * falling back to the official public GitHub repository mirror if Cloudflare WAF or network
     * edge rules reject mobile or non-Canadian client requests.
     */
    suspend fun fetchPagesAsset(
        assetPath: String,
        cachedEtag: String? = null
    ): Result<RawFetchResult> = withContext(Dispatchers.IO) {
        val cleanPath = if (assetPath.startsWith("/")) assetPath else "/$assetPath"
        val primary = fetchAbsoluteUrl("${UserPreferences.WEB_BASE_URL}$cleanPath", cachedEtag)
        if (primary.isSuccess) {
            return@withContext primary
        }
        fetchAbsoluteUrl("${UserPreferences.GITHUB_STATIC_FALLBACK_BASE}$cleanPath", cachedEtag)
    }

    private fun fetchAbsoluteUrl(
        fullUrl: String,
        cachedEtag: String?
    ): Result<RawFetchResult> = runCatching {
        val requestBuilder = Request.Builder()
            .url(fullUrl)
            .header("Accept", "application/json, application/xml, text/plain, */*")
            .header("User-Agent", userAgent())

        if (!cachedEtag.isNullOrBlank()) {
            requestBuilder.header("If-None-Match", cachedEtag)
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            when {
                response.code == 304 -> RawFetchResult(
                    body = null,
                    etag = cachedEtag,
                    notModified = true,
                    httpCode = 304
                )
                response.isSuccessful -> RawFetchResult(
                    body = readBodyBounded(response.body, MAX_FEED_BODY_BYTES),
                    etag = response.header("ETag"),
                    notModified = false,
                    httpCode = response.code
                )
                else -> throw HttpStatusException(response.code, fullUrl)
            }
        }
    }

    companion object {
        const val MAX_FEED_BODY_BYTES = 5L * 1024L * 1024L // 5 MiB safety cap

        const val PATH_STATUS = "/v1/status.json"
        const val PATH_CATALOG = "/v1/catalog.json"
        const val PATH_INCIDENTS = "/v1/incidents.json"
        const val PATH_BREACHES = "/v1/breaches.json"
        const val PATH_NETWORK_CA = "/v1/network-ca.json"
        const val PATH_HISTORY_24H = "/v1/history-24h.json"
        const val PATH_HISTORY_90D = "/v1/history-90d.json"

        // Static Cloudflare Pages datasets
        const val ASSET_SECTORS = "/assets/data/sectors.json"
        const val ASSET_REGIONS_CA = "/assets/data/regions-ca.json"
        const val ASSET_ATLAS = "/assets/data/atlas.json"
        const val ASSET_ENTITIES = "/assets/data/entities-index.json"
        const val ASSET_LITIGATION = "/assets/data/litigation-feed.json"
        const val ASSET_KNOWLEDGEBASE = "/assets/data/knowledgebase.json"
        const val ASSET_CATALOG_FALLBACK = "/assets/data/catalog-fallback.json"

        fun userAgent(): String = "EyeEh-Android/${BuildConfig.VERSION_NAME} (+https://eyeeh.ca)"

        fun knowledgeDomainAsset(slug: String): String = "/assets/data/kb-$slug.json"

        fun statusBadgeUrl(baseUrl: String, slug: String): String = "${baseUrl.trimEnd('/')}/badges/$slug.svg"

        fun readBodyBounded(body: ResponseBody?, maxBytes: Long): String {
            if (body == null) return ""
            val contentLength = body.contentLength()
            if (contentLength > maxBytes) {
                throw IOException("Response body exceeds ${maxBytes}B safety cap ($contentLength bytes)")
            }
            body.byteStream().use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw IOException("Response body exceeded ${maxBytes}B safety cap")
                    }
                    out.write(buf, 0, read)
                }
                return out.toString(StandardCharsets.UTF_8.name())
            }
        }
    }
}
