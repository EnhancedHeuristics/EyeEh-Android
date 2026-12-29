package ca.eyeeh.app.di

import android.content.Context
import ca.eyeeh.app.data.local.EyeEhDatabase
import ca.eyeeh.app.data.prefs.PreferencesRepository
import ca.eyeeh.app.data.remote.EyeEhApiClient
import ca.eyeeh.app.data.repository.EyeEhRepository
import ca.eyeeh.app.probe.CanadianRegionChecker
import ca.eyeeh.app.probe.LocalProbeEngine
import ca.eyeeh.app.probe.NetworkTransportMonitor
import ca.eyeeh.app.worker.HealthCheckScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: EyeEhDatabase = EyeEhDatabase.getInstance(appContext)
    val apiClient: EyeEhApiClient = EyeEhApiClient()
    val repository: EyeEhRepository = EyeEhRepository(
        apiClient = apiClient,
        cacheDao = database.cachedPayloadDao(),
        probeDao = database.localProbeDao(),
        bootstrapAssetProvider = { fileName ->
            runCatching {
                appContext.assets.open("bootstrap/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull()
        }
    )
    val preferencesRepository: PreferencesRepository = PreferencesRepository(appContext)
    val transportMonitor: NetworkTransportMonitor = NetworkTransportMonitor(appContext)
    val probeEngine: LocalProbeEngine = LocalProbeEngine(transportMonitor)
    val canadianRegionChecker: CanadianRegionChecker = CanadianRegionChecker(appContext)
    val healthCheckScheduler: HealthCheckScheduler = HealthCheckScheduler(appContext)
}
