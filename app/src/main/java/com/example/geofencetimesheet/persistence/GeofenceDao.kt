package com.example.geofencetimesheet.persistence

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.geofencetimesheet.models.GeofenceEntity
import com.example.geofencetimesheet.models.GeofenceLog
import kotlinx.coroutines.flow.Flow

@Dao
interface GeofenceDao {
    @Query("SELECT * FROM geofences")
    fun getAllGeofences(): Flow<List<GeofenceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeofence(geofence: GeofenceEntity): Long

    @Query("DELETE FROM geofences WHERE id = :id")
    suspend fun deleteGeofence(id: Long): Int

    // Log operations
    @Insert
    suspend fun insertLog(log: GeofenceLog)

    @Query("SELECT * FROM geofence_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<GeofenceLog>>
}
