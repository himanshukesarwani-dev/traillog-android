package com.traillog.steps.sensor

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.traillog.steps.MainActivity
import com.traillog.steps.R
import com.traillog.steps.data.AppUpdateManager
import com.traillog.steps.data.AppUpdateUiState
import com.traillog.steps.data.StepMetricsCalculator
import com.traillog.steps.data.StepRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class StepSnapshotWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = StepRepository.getInstance(applicationContext)
        if (!repository.trackingEnabled.value) return Result.success()

        repository.ensureTodayEntryInitialized()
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

        maybeSendStreakSaverReminder(repository)
        maybePreloadAppUpdateInBackground()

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

    private fun maybeSendStreakSaverReminder(repository: StepRepository) {
        val today = LocalDate.now()
        val todayKey = today.toString()
        val nowTime = LocalTime.now()
        val entries = repository.entries.value
        val dailyGoal = repository.dailyGoal.value
        val todaySteps = entries.firstOrNull { it.date == todayKey }?.steps ?: 0
        val currentStreak = StepMetricsCalculator.computeCurrentStreak(entries, dailyGoal, today)

        val shouldSend = StepMetricsCalculator.shouldSendStreakSaverReminder(
            enabled = repository.streakReminderEnabled.value,
            lastSentDate = if (repository.wasStreakReminderSentForDate(todayKey)) todayKey else "",
            todayDate = todayKey,
            hourOfDay = nowTime.hour,
            minuteOfHour = nowTime.minute,
            todaySteps = todaySteps,
            dailyGoal = dailyGoal,
            currentStreak = currentStreak
        )
        if (!shouldSend) return

        val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!hasNotifPerm) return

        val manager = applicationContext.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "Streak Saver Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Evening nudge when you are close to keeping your daily step streak alive."
        }
        manager.createNotificationChannel(channel)

        val nf = NumberFormat.getIntegerInstance()
        val remaining = (dailyGoal - todaySteps).coerceAtLeast(1)
        val title = if (currentStreak >= 1) {
            "Protect your $currentStreak-day streak"
        } else {
            "Keep moving for today's goal"
        }
        val body = "${nf.format(remaining)} steps left to reach ${nf.format(dailyGoal)} steps today."

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            104,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_traillog)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(REMINDER_NOTIFICATION_ID, notification)
        repository.markStreakReminderSentForDate(todayKey)
    }

    private suspend fun maybePreloadAppUpdateInBackground() {
        val updater = AppUpdateManager(applicationContext)
        updater.cleanupStaleUpdatesIfInstalled()
        if (!updater.shouldRunAutoCheck()) return
        val checkResult = updater.checkForUpdate().getOrNull() ?: return
        if (checkResult is AppUpdateUiState.Available) {
            updater.downloadUpdate(checkResult.info) {}
        }
    }

    companion object {
        private const val WORK_NAME = "traillog_step_snapshot"
        private const val REMINDER_CHANNEL_ID = "traillog_streak_reminder"
        private const val REMINDER_NOTIFICATION_ID = 1002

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
