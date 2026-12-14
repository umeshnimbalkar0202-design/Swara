package com.example.ui.screens

import android.media.AudioManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.data.remote.CloudReminder
import com.example.device.DeviceTelemetry
import com.example.device.InstalledAppInfo
import com.example.device.MediaCommand
import com.example.device.SystemPanel
import com.example.services.SwaraGlobalNavAction
import com.example.ui.components.GlassmorphicCard
import com.example.viewmodel.CloudUiState
import com.example.ui.theme.SwaraAmber
import com.example.ui.theme.SwaraCoral
import com.example.ui.theme.SwaraCyan
import com.example.ui.theme.SwaraEmerald
import com.example.ui.theme.SwaraGlassBorder
import com.example.ui.theme.SwaraSurface
import com.example.ui.theme.SwaraTextPrimary
import com.example.ui.theme.SwaraTextSecondary
import com.example.ui.theme.SwaraViolet
import com.example.ui.theme.SwaraVoid
import kotlin.math.roundToInt

@Composable
fun DeviceHubScreen(
    telemetry: DeviceTelemetry,
    installedApps: List<InstalledAppInfo>,
    reminders: List<ReminderEntity>,
    cloudRemindersState: CloudUiState<List<CloudReminder>>,
    isAccessibilityEnabled: Boolean,
    onRefreshApps: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenPanel: (SystemPanel) -> Unit,
    onMediaCommand: (MediaCommand) -> Unit,
    onVolumeChange: (Int, Int) -> Unit,
    onAccessibilityNav: (SwaraGlobalNavAction) -> Unit,
    onAddReminder: (title: String, notes: String, minutes: Long) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onToggleCloudReminder: (CloudReminder) -> Unit,
    onDeleteCloudReminder: (String) -> Unit,
    onCreateCalendarEvent: () -> Unit,
    onOpenEmailDraft: () -> Unit,
    onOpenWebSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var appSearch by remember { mutableStateOf("") }
    var showReminderDialog by remember { mutableStateOf(false) }

    val filteredApps = remember(installedApps, appSearch) {
        if (appSearch.isBlank()) installedApps
        else installedApps.filter { it.label.contains(appSearch.trim(), ignoreCase = true) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Device Command Center",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SwaraTextPrimary
                )
                Text(
                    text = "Real-time Android telemetry, system panels, audio, apps & extensible modules",
                    style = MaterialTheme.typography.bodySmall,
                    color = SwaraTextSecondary
                )
            }

            // Telemetry & Audio Card
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = SwaraEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Power Telemetry", style = MaterialTheme.typography.labelLarge, color = SwaraCyan)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${telemetry.batteryPercent}% • ${telemetry.chargingSource}",
                                style = MaterialTheme.typography.titleMedium,
                                color = SwaraTextPrimary
                            )
                            Text(
                                text = "Thermal: ${telemetry.batteryTempCelsius}°C",
                                style = MaterialTheme.typography.bodySmall,
                                color = SwaraTextSecondary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = SwaraCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Connectivity", style = MaterialTheme.typography.labelLarge, color = SwaraCyan)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = telemetry.networkType,
                                style = MaterialTheme.typography.titleMedium,
                                color = SwaraTextPrimary
                            )
                            Text(
                                text = if (telemetry.isOnline) {
                                    if (telemetry.isMetered) "Online (Metered)" else "Online (Unmetered)"
                                } else "Offline Mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = SwaraTextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = SwaraViolet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Media & Audio Control", style = MaterialTheme.typography.labelLarge, color = SwaraCyan)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Media Volume: ${telemetry.mediaVolume} / ${telemetry.mediaMaxVolume}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SwaraTextSecondary
                    )
                    Slider(
                        value = telemetry.mediaVolume.toFloat(),
                        onValueChange = { onVolumeChange(AudioManager.STREAM_MUSIC, it.roundToInt()) },
                        valueRange = 0f..telemetry.mediaMaxVolume.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(thumbColor = SwaraCyan, activeTrackColor = SwaraCyan),
                        modifier = Modifier.testTag("media_volume_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onMediaCommand(MediaCommand.PREVIOUS) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous track", tint = SwaraTextPrimary)
                        }
                        Button(
                            onClick = { onMediaCommand(MediaCommand.PLAY_PAUSE) },
                            modifier = Modifier.weight(1.4f),
                            colors = ButtonDefaults.buttonColors(containerColor = SwaraCyan, contentColor = SwaraVoid)
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play / Pause", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onMediaCommand(MediaCommand.NEXT) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next track", tint = SwaraTextPrimary)
                        }
                    }
                }
            }

            // System Settings & Accessibility Controls
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Android System Panels", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PanelShortcutButton("Wi-Fi", Icons.Default.Wifi, Modifier.weight(1f)) { onOpenPanel(SystemPanel.WIFI) }
                        PanelShortcutButton("Bluetooth", Icons.Default.Bluetooth, Modifier.weight(1f)) { onOpenPanel(SystemPanel.BLUETOOTH) }
                        PanelShortcutButton("Location", Icons.Default.LocationOn, Modifier.weight(1f)) { onOpenPanel(SystemPanel.LOCATION) }
                        PanelShortcutButton("Settings", Icons.Default.Settings, Modifier.weight(1f)) { onOpenPanel(SystemPanel.SETTINGS) }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isAccessibilityEnabled) "Accessibility Navigation: ACTIVE" else "Accessibility Navigation (Optional Module)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isAccessibilityEnabled) SwaraEmerald else SwaraAmber
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onAccessibilityNav(SwaraGlobalNavAction.HOME) }, modifier = Modifier.weight(1f)) {
                            Text("Home", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onAccessibilityNav(SwaraGlobalNavAction.RECENTS) }, modifier = Modifier.weight(1f)) {
                            Text("Recents", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onAccessibilityNav(SwaraGlobalNavAction.NOTIFICATIONS) }, modifier = Modifier.weight(1f)) {
                            Text("Shades", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Reminders & Productivity Integrations
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Reminders & Extensible Modules", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                        TextButton(onClick = { showReminderDialog = true }, modifier = Modifier.testTag("add_reminder_button")) {
                            Icon(Icons.Default.AddAlert, contentDescription = null, tint = SwaraCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Reminder", color = SwaraCyan)
                        }
                    }
                    if (reminders.isEmpty()) {
                        Text(
                            text = "No active SWARA reminders. Tap 'New Reminder' or ask SWARA by voice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwaraTextSecondary
                        )
                    } else {
                        reminders.forEach { r ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleReminder(r) }) {
                                    Icon(
                                        imageVector = if (r.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "Toggle reminder",
                                        tint = if (r.isCompleted) SwaraEmerald else SwaraCyan
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.title, style = MaterialTheme.typography.bodyMedium, color = SwaraTextPrimary)
                                    if (r.notes.isNotBlank()) {
                                        Text(r.notes, style = MaterialTheme.typography.bodySmall, color = SwaraTextSecondary)
                                    }
                                }
                                IconButton(onClick = { onDeleteReminder(r.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete reminder", tint = SwaraCoral)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (cloudRemindersState) {
                            is CloudUiState.Loading -> "Cloud Reminders: Syncing..."
                            is CloudUiState.Success -> "Cloud Reminders (${cloudRemindersState.data.size} synced)"
                            is CloudUiState.Error -> "Cloud Sync Error: ${cloudRemindersState.message}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (cloudRemindersState is CloudUiState.Error) SwaraCoral else SwaraEmerald
                    )
                    if (cloudRemindersState is CloudUiState.Success && cloudRemindersState.data.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        cloudRemindersState.data.forEach { cRem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleCloudReminder(cRem) }) {
                                    Icon(
                                        imageVector = if (cRem.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "Toggle cloud reminder",
                                        tint = if (cRem.completed) SwaraEmerald else SwaraCyan
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cRem.title, style = MaterialTheme.typography.bodyMedium, color = SwaraTextPrimary)
                                    if (cRem.notes.isNotBlank()) {
                                        Text(cRem.notes, style = MaterialTheme.typography.bodySmall, color = SwaraTextSecondary)
                                    }
                                }
                                IconButton(onClick = { onDeleteCloudReminder(cRem.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete cloud reminder", tint = SwaraCoral)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onCreateCalendarEvent, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Calendar", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = onOpenEmailDraft, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Email", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onOpenWebSearch("Latest technology news") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Web", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Installed Applications Launcher
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Apps, contentDescription = null, tint = SwaraCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Installed Apps (${installedApps.size})", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                        }
                        IconButton(onClick = onRefreshApps) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh installed apps", tint = SwaraTextSecondary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = appSearch,
                        onValueChange = { appSearch = it },
                        placeholder = { Text("Filter installed apps...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_search_input")
                    )
                }
            }

            items(filteredApps, key = { it.packageName }) { app ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SwaraSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, SwaraGlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunchApp(app) }
                        .testTag("launch_app_${app.packageName}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SwaraTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = SwaraTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open ${app.label}",
                            tint = SwaraCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showReminderDialog) {
        var rTitle by remember { mutableStateOf("") }
        var rNotes by remember { mutableStateOf("") }
        var rMinutes by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Schedule SWARA Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rTitle,
                        onValueChange = { rTitle = it },
                        label = { Text("Reminder title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rNotes,
                        onValueChange = { rNotes = it },
                        label = { Text("Notes (optional)") }
                    )
                    OutlinedTextField(
                        value = rMinutes,
                        onValueChange = { if (it.all(Char::isDigit)) rMinutes = it },
                        label = { Text("Alert in minutes") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val mins = rMinutes.toLongOrNull()?.coerceAtLeast(1L) ?: 10L
                        onAddReminder(rTitle, rNotes, mins)
                        showReminderDialog = false
                    },
                    enabled = rTitle.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PanelShortcutButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SwaraSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SwaraGlassBorder),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("panel_${label.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = SwaraCyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = SwaraTextPrimary, maxLines = 1)
        }
    }
}
