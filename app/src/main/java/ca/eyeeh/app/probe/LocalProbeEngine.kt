package ca.eyeeh.app.probe

import ca.eyeeh.app.BuildConfig
import ca.eyeeh.app.data.model.ComparisonVerdict
import ca.eyeeh.app.data.model.DnssecAlgorithmEntry
import ca.eyeeh.app.data.model.DnssecPosture
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.data.model.MonitoredService
import ca.eyeeh.app.data.model.ServiceStatus
import ca.eyeeh.app.data.remote.EyeEhApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionSpec
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.TlsVersion
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class ProbeProgressStep(
    val phaseLabel: String,
    val fraction: Float
)

data class CaDnssecLocalCheck(
    val domain: String,
    val systemDnsOk: Boolean,
    val systemDnsMs: Long,
    val dohAdFlag: Boolean?,
    val rcode: Int?,
    val answerSummary: String,
    val error: String? = null,
    val dnssecAlgorithms: List<DnssecAlgorithmEntry> = emptyList(),
    val dnssecPosture: DnssecPosture? = null
)

class LocalProbeEngine(
    private val transportMonitor: NetworkTransportMonitor
) {
    private val baseHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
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

    suspend fun probeService(
        service: MonitoredService,
        probeType: LocalProbeType = LocalProbeType.FULL_SUITE,
        onProgress: ((ProbeProgressStep) -> Unit)? = null
    ): LocalProbeResult {
        val url = when {
            probeType == LocalProbeType.OIDC && !service.oidcDiscoveryUrl.isNullOrBlank() -> service.oidcDiscoveryUrl
            !service.probeTargetUrl.isNullOrBlank() -> service.probeTargetUrl
            !service.oidcDiscoveryUrl.isNullOrBlank() -> service.oidcDiscoveryUrl
            !service.probeHost.isNullOrBlank() -> "https://${service.probeHost}/"
            !service.vendorStatusUrl.isNullOrBlank() -> service.vendorStatusUrl
            else -> "https://eyeeh.ca/"
        }
        val host = extractHost(url) ?: service.probeHost ?: "eyeeh.ca"
        return runProbe(
            serviceId = service.id,
            serviceName = service.nameEn,
            probeType = probeType,
            rawTarget = url,
            port = extractPort(url),
            backendStatus = service.status,
            onProgress = onProgress
        )
    }

    suspend fun runProbe(
        serviceId: String? = null,
        serviceName: String,
        probeType: LocalProbeType,
        rawTarget: String,
        port: Int = 443,
        backendStatus: ServiceStatus? = null,
        onProgress: ((ProbeProgressStep) -> Unit)? = null
    ): LocalProbeResult = withContext(Dispatchers.IO) {
        val transport = transportMonitor.currentTransport().label
        val validatedUrl = validateProbeUrl(rawTarget, port)
        val normalizedUrl = validatedUrl ?: "https://invalid.invalid/"
        val host = extractHost(normalizedUrl) ?: rawTarget.trim()
        val effectivePort = if (port in 1..65535) port else extractPort(normalizedUrl)

        if (validatedUrl == null) {
            onProgress?.invoke(ProbeProgressStep("Complete", 1f))
            return@withContext LocalProbeResult(
                serviceId = serviceId,
                serviceName = serviceName.ifBlank { rawTarget.trim().ifBlank { "Invalid Target" } },
                probeType = probeType,
                targetUrl = normalizedUrl,
                targetHost = rawTarget.trim(),
                port = effectivePort,
                timestampMs = System.currentTimeMillis(),
                transportType = transport,
                dnsMs = null,
                tcpMs = null,
                tlsMs = null,
                ttfbMs = null,
                totalMs = null,
                httpStatusCode = null,
                tlsVersion = null,
                resolvedIps = emptyList(),
                systemDnsSuccess = false,
                dohDnssecAd = null,
                dohAnswerSummary = null,
                oidcValid = null,
                oidcIssuer = null,
                tcpSamplesMs = emptyList(),
                localStatus = ServiceStatus.MAJOR_OUTAGE,
                backendStatus = backendStatus,
                comparisonVerdict = ComparisonVerdict.evaluate(ServiceStatus.MAJOR_OUTAGE, backendStatus),
                errorMessage = "Invalid target URL or hostname"
            )
        }

        var dnsMs: Long? = null
        var resolvedIps: List<String> = emptyList()
        var systemDnsSuccess = false
        var dohAd: Boolean? = null
        var dohSummary: String? = null
        var dohAlgorithms: List<DnssecAlgorithmEntry>? = null
        var dohPosture: DnssecPosture? = null
        var tcpSamples: List<Long> = emptyList()
        var tcpMs: Long? = null
        var tlsMs: Long? = null
        var ttfbMs: Long? = null
        var totalMs: Long? = null
        var httpCode: Int? = null
        var tlsVersion: String? = null
        var oidcValid: Boolean? = null
        var oidcIssuer: String? = null
        val errors = mutableListOf<String>()

        // Phase 1: System DNS + DoH DNSSEC
        if (probeType == LocalProbeType.FULL_SUITE || probeType == LocalProbeType.DNS_DNSSEC) {
            onProgress?.invoke(ProbeProgressStep("DNS & DNSSEC", 0.25f))
            val dnsStart = System.nanoTime()
            runCatching {
                InetAddress.getAllByName(host).mapNotNull { it.hostAddress }.distinct()
            }.onSuccess { ips ->
                dnsMs = elapsedMs(dnsStart)
                resolvedIps = ips
                systemDnsSuccess = ips.isNotEmpty()
            }.onFailure { err ->
                dnsMs = elapsedMs(dnsStart)
                errors.add("DNS: ${err.message ?: "Resolution failed"}")
            }

            val doh = queryDoHDnssec(host)
            dohAd = doh.adFlag
            dohSummary = doh.summary
            dohAlgorithms = doh.algorithms.takeIf { it.isNotEmpty() }
            dohPosture = doh.posture
            if (doh.error != null && !systemDnsSuccess) {
                errors.add("DoH: ${doh.error}")
            }
        }

        // Phase 2: Multi-sample TCP reachability & RTT
        if (probeType == LocalProbeType.FULL_SUITE || probeType == LocalProbeType.TCP_LATENCY) {
            onProgress?.invoke(ProbeProgressStep("TCP :$effectivePort", 0.55f))
            val samples = mutableListOf<Long>()
            var lastTcpErr: String? = null
            repeat(3) {
                val start = System.nanoTime()
                runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(host, effectivePort), 5000)
                    }
                    elapsedMs(start)
                }.onSuccess { ms ->
                    samples.add(ms)
                }.onFailure { err ->
                    lastTcpErr = err.message ?: "TCP connect failed"
                }
            }
            tcpSamples = samples
            if (samples.isNotEmpty()) {
                tcpMs = samples.average().toLong()
            } else if (lastTcpErr != null) {
                errors.add("TCP:$effectivePort: $lastTcpErr")
            }
        }

        // Phase 3: Direct HTTPS / API / OIDC probe with EventListener phase timing
        if (probeType == LocalProbeType.FULL_SUITE ||
            probeType == LocalProbeType.HTTPS_API ||
            probeType == LocalProbeType.OIDC
        ) {
            onProgress?.invoke(
                ProbeProgressStep(
                    if (probeType == LocalProbeType.OIDC) "OIDC Discovery" else "HTTPS / TLS",
                    0.85f
                )
            )
            val listener = TimingEventListener()
            val timedClient = baseHttpClient.newBuilder()
                .eventListener(listener)
                .build()

            val targetForHttp = if (probeType == LocalProbeType.OIDC &&
                !normalizedUrl.contains(".well-known/openid-configuration")
            ) {
                normalizedUrl.trimEnd('/') + "/.well-known/openid-configuration"
            } else {
                normalizedUrl
            }

            val req = Request.Builder()
                .url(targetForHttp)
                .header("User-Agent", "EyeEh-Android-Probe/${BuildConfig.VERSION_NAME} (+https://eyeeh.ca)")
                .header("Accept", "application/json, text/plain, */*")
                .build()

            val overallStart = System.nanoTime()
            runCatching {
                timedClient.newCall(req).execute().use { resp ->
                    httpCode = resp.code
                    val bodySnippet = runCatching {
                        EyeEhApiClient.readBodyBounded(resp.body, 64L * 1024L).take(16384)
                    }.getOrDefault("")
                    totalMs = elapsedMs(overallStart)
                    if (dnsMs == null && listener.dnsMs != null) {
                        dnsMs = listener.dnsMs
                        systemDnsSuccess = true
                    }
                    if (tcpMs == null && listener.tcpMs != null) {
                        tcpMs = listener.tcpMs
                    }
                    tlsMs = listener.tlsMs
                    ttfbMs = listener.ttfbMs ?: totalMs
                    tlsVersion = listener.tlsVersion
                    if (resolvedIps.isEmpty() && listener.resolvedIps.isNotEmpty()) {
                        resolvedIps = listener.resolvedIps
                        systemDnsSuccess = true
                    }

                    if (probeType == LocalProbeType.OIDC || targetForHttp.contains("openid-configuration")) {
                        runCatching {
                            val json = JSONObject(bodySnippet)
                            val issuer = json.optString("issuer").takeIf { it.isNotBlank() }
                            val jwks = json.optString("jwks_uri").takeIf { it.isNotBlank() }
                            val authEp = json.optString("authorization_endpoint").takeIf { it.isNotBlank() }
                            oidcIssuer = issuer
                            oidcValid = issuer != null && (jwks != null || authEp != null)
                        }.onFailure {
                            oidcValid = false
                        }
                    }
                }
            }.onFailure { err ->
                totalMs = elapsedMs(overallStart)
                errors.add("HTTPS: ${err.message ?: err.javaClass.simpleName}")
            }
        }

        onProgress?.invoke(ProbeProgressStep("Complete", 1f))

        val localStatus = evaluateLocalStatus(
            probeType = probeType,
            systemDnsSuccess = systemDnsSuccess,
            dohSuccess = dohAd != null || (dohSummary != null && !dohSummary.contains("unavailable", ignoreCase = true)),
            tcpSamples = tcpSamples,
            httpCode = httpCode,
            oidcValid = oidcValid,
            totalMs = totalMs ?: tcpMs ?: dnsMs,
            hasError = errors.isNotEmpty()
        )
        val verdict = ComparisonVerdict.evaluate(localStatus, backendStatus)

        LocalProbeResult(
            serviceId = serviceId,
            serviceName = serviceName.ifBlank { host },
            probeType = probeType,
            targetUrl = normalizedUrl,
            targetHost = host,
            port = effectivePort,
            timestampMs = System.currentTimeMillis(),
            transportType = transport,
            dnsMs = dnsMs,
            tcpMs = tcpMs,
            tlsMs = tlsMs,
            ttfbMs = ttfbMs,
            totalMs = totalMs ?: tcpMs ?: dnsMs,
            httpStatusCode = httpCode,
            tlsVersion = tlsVersion,
            resolvedIps = resolvedIps,
            systemDnsSuccess = systemDnsSuccess,
            dohDnssecAd = dohAd,
            dohAnswerSummary = dohSummary,
            oidcValid = oidcValid,
            oidcIssuer = oidcIssuer,
            tcpSamplesMs = tcpSamples,
            localStatus = localStatus,
            backendStatus = backendStatus,
            comparisonVerdict = verdict,
            errorMessage = errors.joinToString(" • ").takeIf { it.isNotBlank() },
            dnssecAlgorithms = dohAlgorithms,
            dnssecPosture = dohPosture
        )
    }

    suspend fun runCaDnssecLocalChecks(): List<CaDnssecLocalCheck> = withContext(Dispatchers.IO) {
        val domains = listOf("ca", "eyeeh.ca", "cira.ca", "canada.ca")
        domains.map { domain ->
            val start = System.nanoTime()
            val sysOk = if (domain == "ca") {
                true
            } else {
                runCatching { InetAddress.getAllByName(domain).isNotEmpty() }.getOrDefault(false)
            }
            val sysMs = elapsedMs(start)
            val recordType = if (domain == "ca") "DNSKEY" else "A"
            val doh = queryDoHDnssec(domain, recordType)
            CaDnssecLocalCheck(
                domain = domain,
                systemDnsOk = sysOk,
                systemDnsMs = sysMs,
                dohAdFlag = doh.adFlag,
                rcode = doh.rcode,
                answerSummary = doh.summary,
                error = doh.error,
                dnssecAlgorithms = doh.algorithms,
                dnssecPosture = doh.posture
            )
        }
    }

    internal data class DoHResponse(
        val adFlag: Boolean?,
        val rcode: Int?,
        val summary: String,
        val error: String? = null,
        val algorithms: List<DnssecAlgorithmEntry> = emptyList(),
        val posture: DnssecPosture? = null
    )

    private fun queryDoHDnssec(host: String, type: String = "A"): DoHResponse {
        val endpoints = buildDoHQueryUrls(host, type)
            ?: return DoHResponse(
                adFlag = null,
                rcode = null,
                summary = "DoH unavailable",
                error = "Invalid host or record type"
            )
        var lastError: String? = null
        for (url in endpoints) {
            val attempt = runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .header("User-Agent", "EyeEh-Android-Probe/${BuildConfig.VERSION_NAME} (+https://eyeeh.ca)")
                    .build()
                baseHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("DoH HTTP ${resp.code}")
                    }
                    parseDoHDnssecJson(EyeEhApiClient.readBodyBounded(resp.body, 64L * 1024L), type)
                }
            }
            if (attempt.isSuccess) return attempt.getOrThrow()
            lastError = attempt.exceptionOrNull()?.message ?: "DoH error"
        }
        return DoHResponse(
            adFlag = null,
            rcode = null,
            summary = "DoH unavailable",
            error = lastError ?: "DoH error"
        )
    }

    private fun evaluateLocalStatus(
        probeType: LocalProbeType,
        systemDnsSuccess: Boolean,
        dohSuccess: Boolean,
        tcpSamples: List<Long>,
        httpCode: Int?,
        oidcValid: Boolean?,
        totalMs: Long?,
        hasError: Boolean
    ): ServiceStatus {
        return when (probeType) {
            LocalProbeType.DNS_DNSSEC -> {
                when {
                    systemDnsSuccess && dohSuccess -> ServiceStatus.OPERATIONAL
                    systemDnsSuccess || dohSuccess -> ServiceStatus.DEGRADED
                    else -> ServiceStatus.MAJOR_OUTAGE
                }
            }
            LocalProbeType.TCP_LATENCY -> {
                when {
                    tcpSamples.isEmpty() -> ServiceStatus.MAJOR_OUTAGE
                    tcpSamples.average() > 1200 -> ServiceStatus.DEGRADED
                    else -> ServiceStatus.OPERATIONAL
                }
            }
            LocalProbeType.OIDC -> {
                when {
                    httpCode == null -> ServiceStatus.MAJOR_OUTAGE
                    httpCode in 500..599 -> ServiceStatus.MAJOR_OUTAGE
                    oidcValid == false -> ServiceStatus.DEGRADED
                    (totalMs ?: 0L) > 2500L -> ServiceStatus.DEGRADED
                    else -> ServiceStatus.OPERATIONAL
                }
            }
            LocalProbeType.HTTPS_API, LocalProbeType.FULL_SUITE -> {
                when {
                    httpCode == null && tcpSamples.isEmpty() -> ServiceStatus.MAJOR_OUTAGE
                    httpCode != null && httpCode >= 500 -> ServiceStatus.MAJOR_OUTAGE
                    httpCode == 429 -> ServiceStatus.DEGRADED
                    httpCode != null && httpCode in 200..499 -> {
                        if ((totalMs ?: 0L) > 2500L) ServiceStatus.DEGRADED else ServiceStatus.OPERATIONAL
                    }
                    hasError -> ServiceStatus.PARTIAL_OUTAGE
                    else -> ServiceStatus.OPERATIONAL
                }
            }
        }
    }

    private fun normalizeUrl(raw: String, port: Int): String = Companion.normalizeProbeUrl(raw, port)

    companion object {
        private val SAFE_DNS_HOST_REGEX = Regex("^[A-Za-z0-9._:\\[\\]-]{1,253}$")
        private val SAFE_DNS_TYPE_REGEX = Regex("^[A-Z]{1,10}$")
        private val WHITESPACE_SPLIT_REGEX = Regex("\\s+")

        internal fun parseDoHDnssecJson(jsonBody: String, type: String = "A"): DoHResponse {
            val json = JSONObject(jsonBody)
            val status = json.optInt("Status", -1)
            val ad = json.optBoolean("AD", false)
            val answers = json.optJSONArray("Answer")
            val records = mutableListOf<String>()
            var hasRrsig = false
            val rrTypesByAlg = sortedMapOf<Int, MutableSet<String>>()

            if (answers != null) {
                for (i in 0 until answers.length()) {
                    val a = answers.optJSONObject(i) ?: continue
                    val recType = a.optInt("type", 0)
                    val data = a.optString("data").trim()
                    when (recType) {
                        48 -> {
                            val tokens = data.split(WHITESPACE_SPLIT_REGEX)
                            val alg = tokens.getOrNull(2)?.toIntOrNull()?.takeIf { it in 0..255 }
                            if (alg != null) {
                                rrTypesByAlg.getOrPut(alg) { sortedSetOf() }.add("DNSKEY")
                            }
                            if (type.equals("DNSKEY", ignoreCase = true) && data.isNotBlank() && records.size < 3) {
                                val flags = tokens.getOrNull(0) ?: "?"
                                records.add("DNSKEY(flags=$flags,alg=${alg ?: "?"})")
                            }
                        }
                        46 -> {
                            hasRrsig = true
                            val tokens = data.split(WHITESPACE_SPLIT_REGEX)
                            val alg = tokens.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..255 }
                            if (alg != null) {
                                rrTypesByAlg.getOrPut(alg) { sortedSetOf() }.add("RRSIG")
                            }
                        }
                        else -> {
                            if (data.isNotBlank() && records.size < 3) {
                                records.add(data)
                            }
                        }
                    }
                }
            }

            val algorithms = rrTypesByAlg.entries.map { (alg, rrTypes) ->
                DnssecAlgorithmEntry(
                    algorithm = alg,
                    mnemonic = DnssecPosture.algorithmMnemonic(alg),
                    posture = DnssecPosture.classifyAlgorithm(alg),
                    rrTypes = rrTypes.toList()
                )
            }
            val posture = if (algorithms.isNotEmpty()) {
                DnssecPosture.classifyAlgorithms(algorithms.map { it.algorithm })
            } else {
                null
            }

            val rcodeLabel = when (status) {
                0 -> "NOERROR"
                2 -> "SERVFAIL"
                3 -> "NXDOMAIN"
                else -> "RCODE=$status"
            }
            val sigLabel = if (ad) "AD=1 (DNSSEC)" else if (hasRrsig) "RRSIG" else "AD=0"
            val algLabel = if (algorithms.isNotEmpty()) {
                algorithms.joinToString(", ") { DnssecPosture.formatAlgorithmSummary(it) }
            } else {
                null
            }
            val answerText = if (records.isNotEmpty()) records.joinToString(", ") else "No $type records"
            val summary = listOfNotNull(rcodeLabel, sigLabel, algLabel, answerText).joinToString(" • ")

            return DoHResponse(
                adFlag = ad,
                rcode = status,
                summary = summary,
                algorithms = algorithms,
                posture = posture
            )
        }

        internal fun buildDoHQueryUrls(host: String, type: String = "A"): List<String>? {
            val cleanHost = host.trim()
            val cleanType = type.trim().uppercase()
            if (cleanHost.isEmpty() || !SAFE_DNS_HOST_REGEX.matches(cleanHost)) return null
            if (!SAFE_DNS_TYPE_REGEX.matches(cleanType)) return null
            val encodedHost = URLEncoder.encode(cleanHost, StandardCharsets.UTF_8.name())
            val encodedType = URLEncoder.encode(cleanType, StandardCharsets.UTF_8.name())
            return listOf(
                "https://cloudflare-dns.com/dns-query?name=$encodedHost&type=$encodedType&do=true",
                "https://dns.google/resolve?name=$encodedHost&type=$encodedType&do=1"
            )
        }

        internal fun validateProbeUrl(raw: String, port: Int): String? {
            val normalized = normalizeProbeUrl(raw, port)
            val parsed = runCatching { URI(normalized) }.getOrNull() ?: return null
            val host = parsed.host?.trim().orEmpty()
            if (host.isEmpty() || host.equals("invalid.invalid", ignoreCase = true)) return null
            if (!parsed.userInfo.isNullOrEmpty()) return null
            return normalized
        }

        internal fun normalizeProbeUrl(raw: String, port: Int): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > 2048 ||
                trimmed.any { it.isISOControl() || it.isWhitespace() }
            ) {
                return "https://invalid.invalid/"
            }
            val candidate = when {
                trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
                trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
                else -> {
                    // Reject explicit non-HTTP(S) schemes (e.g., javascript:, file:, intent:)
                    val schemeEnd = trimmed.indexOf(':')
                    if (schemeEnd > 0) {
                        val afterColon = trimmed.substring(schemeEnd + 1)
                        val maybeScheme = trimmed.substring(0, schemeEnd)
                        val digitCount = afterColon.takeWhile { it.isDigit() }.length
                        val isPortOnly = afterColon.isNotEmpty() && digitCount > 0 &&
                            (afterColon.length == digitCount ||
                                afterColon[digitCount] in charArrayOf('/', '?', '#'))
                        if (!isPortOnly && maybeScheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' } &&
                            !trimmed.startsWith("[")
                        ) {
                            return "https://invalid.invalid/"
                        }
                    }
                    val splitIdx = trimmed.indexOfFirst { it == '/' || it == '?' || it == '#' }
                    val authority = if (splitIdx >= 0) trimmed.substring(0, splitIdx) else trimmed
                    val suffix = if (splitIdx >= 0) trimmed.substring(splitIdx) else ""
                    val hasExplicitPort = if (authority.startsWith("[")) {
                        authority.contains("]:")
                    } else {
                        authority.contains(':')
                    }
                    val portSuffix = if (hasExplicitPort || port == 443 || port == 80 || port !in 1..65535) "" else ":$port"
                    "https://$authority$portSuffix$suffix"
                }
            }
            val parsed = runCatching { URI(candidate) }.getOrNull() ?: return "https://invalid.invalid/"
            val host = parsed.host?.trim().orEmpty()
            if (host.isEmpty() || !parsed.userInfo.isNullOrEmpty()) {
                return "https://invalid.invalid/"
            }
            return candidate
        }
    }

    private fun extractHost(url: String): String? = runCatching {
        URI(url).host?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun extractPort(url: String): Int = runCatching {
        val uri = URI(url)
        when {
            uri.port > 0 -> uri.port
            uri.scheme.equals("http", ignoreCase = true) -> 80
            else -> 443
        }
    }.getOrDefault(443)

    private fun elapsedMs(startNanos: Long): Long =
        ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)

    private class TimingEventListener : EventListener() {
        private var dnsStartNs = 0L
        private var connectStartNs = 0L
        private var secureStartNs = 0L
        private var reqStartNs = 0L

        var dnsMs: Long? = null
        var tcpMs: Long? = null
        var tlsMs: Long? = null
        var ttfbMs: Long? = null
        var tlsVersion: String? = null
        var resolvedIps: List<String> = emptyList()

        override fun dnsStart(call: Call, domainName: String) {
            dnsStartNs = System.nanoTime()
        }

        override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
            if (dnsStartNs > 0L) {
                dnsMs = ((System.nanoTime() - dnsStartNs) / 1_000_000L).coerceAtLeast(1L)
            }
            resolvedIps = inetAddressList.mapNotNull { it.hostAddress }.distinct()
        }

        override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
            connectStartNs = System.nanoTime()
        }

        override fun secureConnectStart(call: Call) {
            secureStartNs = System.nanoTime()
            if (connectStartNs > 0L) {
                tcpMs = ((secureStartNs - connectStartNs) / 1_000_000L).coerceAtLeast(1L)
            }
        }

        override fun secureConnectEnd(call: Call, handshake: Handshake?) {
            if (secureStartNs > 0L) {
                tlsMs = ((System.nanoTime() - secureStartNs) / 1_000_000L).coerceAtLeast(1L)
            }
            tlsVersion = handshake?.tlsVersion?.javaName
        }

        override fun connectEnd(
            call: Call,
            inetSocketAddress: InetSocketAddress,
            proxy: Proxy,
            protocol: Protocol?
        ) {
            if (tcpMs == null && connectStartNs > 0L) {
                tcpMs = ((System.nanoTime() - connectStartNs) / 1_000_000L).coerceAtLeast(1L)
            }
        }

        override fun requestHeadersStart(call: Call) {
            reqStartNs = System.nanoTime()
        }

        override fun responseHeadersStart(call: Call) {
            if (reqStartNs > 0L) {
                ttfbMs = ((System.nanoTime() - reqStartNs) / 1_000_000L).coerceAtLeast(1L)
            }
        }
    }
}
