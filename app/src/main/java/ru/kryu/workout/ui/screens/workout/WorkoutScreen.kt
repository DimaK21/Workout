package ru.kryu.workout.ui.screens.workout

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline
import ru.kryu.workout.R
import ru.kryu.workout.data.models.IntervalTimer
import ru.kryu.workout.domain.models.WorkoutState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    onBack: () -> Unit,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var hasLocationPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions.values.all { it }
    }

    LaunchedEffect(Unit) {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.timer?.title ?: stringResource(R.string.workout)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            uiState.timer?.let { timer ->
                IntervalsBar(
                    timer = timer,
                    workoutState = uiState.workoutState
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.total_time, formatTime(timer.totalTime)),
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                TabRow(selectedTabIndex = if (uiState.selectedTab == Tab.TIMER) 0 else 1) {
                    Tab(
                        selected = uiState.selectedTab == Tab.TIMER,
                        onClick = { viewModel.switchTab(Tab.TIMER) },
                        text = { Text(stringResource(R.string.tab_timer)) }
                    )
                    Tab(
                        selected = uiState.selectedTab == Tab.MAP,
                        onClick = { viewModel.switchTab(Tab.MAP) },
                        text = { Text(stringResource(R.string.tab_map)) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    when (uiState.selectedTab) {
                        Tab.TIMER -> TimerContent(
                            timer = timer,
                            workoutState = uiState.workoutState
                        )
                        Tab.MAP -> OsmMapContent(track = uiState.track)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val isRunning = uiState.workoutState is WorkoutState.Running
                Button(
                    onClick = {
                        if (isRunning) {
                            viewModel.stopWorkout()
                        } else {
                            viewModel.resetWorkout()
                            viewModel.startWorkout()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    ),
                    enabled = hasLocationPermission
                ) {
                    Text(stringResource(if (isRunning) R.string.stop else R.string.start))
                }
            }
        }
    }
}

@Composable
fun IntervalsBar(
    timer: IntervalTimer,
    workoutState: WorkoutState
) {
    val currentIndex = when (workoutState) {
        is WorkoutState.Running -> workoutState.currentIntervalIndex
        else -> -1
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(timer.intervals) { index, interval ->
            val widthFraction = interval.time.toFloat() / timer.totalTime
            val color = when {
                index < currentIndex -> Color.Gray
                index == currentIndex -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.primaryContainer
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width((widthFraction * 400).dp.coerceAtLeast(40.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
                Text(
                    text = formatTime(interval.time),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun TimerContent(
    timer: IntervalTimer,
    workoutState: WorkoutState
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (workoutState) {
            WorkoutState.Idle -> {
                Text(
                    text = stringResource(R.string.press_start),
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            is WorkoutState.Running -> {
                val interval = timer.intervals.getOrNull(workoutState.currentIntervalIndex)
                interval?.let {
                    Text(
                        text = it.title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val remaining = it.time - workoutState.elapsedInInterval
                    Text(
                        text = formatTime(remaining),
                        style = MaterialTheme.typography.displayLarge
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.elapsed, formatTime(workoutState.totalElapsed)),
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.interval_of, workoutState.currentIntervalIndex + 1, timer.intervals.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is WorkoutState.Stopped -> {
                Text(
                    text = stringResource(R.string.workout_finished),
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.time_format, formatTime(workoutState.totalElapsed)),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
    }
}

@Composable
fun OsmMapContent(track: List<GeoPoint>) {
    val context = LocalContext.current

    DisposableEffect(Unit) {
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        onDispose { }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(55.7558, 37.6173))
        }
    }

    LaunchedEffect(track) {
        mapView.overlays.removeAll { it is Polyline }

        if (track.isNotEmpty()) {
            mapView.controller.setCenter(track.last())

            if (track.size >= 2) {
                val polyline = Polyline().apply {
                    setPoints(track)
                    outlinePaint.color = Color.Blue.toArgb()
                    outlinePaint.strokeWidth = 8f
                }
                mapView.overlays.add(polyline)
            }
        }
        mapView.invalidate()
    }

    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize()
    )
}

private fun formatTime(seconds: Int): String {
    val minutes = seconds / 60
    val secs = seconds % 60
    return "%d:%02d".format(minutes, secs)
}
