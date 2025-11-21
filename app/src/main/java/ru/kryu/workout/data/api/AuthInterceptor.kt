package ru.kryu.workout.data.api

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("App-Token", ApiConstants.APP_TOKEN)
            .addHeader("Authorization", "Bearer ${ApiConstants.AUTH_TOKEN}")
            .build()
        return chain.proceed(request)
    }
}
