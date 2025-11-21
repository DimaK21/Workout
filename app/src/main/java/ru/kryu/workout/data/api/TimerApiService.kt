package ru.kryu.workout.data.api

import retrofit2.http.GET
import retrofit2.http.Path
import ru.kryu.workout.data.models.TimerResponse

interface TimerApiService {
    @GET("api/v2/interval-timers/{id}")
    suspend fun getTimer(@Path("id") id: Int): TimerResponse
}
