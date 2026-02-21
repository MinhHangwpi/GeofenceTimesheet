package com.example.geofencetimesheet.models

import android.annotation.SuppressLint
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.geofencetimesheet.GeofenceBroadcastReceiver
import com.example.geofencetimesheet.persistence.AppDatabase
import com.example.geofencetimesheet.persistence.GeofenceRepository
import com.example.geofencetimesheet.persistence.RoomGeofenceRepository
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GeofenceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GeofenceRepository
    val allGeofences: StateFlow<List<GeofenceEntity>>
    val allLogs: StateFlow<List<GeofenceLog>>
    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(application)
    
    private val _geofenceStatus = MutableStateFlow("Waiting for transition...")
    val geofenceStatus: StateFlow<String> = _geofenceStatus.asStateFlow()

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(application, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            application,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    init {
        val geofenceDao = AppDatabase.getDatabase(application).geofenceDao()
        repository = RoomGeofenceRepository(geofenceDao)
        allGeofences = repository.getAllGeofences()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
        allLogs = repository.getAllLogs()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    fun updateStatus(status: String) {
        _geofenceStatus.value = status
    }

    @SuppressLint("MissingPermission")
    fun addGeofence(name: String, latitude: Double, longitude: Double, radius: Float, dwellTime: Int) {
        viewModelScope.launch {
            val newGeofence = GeofenceEntity(
                name = name,
                latitude = latitude,
                longitude = longitude,
                radius = radius,
                dwellTime = dwellTime
            )
            repository.insertGeofence(newGeofence)
            registerGeofenceOnPlayServices(newGeofence)
        }
    }

    @SuppressLint("MissingPermission")
    fun updateGeofence(oldGeofence: GeofenceEntity, updatedGeofence: GeofenceEntity) {
        viewModelScope.launch {
            repository.updateGeofence(updatedGeofence)
            
            // If name (RequestId) changed, remove the old one and add the new one
            if (oldGeofence.name != updatedGeofence.name) {
                geofencingClient.removeGeofences(listOf(oldGeofence.name))
            }
            registerGeofenceOnPlayServices(updatedGeofence)
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerGeofenceOnPlayServices(geofenceEntity: GeofenceEntity) {
        val transitionTypes = if (geofenceEntity.dwellTime > 0) {
            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT or Geofence.GEOFENCE_TRANSITION_DWELL
        } else {
            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT
        }

        val geofenceBuilder = Geofence.Builder()
            .setRequestId(geofenceEntity.name)
            .setCircularRegion(geofenceEntity.latitude, geofenceEntity.longitude, geofenceEntity.radius)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(transitionTypes)

        if (geofenceEntity.dwellTime > 0) {
            geofenceBuilder.setLoiteringDelay(geofenceEntity.dwellTime)
        }

        val geofence = geofenceBuilder.build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        geofencingClient.addGeofences(request, geofencePendingIntent)
    }

    fun deleteGeofence(geofence: GeofenceEntity) {
        viewModelScope.launch {
            repository.deleteGeofence(geofence.id)
            geofencingClient.removeGeofences(listOf(geofence.name))
        }
    }
}
