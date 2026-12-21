package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.agent.DeviceAppsHelper
import com.example.data.AgentMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.LaptopKeyCapBadge
import com.example.ui.components.ModeSelectorRow
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarAmber

@Composable
fun SettingsScreen(
    profileState: UiState<UserProfile?>,
    onSaveSettings: (
        wakeWordEnabled: Boolean,
        autoSpeak: Boolean,
        defaultMode: AgentMode,
        voiceSpeed: Double,
        voicePitch: Double,
        personaNote: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data

    var wakeWordEnabled by remember { mutableStateOf(true) }
    var autoSpeak by remember { mutableStateOf(true) }
    var defaultMode by remember { mutableStateOf(AgentMode.AGENT) }
    var voiceSpeed by remember { mutableDoubleStateOf(1.0) }
    var voicePitch by remember { mutableDoubleStateOf(1.0) }
    var personaNote by remember { mutableStateOf("") }

    LaunchedEffect(profile) {
        if (profile != null) {
            wakeWordEnabled = profile.wakeWordEnabled
            autoSpeak = profile.autoSpeak
            defaultMode = AgentMode.fromRaw(profile.defaultMode)
            voiceSpeed = profile.voiceSpeed
            voicePitch = profile.voicePitch
            personaNote = profile.personaNote.orEmpty()
        }
    }

    val osCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianContainer,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_mygen_orb),
                        contentDescription = "MyGen Agent Core",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("MyGen Agent OS", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · Laptop & Mobile Ready · No login",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPulse,
                        )
                    }
                    Icon(Icons.Rounded.Android, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(26.dp))
                }
                OutlinedButton(
                    onClick = { DeviceAppsHelper.openSystemSetting(context, "assistant") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .testTag("set_default_assistant_button"),
                ) {
                    Icon(Icons.Rounded.SettingsVoice, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Configure as System Assistant", color = NeonCyan)
                }
            }
        }
    }

    val shortcutsAndGuideCard: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianContainer,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = IrisViolet, modifier = Modifier.size(18.dp))
                        Text("Laptop Keyboard Shortcuts", style = MaterialTheme.typography.titleMedium, color = IrisViolet)
                    }
                    LaptopKeyCapBadge(keys = "Enter", label = "Send command or question")
                    LaptopKeyCapBadge(keys = "Shift+Enter", label = "Insert multi-line break in input")
                    LaptopKeyCapBadge(keys = "Ctrl+M", label = "Activate voice orb or stop speaking")
                    LaptopKeyCapBadge(keys = "Ctrl+Shift+W", label = "Toggle hands-free Hi / MyGen wake")
                    LaptopKeyCapBadge(keys = "Ctrl+K", label = "Jump to command bar")
                    LaptopKeyCapBadge(keys = "Ctrl+1..5", label = "Switch Agent / Apps / Actions / Studio / Settings")
                    LaptopKeyCapBadge(keys = "Esc", label = "Stop TTS voice output")
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianContainer,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Voice Command Examples", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    val examples = listOf(
                        "\"Hi\" or \"MyGen\" — activate instantly",
                        "\"Open Settings\" / \"Open Wi-Fi\" / \"Open Bluetooth\"",
                        "\"Turn on flashlight\" / \"Turn off flashlight\"",
                        "\"Open Camera\" / \"Open Browser\" / \"Open Files\"",
                        "\"Order iced coffee on DoorDash\"",
                        "\"Set an alarm for 6:30 AM\"",
                        "\"Continue this Kotlin coroutine code\"",
                    )
                    examples.forEach { ex ->
                        Text(ex, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    val voicePrefsCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianContainer,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Voice & Intelligence", style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-Wake on \"Hi\" or \"MyGen\"", style = MaterialTheme.typography.bodyLarge)
                        Text("Hands-free voice activation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = wakeWordEnabled, onCheckedChange = { wakeWordEnabled = it })
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-Speak Replies", style = MaterialTheme.typography.bodyLarge)
                        Text("Read MyGen answers aloud via TTS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoSpeak, onCheckedChange = { autoSpeak = it })
                }

                Text("Default Intelligence Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ModeSelectorRow(selectedMode = defaultMode, onSelect = { defaultMode = it })

                Text("Voice Speed: ${"%.1f".format(voiceSpeed)}x", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = voiceSpeed.toFloat(),
                    onValueChange = { voiceSpeed = it.toDouble() },
                    valueRange = 0.6f..1.8f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan),
                )

                Text("Voice Pitch: ${"%.1f".format(voicePitch)}x", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = voicePitch.toFloat(),
                    onValueChange = { voicePitch = it.toDouble() },
                    valueRange = 0.7f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = SolarAmber, activeTrackColor = SolarAmber),
                )

                OutlinedTextField(
                    value = personaNote,
                    onValueChange = { personaNote = it.take(500) },
                    label = { Text("Custom MyGen instructions (optional)") },
                    placeholder = { Text("e.g. Answer concisely, prefer Kotlin examples") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("persona_note_input"),
                )

                Button(
                    onClick = {
                        onSaveSettings(wakeWordEnabled, autoSpeak, defaultMode, voiceSpeed, voicePitch, personaNote)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .testTag("save_settings_button"),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Settings")
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLaptop = maxWidth >= 900.dp

        LazyColumn(
            contentPadding = PaddingValues(
                start = if (isWideLaptop) 20.dp else 16.dp,
                end = if (isWideLaptop) 20.dp else 16.dp,
                top = 8.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideLaptop) 1240.dp else 820.dp),
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (isWideLaptop) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(0.54f).fillMaxHeight(),
                        ) {
                            osCard()
                            voicePrefsCard()
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(0.46f).fillMaxHeight(),
                        ) {
                            shortcutsAndGuideCard()
                        }
                    }
                }
            } else {
                item { osCard() }
                item { voicePrefsCard() }
                item { shortcutsAndGuideCard() }
            }
        }
    }
}
