package com.example.geofencetimesheet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.geofencetimesheet.ui.GeofenceScreen
import com.example.geofencetimesheet.ui.theme.GeofenceTimesheetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeofenceTimesheetTheme {
                GeofenceScreen()
            }
        }
    }
}
