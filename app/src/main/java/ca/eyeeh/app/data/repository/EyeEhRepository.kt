package ca.eyeeh.app.data.repository

import ca.eyeeh.app.data.local.CachedPayloadDao
import ca.eyeeh.app.data.local.CachedPayloadEntity
import ca.eyeeh.app.data.local.LocalProbeDao
import ca.eyeeh.app.data.local.toDomain
import ca.eyeeh.app.data.local.toEntity
import ca.eyeeh.app.data.model.AtlasDataset
import ca.eyeeh.app.data.model.BreachAdvisoryItem
import ca.eyeeh.app.data.model.CanadianNetworkHealth
import ca.eyeeh.app.data.model.CanadianRegion
import ca.eyeeh.app.data.model.EntityIndexSummary
import ca.eyeeh.app.data.model.IncidentItem
import ca.eyeeh.app.data.model.KnowledgeDomainDetail
import ca.eyeeh.app.data.model.KnowledgeIndustrySummary
import ca.eyeeh.app.data.model.LitigationFeedSummary
import ca.eyeeh.app.data.model.LocalProbeResult
import ca.eyeeh.app.data.model.SectorEdition
import ca.eyeeh.app.data.model.StatusSnapshot
import ca.eyeeh.app.data.remote.EyeEhApiClient
import ca.eyeeh.app.data.remote.EyeEhJsonParser
import ca.eyeeh.app.data.remote.EyeEhPagesJsonParser
import ca.eyeeh.app.data.remote.HttpStatusException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private data class PayloadFetchOutcome(
    val entity: CachedPayloadEntity?,
    val isFromCache: Boolean,
    val isRegionalPreview: Boolean,
    val error: Throwable?
)

class EyeEhRepository(
    private val apiClient: EyeEhApiClient,
    private val cacheDao: CachedPayloadDao,
    private val probeDao: LocalProbeDao,
    private val bootstrapAssetProvider: ((String) -> String?)? = null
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
                isFromCache = true,
                isRegionalPreview = false
            )
        }.getOrNull()
    }

    suspend fun fetchStatusSnapshot(baseUrl: String): Result<StatusSnapshot> = coroutineScope {
        val statusDef = async { fetchOrCached(baseUrl, KEY_STATUS, EyeEhApiClient.PATH_STATUS) }
        val catalogDef = async { fetchOrCached(baseUrl, KEY_CATALOG, EyeEhApiClient.PATH_CATALOG) }
        val h24Def = async { fetchOrCached(baseUrl, KEY_HISTORY_24H, EyeEhApiClient.PATH_HISTORY_24H) }
        val h90Def = async { fetchOrCached(baseUrl, KEY_HISTORY_90D, EyeEhApiClient.PATH_HISTORY_90D) }

        val statusOut = statusDef.await()
        val catalogOut = catalogDef.await()
        val h24Out = h24Def.await()
        val h90Out = h90Def.await()

        val statusEntity = statusOut.entity
        if (statusEntity == null) {
            return@coroutineScope Result.failure(
                statusOut.error ?: IllegalStateException("Unable to load status snapshot from $baseUrl")
            )
        }

        val catalogRaw = catalogOut.entity?.jsonBody
            ?: fetchPagesOrCached(KEY_CATALOG_FALLBACK, EyeEhApiClient.ASSET_CATALOG_FALLBACK).entity?.jsonBody
        val catalogMap = EyeEhJsonParser.parseCatalog(catalogRaw)
        val history24h = EyeEhJsonParser.parseHistoryUptimeMap(h24Out.entity?.jsonBody)
        val history90d = EyeEhJsonParser.parseHistoryUptimeMap(h90Out.entity?.jsonBody)

        runCatching {
            EyeEhJsonParser.parseStatusSnapshot(
                statusJson = statusEntity.jsonBody,
                catalogMap = catalogMap,
                history24h = history24h,
                history90d = history90d,
                fetchedAtEpochMs = statusEntity.fetchedAtEpochMs,
                isFromCache = statusOut.isFromCache,
                isRegionalPreview = statusOut.isRegionalPreview
            )
        }
    }

    suspend fun fetchNetworkHealth(baseUrl: String): Result<CanadianNetworkHealth> {
        val out = fetchOrCached(baseUrl, KEY_NETWORK_CA, EyeEhApiClient.PATH_NETWORK_CA)
        val entity = out.entity
            ?: return Result.failure(out.error ?: IllegalStateException("Unable to load Canadian network telemetry"))
        return runCatching {
            EyeEhJsonParser.parseNetworkCa(
                rawJson = entity.jsonBody,
                fetchedAtEpochMs = entity.fetchedAtEpochMs,
                isFromCache = out.isFromCache,
                isRegionalPreview = out.isRegionalPreview
            )
        }
    }

    suspend fun getCachedNetworkHealth(): CanadianNetworkHealth? {
        val entity = cacheDao.getByKey(KEY_NETWORK_CA) ?: return null
        return runCatching {
            EyeEhJsonParser.parseNetworkCa(
                rawJson = entity.jsonBody,
                fetchedAtEpochMs = entity.fetchedAtEpochMs,
                isFromCache = true,
                isRegionalPreview = false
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

        if (incRes.entity == null && breachRes.entity == null) {
            return@coroutineScope Result.failure(
                incRes.error ?: breachRes.error ?: IllegalStateException("Unable to load advisories")
            )
        }

        val incidents = EyeEhJsonParser.parseIncidents(incRes.entity?.jsonBody)
        val breaches = EyeEhJsonParser.parseBreaches(breachRes.entity?.jsonBody)
        val isFromCache = incRes.isFromCache && breachRes.isFromCache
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
        val sectors = EyeEhPagesJsonParser.parseSectors(secDef.await().entity?.jsonBody)
        val regions = EyeEhPagesJsonParser.parseRegionsCa(regDef.await().entity?.jsonBody)
        sectors to regions
    }

    suspend fun getCachedSectorsAndRegions(): Pair<List<SectorEdition>, List<CanadianRegion>> {
        val sectors = EyeEhPagesJsonParser.parseSectors(cacheDao.getByKey(KEY_SECTORS)?.jsonBody)
        val regions = EyeEhPagesJsonParser.parseRegionsCa(cacheDao.getByKey(KEY_REGIONS_CA)?.jsonBody)
        return sectors to regions
    }

    suspend fun fetchAtlasDataset(): AtlasDataset? {
        val out = fetchPagesOrCached(KEY_ATLAS, EyeEhApiClient.ASSET_ATLAS)
        return EyeEhPagesJsonParser.parseAtlas(out.entity?.jsonBody)
    }

    suspend fun getCachedAtlasDataset(): AtlasDataset? =
        EyeEhPagesJsonParser.parseAtlas(cacheDao.getByKey(KEY_ATLAS)?.jsonBody)

    suspend fun fetchEntitiesAndLitigation(): Pair<EntityIndexSummary?, LitigationFeedSummary?> = coroutineScope {
        val entDef = async { fetchPagesOrCached(KEY_ENTITIES, EyeEhApiClient.ASSET_ENTITIES) }
        val litDef = async { fetchPagesOrCached(KEY_LITIGATION, EyeEhApiClient.ASSET_LITIGATION) }
        val entities = EyeEhPagesJsonParser.parseEntitiesIndex(entDef.await().entity?.jsonBody)
        val litigation = EyeEhPagesJsonParser.parseLitigationFeed(litDef.await().entity?.jsonBody)
        entities to litigation
    }

    suspend fun getCachedEntitiesAndLitigation(): Pair<EntityIndexSummary?, LitigationFeedSummary?> {
        val entities = EyeEhPagesJsonParser.parseEntitiesIndex(cacheDao.getByKey(KEY_ENTITIES)?.jsonBody)
        val litigation = EyeEhPagesJsonParser.parseLitigationFeed(cacheDao.getByKey(KEY_LITIGATION)?.jsonBody)
        return entities to litigation
    }

    suspend fun fetchKnowledgebaseRegistry(): List<KnowledgeIndustrySummary> {
        val out = fetchPagesOrCached(KEY_KNOWLEDGEBASE, EyeEhApiClient.ASSET_KNOWLEDGEBASE)
        return EyeEhPagesJsonParser.parseKnowledgebaseRegistry(out.entity?.jsonBody)
    }

    suspend fun getCachedKnowledgebaseRegistry(): List<KnowledgeIndustrySummary> =
        EyeEhPagesJsonParser.parseKnowledgebaseRegistry(cacheDao.getByKey(KEY_KNOWLEDGEBASE)?.jsonBody)

    suspend fun fetchKnowledgeDomainDetail(slug: String): KnowledgeDomainDetail? {
        val key = "kb_$slug"
        val out = fetchPagesOrCached(key, EyeEhApiClient.knowledgeDomainAsset(slug))
        return EyeEhPagesJsonParser.parseKnowledgeDomainDetail(out.entity?.jsonBody)
    }

    suspend fun fetchRawEndpointPayload(
        baseUrl: String,
        cacheKey: String,
        path: String
    ): Result<Pair<String, Long>> {
        val out = fetchOrCached(baseUrl, cacheKey, path)
        return if (out.entity != null) {
            Result.success(out.entity.jsonBody to out.entity.fetchedAtEpochMs)
        } else {
            Result.failure(out.error ?: IllegalStateException("Unable to fetch $path"))
        }
    }

    private suspend fun fetchOrCached(
        baseUrl: String,
        key: String,
        path: String
    ): PayloadFetchOutcome {
        val cached = cacheDao.getByKey(key)
        val networkResult = apiClient.fetchEndpoint(baseUrl, path, cached?.etag)
        return networkResult.fold(
            onSuccess = { fetched ->
                val now = System.currentTimeMillis()
                if (fetched.notModified && cached != null) {
                    val refreshed = cached.copy(fetchedAtEpochMs = now)
                    cacheDao.upsert(refreshed)
                    PayloadFetchOutcome(refreshed, isFromCache = false, isRegionalPreview = false, error = null)
                } else {
                    val entity = CachedPayloadEntity(
                        endpointKey = key,
                        jsonBody = fetched.body.orEmpty(),
                        fetchedAtEpochMs = now,
                        etag = fetched.etag
                    )
                    cacheDao.upsert(entity)
                    PayloadFetchOutcome(entity, isFromCache = false, isRegionalPreview = false, error = null)
                }
            },
            onFailure = { error ->
                val isGeoRestricted = (error as? HttpStatusException)?.code == 403
                if (cached != null) {
                    PayloadFetchOutcome(
                        entity = cached,
                        isFromCache = true,
                        isRegionalPreview = isGeoRestricted,
                        error = error
                    )
                } else {
                    val bootstrapJson = loadBootstrapAssetForKey(key)
                    if (!bootstrapJson.isNullOrBlank()) {
                        val previewEntity = CachedPayloadEntity(
                            endpointKey = key,
                            jsonBody = bootstrapJson,
                            fetchedAtEpochMs = 0L,
                            etag = null
                        )
                        PayloadFetchOutcome(
                            entity = previewEntity,
                            isFromCache = true,
                            isRegionalPreview = true,
                            error = error
                        )
                    } else {
                        PayloadFetchOutcome(null, isFromCache = false, isRegionalPreview = isGeoRestricted, error = error)
                    }
                }
            }
        )
    }

    private fun loadBootstrapAssetForKey(key: String): String? {
        val fileName = BOOTSTRAP_ASSET_BY_KEY[key] ?: return null
        return runCatching { bootstrapAssetProvider?.invoke(fileName) }.getOrNull()
    }

    private suspend fun fetchPagesOrCached(
        key: String,
        assetPath: String
    ): PayloadFetchOutcome {
        val cached = cacheDao.getByKey(key)
        val networkResult = apiClient.fetchPagesAsset(assetPath, cached?.etag)
        return networkResult.fold(
            onSuccess = { fetched ->
                val now = System.currentTimeMillis()
                if (fetched.notModified && cached != null) {
                    val refreshed = cached.copy(fetchedAtEpochMs = now)
                    cacheDao.upsert(refreshed)
                    PayloadFetchOutcome(refreshed, isFromCache = false, isRegionalPreview = false, error = null)
                } else {
                    val entity = CachedPayloadEntity(
                        endpointKey = key,
                        jsonBody = fetched.body.orEmpty(),
                        fetchedAtEpochMs = now,
                        etag = fetched.etag
                    )
                    cacheDao.upsert(entity)
                    PayloadFetchOutcome(entity, isFromCache = false, isRegionalPreview = false, error = null)
                }
            },
            onFailure = { error ->
                if (cached != null) {
                    PayloadFetchOutcome(cached, isFromCache = true, isRegionalPreview = false, error = error)
                } else {
                    PayloadFetchOutcome(null, isFromCache = false, isRegionalPreview = false, error = error)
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

        private val BOOTSTRAP_ASSET_BY_KEY = mapOf(
            KEY_STATUS to "status.json",
            KEY_CATALOG to "catalog.json",
            KEY_NETWORK_CA to "network-ca.json",
            KEY_INCIDENTS to "incidents.json",
            KEY_BREACHES to "breaches.json"
        )
    }
}
