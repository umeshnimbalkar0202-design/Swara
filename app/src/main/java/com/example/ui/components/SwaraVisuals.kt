package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.device.DeviceTelemetry
import com.example.ui.theme.SwaraAbyss
import com.example.ui.theme.SwaraAmber
import com.example.ui.theme.SwaraCoral
import com.example.ui.theme.SwaraCyan
import com.example.ui.theme.SwaraElectricBlue
import com.example.ui.theme.SwaraEmerald
import com.example.ui.theme.SwaraGlassBorder
import com.example.ui.theme.SwaraNavy
import com.example.ui.theme.SwaraSurface
import com.example.ui.theme.SwaraTextPrimary
import com.example.ui.theme.SwaraTextSecondary
import com.example.ui.theme.SwaraViolet
import com.example.ui.theme.SwaraVoid
import com.example.viewmodel.SwaraAssistantStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarParticle(val xFrac: Float, val yFrac: Float, val radius: Float, val phase: Float)

@Composable
fun SwaraCosmicBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val particles = remember {
        List(28) { i ->
            StarParticle(
                xFrac = ((i * 37) % 100) / 100f,
                yFrac = ((i * 53 + 11) % 100) / 100f,
                radius = 1.4f + (i % 3) * 0.9f,
                phase = (i * 0.45f)
            )
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "cosmic_particles")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SwaraVoid, SwaraAbyss, Color(0xFF040A18))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle top-center ambient cyan-violet glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SwaraCyan.copy(alpha = 0.09f),
                        SwaraViolet.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.22f),
                radius = size.maxDimension * 0.55f
            )

            particles.forEach { p ->
                val x = (p.xFrac * size.width) + cos(drift + p.phase) * 8f
                val y = (p.yFrac * size.height) + sin(drift + p.phase) * 10f
                val alpha = 0.14f + 0.14f * ((sin(drift * 2f + p.phase) + 1f) / 2f)
                drawCircle(
                    color = if (p.phase > 4f) SwaraViolet.copy(alpha = alpha) else SwaraCyan.copy(alpha = alpha),
                    radius = p.radius,
                    center = Offset(x, y)
                )
            }
        }
        content()
    }
}

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    glowAccent: Color = SwaraCyan,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = SwaraNavy.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    glowAccent.copy(alpha = 0.42f),
                    SwaraGlassBorder.copy(alpha = 0.5f),
                    SwaraViolet.copy(alpha = 0.32f)
                )
            )
        ),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SwaraHolographicOrb(
    status: SwaraAssistantStatus,
    voiceRms: Float,
    orbSize: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = when (status) {
            SwaraAssistantStatus.LISTENING -> SwaraCyan
            SwaraAssistantStatus.THINKING -> SwaraViolet
            SwaraAssistantStatus.SPEAKING -> SwaraElectricBlue
            SwaraAssistantStatus.WAKE_STANDBY -> SwaraAmber
            SwaraAssistantStatus.DISABLED -> SwaraCoral
            SwaraAssistantStatus.OFFLINE -> SwaraTextSecondary
            SwaraAssistantStatus.IDLE -> SwaraCyan
        },
        animationSpec = tween(350),
        label = "orb_accent"
    )

    val transition = rememberInfiniteTransition(label = "orb_anim")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    SwaraAssistantStatus.THINKING -> 2600
                    SwaraAssistantStatus.SPEAKING -> 4000
                    SwaraAssistantStatus.LISTENING -> 5000
                    else -> 11000
                },
                easing = LinearEasing
            )
        ),
        label = "outer_angle"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing)
        ),
        label = "inner_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val dynamicScale = when (status) {
        SwaraAssistantStatus.LISTENING -> 1f + (voiceRms * 0.14f)
        SwaraAssistantStatus.SPEAKING -> pulse
        else -> 0.98f + (pulse - 0.94f) * 0.35f
    }

    Box(
        modifier = modifier.size(orbSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.30f),
                        SwaraViolet.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * dynamicScale
                ),
                center = center,
                radius = baseRadius * dynamicScale
            )

            // Outer rotating segmented ring
            rotate(outerAngle, pivot = center) {
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(accentColor, SwaraViolet, Color.Transparent, accentColor)
                    ),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 0.90f, center.y - baseRadius * 0.90f),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 1.80f, baseRadius * 1.80f),
                    style = stroke
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.45f),
                    startAngle = 240f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 0.90f, center.y - baseRadius * 0.90f),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 1.80f, baseRadius * 1.80f),
                    style = stroke
                )
            }

            // Counter-rotating inner holographic ring
            rotate(innerAngle, pivot = center) {
                drawArc(
                    color = SwaraViolet.copy(alpha = 0.7f),
                    startAngle = 30f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 0.78f, center.y - baseRadius * 0.78f),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 1.56f, baseRadius * 1.56f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = SwaraCyan.copy(alpha = 0.65f),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 0.78f, center.y - baseRadius * 0.78f),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 1.56f, baseRadius * 1.56f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Female AI Holographic Avatar Core
        Image(
            painter = painterResource(id = R.drawable.img_swara_avatar),
            contentDescription = "SWARA animated female AI companion avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(orbSize * 0.68f)
                .clip(CircleShape)
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(listOf(accentColor, SwaraViolet)),
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun SwaraVoiceWaveform(
    status: SwaraAssistantStatus,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    val barColor = when (status) {
        SwaraAssistantStatus.LISTENING -> SwaraCyan
        SwaraAssistantStatus.SPEAKING -> SwaraElectricBlue
        SwaraAssistantStatus.THINKING -> SwaraViolet
        SwaraAssistantStatus.WAKE_STANDBY -> SwaraAmber
        SwaraAssistantStatus.DISABLED -> SwaraCoral
        else -> SwaraCyan.copy(alpha = 0.5f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val barCount = 26
        val spacing = size.width / (barCount * 1.6f)
        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normPos = i.toFloat() / barCount
            val envelope = sin(normPos * PI).toFloat()
            val amplitude = when (status) {
                SwaraAssistantStatus.LISTENING -> {
                    val wave = 0.25f + 0.75f * ((sin(phase * 2.2f + i * 0.55f) + 1f) / 2f)
                    (0.18f + rmsLevel * 0.82f) * wave * envelope
                }
                SwaraAssistantStatus.SPEAKING -> {
                    val wave = 0.35f + 0.65f * ((sin(phase * 2.6f + i * 0.7f) + 1f) / 2f)
                    0.82f * wave * envelope
                }
                SwaraAssistantStatus.THINKING -> {
                    val wave = 0.2f + 0.8f * ((sin(phase * 1.8f + i * 0.45f) + 1f) / 2f)
                    0.5f * wave * envelope
                }
                SwaraAssistantStatus.DISABLED -> 0.08f
                else -> {
                    val idleWave = (sin(phase * 0.8f + i * 0.35f) + 1f) / 2f
                    (0.10f + 0.16f * idleWave) * envelope
                }
            }
            val barHeight = (size.height * amplitude).coerceAtLeast(3.dp.toPx())
            val x = i * (barWidth + spacing)
            drawLine(
                color = barColor,
                start = Offset(x + barWidth / 2f, centerY - barHeight / 2f),
                end = Offset(x + barWidth / 2f, centerY + barHeight / 2f),
                strokeWidth = barWidth.coerceAtMost(4.dp.toPx()),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun SwaraStatusTopBar(
    status: SwaraAssistantStatus,
    telemetry: DeviceTelemetry,
    emergencyDisabled: Boolean,
    onLockClick: () -> Unit,
    onEmergencyToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (statusLabel, statusColor) = when (status) {
        SwaraAssistantStatus.IDLE -> "READY" to SwaraCyan
        SwaraAssistantStatus.WAKE_STANDBY -> "WAKE STANDBY" to SwaraAmber
        SwaraAssistantStatus.LISTENING -> "LISTENING" to SwaraEmerald
        SwaraAssistantStatus.THINKING -> "THINKING" to SwaraViolet
        SwaraAssistantStatus.SPEAKING -> "SPEAKING" to SwaraElectricBlue
        SwaraAssistantStatus.OFFLINE -> "OFFLINE" to SwaraTextSecondary
        SwaraAssistantStatus.DISABLED -> "DISABLED" to SwaraCoral
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Status + Telemetry Pills
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = SwaraSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SwaraGlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                        contentDescription = "Battery ${telemetry.batteryPercent}%",
                        tint = if (telemetry.batteryPercent <= 20) SwaraCoral else SwaraEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = SwaraTextPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (telemetry.isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = telemetry.networkType,
                        tint = if (telemetry.isOnline) SwaraCyan else SwaraCoral,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = telemetry.networkType,
                        style = MaterialTheme.typography.labelSmall,
                        color = SwaraTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Security Quick Controls
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onEmergencyToggle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("emergency_kill_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = if (emergencyDisabled) "Re-enable SWARA" else "Emergency Disable SWARA",
                    tint = if (emergencyDisabled) SwaraCoral else SwaraCyan
                )
            }
            IconButton(
                onClick = onLockClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("lock_now_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Lock SWARA immediately",
                    tint = SwaraTextPrimary
                )
            }
        }
    }
}
