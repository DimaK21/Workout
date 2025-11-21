package ru.kryu.workout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import ru.kryu.workout.ui.navigation.WorkoutNavHost
import ru.kryu.workout.ui.theme.WorkoutTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorkoutTheme {
                val navController = rememberNavController()
                WorkoutNavHost(navController = navController)
            }
        }
    }
}
