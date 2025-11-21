package ru.kryu.workout.data.repository

import ru.kryu.workout.data.models.IntervalTimer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerHolder @Inject constructor() {
    var currentTimer: IntervalTimer? = null
}
