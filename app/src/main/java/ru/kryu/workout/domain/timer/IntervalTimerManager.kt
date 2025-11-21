package ru.kryu.workout.domain.timer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.kryu.workout.data.models.Interval
import ru.kryu.workout.domain.feedback.HapticFeedback
import ru.kryu.workout.domain.models.WorkoutState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IntervalTimerManager @Inject constructor(
    private val hapticFeedback: HapticFeedback
) {
    private val _state = MutableStateFlow<WorkoutState>(WorkoutState.Idle)
    val state: StateFlow<WorkoutState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var intervals: List<Interval> = emptyList()

    fun start(intervals: List<Interval>, scope: CoroutineScope, startFromState: WorkoutState? = null) {
        this.intervals = intervals
        timerJob?.cancel()

        val initialIndex: Int
        val initialElapsedInInterval: Int
        val initialTotalElapsed: Int

        when (startFromState) {
            is WorkoutState.Running -> {
                initialIndex = startFromState.currentIntervalIndex
                initialElapsedInInterval = startFromState.elapsedInInterval
                initialTotalElapsed = startFromState.totalElapsed
            }
            else -> {
                initialIndex = 0
                initialElapsedInInterval = 0
                initialTotalElapsed = 0
                hapticFeedback.playStart()
            }
        }

        timerJob = scope.launch {
            var currentIndex = initialIndex
            var elapsedInInterval = initialElapsedInInterval
            var totalElapsed = initialTotalElapsed

            while (currentIndex < intervals.size) {
                val interval = intervals[currentIndex]

                while (elapsedInInterval < interval.time) {
                    _state.value = WorkoutState.Running(
                        currentIntervalIndex = currentIndex,
                        elapsedInInterval = elapsedInInterval,
                        totalElapsed = totalElapsed
                    )
                    delay(1000)
                    elapsedInInterval++
                    totalElapsed++
                }

                currentIndex++
                elapsedInInterval = 0

                if (currentIndex < intervals.size) {
                    hapticFeedback.playStart()
                }
            }

            hapticFeedback.playFinish()
            _state.value = WorkoutState.Stopped(totalElapsed)
        }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        val currentState = _state.value
        val totalElapsed = when (currentState) {
            is WorkoutState.Running -> currentState.totalElapsed
            is WorkoutState.Stopped -> currentState.totalElapsed
            WorkoutState.Idle -> 0
        }
        _state.value = WorkoutState.Stopped(totalElapsed)
    }

    fun reset() {
        timerJob?.cancel()
        timerJob = null
        _state.value = WorkoutState.Idle
    }

    fun getCurrentState(): WorkoutState = _state.value
}
