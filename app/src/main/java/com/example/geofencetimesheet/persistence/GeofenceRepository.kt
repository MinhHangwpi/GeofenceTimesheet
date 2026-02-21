package com.example.geofencetimesheet.persistence

import com.example.geofencetimesheet.models.GeofenceEntity
import com.example.geofencetimesheet.models.GeofenceLog
import kotlinx.coroutines.flow.Flow

/**
 * Interface for Geofence data operations. 
 * This allows us to easily swap between Room and Firestore in the future.
 */
interface GeofenceRepository {
    fun getAllGeofences(): Flow<List<GeofenceEntity>>
    suspend fun insertGeofence(geofence: GeofenceEntity)
    suspend fun updateGeofence(geofence: GeofenceEntity)
    suspend fun deleteGeofence(id: Long)

    // Log operations
    fun getAllLogs(): Flow<List<GeofenceLog>>
    suspend fun insertLog(log: GeofenceLog)
}

class RoomGeofenceRepository(private val geofenceDao: GeofenceDao) : GeofenceRepository {
    override fun getAllGeofences(): Flow<List<GeofenceEntity>> = geofenceDao.getAllGeofences()
    
    override suspend fun insertGeofence(geofence: GeofenceEntity) {
        geofenceDao.insertGeofence(geofence)
    }

    override suspend fun updateGeofence(geofence: GeofenceEntity) {
        geofenceDao.insertGeofence(geofence) // Room @Insert(onConflict = REPLACE) handles update
    }

    override suspend fun deleteGeofence(id: Long) {
        geofenceDao.deleteGeofence(id)
    }

    // Log operations
    override fun getAllLogs(): Flow<List<GeofenceLog>> = geofenceDao.getAllLogs()

    override suspend fun insertLog(log: GeofenceLog) {
        geofenceDao.insertLog(log)
    }
}
