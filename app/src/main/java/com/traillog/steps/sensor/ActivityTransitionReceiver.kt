package com.traillog.steps.sensor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import com.traillog.steps.data.StepRepository

class ActivityTransitionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ActivityTransitionResult.hasResult(intent)) return
        val result = ActivityTransitionResult.extractResult(intent) ?: return
        val repository = StepRepository.getInstance(context)
        if (!repository.trackingEnabled.value) return

        for (event in result.transitionEvents) {
            val isVehicle = event.activityType == DetectedActivity.IN_VEHICLE ||
                event.activityType == DetectedActivity.ON_BICYCLE

            if (isVehicle) {
                val entering = event.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER
                StepCounterService.notifyVehicleState(context, inVehicle = entering)
                continue
            }

            val isWalkActivity = event.activityType == DetectedActivity.WALKING ||
                event.activityType == DetectedActivity.ON_FOOT ||
                event.activityType == DetectedActivity.RUNNING

            if (isWalkActivity && event.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER) {
                StepCounterService.notifyVehicleState(context, inVehicle = false)
                StepCounterService.notifyWalkTransition(context, started = true)
            } else if (
                (isWalkActivity && event.transitionType == ActivityTransition.ACTIVITY_TRANSITION_EXIT) ||
                (event.activityType == DetectedActivity.STILL &&
                    event.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER)
            ) {
                if (event.activityType == DetectedActivity.STILL) {
                    StepCounterService.notifyVehicleState(context, inVehicle = false)
                }
                StepCounterService.notifyWalkTransition(context, started = false)
            }
        }
    }
}
