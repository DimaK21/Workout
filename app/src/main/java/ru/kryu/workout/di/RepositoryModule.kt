package ru.kryu.workout.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.kryu.workout.data.repository.TimerRepository
import ru.kryu.workout.data.repository.TimerRepositoryImpl
import ru.kryu.workout.domain.feedback.HapticFeedback
import ru.kryu.workout.domain.feedback.HapticFeedbackImpl
import ru.kryu.workout.domain.location.LocationTracker
import ru.kryu.workout.domain.location.LocationTrackerImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTimerRepository(impl: TimerRepositoryImpl): TimerRepository

    @Binds
    @Singleton
    abstract fun bindLocationTracker(impl: LocationTrackerImpl): LocationTracker

    @Binds
    @Singleton
    abstract fun bindHapticFeedback(impl: HapticFeedbackImpl): HapticFeedback
}
