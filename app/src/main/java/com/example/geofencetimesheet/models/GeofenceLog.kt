package com.example.geofencetimesheet.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "geofence_logs")
data class GeofenceLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val geofenceName: String,
    val transitionType: String,
    val timestamp: Long = System.currentTimeMillis()
)
