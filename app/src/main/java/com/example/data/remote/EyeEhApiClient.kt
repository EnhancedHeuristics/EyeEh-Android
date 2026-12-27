package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class RawFetchResult(
    val body: String?,
    val etag: String?,
    val notModified: Boolean = false,
    val httpCode: Int = 200
)

class EyeEhApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun fetchEndpoint(
        baseUrl: String,
        path: String,
        cachedEtag: String? = null
    ): Result<RawFetchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseUrl.trimEnd('/')
            val cleanPath = if (path.startsWith("/")) path else "/$path"
            val requestBuilder = Request.Builder()
                .url("$cleanBase$cleanPath")
                .header("Accept", "application/json")
                .header("User-Agent", "EyeEh-Android/1.0 (+https://eyeeh.ca)")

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
                        body = response.body?.string() ?: "",
                        etag = response.header("ETag"),
                        notModified = false,
                        httpCode = response.code
                    )
                    else -> throw IOException("HTTP ${response.code} for $cleanPath")
                }
            }
        }
    }

    companion object {
        const val PATH_STATUS = "/v1/status.json"
        const val PATH_CATALOG = "/v1/catalog.json"
        const val PATH_INCIDENTS = "/v1/incidents.json"
        const val PATH_BREACHES = "/v1/breaches.json"
        const val PATH_NETWORK_CA = "/v1/network-ca.json"
        const val PATH_HISTORY_24H = "/v1/history-24h.json"
        const val PATH_HISTORY_90D = "/v1/history-90d.json"
    }
}
