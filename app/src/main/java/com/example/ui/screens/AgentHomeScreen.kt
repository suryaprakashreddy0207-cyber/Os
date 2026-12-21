package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LaptopChromebook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.agent.AgentIntentExecutor
import com.example.agent.VoiceState
import com.example.data.ActionType
import com.example.data.AgentAction
import com.example.data.AgentMessage
import com.example.data.AgentMode
import com.example.data.UiState
import com.example.ui.components.ActionLaunchBadge
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.LaptopKeyCapBadge
import com.example.ui.components.ModeSelectorRow
import com.example.ui.components.MyGenVoiceOrb
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarAmber

private val quickCommands = listOf(
    "Hi",
    "Open Settings",
    "Turn on flashlight",
    "Open Browser",
    "Open Files",
    "Open Camera",
    "Open YouTube",
    "Order coffee on DoorDash",
    "Set alarm for 7:00 AM",
    "Continue Kotlin binary search code",
)

@Composable
fun AgentHomeScreen(
    messagesState: UiState<List<AgentMessage>>,
    actionsState: UiState<List<AgentAction>> = UiState.Loading,
    activeMode: AgentMode,
    isBusy: Boolean,
    streamingReply: String,
    agentError: String?,
    statusBanner: String?,
    voiceState: VoiceState,
    partialTranscript: String,
    rmsLevel: Float,
    wakeWordActive: Boolean,
    commandFocusRequester: FocusRequester = remember { FocusRequester() },
    onToggleWakeWord: () -> Unit,
    onTapOrb: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSelectMode: (AgentMode) -> Unit,
    onSendCommand: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val recentActions = (actionsState as? UiState.Success)?.data.orEmpty().take(3)

    LaunchedEffect(messages.size, streamingReply.length) {
        if (messages.isNotEmpty() || streamingReply.isNotEmpty()) {
            val targetIdx = (messages.size + (if (streamingReply.isNotEmpty()) 1 else 0) - 1).coerceAtLeast(0)
            runCatching { listState.animateScrollToItem(targetIdx) }
        }
    }

    fun submitDraft() {
        if (draft.isNotBlank() && !isBusy) {
            val cmd = draft.trim()
            draft = ""
            onSendCommand(cmd)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLaptopWorkspace = maxWidth >= 900.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isLaptopWorkspace) 20.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Left / Main Conversation & Command Center
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = if (isLaptopWorkspace) 900.dp else 820.dp)
                    .fillMaxHeight(),
            ) {
                // Header row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isLaptopWorkspace) "MyGen Workstation" else "MyGen",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (isLaptopWorkspace) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NeonCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.LaptopChromebook,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Laptop Mode", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    }
                                }
                            }
                        }
                        Text(
                            text = when (voiceState) {
                                VoiceState.WAKE_STANDBY -> "Active — say \"Hi\" or \"MyGen\""
                                VoiceState.LISTENING_COMMAND -> "Listening for command..."
                                VoiceState.SPEAKING -> "Speaking reply..."
                                VoiceState.IDLE -> "Android ${android.os.Build.VERSION.RELEASE} Agent · ${activeMode.label}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when (voiceState) {
                                VoiceState.WAKE_STANDBY -> EmeraldPulse
                                VoiceState.LISTENING_COMMAND -> NeonCyan
                                VoiceState.SPEAKING -> IrisViolet
                                VoiceState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isLaptopWorkspace) {
                            WakeToggleChip(
                                wakeWordActive = wakeWordActive,
                                onToggleWakeWord = onToggleWakeWord,
                            )
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("clear_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear conversation",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                ModeSelectorRow(
                    selectedMode = activeMode,
                    onSelect = onSelectMode,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldPulse.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPulse,
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                            )
                            IconButton(
                                onClick = onDismissBanner,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !agentError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        ) {
                            Text(
                                text = agentError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                            )
                            IconButton(
                                onClick = onDismissError,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Main conversation / empty orb hero area
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        messagesState is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = NeonCyan)
                            }
                        }
                        messages.isEmpty() && streamingReply.isEmpty() && !isBusy -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
                            ) {
                                if (!isLaptopWorkspace) {
                                    MyGenVoiceOrb(
                                        voiceState = voiceState,
                                        rmsLevel = rmsLevel,
                                        isBusy = isBusy,
                                        size = 118.dp,
                                        onClick = if (voiceState == VoiceState.SPEAKING) onStopSpeaking else onTapOrb,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    VoiceWaveformBars(
                                        rmsLevel = rmsLevel,
                                        active = voiceState == VoiceState.LISTENING_COMMAND || voiceState == VoiceState.SPEAKING,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                } else {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(42.dp),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                }
                                Text(
                                    text = partialTranscript.ifBlank {
                                        if (isLaptopWorkspace) "Type a command, press Ctrl+M, or say \"Hi\""
                                        else "Say \"Hi\", \"MyGen\", or tap the orb"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "No login needed — launch apps, control Android, order items, or code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!isLaptopWorkspace) {
                                    Spacer(Modifier.height(20.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        quickCommands.forEach { cmd ->
                                            Surface(
                                                onClick = { onSendCommand(cmd) },
                                                shape = RoundedCornerShape(14.dp),
                                                color = ObsidianContainer,
                                                border = BorderStroke(1.dp, ObsidianOutline),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                    .testTag("quick_cmd_chip"),
                                            ) {
                                                Text(
                                                    text = cmd,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = NeonCyan,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(messages, key = { it.id.ifBlank { "${it.orderSeq}_${it.role}" } }) { msg ->
                                    MessageBubble(
                                        message = msg,
                                        maxBubbleWidthDp = if (isLaptopWorkspace) 680 else 560,
                                        onSpeak = { onSpeakText(msg.text) },
                                        onRunAction = {
                                            val actionType = ActionType.fromRaw(msg.actionType)
                                            val target = msg.actionTarget.orEmpty()
                                            if (target.isNotBlank()) {
                                                AgentIntentExecutor.execute(context, actionType, target, detail = msg.actionLabel)
                                            }
                                        },
                                    )
                                }
                                if (isBusy || streamingReply.isNotEmpty()) {
                                    item(key = "streaming_turn") {
                                        StreamingBubble(text = streamingReply, mode = activeMode)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live voice status strip when messages are shown (compact/tablet only; laptop has persistent dock)
                AnimatedVisibility(
                    visible = !isLaptopWorkspace &&
                        messages.isNotEmpty() &&
                        (voiceState != VoiceState.IDLE || partialTranscript.isNotBlank())
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            VoiceWaveformBars(rmsLevel = rmsLevel, active = true)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = partialTranscript.ifBlank { "MyGen is active..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (voiceState == VoiceState.SPEAKING) {
                                IconButton(onClick = onStopSpeaking) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = SolarAmber)
                                }
                            }
                        }
                    }
                }

                // Bottom composer bar (physical keyboard Enter = Send, Shift+Enter = Newline)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianContainer,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = if (isLaptopWorkspace) 4.dp else 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        IconButton(
                            onClick = if (voiceState == VoiceState.SPEAKING) onStopSpeaking else onTapOrb,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (voiceState == VoiceState.LISTENING_COMMAND) NeonCyan
                                    else NeonCyan.copy(alpha = 0.14f)
                                )
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("mic_command_button"),
                        ) {
                            Icon(
                                imageVector = if (voiceState == VoiceState.SPEAKING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Speak command to MyGen",
                                tint = if (voiceState == VoiceState.LISTENING_COMMAND) ObsidianVoid else NeonCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = {
                                Text(
                                    text = if (isLaptopWorkspace) "Ask MyGen, paste code, or type a command (Enter to send)..."
                                    else "Ask MyGen or command an action...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            singleLine = !isLaptopWorkspace,
                            maxLines = if (isLaptopWorkspace) 4 else 1,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = NeonCyan,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(commandFocusRequester)
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) &&
                                        !keyEvent.isShiftPressed
                                    ) {
                                        submitDraft()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .testTag("agent_command_input"),
                        )
                        IconButton(
                            onClick = { submitDraft() },
                            enabled = draft.isNotBlank() && !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (draft.isNotBlank() && !isBusy) NeonCyan else ObsidianElevated)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("send_command_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send command",
                                tint = if (draft.isNotBlank() && !isBusy) ObsidianVoid else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                if (isLaptopWorkspace) {
                    Text(
                        text = "Enter to send · Shift+Enter for new line · Ctrl+M voice · Ctrl+K focus",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
                    )
                }
            }

            // Right Laptop Agent Dock (persistent on >= 900dp screens)
            if (isLaptopWorkspace) {
                LaptopAgentDock(
                    voiceState = voiceState,
                    partialTranscript = partialTranscript,
                    rmsLevel = rmsLevel,
                    isBusy = isBusy,
                    wakeWordActive = wakeWordActive,
                    recentActions = recentActions,
                    onToggleWakeWord = onToggleWakeWord,
                    onTapOrb = onTapOrb,
                    onStopSpeaking = onStopSpeaking,
                    onSendCommand = onSendCommand,
                    onRunAction = { action ->
                        AgentIntentExecutor.execute(
                            context = context,
                            type = ActionType.fromRaw(action.actionType),
                            target = action.target,
                            vendor = action.vendor,
                            detail = action.detail,
                        )
                    },
                    modifier = Modifier
                        .width(330.dp)
                        .fillMaxHeight()
                        .padding(vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun WakeToggleChip(
    wakeWordActive: Boolean,
    onToggleWakeWord: () -> Unit,
) {
    Surface(
        onClick = onToggleWakeWord,
        shape = RoundedCornerShape(99.dp),
        color = if (wakeWordActive) EmeraldPulse.copy(alpha = 0.16f) else ObsidianContainer,
        border = BorderStroke(1.dp, if (wakeWordActive) EmeraldPulse else ObsidianOutline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pointerHoverIcon(PointerIcon.Hand)
            .testTag("wake_word_toggle_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = if (wakeWordActive) Icons.Rounded.GraphicEq else Icons.Rounded.MicOff,
                contentDescription = "Toggle MyGen wake word",
                tint = if (wakeWordActive) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (wakeWordActive) "Wake ON" else "Wake OFF",
                style = MaterialTheme.typography.labelMedium,
                color = if (wakeWordActive) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LaptopAgentDock(
    voiceState: VoiceState,
    partialTranscript: String,
    rmsLevel: Float,
    isBusy: Boolean,
    wakeWordActive: Boolean,
    recentActions: List<AgentAction>,
    onToggleWakeWord: () -> Unit,
    onTapOrb: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendCommand: (String) -> Unit,
    onRunAction: (AgentAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.testTag("laptop_agent_dock"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            // Live Orb Core
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MyGenVoiceOrb(
                    voiceState = voiceState,
                    rmsLevel = rmsLevel,
                    isBusy = isBusy,
                    size = 92.dp,
                    onClick = if (voiceState == VoiceState.SPEAKING) onStopSpeaking else onTapOrb,
                )
                Spacer(Modifier.height(6.dp))
                VoiceWaveformBars(
                    rmsLevel = rmsLevel,
                    active = voiceState == VoiceState.LISTENING_COMMAND || voiceState == VoiceState.SPEAKING,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = partialTranscript.ifBlank {
                        when (voiceState) {
                            VoiceState.WAKE_STANDBY -> "Ready for \"Hi\" or \"MyGen\""
                            VoiceState.LISTENING_COMMAND -> "Listening now..."
                            VoiceState.SPEAKING -> "Speaking response..."
                            VoiceState.IDLE -> "Tap orb or press Ctrl+M"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                WakeToggleChip(
                    wakeWordActive = wakeWordActive,
                    onToggleWakeWord = onToggleWakeWord,
                )
            }

            HorizontalDivider(color = ObsidianOutline)

            // Quick Commands Wrap Grid
            Text("Quick Commands", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickCommands.take(8).forEach { cmd ->
                    Surface(
                        onClick = { onSendCommand(cmd) },
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("quick_cmd_chip"),
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Recent Actions
            if (recentActions.isNotEmpty()) {
                HorizontalDivider(color = ObsidianOutline)
                Text("Recent Actions", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentActions.forEach { action ->
                        Surface(
                            onClick = { onRunAction(action) },
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Launch ${action.title}",
                                    tint = SolarAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = action.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ObsidianOutline)

            // Keyboard Shortcuts Reference
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = IrisViolet, modifier = Modifier.size(16.dp))
                Text("Laptop Shortcuts", style = MaterialTheme.typography.titleSmall, color = IrisViolet)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LaptopKeyCapBadge(keys = "Enter", label = "Send command")
                LaptopKeyCapBadge(keys = "Ctrl+M", label = "Voice orb / Stop")
                LaptopKeyCapBadge(keys = "Ctrl+K", label = "Focus input bar")
                LaptopKeyCapBadge(keys = "Ctrl+1..5", label = "Switch sections")
                LaptopKeyCapBadge(keys = "Esc", label = "Stop speech")
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: AgentMessage,
    maxBubbleWidthDp: Int = 560,
    onSpeak: () -> Unit,
    onRunAction: () -> Unit,
) {
    val isUser = message.role == "user"
    val cleanDisplayText = remember(message.text, message.codeBlock) {
        if (!message.codeBlock.isNullOrBlank()) {
            message.text.replace(Regex("```[a-zA-Z0-9_+#.-]*\\s*\\n[\\s\\S]*?```"), "").trim()
        } else message.text
    }

    Column(
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp,
            ),
            color = if (isUser) NeonCyan.copy(alpha = 0.16f) else ObsidianContainer,
            border = BorderStroke(1.dp, if (isUser) NeonCyan.copy(alpha = 0.45f) else ObsidianOutline),
            modifier = Modifier.widthIn(max = maxBubbleWidthDp.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "MyGen · ${AgentMode.fromRaw(message.mode).label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                            )
                        }
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("speak_reply_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Read reply aloud",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                if (cleanDisplayText.isNotBlank()) {
                    Text(
                        text = cleanDisplayText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (!message.codeBlock.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    CodeBlockCard(
                        language = message.codeLanguage ?: "Code",
                        code = message.codeBlock,
                    )
                }
                if (!message.actionLabel.isNullOrBlank() && !message.actionTarget.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    ActionLaunchBadge(
                        label = "Re-run: ${message.actionLabel}",
                        onClick = onRunAction,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingBubble(text: String, mode: AgentMode) {
    Surface(
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
        color = ObsidianContainer,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
        modifier = Modifier.widthIn(max = 620.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = if (mode == AgentMode.DEEP_THINK) SolarAmber else NeonCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (mode == AgentMode.DEEP_THINK) "Thinking deeply..." else "MyGen is responding...",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mode == AgentMode.DEEP_THINK) SolarAmber else NeonCyan,
                )
            }
            if (text.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
