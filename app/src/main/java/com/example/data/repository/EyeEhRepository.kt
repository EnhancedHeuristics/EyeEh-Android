package com.example.data.repository

import com.example.data.local.CachedPayloadDao
import com.example.data.local.CachedPayloadEntity
import com.example.data.local.LocalProbeDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.AtlasDataset
import com.example.data.model.BreachAdvisoryItem
import com.example.data.model.CanadianNetworkHealth
import com.example.data.model.CanadianRegion
import com.example.data.model.EntityIndexSummary
import com.example.data.model.IncidentItem
import com.example.data.model.KnowledgeDomainDetail
import com.example.data.model.KnowledgeIndustrySummary
import com.example.data.model.LitigationFeedSummary
import com.example.data.model.LocalProbeResult
import com.example.data.model.SectorEdition
import com.example.data.model.StatusSnapshot
import com.example.data.remote.EyeEhApiClient
import com.example.data.remote.EyeEhJsonParser
import com.example.data.remote.EyeEhPagesJsonParser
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

        val catalogRaw = catalogPair.first?.jsonBody
            ?: fetchPagesOrCached(KEY_CATALOG_FALLBACK, EyeEhApiClient.ASSET_CATALOG_FALLBACK).first?.jsonBody
        val catalogMap = EyeEhJsonParser.parseCatalog(catalogRaw)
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

    // --- Cloudflare Pages Static Datasets (Sectors, Regions, Physical Atlas, Intelligence, Knowledgebase) ---

    suspend fun fetchSectorsAndRegions(): Pair<List<SectorEdition>, List<CanadianRegion>> = coroutineScope {
        val secDef = async { fetchPagesOrCached(KEY_SECTORS, EyeEhApiClient.ASSET_SECTORS) }
        val regDef = async { fetchPagesOrCached(KEY_REGIONS_CA, EyeEhApiClient.ASSET_REGIONS_CA) }
        val sectors = EyeEhPagesJsonParser.parseSectors(secDef.await().first?.jsonBody)
        val regions = EyeEhPagesJsonParser.parseRegionsCa(regDef.await().first?.jsonBody)
        sectors to regions
    }

    suspend fun getCachedSectorsAndRegions(): Pair<List<SectorEdition>, List<CanadianRegion>> {
        val sectors = EyeEhPagesJsonParser.parseSectors(cacheDao.getByKey(KEY_SECTORS)?.jsonBody)
        val regions = EyeEhPagesJsonParser.parseRegionsCa(cacheDao.getByKey(KEY_REGIONS_CA)?.jsonBody)
        return sectors to regions
    }

    suspend fun fetchAtlasDataset(): AtlasDataset? {
        val (entity, _, _) = fetchPagesOrCached(KEY_ATLAS, EyeEhApiClient.ASSET_ATLAS)
        return EyeEhPagesJsonParser.parseAtlas(entity?.jsonBody)
    }

    suspend fun getCachedAtlasDataset(): AtlasDataset? =
        EyeEhPagesJsonParser.parseAtlas(cacheDao.getByKey(KEY_ATLAS)?.jsonBody)

    suspend fun fetchEntitiesAndLitigation(): Pair<EntityIndexSummary?, LitigationFeedSummary?> = coroutineScope {
        val entDef = async { fetchPagesOrCached(KEY_ENTITIES, EyeEhApiClient.ASSET_ENTITIES) }
        val litDef = async { fetchPagesOrCached(KEY_LITIGATION, EyeEhApiClient.ASSET_LITIGATION) }
        val entities = EyeEhPagesJsonParser.parseEntitiesIndex(entDef.await().first?.jsonBody)
        val litigation = EyeEhPagesJsonParser.parseLitigationFeed(litDef.await().first?.jsonBody)
        entities to litigation
    }

    suspend fun getCachedEntitiesAndLitigation(): Pair<EntityIndexSummary?, LitigationFeedSummary?> {
        val entities = EyeEhPagesJsonParser.parseEntitiesIndex(cacheDao.getByKey(KEY_ENTITIES)?.jsonBody)
        val litigation = EyeEhPagesJsonParser.parseLitigationFeed(cacheDao.getByKey(KEY_LITIGATION)?.jsonBody)
        return entities to litigation
    }

    suspend fun fetchKnowledgebaseRegistry(): List<KnowledgeIndustrySummary> {
        val (entity, _, _) = fetchPagesOrCached(KEY_KNOWLEDGEBASE, EyeEhApiClient.ASSET_KNOWLEDGEBASE)
        return EyeEhPagesJsonParser.parseKnowledgebaseRegistry(entity?.jsonBody)
    }

    suspend fun getCachedKnowledgebaseRegistry(): List<KnowledgeIndustrySummary> =
        EyeEhPagesJsonParser.parseKnowledgebaseRegistry(cacheDao.getByKey(KEY_KNOWLEDGEBASE)?.jsonBody)

    suspend fun fetchKnowledgeDomainDetail(slug: String): KnowledgeDomainDetail? {
        val key = "kb_$slug"
        val (entity, _, _) = fetchPagesOrCached(key, EyeEhApiClient.knowledgeDomainAsset(slug))
        return EyeEhPagesJsonParser.parseKnowledgeDomainDetail(entity?.jsonBody)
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

    private suspend fun fetchPagesOrCached(
        key: String,
        assetPath: String
    ): Triple<CachedPayloadEntity?, Boolean, Throwable?> {
        val cached = cacheDao.getByKey(key)
        val networkResult = apiClient.fetchPagesAsset(assetPath, cached?.etag)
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
        const val KEY_CATALOG_FALLBACK = "catalog_fallback"
        const val KEY_INCIDENTS = "incidents"
        const val KEY_BREACHES = "breaches"
        const val KEY_NETWORK_CA = "network_ca"
        const val KEY_HISTORY_24H = "history_24h"
        const val KEY_HISTORY_90D = "history_90d"
        const val KEY_SECTORS = "pages_sectors"
        const val KEY_REGIONS_CA = "pages_regions_ca"
        const val KEY_ATLAS = "pages_atlas"
        const val KEY_ENTITIES = "pages_entities"
        const val KEY_LITIGATION = "pages_litigation"
        const val KEY_KNOWLEDGEBASE = "pages_knowledgebase"
    }
}
