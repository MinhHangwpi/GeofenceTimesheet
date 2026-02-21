package com.example.geofencetimesheet.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.geofencetimesheet.models.GeofenceEntity
import com.example.geofencetimesheet.models.GeofenceLog
import com.example.geofencetimesheet.models.GeofenceViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun GeofenceScreen(viewModel: GeofenceViewModel = viewModel()) {
    val geofences by viewModel.allGeofences.collectAsState()
    val logs by viewModel.allLogs.collectAsState()
    val status by viewModel.geofenceStatus.collectAsState()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var geofenceToEdit by remember { mutableStateOf<GeofenceEntity?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Register receiver to update UI status
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                intent?.getStringExtra("status")?.let {
                    viewModel.updateStatus(it)
                }
            }
        }
        val filter = IntentFilter("com.example.geofencetimesheet.GEOFENCE_UPDATE")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    // Permission handling (Basic)
    val locationPermissionState = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("Geofence Timesheet") }) },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Geofence")
                }
            }
        },
        bottomBar = {
            Column {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.LocationOn, contentDescription = "Geofences") },
                        label = { Text("Geofences") },
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.History, contentDescription = "Logs") },
                        label = { Text("Logs") },
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 }
                    )
                }
                Surface(
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Status: $status",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            if (!locationPermissionState.status.isGranted) {
                Button(onClick = { locationPermissionState.launchPermissionRequest() }) {
                    Text("Grant Location Permission")
                }
            }

            if (showAddDialog) {
                AddGeofenceDialog(
                    onDismiss = { showAddDialog = false },
                    onAddGeofence = { name, lat, lng, rad, dwell ->
                        viewModel.addGeofence(name, lat, lng, rad, dwell)
                        showAddDialog = false
                    }
                )
            }

            geofenceToEdit?.let { geofence ->
                EditGeofenceDialog(
                    geofence = geofence,
                    onDismiss = { geofenceToEdit = null },
                    onSave = { updatedGeofence ->
                        viewModel.updateGeofence(geofence, updatedGeofence)
                        geofenceToEdit = null
                    }
                )
            }

            if (selectedTab == 0) {
                LazyColumn {
                    items(geofences) { geofence ->
                        GeofenceItem(
                            geofence = geofence,
                            onDelete = { viewModel.deleteGeofence(geofence) },
                            onEdit = { geofenceToEdit = it }
                        )
                    }
                }
            } else {
                LazyColumn {
                    items(logs) { log ->
                        LogItem(log)
                    }
                }
            }
        }
    }
}

@Composable
fun AddGeofenceDialog(
    onDismiss: () -> Unit,
    onAddGeofence: (String, Double, Double, Float, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("") }
    var dwellTime by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Geofence") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Location Name") })
                OutlinedTextField(value = latitude, onValueChange = { latitude = it }, label = { Text("Latitude") })
                OutlinedTextField(value = longitude, onValueChange = { longitude = it }, label = { Text("Longitude") })
                OutlinedTextField(value = radius, onValueChange = { radius = it }, label = { Text("Radius (meters)") })
                OutlinedTextField(value = dwellTime, onValueChange = { dwellTime = it }, label = { Text("Dwell Time (seconds)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                val lat = latitude.toDoubleOrNull() ?: 0.0
                val lng = longitude.toDoubleOrNull() ?: 0.0
                val rad = radius.toFloatOrNull() ?: 100f
                val dwell = (dwellTime.toIntOrNull() ?: 0) * 1000 // to milliseconds
                if (name.isNotBlank()) {
                    onAddGeofence(name, lat, lng, rad, dwell)
                }
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditGeofenceDialog(
    geofence: GeofenceEntity,
    onDismiss: () -> Unit,
    onSave: (GeofenceEntity) -> Unit
) {
    var name by remember { mutableStateOf(geofence.name) }
    var latitude by remember { mutableStateOf(geofence.latitude.toString()) }
    var longitude by remember { mutableStateOf(geofence.longitude.toString()) }
    var radius by remember { mutableStateOf(geofence.radius.toString()) }
    var dwellTime by remember { mutableStateOf((geofence.dwellTime / 1000).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Geofence") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Location Name") })
                OutlinedTextField(value = latitude, onValueChange = { latitude = it }, label = { Text("Latitude") })
                OutlinedTextField(value = longitude, onValueChange = { longitude = it }, label = { Text("Longitude") })
                OutlinedTextField(value = radius, onValueChange = { radius = it }, label = { Text("Radius (meters)") })
                OutlinedTextField(value = dwellTime, onValueChange = { dwellTime = it }, label = { Text("Dwell Time (seconds)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                val lat = latitude.toDoubleOrNull() ?: geofence.latitude
                val lng = longitude.toDoubleOrNull() ?: geofence.longitude
                val rad = radius.toFloatOrNull() ?: geofence.radius
                val dwell = (dwellTime.toIntOrNull() ?: 0) * 1000
                val updatedGeofence = geofence.copy(
                    name = name,
                    latitude = lat,
                    longitude = lng,
                    radius = rad,
                    dwellTime = dwell
                )
                onSave(updatedGeofence)
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun GeofenceItem(geofence: GeofenceEntity, onDelete: () -> Unit, onEdit: (GeofenceEntity) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onEdit(geofence) }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = geofence.name, style = MaterialTheme.typography.titleMedium)
                Text(text = "Lat: ${geofence.latitude}, Lng: ${geofence.longitude}", style = MaterialTheme.typography.bodySmall)
                Text(text = "Radius: ${geofence.radius}m | Dwell: ${geofence.dwellTime / 1000}s", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}

@Composable
fun LogItem(log: GeofenceLog) {
    val dateFormat = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())
    val dateString = dateFormat.format(Date(log.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = log.geofenceName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = log.transitionType,
                    style = MaterialTheme.typography.labelLarge,
                    color = when (log.transitionType) {
                        "ENTER" -> MaterialTheme.colorScheme.primary
                        "EXIT" -> MaterialTheme.colorScheme.error
                        "DWELL" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Text(text = dateString, style = MaterialTheme.typography.bodySmall)
        }
    }
}
