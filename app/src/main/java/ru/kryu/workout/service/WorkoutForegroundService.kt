package ru.kryu.workout.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.kryu.workout.MainActivity
import ru.kryu.workout.R
import ru.kryu.workout.data.models.Interval
import ru.kryu.workout.data.repository.TimerHolder
import ru.kryu.workout.domain.feedback.HapticFeedback
import ru.kryu.workout.domain.location.LocationTracker
import ru.kryu.workout.domain.models.WorkoutState
import ru.kryu.workout.domain.timer.IntervalTimerManager
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutForegroundService : Service() {

    @Inject
    lateinit var timerManager: IntervalTimerManager

    @Inject
    lateinit var hapticFeedback: HapticFeedback

    @Inject
    lateinit var locationTracker: LocationTracker

    @Inject
    lateinit var timerHolder: TimerHolder

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_TIMER_TITLE = "EXTRA_TIMER_TITLE"
        private const val CHANNEL_ID = "workout_channel"
        private const val NOTIFICATION_ID = 1
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_TIMER_TITLE) ?: getString(R.string.workout)
                startForegroundWorkout(title)
            }
            ACTION_STOP -> {
                stopWorkout()
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWorkout(title: String) {
        val notification = createNotification(title, getString(R.string.workout_started))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        serviceScope.launch {
            locationTracker.startTracking().launchIn(serviceScope)
        }

        val timer = timerHolder.currentTimer
        if (timer != null) {
            startTimerInService(timer.intervals)
        }

        timerManager.state.onEach { state ->
            updateNotification(title, state)
        }.launchIn(serviceScope)
    }

    private fun startTimerInService(intervals: List<Interval>) {
        val currentState = timerManager.getCurrentState()

        if (currentState is WorkoutState.Running) {
            timerManager.start(intervals, serviceScope, currentState)
        } else {
            timerManager.start(intervals, serviceScope)
        }
    }

    private fun stopWorkout() {
        timerManager.stop()
        locationTracker.stopTracking()
    }

    private fun updateNotification(title: String, state: WorkoutState) {
        val text = when (state) {
            WorkoutState.Idle -> getString(R.string.waiting)
            is WorkoutState.Running -> {
                val minutes = state.totalElapsed / 60
                val seconds = state.totalElapsed % 60
                getString(R.string.interval_of, state.currentIntervalIndex + 1, timerHolder.currentTimer?.intervals?.size ?: 0) +
                        " - ${minutes}:${"%02d".format(seconds)}"
            }
            is WorkoutState.Stopped -> {
                val minutes = state.totalElapsed / 60
                val seconds = state.totalElapsed % 60
                getString(R.string.finished, "${minutes}:${"%02d".format(seconds)}")
            }
        }

        val notification = createNotification(title, text)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotification(title: String, text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_description)
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
