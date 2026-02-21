package com.example.geofencetimesheet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import com.example.geofencetimesheet.models.GeofenceLog
import com.example.geofencetimesheet.persistence.AppDatabase
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return

        if (geofencingEvent.hasError()) {
            val errorMessage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.errorCode)
            Log.e("GeofenceReceiver", errorMessage)
            return
        }

        val geofenceTransition = geofencingEvent.geofenceTransition
        val transitionType = when (geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "ENTER"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "EXIT"
            Geofence.GEOFENCE_TRANSITION_DWELL -> "DWELL"
            else -> "UNKNOWN"
        }

        if (transitionType != "UNKNOWN") {
            val triggeringGeofences = geofencingEvent.triggeringGeofences ?: emptyList()

            triggeringGeofences.forEach { geofence ->
                val message = "$transitionType geofence: ${geofence.requestId}"
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                Log.i("GeofenceReceiver", message)

                // Log to database
                val log = GeofenceLog(
                    geofenceName = geofence.requestId,
                    transitionType = transitionType
                )
                val dao = AppDatabase.getDatabase(context).geofenceDao()
                CoroutineScope(Dispatchers.IO).launch {
                    dao.insertLog(log)
                }
            }
            
            // Send broadcast to update UI text
            val uiIntent = Intent("com.example.geofencetimesheet.GEOFENCE_UPDATE")
            val statusMessage = if (triggeringGeofences.isNotEmpty()) {
                "$transitionType: ${triggeringGeofences.first().requestId}"
            } else {
                "Unknown transition"
            }
            uiIntent.putExtra("status", statusMessage)
            context.sendBroadcast(uiIntent)
        }
    }
}
