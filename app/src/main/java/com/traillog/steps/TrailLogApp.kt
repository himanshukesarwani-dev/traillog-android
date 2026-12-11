package com.traillog.steps

import android.app.Application
import com.traillog.steps.data.StepRepository
import com.traillog.steps.sensor.StepSnapshotWorker

class TrailLogApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val repository = StepRepository.getInstance(this)
        if (repository.trackingEnabled.value) {
            StepSnapshotWorker.schedule(this)
        }
    }
}
