package ru.kryu.workout.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import ru.kryu.workout.ui.screens.input.InputScreen
import ru.kryu.workout.ui.screens.input.InputViewModel
import ru.kryu.workout.ui.screens.workout.WorkoutScreen
import ru.kryu.workout.ui.screens.workout.WorkoutViewModel

sealed class Screen(val route: String) {
    object Input : Screen("input")
    object Workout : Screen("workout")
}

@Composable
fun WorkoutNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Input.route
    ) {
        composable(Screen.Input.route) {
            val viewModel: InputViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()

            LaunchedEffect(uiState.shouldNavigate) {
                if (uiState.shouldNavigate) {
                    viewModel.onNavigated()
                    navController.navigate(Screen.Workout.route)
                }
            }

            InputScreen(
                onNavigateToWorkout = {},
                viewModel = viewModel
            )
        }
        composable(Screen.Workout.route) {
            val viewModel: WorkoutViewModel = hiltViewModel()

            WorkoutScreen(
                onBack = {
                    viewModel.stopWorkout()
                    navController.popBackStack()
                },
                viewModel = viewModel
            )
        }
    }
}
