package com.traillog.steps.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.traillog.steps.data.StepRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class StepSnapshotWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = StepRepository.getInstance(applicationContext)
        if (!repository.trackingEnabled.value) return Result.success()

        StepCounterService.tryReviveFromBackground(applicationContext)

        if (!StepCounterService.isServiceRunning) {
            val sensorManager =
                applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            if (stepSensor != null) {
                val reading = withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine<Float?> { cont ->
                        val listener = object : SensorEventListener {
                            override fun onSensorChanged(event: SensorEvent?) {
                                val value = event?.values?.firstOrNull()
                                sensorManager.unregisterListener(this)
                                if (cont.isActive) cont.resume(value)
                            }

                            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                        }
                        val registered = sensorManager.registerListener(
                            listener,
                            stepSensor,
                            SensorManager.SENSOR_DELAY_NORMAL,
                            0
                        )
                        if (registered) {
                            runCatching { sensorManager.flush(listener) }
                        } else if (cont.isActive) {
                            cont.resume(null)
                        }
                        cont.invokeOnCancellation {
                            sensorManager.unregisterListener(listener)
                        }
                    }
                }

                if (reading != null) {
                    repository.reconcileBackgroundHardwareReading(reading)
                }
            }
        }
        val cloudConfig = repository.cloudConfig.value
        if (cloudConfig.isConfigured) {
            runCatching {
                com.traillog.steps.data.SupabaseSyncClient().syncDailyTotals(
                    config = cloudConfig,
                    entries = repository.entries.value,
                    walks = repository.walks.value,
                    liveWalk = repository.liveWalk.value
                )
            }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "traillog_step_snapshot"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<StepSnapshotWorker>(
                15,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
