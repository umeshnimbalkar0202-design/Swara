package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SwaraSettings
import com.example.ui.components.GlassmorphicCard
import com.example.ui.components.SwaraHolographicOrb
import com.example.ui.components.SwaraVoiceWaveform
import com.example.ui.theme.SwaraCoral
import com.example.ui.theme.SwaraCyan
import com.example.ui.theme.SwaraElectricBlue
import com.example.ui.theme.SwaraEmerald
import com.example.ui.theme.SwaraGlassBorder
import com.example.ui.theme.SwaraNavy
import com.example.ui.theme.SwaraSurface
import com.example.ui.theme.SwaraTextMuted
import com.example.ui.theme.SwaraTextPrimary
import com.example.ui.theme.SwaraTextSecondary
import com.example.ui.theme.SwaraViolet
import com.example.ui.theme.SwaraVoid
import com.example.viewmodel.SwaraAssistantStatus

private data class QuickChipItem(
    val key: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun SwaraCoreScreen(
    settings: SwaraSettings,
    status: SwaraAssistantStatus,
    voiceRms: Float,
    partialTranscript: String,
    messages: List<ChatMessageEntity>,
    streamingReply: String,
    aiError: String?,
    onDismissAiError: () -> Unit,
    onSendMessage: (String) -> Unit,
    onMicClicked: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onQuickAction: (String) -> Unit,
    onOpenAppsDrawer: () -> Unit,
    onApproveSuggestedMemory: (ChatMessageEntity) -> Unit,
    onDismissSuggestedMemory: (ChatMessageEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onMicClicked()
        }
    }

    val handleMicTap = {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            onMicClicked()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val totalItems = messages.size + (if (streamingReply.isNotEmpty()) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    val quickChips = remember {
        listOf(
            QuickChipItem("camera", "Camera", Icons.Default.CameraAlt),
            QuickChipItem("alarm", "Alarm 7 AM", Icons.Default.Alarm),
            QuickChipItem("timer", "5m Timer", Icons.Default.Timer),
            QuickChipItem("maps", "Maps", Icons.Default.Map),
            QuickChipItem("youtube", "YouTube", Icons.Default.PlayArrow),
            QuickChipItem("dialer", "Dialer", Icons.Default.Phone),
            QuickChipItem("wifi", "Wi-Fi", Icons.Default.Wifi),
            QuickChipItem("briefing", "Briefing", Icons.Default.NotificationsActive),
            QuickChipItem("apps", "Apps", Icons.Default.Apps)
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Holographic Avatar & Orb Core Header
            GlassmorphicCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                glowAccent = if (status == SwaraAssistantStatus.THINKING) SwaraViolet else SwaraCyan
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SwaraHolographicOrb(
                        status = status,
                        voiceRms = voiceRms,
                        orbSize = 96.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SWARA",
                            style = MaterialTheme.typography.labelLarge,
                            color = SwaraCyan
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Hello, ${settings.ownerName}. I'm SWARA. I'm always ready for you.",
                            style = MaterialTheme.typography.titleMedium,
                            color = SwaraTextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        SwaraVoiceWaveform(
                            status = status,
                            rmsLevel = voiceRms
                        )
                    }
                }

                AnimatedVisibility(visible = partialTranscript.isNotBlank()) {
                    Text(
                        text = "\"$partialTranscript\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = SwaraCyan,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Transparent AI Error Banner
            AnimatedVisibility(visible = !aiError.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = SwaraCoral.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SwaraCoral.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = aiError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SwaraTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissAiError) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss error", tint = SwaraCoral)
                        }
                    }
                }
            }

            // Conversation Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty() && streamingReply.isBlank()) {
                    item {
                        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = SwaraCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Try speaking or typing in English, Hindi, or Hinglish:",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SwaraTextPrimary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val examples = listOf(
                                "\"YouTube kholo\" or \"Open Maps for nearby cafes\"",
                                "\"Set an alarm for 6:30 AM\" or \"Remind me to drink water in 15 minutes\"",
                                "\"Explain quantum entanglement simply\" or \"Help me debug Kotlin coroutines\""
                            )
                            examples.forEach { sample ->
                                Text(
                                    text = "• $sample",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SwaraTextSecondary,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onApproveMemory = { onApproveSuggestedMemory(msg) },
                        onDismissMemory = { onDismissSuggestedMemory(msg) }
                    )
                }

                if (streamingReply.isNotBlank()) {
                    item(key = "streaming_bubble") {
                        ChatMessageBubble(
                            message = ChatMessageEntity(
                                role = "assistant",
                                content = streamingReply,
                                emotionalTone = "Streaming"
                            ),
                            onApproveMemory = {},
                            onDismissMemory = {}
                        )
                    }
                }
            }

            // Quick Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickChips.forEach { chip ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SwaraSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, SwaraGlassBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (chip.key == "apps") onOpenAppsDrawer()
                                else onQuickAction(chip.key)
                            }
                            .testTag("quick_action_${chip.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = null,
                                tint = SwaraCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = SwaraTextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Voice & Text Input Dock
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(24.dp),
                color = SwaraNavy.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, SwaraGlassBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            placeholder = {
                                Text(
                                    text = "Ask SWARA anything...",
                                    color = SwaraTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (textInput.isNotBlank()) {
                                        onSendMessage(textInput)
                                        textInput = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_text_input"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SwaraCyan.copy(alpha = 0.7f),
                                unfocusedBorderColor = SwaraGlassBorder,
                                focusedTextColor = SwaraTextPrimary,
                                unfocusedTextColor = SwaraTextPrimary
                            )
                        )

                        IconButton(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    onSendMessage(textInput)
                                    textInput = ""
                                }
                            },
                            enabled = textInput.isNotBlank() && !settings.emergencyDisabled,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (textInput.isNotBlank()) SwaraCyan else SwaraSurface
                                )
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = if (textInput.isNotBlank()) SwaraVoid else SwaraTextMuted
                            )
                        }

                        AnimatedMicOrbButton(
                            status = status,
                            onClick = handleMicTap
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = settings.continuousConversation,
                            onClick = { onToggleContinuousMode(!settings.continuousConversation) },
                            label = {
                                Text(
                                    text = if (settings.continuousConversation) "Voice Loop: ON" else "Voice Loop: OFF",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SwaraCyan.copy(alpha = 0.2f),
                                selectedLabelColor = SwaraCyan,
                                selectedLeadingIconColor = SwaraCyan,
                                labelColor = SwaraTextSecondary
                            ),
                            modifier = Modifier.testTag("continuous_voice_chip")
                        )

                        Text(
                            text = if (settings.wakePhraseEnabled) "Wake: \"${settings.wakePhrase}\"" else "Tap mic to speak",
                            style = MaterialTheme.typography.labelSmall,
                            color = SwaraTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedMicOrbButton(
    status: SwaraAssistantStatus,
    onClick: () -> Unit
) {
    val isListening = status == SwaraAssistantStatus.LISTENING
    val isSpeaking = status == SwaraAssistantStatus.SPEAKING
    val transition = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening || isSpeaking) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    val bgBrush = when {
        isListening -> Brush.linearGradient(listOf(SwaraEmerald, SwaraCyan))
        isSpeaking -> Brush.linearGradient(listOf(SwaraCoral, SwaraViolet))
        else -> Brush.linearGradient(listOf(SwaraCyan, SwaraElectricBlue, SwaraViolet))
    }

    Box(
        modifier = Modifier
            .size(54.dp)
            .scale(pulse)
            .clip(CircleShape)
            .background(bgBrush)
            .clickable(onClick = onClick)
            .testTag("main_mic_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isSpeaking || isListening) Icons.Default.Stop else Icons.Default.Mic,
            contentDescription = when {
                isSpeaking -> "Interrupt SWARA speech"
                isListening -> "Stop listening"
                else -> "Speak to SWARA"
            },
            tint = SwaraVoid,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    onApproveMemory: () -> Unit,
    onDismissMemory: () -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) SwaraElectricBlue.copy(alpha = 0.18f) else SwaraNavy.copy(alpha = 0.85f),
            border = BorderStroke(
                1.dp,
                if (isUser) SwaraElectricBlue.copy(alpha = 0.45f) else SwaraGlassBorder
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = "SWARA",
                            style = MaterialTheme.typography.labelSmall,
                            color = SwaraCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SwaraViolet.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = message.emotionalTone,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD8B4FE),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SwaraTextPrimary
                )

                if (!message.actionLabel.isNullOrBlank() && !message.actionStatus.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SwaraCyan.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, SwaraCyan.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${message.actionLabel}: ${message.actionStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SwaraCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (!message.suggestedMemoryTitle.isNullOrBlank() && !message.suggestedMemoryContent.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SwaraSurface,
                        border = BorderStroke(1.dp, SwaraViolet.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = null,
                                    tint = SwaraViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Save to Private Memory?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SwaraTextPrimary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${message.suggestedMemoryTitle}: ${message.suggestedMemoryContent}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SwaraTextSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onApproveMemory,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SwaraCyan,
                                        contentColor = SwaraVoid
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Approve & Save", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onDismissMemory,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = SwaraTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
