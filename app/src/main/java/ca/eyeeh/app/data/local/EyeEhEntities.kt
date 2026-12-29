package ca.eyeeh.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ca.eyeeh.app.data.model.ComparisonVerdict
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.LocalProbeType
import ca.eyeeh.app.data.model.ServiceStatus

@Entity(tableName = "cached_payloads")
data class CachedPayloadEntity(
    @PrimaryKey val endpointKey: String,
    val jsonBody: String,
    val fetchedAtEpochMs: Long,
    val etag: String? = null
)

@Entity(tableName = "local_probe_records")
data class LocalProbeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: String?,
    val serviceName: String,
    val probeTypeCode: String,
    val targetUrl: String,
    val targetHost: String,
    val port: Int,
    val timestampMs: Long,
    val transportType: String,
    val dnsMs: Long?,
    val tcpMs: Long?,
    val tlsMs: Long?,
    val ttfbMs: Long?,
    val totalMs: Long?,
    val httpStatusCode: Int?,
    val tlsVersion: String?,
    val resolvedIpsCsv: String,
    val systemDnsSuccess: Boolean,
    val dohDnssecAd: Boolean?,
    val dohAnswerSummary: String?,
    val oidcValid: Boolean?,
    val oidcIssuer: String?,
    val tcpSamplesCsv: String,
    val localStatusName: String,
    val backendStatusName: String?,
    val comparisonVerdictCode: String,
    val errorMessage: String?
)

fun LocalProbeRecordEntity.toDomain(): LocalProbeResult = LocalProbeResult(
    id = id,
    serviceId = serviceId,
    serviceName = serviceName,
    probeType = LocalProbeType.fromCode(probeTypeCode),
    targetUrl = targetUrl,
    targetHost = targetHost,
    port = port,
    timestampMs = timestampMs,
    transportType = transportType,
    dnsMs = dnsMs,
    tcpMs = tcpMs,
    tlsMs = tlsMs,
    ttfbMs = ttfbMs,
    totalMs = totalMs,
    httpStatusCode = httpStatusCode,
    tlsVersion = tlsVersion,
    resolvedIps = resolvedIpsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    systemDnsSuccess = systemDnsSuccess,
    dohDnssecAd = dohDnssecAd,
    dohAnswerSummary = dohAnswerSummary,
    oidcValid = oidcValid,
    oidcIssuer = oidcIssuer,
    tcpSamplesMs = tcpSamplesCsv.split(",").mapNotNull { it.trim().toLongOrNull() },
    localStatus = ServiceStatus.fromRaw(localStatusName),
    backendStatus = backendStatusName?.let { ServiceStatus.fromRaw(it) },
    comparisonVerdict = ComparisonVerdict.fromCode(comparisonVerdictCode),
    errorMessage = errorMessage
)

fun LocalProbeResult.toEntity(): LocalProbeRecordEntity = LocalProbeRecordEntity(
    id = id,
    serviceId = serviceId,
    serviceName = serviceName,
    probeTypeCode = probeType.code,
    targetUrl = targetUrl,
    targetHost = targetHost,
    port = port,
    timestampMs = timestampMs,
    transportType = transportType,
    dnsMs = dnsMs,
    tcpMs = tcpMs,
    tlsMs = tlsMs,
    ttfbMs = ttfbMs,
    totalMs = totalMs,
    httpStatusCode = httpStatusCode,
    tlsVersion = tlsVersion,
    resolvedIpsCsv = resolvedIps.joinToString(","),
    systemDnsSuccess = systemDnsSuccess,
    dohDnssecAd = dohDnssecAd,
    dohAnswerSummary = dohAnswerSummary,
    oidcValid = oidcValid,
    oidcIssuer = oidcIssuer,
    tcpSamplesCsv = tcpSamplesMs.joinToString(","),
    localStatusName = localStatus.name,
    backendStatusName = backendStatus?.name,
    comparisonVerdictCode = comparisonVerdict.code,
    errorMessage = errorMessage
)
