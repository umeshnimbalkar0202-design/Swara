package com.example.navigation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOutGoogle
import com.example.data.remote.SwaraCloudRepository
import com.example.device.SystemPanel
import com.example.security.BiometricCapability
import com.example.security.OwnerSecurityManager
import com.example.ui.components.SwaraCosmicBackground
import com.example.ui.components.SwaraStatusTopBar
import com.example.ui.screens.DeviceHubScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.MemoryVaultScreen
import com.example.ui.screens.OwnerLockScreen
import com.example.ui.screens.OwnerRegistrationScreen
import com.example.ui.screens.PermissionsAndSecurityScreen
import com.example.ui.screens.SwaraCoreScreen
import com.example.ui.theme.SwaraAbyss
import com.example.ui.theme.SwaraCyan
import com.example.ui.theme.SwaraNavy
import com.example.ui.theme.SwaraTextPrimary
import com.example.ui.theme.SwaraTextSecondary
import com.example.ui.theme.SwaraVoid
import com.example.viewmodel.OwnerAuthState
import com.example.viewmodel.SwaraCloudViewModel
import com.example.viewmodel.SwaraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable object CoreRoute
@Serializable object DeviceRoute
@Serializable object MemoryRoute
@Serializable object SecurityRoute

private data class SwaraNavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun SwaraAppRoot(viewModel: SwaraViewModel) {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val activeUser = currentUser
    if (activeUser == null) {
        GoogleAuthScreen(
            onAuthSuccess = {
                // authStateFlow updates automatically when Firebase Auth signs in
            }
        )
        return
    }

    key(activeUser.uid) {
        val cloudViewModel: SwaraCloudViewModel = viewModel(
            key = activeUser.uid,
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    SwaraCloudViewModel(
                        repository = SwaraCloudRepository(db),
                        currentUserId = activeUser.uid
                    )
                }
            }
        )

        val authState by viewModel.authState.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
        val voicePhase by viewModel.voicePhase.collectAsStateWithLifecycle()
        val voiceRms by viewModel.voiceRms.collectAsStateWithLifecycle()
        val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
        val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
        val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
        val memories by viewModel.memories.collectAsStateWithLifecycle()
        val reminders by viewModel.reminders.collectAsStateWithLifecycle()
        val customCommands by viewModel.customCommands.collectAsStateWithLifecycle()
        val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
        val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
        val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
        val aiError by viewModel.aiError.collectAsStateWithLifecycle()
        val statusNotice by viewModel.statusNotice.collectAsStateWithLifecycle()
        val confirmationRequest by viewModel.confirmationRequest.collectAsStateWithLifecycle()

        val cloudMemoriesState by cloudViewModel.memoriesState.collectAsStateWithLifecycle()
        val cloudRemindersState by cloudViewModel.remindersState.collectAsStateWithLifecycle()
        val cloudError by cloudViewModel.cloudError.collectAsStateWithLifecycle()

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(statusNotice) {
            statusNotice?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                viewModel.dismissNotice()
            }
        }
        LaunchedEffect(cloudError) {
            cloudError?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                cloudViewModel.clearCloudError()
            }
        }
        LaunchedEffect(activeUser.uid, authState, settings.ownerName, settings.preferredLanguage) {
            if (authState is OwnerAuthState.Unlocked) {
                cloudViewModel.syncProfile(settings.ownerName, settings.preferredLanguage)
            }
        }

        when (val auth = authState) {
            OwnerAuthState.Loading -> {
                SwaraCosmicBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SwaraCyan)
                    }
                }
            }
            OwnerAuthState.NeedsRegistration -> {
                OwnerRegistrationScreen(
                    biometricCapability = viewModel.biometricCapability(),
                    onRegister = { name, pin, bio ->
                        viewModel.registerOwner(name, pin, bio)
                    }
                )
            }
            is OwnerAuthState.Locked -> {
                OwnerLockScreen(
                    ownerName = auth.ownerName,
                    biometricEnabled = auth.biometricEnabled,
                    biometricCapability = viewModel.biometricCapability(),
                    errorMessage = auth.errorMessage,
                    onPinSubmitted = { viewModel.unlockWithPin(it) },
                    onBiometricSuccess = { viewModel.unlockWithBiometricSuccess() },
                    onBiometricError = { viewModel.reportBiometricError(it) }
                )
            }
            OwnerAuthState.Unlocked -> {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

            val roleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.dismissNotice()
            }

            val tabs = remember {
                listOf(
                    SwaraNavTab(CoreRoute, "SWARA", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_core"),
                    SwaraNavTab(DeviceRoute, "Device", Icons.Filled.Devices, Icons.Outlined.Devices, "nav_device"),
                    SwaraNavTab(MemoryRoute, "Memory", Icons.Filled.Memory, Icons.Outlined.Memory, "nav_memory"),
                    SwaraNavTab(SecurityRoute, "Shield", Icons.Filled.Security, Icons.Outlined.Security, "nav_security")
                )
            }

            val navigateToTab: (Any) -> Unit = { route ->
                viewModel.resetInactivityTimer()
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            val status = remember(settings.emergencyDisabled, isThinking, voicePhase, telemetry.isOnline) {
                viewModel.currentAssistantStatus()
            }

            SwaraCosmicBackground {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = SwaraAbyss.copy(alpha = 0.96f),
                                    tonalElevation = 0.dp
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentDestination?.hasRoute(tab.route::class) == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = SwaraCyan,
                                                selectedTextColor = SwaraCyan,
                                                indicatorColor = SwaraNavy,
                                                unselectedIconColor = SwaraTextSecondary,
                                                unselectedTextColor = SwaraTextSecondary
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = SwaraAbyss.copy(alpha = 0.94f),
                                    modifier = Modifier.statusBarsPadding()
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentDestination?.hasRoute(tab.route::class) == true
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = SwaraCyan,
                                                selectedTextColor = SwaraCyan,
                                                indicatorColor = SwaraNavy,
                                                unselectedIconColor = SwaraTextSecondary,
                                                unselectedTextColor = SwaraTextSecondary
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                SwaraStatusTopBar(
                                    status = status,
                                    telemetry = telemetry,
                                    emergencyDisabled = settings.emergencyDisabled,
                                    onLockClick = { viewModel.lockNow() },
                                    onEmergencyToggle = { viewModel.toggleEmergencyDisable() }
                                )

                                NavHost(
                                    navController = navController,
                                    startDestination = CoreRoute,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    composable<CoreRoute> {
                                        SwaraCoreScreen(
                                            settings = settings,
                                            status = status,
                                            voiceRms = voiceRms,
                                            partialTranscript = partialTranscript,
                                            messages = messages,
                                            streamingReply = streamingReply,
                                            aiError = aiError,
                                            onDismissAiError = { viewModel.dismissAiError() },
                                            onSendMessage = { viewModel.sendMessage(it) },
                                            onMicClicked = { viewModel.onMicClicked() },
                                            onToggleContinuousMode = { viewModel.setContinuousConversation(it) },
                                            onQuickAction = { viewModel.runQuickAction(it) },
                                            onOpenAppsDrawer = { navigateToTab(DeviceRoute) },
                                            onApproveSuggestedMemory = { msg ->
                                                viewModel.approveSuggestedMemory(msg)
                                                val title = msg.suggestedMemoryTitle
                                                val content = msg.suggestedMemoryContent
                                                if (!title.isNullOrBlank() && !content.isNullOrBlank()) {
                                                    cloudViewModel.addCloudMemory(
                                                        title = title,
                                                        content = content,
                                                        category = msg.suggestedMemoryCategory ?: "Preference"
                                                    )
                                                }
                                            },
                                            onDismissSuggestedMemory = { viewModel.dismissSuggestedMemory(it) }
                                        )
                                    }
                                    composable<DeviceRoute> {
                                        DeviceHubScreen(
                                            telemetry = telemetry,
                                            installedApps = installedApps,
                                            reminders = reminders,
                                            cloudRemindersState = cloudRemindersState,
                                            isAccessibilityEnabled = viewModel.isAccessibilityEnabled(),
                                            onRefreshApps = { viewModel.loadInstalledApps() },
                                            onLaunchApp = { viewModel.launchInstalledApp(it) },
                                            onOpenPanel = { panel ->
                                                viewModel.handleActionResult(viewModel.deviceController.openSystemPanel(panel))
                                            },
                                            onMediaCommand = { cmd ->
                                                viewModel.handleActionResult(viewModel.deviceController.controlMedia(cmd))
                                            },
                                            onVolumeChange = { stream, lvl ->
                                                viewModel.adjustAudioStream(stream, lvl)
                                            },
                                            onAccessibilityNav = { nav ->
                                                viewModel.handleActionResult(viewModel.deviceController.performAccessibilityAction(nav))
                                            },
                                            onAddReminder = { title, notes, mins ->
                                                viewModel.scheduleLocalReminder(title, notes, mins)
                                                val triggerAt = System.currentTimeMillis() + (mins.coerceAtLeast(1L) * 60_000L)
                                                cloudViewModel.addCloudReminder(title, notes, triggerAt)
                                            },
                                            onToggleReminder = { viewModel.toggleReminderComplete(it) },
                                            onDeleteReminder = { viewModel.deleteReminder(it) },
                                            onToggleCloudReminder = { cloudViewModel.toggleCloudReminder(it) },
                                            onDeleteCloudReminder = { cloudViewModel.deleteCloudReminder(it) },
                                            onCreateCalendarEvent = { viewModel.runQuickAction("calendar") },
                                            onOpenEmailDraft = {
                                                viewModel.handleActionResult(
                                                    viewModel.deviceController.requestEmailDraft("", "From SWARA", "")
                                                )
                                            },
                                            onOpenWebSearch = { q ->
                                                viewModel.handleActionResult(viewModel.deviceController.openBrowserOrSearch(q))
                                            }
                                        )
                                    }
                                    composable<MemoryRoute> {
                                        MemoryVaultScreen(
                                            memories = memories,
                                            cloudMemoriesState = cloudMemoriesState,
                                            customCommands = customCommands,
                                            onAddMemory = { t, c, cat ->
                                                viewModel.addMemory(t, c, cat)
                                                cloudViewModel.addCloudMemory(t, c, cat)
                                            },
                                            onUpdateMemory = { viewModel.updateMemory(it) },
                                            onDeleteMemory = { viewModel.deleteMemory(it) },
                                            onUpdateCloudMemory = { cloudViewModel.updateCloudMemory(it) },
                                            onDeleteCloudMemory = { cloudViewModel.deleteCloudMemory(it) },
                                            onClearChatHistory = { viewModel.clearChatHistory() },
                                            onAddCustomCommand = { p, type, target -> viewModel.addCustomCommand(p, type, target) },
                                            onDeleteCustomCommand = { viewModel.deleteCustomCommand(it) }
                                        )
                                    }
                                    composable<SecurityRoute> {
                                        PermissionsAndSecurityScreen(
                                            settings = settings,
                                            userEmail = activeUser.email,
                                            availableVoices = availableVoices,
                                            biometricCapability = viewModel.biometricCapability(),
                                            isAccessibilityEnabled = viewModel.isAccessibilityEnabled(),
                                            isNotificationAccessEnabled = viewModel.isNotificationAccessEnabled(),
                                            isDefaultAssistantHeld = viewModel.deviceController.isDefaultAssistantHeld(),
                                            onOpenSystemPanel = { panel ->
                                                viewModel.handleActionResult(viewModel.deviceController.openSystemPanel(panel))
                                            },
                                            onRequestAssistantRole = {
                                                val activity = context as? Activity
                                                val roleIntent = activity?.let {
                                                    viewModel.deviceController.createDefaultAssistantRoleIntent(it)
                                                }
                                                if (roleIntent != null) {
                                                    roleLauncher.launch(roleIntent)
                                                } else {
                                                    viewModel.handleActionResult(
                                                        viewModel.deviceController.openSystemPanel(SystemPanel.ASSISTANT)
                                                    )
                                                }
                                            },
                                            onSetPreferredLanguage = { viewModel.setPreferredLanguage(it) },
                                            onSetAutoSpeak = { viewModel.setAutoSpeak(it) },
                                            onSetContinuousConversation = { viewModel.setContinuousConversation(it) },
                                            onSetWakePhraseEnabled = { viewModel.setWakePhraseEnabled(it) },
                                            onSetWakePhrase = { viewModel.setWakePhrase(it) },
                                            onSetVoiceSpeed = { viewModel.setVoiceSpeed(it) },
                                            onSetVoicePitch = { viewModel.setVoicePitch(it) },
                                            onSetSelectedVoice = { viewModel.setSelectedVoice(it) },
                                            onTestVoice = { viewModel.testVoiceSample() },
                                            onSetBiometricEnabled = { viewModel.setBiometricEnabled(it) },
                                            onSetAutoLockMinutes = { viewModel.setAutoLockMinutes(it) },
                                            onSetRequireAuthSensitive = { viewModel.setRequireAuthForSensitiveActions(it) },
                                            onChangePin = { old, newPin -> viewModel.changeOwnerPin(old, newPin) },
                                            onLockNow = { viewModel.lockNow() },
                                            onToggleEmergencyDisable = { viewModel.toggleEmergencyDisable() },
                                            onResetOwner = { pin -> viewModel.resetOwnerAccount(pin) },
                                            onSignOutGoogle = {
                                                signOutGoogle(
                                                    credentialManager = credentialManager,
                                                    scope = scope
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            confirmationRequest?.let { req ->
                val activity = LocalContext.current as? FragmentActivity
                var confirmPin by remember(req) { mutableStateOf("") }
                var pinError by remember(req) { mutableStateOf<String?>(null) }

                AlertDialog(
                    onDismissRequest = { viewModel.cancelSensitiveAction() },
                    title = { Text(req.title, color = SwaraTextPrimary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(req.description, color = SwaraTextSecondary)
                            if (settings.requireAuthForSensitiveActions) {
                                Text(
                                    text = "Owner verification required before proceeding:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SwaraCyan
                                )
                                OutlinedTextField(
                                    value = confirmPin,
                                    onValueChange = {
                                        if (it.length <= 8 && it.all(Char::isDigit)) {
                                            confirmPin = it
                                            pinError = null
                                        }
                                    },
                                    label = { Text("Enter Owner PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true
                                )
                                if (pinError != null) {
                                    Text(pinError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.SwaraCoral)
                                }
                                if (settings.biometricEnabled &&
                                    viewModel.biometricCapability() == BiometricCapability.AVAILABLE &&
                                    activity != null
                                ) {
                                    TextButton(
                                        onClick = {
                                            OwnerSecurityManager.authenticateOwner(
                                                activity = activity,
                                                title = req.title,
                                                subtitle = "Authorize sensitive action",
                                                onSuccess = { viewModel.confirmSensitiveAction() },
                                                onError = { pinError = it }
                                            )
                                        }
                                    ) {
                                        Text("Or verify with Biometrics", color = SwaraCyan)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (!settings.requireAuthForSensitiveActions || viewModel.verifyPinSync(confirmPin)) {
                                    viewModel.confirmSensitiveAction()
                                } else {
                                    pinError = "Incorrect Owner PIN."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SwaraCyan,
                                contentColor = SwaraVoid
                            )
                        ) { Text("Confirm & Proceed") }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.cancelSensitiveAction() }) {
                            Text("Cancel", color = SwaraTextSecondary)
                        }
                    }
                )
            }
        }
    }
}
}
