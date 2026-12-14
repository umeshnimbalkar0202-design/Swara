package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.SwaraSettings
import com.example.device.SystemPanel
import com.example.security.BiometricCapability
import com.example.ui.components.GlassmorphicCard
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
import com.example.voice.VoiceOption

@Composable
fun PermissionsAndSecurityScreen(
    settings: SwaraSettings,
    userEmail: String?,
    availableVoices: List<VoiceOption>,
    biometricCapability: BiometricCapability,
    isAccessibilityEnabled: Boolean,
    isNotificationAccessEnabled: Boolean,
    isDefaultAssistantHeld: Boolean,
    onOpenSystemPanel: (SystemPanel) -> Unit,
    onRequestAssistantRole: () -> Unit,
    onSetPreferredLanguage: (String) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetContinuousConversation: (Boolean) -> Unit,
    onSetWakePhraseEnabled: (Boolean) -> Unit,
    onSetWakePhrase: (String) -> Unit,
    onSetVoiceSpeed: (Float) -> Unit,
    onSetVoicePitch: (Float) -> Unit,
    onSetSelectedVoice: (String) -> Unit,
    onTestVoice: () -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSetRequireAuthSensitive: (Boolean) -> Unit,
    onChangePin: (currentPin: String, newPin: String) -> Boolean,
    onLockNow: () -> Unit,
    onToggleEmergencyDisable: () -> Unit,
    onResetOwner: (currentPin: String) -> Boolean,
    onSignOutGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permTick by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permTick++
    }

    val hasMic = remember(permTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }
    val hasContacts = remember(permTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val hasNotifications = remember(permTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    var showChangePinDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var wakePhraseDraft by remember(settings.wakePhrase) { mutableStateOf(settings.wakePhrase) }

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
                    text = "Control, Voice & Security Shield",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SwaraTextPrimary
                )
                Text(
                    text = "Transparent Android permission hub, voice personality tuning, and one-owner lock",
                    style = MaterialTheme.typography.bodySmall,
                    color = SwaraTextSecondary
                )
            }

            // 1. Permission Dashboard
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Android Permission Dashboard", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "SWARA never bypasses Android permissions. Enable or revoke each capability individually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SwaraTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))

                    PermissionControlRow(
                        icon = Icons.Default.Mic,
                        title = "Microphone (RECORD_AUDIO)",
                        reason = "Needed for tap-to-talk speech recognition and optional foreground wake phrase.",
                        isGranted = hasMic,
                        actionLabel = if (hasMic) "Manage" else "Grant",
                        onAction = {
                            if (hasMic) onOpenSystemPanel(SystemPanel.APP_PERMISSIONS)
                            else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    )

                    PermissionControlRow(
                        icon = Icons.Default.Notifications,
                        title = "Notifications (POST_NOTIFICATIONS)",
                        reason = "Needed on Android 13+ to display local reminder alerts scheduled with SWARA.",
                        isGranted = hasNotifications,
                        actionLabel = if (hasNotifications) "Manage" else "Grant",
                        onAction = {
                            if (hasNotifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                onOpenSystemPanel(SystemPanel.APP_PERMISSIONS)
                            } else {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )

                    PermissionControlRow(
                        icon = Icons.Default.Contacts,
                        title = "Contacts (READ_CONTACTS)",
                        reason = "Optional: lets SWARA look up a contact's number before opening your dialer (always asks confirmation).",
                        isGranted = hasContacts,
                        actionLabel = if (hasContacts) "Manage" else "Grant",
                        onAction = {
                            if (hasContacts) onOpenSystemPanel(SystemPanel.APP_PERMISSIONS)
                            else permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    )

                    PermissionControlRow(
                        icon = Icons.Default.AccessibilityNew,
                        title = "Accessibility Module (Optional)",
                        reason = "Allows owner-commanded Home, Back, Recents, and Notification Shade actions. Never reads screen passwords.",
                        isGranted = isAccessibilityEnabled,
                        actionLabel = if (isAccessibilityEnabled) "Active" else "Configure",
                        onAction = { onOpenSystemPanel(SystemPanel.ACCESSIBILITY) }
                    )

                    PermissionControlRow(
                        icon = Icons.Default.NotificationsActive,
                        title = "Notification Listener (Optional)",
                        reason = "Lets SWARA read a local summary of active notifications when you ask for a briefing.",
                        isGranted = isNotificationAccessEnabled,
                        actionLabel = if (isNotificationAccessEnabled) "Active" else "Configure",
                        onAction = { onOpenSystemPanel(SystemPanel.NOTIFICATION_ACCESS) }
                    )

                    PermissionControlRow(
                        icon = Icons.Default.Assistant,
                        title = "Default Assistant Role (Optional)",
                        reason = "Allows system assistant gesture/button launch where supported by your Android device.",
                        isGranted = isDefaultAssistantHeld,
                        actionLabel = if (isDefaultAssistantHeld) "Held" else "Set Default",
                        onAction = { onRequestAssistantRole() }
                    )
                }
            }

            // 2. Voice, Language & Wake Phrase Configuration
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = SwaraCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Voice & Personality Tuning", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                    }
                    Spacer(Modifier.height(10.dp))

                    Text("Preferred Language", style = MaterialTheme.typography.labelLarge, color = SwaraTextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Auto (English & Hinglish)", "English", "Hindi / Hinglish").forEach { lang ->
                            FilterChip(
                                selected = settings.preferredLanguage == lang,
                                onClick = { onSetPreferredLanguage(lang) },
                                label = { Text(lang) }
                            )
                        }
                    }

                    SettingSwitchRow(
                        title = "Auto-Speak Responses",
                        subtitle = "SWARA reads replies aloud using Android TextToSpeech",
                        checked = settings.autoSpeakResponses,
                        onCheckedChange = onSetAutoSpeak
                    )

                    SettingSwitchRow(
                        title = "Continuous Conversation Loop",
                        subtitle = "Automatically re-arms mic after SWARA finishes speaking while app is open",
                        checked = settings.continuousConversation,
                        onCheckedChange = onSetContinuousConversation
                    )

                    SettingSwitchRow(
                        title = "Foreground Wake Phrase (\"${settings.wakePhrase}\")",
                        subtitle = "Active only while SWARA is open on screen. Android restricts background mic hotword capture for privacy and battery.",
                        checked = settings.wakePhraseEnabled,
                        onCheckedChange = onSetWakePhraseEnabled
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = wakePhraseDraft,
                            onValueChange = { wakePhraseDraft = it },
                            label = { Text("Wake phrase") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSetWakePhrase(wakePhraseDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = SwaraCyan, contentColor = SwaraVoid)
                        ) {
                            Text("Save")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Voice Speed: ${String.format("%.2fx", settings.voiceSpeed)}", style = MaterialTheme.typography.bodySmall, color = SwaraTextSecondary)
                    Slider(
                        value = settings.voiceSpeed,
                        onValueChange = onSetVoiceSpeed,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = SwaraCyan, activeTrackColor = SwaraCyan)
                    )

                    Text("Voice Pitch: ${String.format("%.2fx", settings.voicePitch)}", style = MaterialTheme.typography.bodySmall, color = SwaraTextSecondary)
                    Slider(
                        value = settings.voicePitch,
                        onValueChange = onSetVoicePitch,
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = SwaraViolet, activeTrackColor = SwaraViolet)
                    )

                    if (availableVoices.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Installed Voice Selection", style = MaterialTheme.typography.labelLarge, color = SwaraTextPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableVoices.take(8).forEach { voice ->
                                FilterChip(
                                    selected = settings.selectedVoiceName == voice.name,
                                    onClick = { onSetSelectedVoice(voice.name) },
                                    label = { Text(voice.displayLabel, maxLines = 1) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onTestVoice,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Test SWARA Voice", color = SwaraCyan)
                    }
                }
            }

            // 3. Owner Security & Kill Switch
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth(), glowAccent = SwaraViolet) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = SwaraCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Owner Security Shield", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                    }
                    Spacer(Modifier.height(10.dp))

                    SettingSwitchRow(
                        title = "Biometric & Device Lock",
                        subtitle = if (biometricCapability == BiometricCapability.AVAILABLE)
                            "Unlock SWARA with fingerprint, face, or Android device credential"
                        else "Biometrics unavailable or not enrolled on this device",
                        checked = settings.biometricEnabled,
                        enabled = biometricCapability == BiometricCapability.AVAILABLE,
                        onCheckedChange = onSetBiometricEnabled
                    )

                    SettingSwitchRow(
                        title = "Confirm Sensitive Actions",
                        subtitle = "Require explicit confirmation before dialing numbers, sharing content, or drafting emails",
                        checked = settings.requireAuthForSensitiveActions,
                        onCheckedChange = onSetRequireAuthSensitive
                    )

                    Spacer(Modifier.height(6.dp))
                    Text("Inactivity Auto-Lock", style = MaterialTheme.typography.labelLarge, color = SwaraTextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1 to "1 min", 5 to "5 min", 15 to "15 min", 0 to "Never").forEach { (mins, label) ->
                            FilterChip(
                                selected = settings.autoLockMinutes == mins,
                                onClick = { onSetAutoLockMinutes(mins) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Change PIN")
                        }
                        Button(
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = SwaraViolet, contentColor = SwaraTextPrimary)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Lock & Revoke")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onToggleEmergencyDisable,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_disable_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (settings.emergencyDisabled) SwaraEmerald else SwaraCoral,
                            contentColor = SwaraVoid
                        )
                    ) {
                        Text(
                            text = if (settings.emergencyDisabled) "Restore SWARA Systems Online" else "Emergency Disable (Master Kill Switch)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, SwaraCoral.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = SwaraCoral)
                        Spacer(Modifier.width(6.dp))
                        Text("Authenticated Owner Reset", color = SwaraCoral)
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Google Cloud Session: ${userEmail ?: "Signed in"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SwaraTextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onSignOutGoogle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_out_button"),
                        border = BorderStroke(1.dp, SwaraGlassBorder)
                    ) {
                        Text("Sign out of Google Account", color = SwaraTextPrimary)
                    }
                }
            }
        }
    }

    if (showChangePinDialog) {
        var oldPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            title = { Text("Change Owner PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oldPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) oldPin = it },
                        label = { Text("Current PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onChangePin(oldPin, newPin)) {
                            showChangePinDialog = false
                        }
                    }
                ) { Text("Update PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetDialog) {
        var verifyPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Authenticated Owner Reset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your current Owner PIN to wipe local memories, chat history, and re-bind SWARA to a new owner.")
                    OutlinedTextField(
                        value = verifyPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) verifyPin = it },
                        label = { Text("Current Owner PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onResetOwner(verifyPin)) {
                            showResetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SwaraCoral)
                ) { Text("Verify & Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PermissionControlRow(
    icon: ImageVector,
    title: String,
    reason: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SwaraSurface.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, SwaraGlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isGranted) SwaraEmerald else SwaraAmber,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = SwaraTextPrimary, fontWeight = FontWeight.SemiBold)
                Text(reason, style = MaterialTheme.typography.bodySmall, color = SwaraTextSecondary)
            }
            OutlinedButton(
                onClick = onAction,
                border = BorderStroke(1.dp, if (isGranted) SwaraEmerald else SwaraCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGranted) SwaraEmerald else SwaraCyan
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = SwaraTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SwaraTextSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
