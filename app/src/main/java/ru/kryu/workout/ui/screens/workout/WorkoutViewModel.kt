package ru.kryu.workout.ui.screens.workout

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.osmdroid.util.GeoPoint
import ru.kryu.workout.data.models.IntervalTimer
import ru.kryu.workout.data.repository.TimerHolder
import ru.kryu.workout.domain.location.LocationTracker
import ru.kryu.workout.domain.models.WorkoutState
import ru.kryu.workout.domain.timer.IntervalTimerManager
import ru.kryu.workout.service.WorkoutForegroundService
import javax.inject.Inject

enum class Tab { TIMER, MAP }

data class WorkoutUiState(
    val timer: IntervalTimer? = null,
    val workoutState: WorkoutState = WorkoutState.Idle,
    val selectedTab: Tab = Tab.TIMER,
    val track: List<GeoPoint> = emptyList()
)

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timerManager: IntervalTimerManager,
    private val locationTracker: LocationTracker,
    private val timerHolder: TimerHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    init {
        _uiState.value = _uiState.value.copy(timer = timerHolder.currentTimer)

        // Observe timer state from the singleton manager (updated by service)
        timerManager.state.onEach { state ->
            _uiState.value = _uiState.value.copy(workoutState = state)
        }.launchIn(viewModelScope)

        // Observe location track from singleton tracker (updated by service)
        locationTracker.track.onEach { track ->
            _uiState.value = _uiState.value.copy(track = track)
        }.launchIn(viewModelScope)
    }

    fun setTimer(timer: IntervalTimer) {
        _uiState.value = _uiState.value.copy(timer = timer)
    }

    fun startWorkout() {
        val timer = _uiState.value.timer ?: return

        locationTracker.clearTrack()
        timerManager.reset()

        // Start workout in foreground service
        val intent = Intent(context, WorkoutForegroundService::class.java).apply {
            action = WorkoutForegroundService.ACTION_START
            putExtra(WorkoutForegroundService.EXTRA_TIMER_TITLE, timer.title)
        }
        context.startForegroundService(intent)
    }

    fun stopWorkout() {
        val intent = Intent(context, WorkoutForegroundService::class.java).apply {
            action = WorkoutForegroundService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun switchTab(tab: Tab) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    fun resetWorkout() {
        timerManager.reset()
        locationTracker.clearTrack()
    }
}
