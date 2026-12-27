package com.example.data.repository

import com.example.data.local.CachedPayloadDao
import com.example.data.local.CachedPayloadEntity
import com.example.data.local.LocalProbeDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.BreachAdvisoryItem
import com.example.data.model.CanadianNetworkHealth
import com.example.data.model.IncidentItem
import com.example.data.model.LocalProbeResult
import com.example.data.model.StatusSnapshot
import com.example.data.remote.EyeEhApiClient
import com.example.data.remote.EyeEhJsonParser
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EyeEhRepository(
    private val apiClient: EyeEhApiClient,
    private val cacheDao: CachedPayloadDao,
    private val probeDao: LocalProbeDao
) {
    fun observeProbeHistory(): Flow<List<LocalProbeResult>> =
        probeDao.observeRecent().map { rows -> rows.map { it.toDomain() } }

    fun observeProbesForService(serviceId: String): Flow<List<LocalProbeResult>> =
        probeDao.observeForService(serviceId).map { rows -> rows.map { it.toDomain() } }

    suspend fun saveProbeResult(result: LocalProbeResult): Long =
        probeDao.insert(result.toEntity())

    suspend fun deleteProbeRecord(id: Long) = probeDao.deleteById(id)

    suspend fun clearProbeHistory() = probeDao.clearAll()

    suspend fun clearCache() = cacheDao.clearAll()

    suspend fun getCachedStatusSnapshot(): StatusSnapshot? {
        val statusEntity = cacheDao.getByKey(KEY_STATUS) ?: return null
        val catalogMap = EyeEhJsonParser.parseCatalog(cacheDao.getByKey(KEY_CATALOG)?.jsonBody)
        val history24h = EyeEhJsonParser.parseHistoryUptimeMap(cacheDao.getByKey(KEY_HISTORY_24H)?.jsonBody)
        val history90d = EyeEhJsonParser.parseHistoryUptimeMap(cacheDao.getByKey(KEY_HISTORY_90D)?.jsonBody)
        return runCatching {
            EyeEhJsonParser.parseStatusSnapshot(
                statusJson = statusEntity.jsonBody,
                catalogMap = catalogMap,
                history24h = history24h,
                history90d = history90d,
                fetchedAtEpochMs = statusEntity.fetchedAtEpochMs,
                isFromCache = true
            )
        }.getOrNull()
    }

    suspend fun fetchStatusSnapshot(baseUrl: String): Result<StatusSnapshot> = coroutineScope {
        val statusDef = async { fetchOrCached(baseUrl, KEY_STATUS, EyeEhApiClient.PATH_STATUS) }
        val catalogDef = async { fetchOrCached(baseUrl, KEY_CATALOG, EyeEhApiClient.PATH_CATALOG) }
        val h24Def = async { fetchOrCached(baseUrl, KEY_HISTORY_24H, EyeEhApiClient.PATH_HISTORY_24H) }
        val h90Def = async { fetchOrCached(baseUrl, KEY_HISTORY_90D, EyeEhApiClient.PATH_HISTORY_90D) }

        val statusPair = statusDef.await()
        val catalogPair = catalogDef.await()
        val h24Pair = h24Def.await()
        val h90Pair = h90Def.await()

        val statusEntity = statusPair.first
        if (statusEntity == null) {
            return@coroutineScope Result.failure(
                statusPair.third ?: IllegalStateException("Unable to load status snapshot from $baseUrl")
            )
        }

        val catalogMap = EyeEhJsonParser.parseCatalog(catalogPair.first?.jsonBody)
        val history24h = EyeEhJsonParser.parseHistoryUptimeMap(h24Pair.first?.jsonBody)
        val history90d = EyeEhJsonParser.parseHistoryUptimeMap(h90Pair.first?.jsonBody)

        runCatching {
            EyeEhJsonParser.parseStatusSnapshot(
                statusJson = statusEntity.jsonBody,
                catalogMap = catalogMap,
                history24h = history24h,
                history90d = history90d,
                fetchedAtEpochMs = statusEntity.fetchedAtEpochMs,
                isFromCache = statusPair.second
            )
        }
    }

    suspend fun fetchNetworkHealth(baseUrl: String): Result<CanadianNetworkHealth> {
        val (entity, fromCache, err) = fetchOrCached(baseUrl, KEY_NETWORK_CA, EyeEhApiClient.PATH_NETWORK_CA)
        if (entity == null) {
            return Result.failure(err ?: IllegalStateException("Unable to load Canadian network telemetry"))
        }
        return runCatching {
            EyeEhJsonParser.parseNetworkCa(
                rawJson = entity.jsonBody,
                fetchedAtEpochMs = entity.fetchedAtEpochMs,
                isFromCache = fromCache
            )
        }
    }

    suspend fun getCachedNetworkHealth(): CanadianNetworkHealth? {
        val entity = cacheDao.getByKey(KEY_NETWORK_CA) ?: return null
        return runCatching {
            EyeEhJsonParser.parseNetworkCa(
                rawJson = entity.jsonBody,
                fetchedAtEpochMs = entity.fetchedAtEpochMs,
                isFromCache = true
            )
        }.getOrNull()
    }

    suspend fun fetchAdvisoriesAndIncidents(
        baseUrl: String
    ): Result<Triple<List<IncidentItem>, List<BreachAdvisoryItem>, Boolean>> = coroutineScope {
        val incDef = async { fetchOrCached(baseUrl, KEY_INCIDENTS, EyeEhApiClient.PATH_INCIDENTS) }
        val breachDef = async { fetchOrCached(baseUrl, KEY_BREACHES, EyeEhApiClient.PATH_BREACHES) }

        val incRes = incDef.await()
        val breachRes = breachDef.await()

        if (incRes.first == null && breachRes.first == null) {
            return@coroutineScope Result.failure(
                incRes.third ?: breachRes.third ?: IllegalStateException("Unable to load advisories")
            )
        }

        val incidents = EyeEhJsonParser.parseIncidents(incRes.first?.jsonBody)
        val breaches = EyeEhJsonParser.parseBreaches(breachRes.first?.jsonBody)
        val isFromCache = incRes.second && breachRes.second
        Result.success(Triple(incidents, breaches, isFromCache))
    }

    suspend fun getCachedAdvisoriesAndIncidents(): Pair<List<IncidentItem>, List<BreachAdvisoryItem>> {
        val incidents = EyeEhJsonParser.parseIncidents(cacheDao.getByKey(KEY_INCIDENTS)?.jsonBody)
        val breaches = EyeEhJsonParser.parseBreaches(cacheDao.getByKey(KEY_BREACHES)?.jsonBody)
        return incidents to breaches
    }

    suspend fun fetchRawEndpointPayload(
        baseUrl: String,
        cacheKey: String,
        path: String
    ): Result<Pair<String, Long>> {
        val (entity, _, err) = fetchOrCached(baseUrl, cacheKey, path)
        return if (entity != null) {
            Result.success(entity.jsonBody to entity.fetchedAtEpochMs)
        } else {
            Result.failure(err ?: IllegalStateException("Unable to fetch $path"))
        }
    }

    /**
     * Fetches an endpoint using conditional ETag caching.
     * Returns Triple(entityOrNull, isFromOfflineCache, errorOrNull).
     */
    private suspend fun fetchOrCached(
        baseUrl: String,
        key: String,
        path: String
    ): Triple<CachedPayloadEntity?, Boolean, Throwable?> {
        val cached = cacheDao.getByKey(key)
        val networkResult = apiClient.fetchEndpoint(baseUrl, path, cached?.etag)
        return networkResult.fold(
            onSuccess = { fetched ->
                val now = System.currentTimeMillis()
                if (fetched.notModified && cached != null) {
                    val refreshed = cached.copy(fetchedAtEpochMs = now)
                    cacheDao.upsert(refreshed)
                    Triple(refreshed, false, null)
                } else {
                    val entity = CachedPayloadEntity(
                        endpointKey = key,
                        jsonBody = fetched.body.orEmpty(),
                        fetchedAtEpochMs = now,
                        etag = fetched.etag
                    )
                    cacheDao.upsert(entity)
                    Triple(entity, false, null)
                }
            },
            onFailure = { error ->
                if (cached != null) {
                    Triple(cached, true, error)
                } else {
                    Triple(null, false, error)
                }
            }
        )
    }

    companion object {
        const val KEY_STATUS = "status"
        const val KEY_CATALOG = "catalog"
        const val KEY_INCIDENTS = "incidents"
        const val KEY_BREACHES = "breaches"
        const val KEY_NETWORK_CA = "network_ca"
        const val KEY_HISTORY_24H = "history_24h"
        const val KEY_HISTORY_90D = "history_90d"
    }
}
