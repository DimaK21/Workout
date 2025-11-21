package ru.kryu.workout.data.models

import com.google.gson.annotations.SerializedName

data class TimerResponse(
    val timer: IntervalTimer
)

data class IntervalTimer(
    @SerializedName("timer_id")
    val timerId: Int,
    val title: String,
    @SerializedName("total_time")
    val totalTime: Int,
    val intervals: List<Interval>
)

data class Interval(
    val title: String,
    val time: Int
)
