package ca.eyeeh.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ca.eyeeh.app.EyeEhApplication
import ca.eyeeh.app.data.model.AppLanguage
import ca.eyeeh.app.data.model.ServiceStatus
import java.util.concurrent.TimeUnit

class HealthCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? EyeEhApplication ?: return Result.success()
        val container = app.container
        val prefs = container.preferencesRepository.getSnapshot()
        if (!prefs.alertsEnabled) return Result.success()

        val previousSnapshot = container.repository.getCachedStatusSnapshot()
        val latestResult = container.repository.fetchStatusSnapshot(prefs.customBaseUrl)
        val latest = latestResult.getOrNull() ?: return Result.retry()

        if (previousSnapshot == null || latest.isFromCache) {
            return Result.success()
        }

        val isFr = prefs.language == AppLanguage.FR
        val prevById = previousSnapshot.services.associateBy { it.id }
        val candidateServices = if (prefs.alertsWatchlistOnly && prefs.pinnedServiceIds.isNotEmpty()) {
            latest.services.filter { it.id in prefs.pinnedServiceIds }
        } else {
            latest.services
        }

        val newlyImpacted = candidateServices.filter { svc ->
            val oldStatus = prevById[svc.id]?.status ?: ServiceStatus.OPERATIONAL
            val qualifies = if (prefs.notifyOnDegraded) {
                svc.status.isIssue
            } else {
                svc.status == ServiceStatus.PARTIAL_OUTAGE || svc.status == ServiceStatus.MAJOR_OUTAGE
            }
            qualifies && svc.status.severity > oldStatus.severity
        }

        val recovered = candidateServices.filter { svc ->
            val oldStatus = prevById[svc.id]?.status ?: ServiceStatus.OPERATIONAL
            oldStatus.isIssue && svc.status == ServiceStatus.OPERATIONAL
        }

        if (newlyImpacted.isNotEmpty()) {
            val names = newlyImpacted.take(4).joinToString(", ") { it.localizedName(isFr) }
            val extra = if (newlyImpacted.size > 4) " (+${newlyImpacted.size - 4})" else ""
            val title = if (isFr) {
                "EyeEh : Perturbation détectée (${newlyImpacted.size})"
            } else {
                "EyeEh: Service Disruption Detected (${newlyImpacted.size})"
            }
            val body = if (isFr) {
                "Services affectés : $names$extra. Ouvrez EyeEh pour lancer une sonde locale."
            } else {
                "Affected services: $names$extra. Open EyeEh to run a local probe comparison."
            }
            OutageNotificationHelper.postAlert(applicationContext, 1001, title, body)
        } else if (recovered.isNotEmpty()) {
            val names = recovered.take(4).joinToString(", ") { it.localizedName(isFr) }
            val title = if (isFr) {
                "EyeEh : Rétablissement de service"
            } else {
                "EyeEh: Service Recovered"
            }
            val body = if (isFr) {
                "De retour à la normale : $names."
            } else {
                "Back to operational: $names."
            }
            OutageNotificationHelper.postAlert(applicationContext, 1002, title, body)
        }

        return Result.success()
    }
}

class HealthCheckScheduler(private val context: Context) {
    fun syncSchedule(enabled: Boolean, intervalMinutes: Long) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val clampedMinutes = intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<HealthCheckWorker>(clampedMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "eyeeh_periodic_health_check"
    }
}
