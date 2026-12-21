package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.agent.VoiceEngine
import com.example.agent.VoiceState
import com.example.core.configureAppCheck
import com.example.data.LocalMyGenRepository
import com.example.data.MyGenDatabase
import com.example.data.UiState
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.screens.ActionsCodeScreen
import com.example.ui.screens.AgentHomeScreen
import com.example.ui.screens.AppsControlScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.MyGenTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateSecondary
import com.example.viewmodel.MyGenViewModel

private enum class MyGenTab(val label: String, val icon: ImageVector, val testTag: String) {
    AGENT("Agent", Icons.Rounded.Mic, "nav_agent"),
    APPS("Apps", Icons.Rounded.Apps, "nav_apps"),
    ACTIONS("Actions", Icons.Rounded.Code, "nav_actions"),
    STUDIO("Studio", Icons.Rounded.AutoAwesome, "nav_studio"),
    SETTINGS("Settings", Icons.Rounded.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before UI, ViewModels, or Firebase AI calls.
        configureAppCheck(this, intent)

        val launchedAsAssistant =
            intent?.action == Intent.ACTION_ASSIST ||
                intent?.action == Intent.ACTION_VOICE_COMMAND

        enableEdgeToEdge()
        setContent {
            MyGenTheme {
                MyGenAgentOsShell(launchedAsAssistant = launchedAsAssistant)
            }
        }
    }
}

@Composable
private fun MyGenAgentOsShell(launchedAsAssistant: Boolean) {
    val context = LocalContext.current

    val viewModel: MyGenViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = MyGenDatabase.getInstance(app)
                MyGenViewModel(LocalMyGenRepository(db.myGenDao()))
            }
        }
    )

    LaunchedEffect(Unit) {
        viewModel.refreshDeviceApps(context)
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val actionsState by viewModel.actionsState.collectAsStateWithLifecycle()
    val snippetsState by viewModel.snippetsState.collectAsStateWithLifecycle()
    val studioRecordsState by viewModel.studioRecordsState.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val isAgentBusy by viewModel.isAgentBusy.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val agentError by viewModel.agentError.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()
    val torchOn by viewModel.torchOn.collectAsStateWithLifecycle()
    val imageState by viewModel.imageState.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaAnalysisState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val mapsState by viewModel.mapsState.collectAsStateWithLifecycle()
    val codeState by viewModel.codeState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val voiceSpeed = (profile?.voiceSpeed ?: 1.0).toFloat()
    val voicePitch = (profile?.voicePitch ?: 1.0).toFloat()
    val currentSpeed by rememberUpdatedState(voiceSpeed)
    val currentPitch by rememberUpdatedState(voicePitch)

    var currentTab by remember { mutableStateOf(MyGenTab.AGENT) }
    var wakeWordActive by remember { mutableStateOf(false) }
    val commandFocusRequester = remember { FocusRequester() }

    var voiceEngineHolder: VoiceEngine? by remember { mutableStateOf(null) }
    val voiceEngine = remember {
        VoiceEngine(
            context = context,
            onWakeDetected = { currentTab = MyGenTab.AGENT },
            onCommandCaptured = { spokenCommand ->
                currentTab = MyGenTab.AGENT
                viewModel.sendAgentCommand(context, spokenCommand) { reply ->
                    voiceEngineHolder?.speak(reply, speed = currentSpeed, pitch = currentPitch)
                }
            },
            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
        ).also { voiceEngineHolder = it }
    }

    val speakHelper: (String) -> Unit = { text ->
        voiceEngine.speak(text, speed = voiceSpeed, pitch = voicePitch)
    }

    val voiceState by voiceEngine.voiceState.collectAsStateWithLifecycle()
    val partialTranscript by voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by voiceEngine.rmsLevel.collectAsStateWithLifecycle()

    DisposableEffect(voiceEngine) {
        onDispose { voiceEngine.release() }
    }

    var pendingAction by remember { mutableStateOf<String?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingAction == "wake") {
                wakeWordActive = true
                voiceEngine.startWakeWordMode()
            } else {
                voiceEngine.startSingleCommand()
            }
        } else {
            Toast.makeText(context, "Allow microphone access for Hi / MyGen voice wake.", Toast.LENGTH_LONG).show()
        }
        pendingAction = null
    }

    fun ensureMicAndRun(mode: String) {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            if (mode == "wake") {
                wakeWordActive = true
                voiceEngine.startWakeWordMode()
            } else {
                voiceEngine.startSingleCommand()
            }
        } else {
            pendingAction = mode
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun toggleWakeWord() {
        if (wakeWordActive) {
            wakeWordActive = false
            voiceEngine.stopAllListening()
        } else {
            ensureMicAndRun("wake")
        }
    }

    // Automatically activate hands-free "Hi / MyGen" listening when mic permission is already granted
    // or when launched directly as the Android assistant.
    LaunchedEffect(launchedAsAssistant) {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic && !wakeWordActive) {
            wakeWordActive = true
            voiceEngine.startWakeWordMode()
        } else if (launchedAsAssistant && !hasMic) {
            pendingAction = "wake"
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    if (currentTab != MyGenTab.AGENT) {
        BackHandler { currentTab = MyGenTab.AGENT }
    }

    ObsidianBackdrop(
        modifier = Modifier.onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when {
                keyEvent.isCtrlPressed && keyEvent.key == Key.One -> {
                    currentTab = MyGenTab.AGENT
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.key == Key.Two -> {
                    currentTab = MyGenTab.APPS
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.key == Key.Three -> {
                    currentTab = MyGenTab.ACTIONS
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.key == Key.Four -> {
                    currentTab = MyGenTab.STUDIO
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.key == Key.Five -> {
                    currentTab = MyGenTab.SETTINGS
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.key == Key.K -> {
                    currentTab = MyGenTab.AGENT
                    runCatching { commandFocusRequester.requestFocus() }
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.isShiftPressed && keyEvent.key == Key.W -> {
                    toggleWakeWord()
                    true
                }
                keyEvent.isCtrlPressed && keyEvent.key == Key.M -> {
                    if (voiceState == VoiceState.SPEAKING) voiceEngine.stopSpeaking() else ensureMicAndRun("single")
                    true
                }
                keyEvent.key == Key.Escape -> {
                    if (voiceState == VoiceState.SPEAKING) {
                        voiceEngine.stopSpeaking()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            val contentHost: @Composable () -> Unit = {
                when (currentTab) {
                    MyGenTab.AGENT -> AgentHomeScreen(
                        messagesState = messagesState,
                        actionsState = actionsState,
                        activeMode = activeMode,
                        isBusy = isAgentBusy,
                        streamingReply = streamingReply,
                        agentError = agentError,
                        statusBanner = statusBanner,
                        voiceState = voiceState,
                        partialTranscript = partialTranscript,
                        rmsLevel = rmsLevel,
                        wakeWordActive = wakeWordActive,
                        commandFocusRequester = commandFocusRequester,
                        onToggleWakeWord = ::toggleWakeWord,
                        onTapOrb = { ensureMicAndRun("single") },
                        onStopSpeaking = { voiceEngine.stopSpeaking() },
                        onSelectMode = viewModel::selectMode,
                        onSendCommand = { cmd -> viewModel.sendAgentCommand(context, cmd, speakHelper) },
                        onSpeakText = speakHelper,
                        onClearChat = viewModel::clearConversation,
                        onDismissError = viewModel::dismissError,
                        onDismissBanner = viewModel::dismissBanner,
                    )
                    MyGenTab.APPS -> AppsControlScreen(
                        systemStatus = systemStatus,
                        installedApps = installedApps,
                        torchOn = torchOn,
                        onRefresh = { viewModel.refreshDeviceApps(context) },
                        onToggleFlashlight = { viewModel.toggleFlashlight(context) },
                        onLaunchSystemAction = { type, title, target ->
                            viewModel.launchSystemAction(context, type, title, target)
                        },
                        onLaunchApp = { app -> viewModel.launchInstalledApp(context, app) },
                    )
                    MyGenTab.ACTIONS -> ActionsCodeScreen(
                        actionsState = actionsState,
                        snippetsState = snippetsState,
                        codeToolState = codeState,
                        onUpdateActionStatus = viewModel::updateActionStatus,
                        onDeleteAction = viewModel::deleteAction,
                        onContinueCode = viewModel::continueCodeSnippet,
                        onDeleteSnippet = viewModel::deleteSnippet,
                    )
                    MyGenTab.STUDIO -> StudioScreen(
                        imageState = imageState,
                        mediaState = mediaState,
                        audioState = audioState,
                        mapsState = mapsState,
                        recordsState = studioRecordsState,
                        onGenerateImage = viewModel::generateStudioImage,
                        onAnalyzeImage = viewModel::analyzeSelectedImage,
                        onAnalyzeVideo = viewModel::analyzeVideoBytes,
                        onTranscribeAudio = viewModel::transcribeAudioBytes,
                        onSearchPlaces = viewModel::searchPlaces,
                        onSpeakText = speakHelper,
                    )
                    MyGenTab.SETTINGS -> SettingsScreen(
                        profileState = profileState,
                        onSaveSettings = viewModel::saveSettings,
                    )
                }
            }

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_mygen_orb),
                                    contentDescription = "MyGen",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(38.dp).clip(CircleShape),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "MyGen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                )
                            }
                        },
                    ) {
                        MyGenTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = tab == currentTab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = ObsidianContainer,
                                    unselectedIconColor = SlateSecondary,
                                    unselectedTextColor = SlateSecondary,
                                ),
                                modifier = Modifier
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag(tab.testTag),
                            )
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        contentHost()
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            MyGenTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = tab == currentTab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ObsidianContainer,
                                        unselectedIconColor = SlateSecondary,
                                        unselectedTextColor = SlateSecondary,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                    ) {
                        contentHost()
                    }
                }
            }
        }
    }
}
