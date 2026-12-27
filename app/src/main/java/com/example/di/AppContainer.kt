package com.example.di

import android.content.Context
import com.example.data.local.EyeEhDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.data.remote.EyeEhApiClient
import com.example.data.repository.EyeEhRepository
import com.example.probe.CanadianRegionChecker
import com.example.probe.LocalProbeEngine
import com.example.probe.NetworkTransportMonitor
import com.example.worker.HealthCheckScheduler

class AppContainer(context: Context) {
    val database: EyeEhDatabase = EyeEhDatabase.getInstance(context)
    val apiClient: EyeEhApiClient = EyeEhApiClient()
    val repository: EyeEhRepository = EyeEhRepository(
        apiClient = apiClient,
        cacheDao = database.cachedPayloadDao(),
        probeDao = database.localProbeDao()
    )
    val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
    val transportMonitor: NetworkTransportMonitor = NetworkTransportMonitor(context)
    val probeEngine: LocalProbeEngine = LocalProbeEngine(transportMonitor)
    val canadianRegionChecker: CanadianRegionChecker = CanadianRegionChecker(context)
    val healthCheckScheduler: HealthCheckScheduler = HealthCheckScheduler(context)
}
