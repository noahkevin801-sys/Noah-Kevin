package com.allstarz.app.core.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.allstarz.app.core.data.AllStarzDatabase
import com.allstarz.app.core.data.BundledCatalogsLoader
import com.allstarz.app.core.data.GameRepository
import com.allstarz.app.core.data.SimulationLock
import com.allstarz.app.core.engine.GlobalSimulationEngine
import com.allstarz.app.core.network.FirebaseRtdbRepository
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit

/**
 * Periodic low-overhead WorkManager background simulation task.
 * Advances the autonomous music industry when the app is closed, protected by SimulationLock.
 */
class IndustrySimulationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val db = AllStarzDatabase.getInstance(applicationContext)
            val repo = GameRepository(applicationContext, db)
            val catalogs = BundledCatalogsLoader.loadAll(applicationContext)

            SimulationLock.mutex.withLock {
                val loaded = repo.loadGameState() ?: return@withLock
                if (!loaded.hasStartedCareer) return@withLock

                val (updated, daysAdvanced) = GlobalSimulationEngine.applyRealTimeElapsedCatchup(
                    state = loaded,
                    catalogs = catalogs,
                    nowMs = System.currentTimeMillis()
                )
                if (daysAdvanced > 0) {
                    repo.saveGameState(updated)
                    FirebaseRtdbRepository.initializeIfAvailable(applicationContext)
                    if (FirebaseRtdbRepository.isFirebaseConnected.value && updated.playerId.isNotBlank()) {
                        FirebaseRtdbRepository.syncPlayer(updated.playerId, updated.artist)
                    }
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "all_starz_global_industry_sim"

        fun schedule(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
                val request = PeriodicWorkRequestBuilder<IndustrySimulationWorker>(
                    4L, TimeUnit.HOURS
                )
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
