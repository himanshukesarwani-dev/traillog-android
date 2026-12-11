package com.traillog.steps.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.TriggerEvent
import android.hardware.TriggerEventListener
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.DetectedActivity
import com.traillog.steps.MainActivity
import com.traillog.steps.data.StepRepository
import java.text.NumberFormat
import java.time.LocalDate

class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var repository: StepRepository
    private lateinit var walkTracker: AutoWalkTracker
    private var stepCounterSensor: Sensor? = null
    private var stepDetectorSensor: Sensor? = null
    private var significantMotionSensor: Sensor? = null
    private var transitionsRegistered = false
    private var sensorsRegistered = false
    private var detectorFlushCounter = 0

    private val significantMotionListener = object : TriggerEventListener() {
        override fun onTrigger(event: TriggerEvent?) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TrailLog::MotionProbe")
            wl.setReferenceCounted(false)
            wl.acquire(20_000L)
            registerStepSensors()
            flushHardwareStepCounter()
            armSignificantMotion()
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = StepRepository.getInstance(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        significantMotionSensor = sensorManager.getDefaultSensor(Sensor.TYPE_SIGNIFICANT_MOTION)
        walkTracker = AutoWalkTracker(
            context = this,
            repository = repository,
            onStateUpdated = {
                updateNotification(currentTodaySteps())
                if (!walkTracker.isWalkActive()) {
                    armSignificantMotion()
                }
            }
        )
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                unregisterActivityTransitions()
                walkTracker.stop()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_WALK_ENTER -> {
                val fromUi = intent.getBooleanExtra(EXTRA_FROM_UI, false)
                startForegroundCompat(buildNotification(currentTodaySteps()), fromUi)
                flushHardwareStepCounter()
                walkTracker.onActivityTransitionWalkStarted()
                return START_STICKY
            }
            ACTION_WALK_EXIT -> {
                flushHardwareStepCounter()
                walkTracker.onActivityTransitionStill()
                return START_STICKY
            }
            ACTION_VEHICLE_STATE -> {
                val inVehicle = intent.getBooleanExtra(EXTRA_IN_VEHICLE, false)
                flushHardwareStepCounter()
                repository.setInVehicle(inVehicle)
                if (inVehicle) {
                    walkTracker.finishWalkIfActive()
                }
                updateNotification(currentTodaySteps())
                return START_STICKY
            }
            ACTION_FLUSH -> {
                val fromUi = intent.getBooleanExtra(EXTRA_FROM_UI, false)
                startForegroundCompat(buildNotification(currentTodaySteps()), fromUi)
                registerStepSensors()
                flushHardwareStepCounter()
                return START_STICKY
            }
            ACTION_FORCE_FINISH -> {
                flushHardwareStepCounter()
                walkTracker.finishWalkIfActive()
                return START_STICKY
            }
            ACTION_FORCE_START -> {
                val fromUi = intent.getBooleanExtra(EXTRA_FROM_UI, false)
                startForegroundCompat(buildNotification(currentTodaySteps()), fromUi)
                flushHardwareStepCounter()
                walkTracker.forceStartTestWalk()
                return START_STICKY
            }
        }

        val fromUi = intent?.getBooleanExtra(EXTRA_FROM_UI, false) ?: false
        val notification = buildNotification(currentTodaySteps())
        startForegroundCompat(notification, fromUi)

        registerStepSensors()
        flushHardwareStepCounter()
        armSignificantMotion()
        registerActivityTransitions()

        return START_STICKY
    }

    private fun registerStepSensors() {
        if (sensorsRegistered) return
        var anyRegistered = false
        stepCounterSensor?.let { sensor ->
            if (sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL, 0)) {
                anyRegistered = true
            }
        }
        stepDetectorSensor?.let { detector ->
            if (sensorManager.registerListener(this, detector, SensorManager.SENSOR_DELAY_NORMAL, 0)) {
                anyRegistered = true
            }
        }
        sensorsRegistered = anyRegistered
    }

    private fun flushHardwareStepCounter() {
        runCatching {
            sensorManager.flush(this)
        }
    }

    private fun armSignificantMotion() {
        significantMotionSensor?.let { sensor ->
            runCatching {
                sensorManager.cancelTriggerSensor(significantMotionListener, sensor)
                sensorManager.requestTriggerSensor(significantMotionListener, sensor)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerActivityTransitions() {
        if (transitionsRegistered || !hasActivityPermission()) return
        val transitions = listOf(
            DetectedActivity.WALKING,
            DetectedActivity.ON_FOOT,
            DetectedActivity.RUNNING,
            DetectedActivity.IN_VEHICLE,
            DetectedActivity.ON_BICYCLE
        ).flatMap { activity ->
            listOf(
                ActivityTransition.Builder()
                    .setActivityType(activity)
                    .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                    .build(),
                ActivityTransition.Builder()
                    .setActivityType(activity)
                    .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_EXIT)
                    .build()
            )
        } + ActivityTransition.Builder()
            .setActivityType(DetectedActivity.STILL)
            .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
            .build()

        val request = ActivityTransitionRequest(transitions)
        runCatching {
            ActivityRecognition.getClient(this)
                .requestActivityTransitionUpdates(request, transitionPendingIntent())
                .addOnSuccessListener { transitionsRegistered = true }
        }
    }

    @SuppressLint("MissingPermission")
    private fun unregisterActivityTransitions() {
        if (!transitionsRegistered) return
        runCatching {
            ActivityRecognition.getClient(this)
                .removeActivityTransitionUpdates(transitionPendingIntent())
        }
        transitionsRegistered = false
    }

    private fun transitionPendingIntent(): PendingIntent {
        val intent = Intent(this, ActivityTransitionReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(this, 2002, intent, flags)
    }

    private fun startForegroundCompat(notification: Notification, fromUi: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val canUseLocationType = hasLocationPermission() && (fromUi || hasBackgroundLocationPermission())
            val serviceType = if (canUseLocationType) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
            }
            try {
                startForeground(NOTIFICATION_ID, notification, serviceType)
            } catch (_: SecurityException) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        when (event?.sensor?.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val totalSinceBoot = event.values.firstOrNull() ?: return
                val delta = repository.recordHardwareSensorReading(totalSinceBoot)
                if (delta > 0) {
                    walkTracker.onStepDelta(delta)
                }
                updateNotification(currentTodaySteps())
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                if (repository.isInVehicle()) return
                walkTracker.onStepDetectedPing()
                detectorFlushCounter++
                if (detectorFlushCounter >= 2) {
                    detectorFlushCounter = 0
                    flushHardwareStepCounter()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        unregisterActivityTransitions()
        walkTracker.stop()
        sensorManager.unregisterListener(this)
        sensorsRegistered = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun currentTodaySteps(): Int {
        val today = LocalDate.now().toString()
        return repository.entries.value.firstOrNull { it.date == today }?.steps ?: 0
    }

    private fun hasActivityPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun hasBackgroundLocationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Automatic Step & Route Tracking",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps pocket step counting and automatic walk route mapping active."
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification(todaySteps: Int) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(todaySteps))
    }

    private fun buildNotification(todaySteps: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val goal = repository.dailyGoal.value
        val formattedSteps = NumberFormat.getIntegerInstance().format(todaySteps)
        val formattedGoal = NumberFormat.getIntegerInstance().format(goal)
        val liveWalk = repository.liveWalk.value

        val statusLine = when {
            repository.isInVehicle() -> "Vehicle detected • ignoring road bumps"
            liveWalk.isRecording -> {
                val km = "%.2f km".format(liveWalk.distanceMeters / 1000.0)
                "Mapping walk ($km, ${liveWalk.points.size} pts) • Goal $formattedGoal"
            }
            hasLocationPermission() -> "Pocket & route auto-tracking • Goal $formattedGoal"
            else -> "Pocket tracking active • Allow location for maps"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("$formattedSteps steps today")
            .setContentText(statusLine)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "traillog_step_service"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.traillog.steps.STOP_SERVICE"
        private const val ACTION_WALK_ENTER = "com.traillog.steps.WALK_ENTER"
        private const val ACTION_WALK_EXIT = "com.traillog.steps.WALK_EXIT"
        private const val ACTION_VEHICLE_STATE = "com.traillog.steps.VEHICLE_STATE"
        private const val ACTION_FLUSH = "com.traillog.steps.FLUSH"
        private const val ACTION_FORCE_FINISH = "com.traillog.steps.FORCE_FINISH"
        private const val ACTION_FORCE_START = "com.traillog.steps.FORCE_START"
        private const val EXTRA_FROM_UI = "from_ui"
        private const val EXTRA_IN_VEHICLE = "in_vehicle"

        fun start(context: Context, fromUi: Boolean = false) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                putExtra(EXTRA_FROM_UI, fromUi)
            }
            context.startForegroundService(intent)
        }

        fun flushNow(context: Context) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_FLUSH
                putExtra(EXTRA_FROM_UI, true)
            }
            context.startForegroundService(intent)
        }

        fun notifyWalkTransition(context: Context, started: Boolean, fromUi: Boolean = false) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = if (started) ACTION_WALK_ENTER else ACTION_WALK_EXIT
                putExtra(EXTRA_FROM_UI, fromUi)
            }
            context.startForegroundService(intent)
        }

        fun notifyVehicleState(context: Context, inVehicle: Boolean) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_VEHICLE_STATE
                putExtra(EXTRA_IN_VEHICLE, inVehicle)
            }
            context.startForegroundService(intent)
        }

        fun forceStartWalk(context: Context) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_FORCE_START
                putExtra(EXTRA_FROM_UI, true)
            }
            context.startForegroundService(intent)
        }

        fun forceFinishWalk(context: Context) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_FORCE_FINISH
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, StepCounterService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
