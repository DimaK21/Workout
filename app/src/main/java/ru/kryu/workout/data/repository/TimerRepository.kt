package ru.kryu.workout.data.repository

import ru.kryu.workout.data.api.TimerApiService
import ru.kryu.workout.data.models.IntervalTimer
import javax.inject.Inject

interface TimerRepository {
    suspend fun loadTimer(id: Int): Result<IntervalTimer>
}

class TimerRepositoryImpl @Inject constructor(
    private val apiService: TimerApiService
) : TimerRepository {
    override suspend fun loadTimer(id: Int): Result<IntervalTimer> {
        return try {
            val response = apiService.getTimer(id)
            Result.success(response.timer)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
