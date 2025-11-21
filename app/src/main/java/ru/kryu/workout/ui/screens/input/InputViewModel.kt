package ru.kryu.workout.ui.screens.input

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.kryu.workout.R
import ru.kryu.workout.data.repository.TimerHolder
import ru.kryu.workout.data.repository.TimerRepository
import javax.inject.Inject

data class InputUiState(
    val timerId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val shouldNavigate: Boolean = false
)

@HiltViewModel
class InputViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TimerRepository,
    private val timerHolder: TimerHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        InputUiState(timerId = context.getString(R.string.default_workout_id))
    )
    val uiState: StateFlow<InputUiState> = _uiState.asStateFlow()

    fun updateTimerId(id: String) {
        _uiState.value = _uiState.value.copy(timerId = id, error = null)
    }

    fun loadTimer() {
        val id = _uiState.value.timerId.toIntOrNull()
        if (id == null) {
            _uiState.value = _uiState.value.copy(error = context.getString(R.string.invalid_id))
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            repository.loadTimer(id).fold(
                onSuccess = { timer ->
                    timerHolder.currentTimer = timer
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        shouldNavigate = true
                    )
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: context.getString(R.string.loading_error)
                    )
                }
            )
        }
    }

    fun onNavigated() {
        _uiState.value = _uiState.value.copy(shouldNavigate = false)
    }
}
