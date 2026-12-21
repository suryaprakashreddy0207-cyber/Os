package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.agent.VoiceState
import com.example.data.AgentMode
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarAmber

@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0F1C),
                        ObsidianVoid,
                        Color(0xFF080B14),
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.06f),
                    radius = size.width * 0.7f,
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.15f, size.height * 0.06f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IrisViolet.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.18f),
                    radius = size.width * 0.65f,
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.9f, size.height * 0.18f),
            )
        }
        content()
    }
}

@Composable
fun MyGenVoiceOrb(
    voiceState: VoiceState,
    rmsLevel: Float,
    isBusy: Boolean,
    size: Dp = 112.dp,
    onClick: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "orb_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    voiceState == VoiceState.LISTENING_COMMAND -> 620
                    isBusy -> 850
                    voiceState == VoiceState.WAKE_STANDBY -> 1800
                    else -> 2600
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val ringColor = when {
        voiceState == VoiceState.LISTENING_COMMAND -> NeonCyan
        voiceState == VoiceState.SPEAKING -> IrisViolet
        isBusy -> SolarAmber
        voiceState == VoiceState.WAKE_STANDBY -> EmeraldPulse
        else -> NeonCyan.copy(alpha = 0.45f)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val dynamicScale = 1f + (rmsLevel * 0.14f) + (if (isHovered) 0.04f else 0f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size + 28.dp)
            .clip(CircleShape)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .testTag("mygen_voice_orb_button"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringColor.copy(alpha = 0.28f), Color.Transparent),
                ),
                radius = baseRadius * pulse,
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.65f),
                radius = (baseRadius - 6.dp.toPx()) * (if (voiceState == VoiceState.LISTENING_COMMAND) dynamicScale else 1f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        Image(
            painter = painterResource(id = R.drawable.img_mygen_orb),
            contentDescription = "Activate MyGen voice command",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .scale(if (voiceState == VoiceState.LISTENING_COMMAND) dynamicScale else pulse * 0.99f)
                .clip(CircleShape),
        )
    }
}

@Composable
fun VoiceWaveformBars(
    rmsLevel: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "wave_bars")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "phase",
    )
    Canvas(modifier = modifier.height(22.dp).width(76.dp)) {
        val barCount = 7
        val spacing = size.width / (barCount * 2f - 1f)
        val heights = listOf(0.35f, 0.75f, 0.55f, 1f, 0.65f, 0.85f, 0.4f)
        for (i in 0 until barCount) {
            val factor = if (active) {
                (heights[i] * (0.35f + rmsLevel * 0.65f + (if (i % 2 == 0) phase else 1f - phase) * 0.25f))
                    .coerceIn(0.18f, 1f)
            } else {
                0.2f
            }
            val barH = size.height * factor
            val left = i * spacing * 2f
            drawRoundRect(
                color = if (active) NeonCyan else ObsidianOutline,
                topLeft = Offset(left, (size.height - barH) / 2f),
                size = Size(spacing * 1.1f, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
        }
    }
}

@Composable
fun ModeSelectorRow(
    selectedMode: AgentMode,
    onSelect: (AgentMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AgentMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val accent = when (mode) {
                AgentMode.FAST -> EmeraldPulse
                AgentMode.AGENT -> NeonCyan
                AgentMode.DEEP_THINK -> SolarAmber
            }
            val icon = when (mode) {
                AgentMode.FAST -> Icons.Rounded.Bolt
                AgentMode.AGENT -> Icons.Rounded.AutoAwesome
                AgentMode.DEEP_THINK -> Icons.Rounded.Psychology
            }
            Surface(
                onClick = { onSelect(mode) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accent.copy(alpha = 0.16f) else ObsidianContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent else ObsidianOutline,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag("mode_chip_${mode.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.label,
                        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF060A12),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianElevated)
                    .padding(start = 12.dp, end = 4.dp),
            ) {
                Text(
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                    modifier = Modifier.testTag("copy_code_button"),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy code",
                        tint = if (copied) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = code,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = Color(0xFFD6E4FF),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            )
        }
    }
}

@Composable
fun ActionLaunchBadge(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = SolarAmber.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pointerHoverIcon(PointerIcon.Hand)
            .testTag("action_launch_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Run action",
                tint = SolarAmber,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = SolarAmber,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun LaptopKeyCapBadge(
    keys: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, ObsidianOutline),
        ) {
            Text(
                text = keys,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = NeonCyan,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
