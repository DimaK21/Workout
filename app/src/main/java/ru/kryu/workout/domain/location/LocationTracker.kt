package ru.kryu.workout.domain.location

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import org.osmdroid.util.GeoPoint
import javax.inject.Inject
import javax.inject.Singleton

interface LocationTracker {
    fun startTracking(): Flow<GeoPoint>
    fun stopTracking()
    fun getCurrentTrack(): List<GeoPoint>
    fun clearTrack()
    val track: StateFlow<List<GeoPoint>>
}

@Singleton
class LocationTrackerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : LocationTracker {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _track = MutableStateFlow<List<GeoPoint>>(emptyList())
    override val track: StateFlow<List<GeoPoint>> = _track.asStateFlow()

    private var locationCallback: LocationCallback? = null
    private var isTracking = false

    @SuppressLint("MissingPermission")
    override fun startTracking(): Flow<GeoPoint> = callbackFlow {
        if (isTracking) {
            close()
            return@callbackFlow
        }

        isTracking = true

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            2000L
        ).setMinUpdateIntervalMillis(1000L).build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    val geoPoint = GeoPoint(location.latitude, location.longitude)
                    _track.value = _track.value + geoPoint
                    trySend(geoPoint)
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )

        awaitClose {
            stopTracking()
        }
    }

    override fun stopTracking() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        locationCallback = null
        isTracking = false
    }

    override fun getCurrentTrack(): List<GeoPoint> = _track.value

    override fun clearTrack() {
        _track.value = emptyList()
    }
}
