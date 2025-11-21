package ru.kryu.workout.domain.models

import org.osmdroid.util.GeoPoint

sealed interface WorkoutState {
    object Idle : WorkoutState
    data class Running(
        val currentIntervalIndex: Int,
        val elapsedInInterval: Int,
        val totalElapsed: Int
    ) : WorkoutState
    data class Stopped(
        val totalElapsed: Int
    ) : WorkoutState
}

data class WorkoutData(
    val state: WorkoutState,
    val timerId: Int,
    val title: String,
    val totalTime: Int,
    val intervals: List<IntervalData>,
    val track: List<GeoPoint>
)

data class IntervalData(
    val title: String,
    val time: Int
)
