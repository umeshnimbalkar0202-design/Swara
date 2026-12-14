package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricCapability
import com.example.security.OwnerSecurityManager
import com.example.ui.components.GlassmorphicCard
import com.example.ui.components.SwaraCosmicBackground
import com.example.ui.components.SwaraHolographicOrb
import com.example.ui.theme.SwaraCoral
import com.example.ui.theme.SwaraCyan
import com.example.ui.theme.SwaraGlassBorder
import com.example.ui.theme.SwaraSurface
import com.example.ui.theme.SwaraTextPrimary
import com.example.ui.theme.SwaraTextSecondary
import com.example.ui.theme.SwaraViolet
import com.example.ui.theme.SwaraVoid
import com.example.viewmodel.SwaraAssistantStatus

@Composable
fun OwnerRegistrationScreen(
    biometricCapability: BiometricCapability,
    onRegister: (name: String, pin: String, enableBiometric: Boolean) -> Unit
) {
    var ownerName by remember { mutableStateOf("Creator") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var enableBiometrics by remember {
        mutableStateOf(biometricCapability == BiometricCapability.AVAILABLE)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    SwaraCosmicBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SwaraHolographicOrb(
                    status = SwaraAssistantStatus.IDLE,
                    voiceRms = 0f,
                    orbSize = 128.dp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Initialize SWARA",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SwaraTextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Private One-Owner Binding • Stored locally with salted PBKDF2 security",
                    style = MaterialTheme.typography.bodySmall,
                    color = SwaraTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Owner Profile & Private PIN",
                        style = MaterialTheme.typography.titleMedium,
                        color = SwaraCyan
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("How should SWARA address you?") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SwaraCyan,
                            unfocusedBorderColor = SwaraGlassBorder,
                            focusedTextColor = SwaraTextPrimary,
                            unfocusedTextColor = SwaraTextPrimary
                        )
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                        label = { Text("Create Private PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_pin_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SwaraCyan,
                            unfocusedBorderColor = SwaraGlassBorder,
                            focusedTextColor = SwaraTextPrimary,
                            unfocusedTextColor = SwaraTextPrimary
                        )
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm Private PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_confirm_pin_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SwaraCyan,
                            unfocusedBorderColor = SwaraGlassBorder,
                            focusedTextColor = SwaraTextPrimary,
                            unfocusedTextColor = SwaraTextPrimary
                        )
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Biometric & Device Credential Unlock",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SwaraTextPrimary
                            )
                            Text(
                                text = when (biometricCapability) {
                                    BiometricCapability.AVAILABLE -> "Fingerprint / Face / Device Lock ready"
                                    BiometricCapability.NOT_ENROLLED -> "No biometrics enrolled in Android settings yet"
                                    BiometricCapability.UNAVAILABLE -> "Biometric hardware unavailable; PIN will protect SWARA"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SwaraTextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = enableBiometrics,
                            onCheckedChange = { enableBiometrics = it },
                            enabled = biometricCapability == BiometricCapability.AVAILABLE,
                            modifier = Modifier.testTag("register_biometric_switch")
                        )
                    }

                    if (validationError != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SwaraCoral
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            when {
                                pin.length < 4 -> validationError = "PIN must be at least 4 digits."
                                pin != confirmPin -> validationError = "PIN entries do not match."
                                else -> {
                                    validationError = null
                                    onRegister(ownerName.trim().ifBlank { "Creator" }, pin, enableBiometrics)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_registration_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SwaraCyan,
                            contentColor = SwaraVoid
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bind SWARA to Owner", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerLockScreen(
    ownerName: String,
    biometricEnabled: Boolean,
    biometricCapability: BiometricCapability,
    errorMessage: String?,
    onPinSubmitted: (String) -> Unit,
    onBiometricSuccess: () -> Unit,
    onBiometricError: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var pinInput by remember { mutableStateOf("") }

    val triggerBiometrics = remember(activity, biometricEnabled, biometricCapability) {
        {
            if (activity != null && biometricEnabled && biometricCapability == BiometricCapability.AVAILABLE) {
                OwnerSecurityManager.authenticateOwner(
                    activity = activity,
                    title = "SWARA Owner Shield",
                    subtitle = "Verify identity for $ownerName",
                    onSuccess = onBiometricSuccess,
                    onError = onBiometricError
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        if (biometricEnabled && biometricCapability == BiometricCapability.AVAILABLE) {
            triggerBiometrics()
        }
    }

    SwaraCosmicBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SwaraHolographicOrb(
                    status = SwaraAssistantStatus.IDLE,
                    voiceRms = 0f,
                    orbSize = 112.dp
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = SwaraCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "SWARA LOCKED",
                        style = MaterialTheme.typography.labelLarge,
                        color = SwaraCyan
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Welcome back, $ownerName",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SwaraTextPrimary
                )
                Spacer(Modifier.height(16.dp))

                // Masked PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val slotCount = maxOf(4, pinInput.length)
                    for (i in 0 until slotCount.coerceAtMost(8)) {
                        val filled = i < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (filled) SwaraCyan else SwaraSurface)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SwaraCoral,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Futuristic Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        row.forEach { key ->
                            Surface(
                                shape = CircleShape,
                                color = SwaraSurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, SwaraGlassBorder),
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        when (key) {
                                            "CLR" -> pinInput = ""
                                            "DEL" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                            else -> if (pinInput.length < 8) pinInput += key
                                        }
                                    }
                                    .testTag("pin_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Delete digit",
                                            tint = SwaraTextSecondary
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = if (key == "CLR") MaterialTheme.typography.labelMedium else MaterialTheme.typography.headlineSmall,
                                            color = SwaraTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (pinInput.length >= 4) {
                            onPinSubmitted(pinInput)
                            pinInput = ""
                        }
                    },
                    enabled = pinInput.length >= 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("unlock_pin_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SwaraCyan,
                        contentColor = SwaraVoid
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Unlock SWARA", fontWeight = FontWeight.Bold)
                }

                if (biometricEnabled && biometricCapability == BiometricCapability.AVAILABLE) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = triggerBiometrics,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("unlock_biometric_button"),
                        border = BorderStroke(1.dp, SwaraViolet.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = SwaraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Use Biometrics / Device Lock", color = SwaraTextPrimary)
                    }
                }
            }
        }
    }
}
