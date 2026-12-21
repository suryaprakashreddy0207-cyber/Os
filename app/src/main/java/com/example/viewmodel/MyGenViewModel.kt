package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agent.AgentIntentExecutor
import com.example.agent.AndroidSystemStatus
import com.example.agent.DeviceAppsHelper
import com.example.agent.GeminiAgentService
import com.example.agent.InstalledAppItem
import com.example.agent.MyGenAspectRatio
import com.example.agent.MyGenImageSize
import com.example.data.ActionStatus
import com.example.data.ActionType
import com.example.data.AgentAction
import com.example.data.AgentMessage
import com.example.data.AgentMode
import com.example.data.CodeSnippet
import com.example.data.LocalMyGenRepository
import com.example.data.StudioRecord
import com.example.data.StudioTool
import com.example.data.UiState
import com.example.data.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ImageStudioState {
    data object Idle : ImageStudioState
    data object Loading : ImageStudioState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageStudioState
    data class Error(val message: String) : ImageStudioState
}

sealed interface StreamToolState {
    data object Idle : StreamToolState
    data object Loading : StreamToolState
    data class Streaming(val text: String) : StreamToolState
    data class Success(val text: String, val mapsQuery: String? = null) : StreamToolState
    data class Error(val message: String) : StreamToolState
}

class MyGenViewModel(
    private val repository: LocalMyGenRepository,
    private val aiService: GeminiAgentService = GeminiAgentService(),
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load settings")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<AgentMessage>>> = repository.observeMessages()
        .map<List<AgentMessage>, UiState<List<AgentMessage>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load messages")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val actionsState: StateFlow<UiState<List<AgentAction>>> = repository.observeActions()
        .map<List<AgentAction>, UiState<List<AgentAction>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load actions")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val snippetsState: StateFlow<UiState<List<CodeSnippet>>> = repository.observeSnippets()
        .map<List<CodeSnippet>, UiState<List<CodeSnippet>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load snippets")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val studioRecordsState: StateFlow<UiState<List<StudioRecord>>> = repository.observeStudioRecords()
        .map<List<StudioRecord>, UiState<List<StudioRecord>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load studio history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeMode = MutableStateFlow(AgentMode.AGENT)
    val activeMode: StateFlow<AgentMode> = _activeMode.asStateFlow()

    private val _isAgentBusy = MutableStateFlow(false)
    val isAgentBusy: StateFlow<Boolean> = _isAgentBusy.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _agentError = MutableStateFlow<String?>(null)
    val agentError: StateFlow<String?> = _agentError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Real installed Android apps & OS status
    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _systemStatus = MutableStateFlow<AndroidSystemStatus?>(null)
    val systemStatus: StateFlow<AndroidSystemStatus?> = _systemStatus.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    // Studio states
    private val _imageState = MutableStateFlow<ImageStudioState>(ImageStudioState.Idle)
    val imageState: StateFlow<ImageStudioState> = _imageState.asStateFlow()

    private val _mediaAnalysisState = MutableStateFlow<StreamToolState>(StreamToolState.Idle)
    val mediaAnalysisState: StateFlow<StreamToolState> = _mediaAnalysisState.asStateFlow()

    private val _audioState = MutableStateFlow<StreamToolState>(StreamToolState.Idle)
    val audioState: StateFlow<StreamToolState> = _audioState.asStateFlow()

    private val _mapsState = MutableStateFlow<StreamToolState>(StreamToolState.Idle)
    val mapsState: StateFlow<StreamToolState> = _mapsState.asStateFlow()

    private val _codeState = MutableStateFlow<StreamToolState>(StreamToolState.Idle)
    val codeState: StateFlow<StreamToolState> = _codeState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
        }
    }

    fun refreshDeviceApps(context: Context) {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { DeviceAppsHelper.queryInstalledApps(context) }
            _installedApps.value = apps
            _systemStatus.value = DeviceAppsHelper.getSystemStatus(context, apps.size)
            _torchOn.value = DeviceAppsHelper.isTorchOn()
        }
    }

    fun toggleFlashlight(context: Context) {
        val result = DeviceAppsHelper.toggleFlashlight(context)
        _torchOn.value = DeviceAppsHelper.isTorchOn()
        _statusBanner.value = result.statusText
        viewModelScope.launch {
            repository.logAction(
                actionType = ActionType.SYSTEM_CONTROL,
                title = "Toggle Flashlight",
                target = if (_torchOn.value) "flashlight on" else "flashlight off",
                status = if (result.launched) ActionStatus.LAUNCHED else ActionStatus.PENDING,
            )
        }
    }

    fun launchSystemAction(context: Context, type: ActionType, title: String, target: String) {
        val result = AgentIntentExecutor.execute(context, type, target)
        _torchOn.value = DeviceAppsHelper.isTorchOn()
        _statusBanner.value = result.statusText
        viewModelScope.launch {
            repository.logAction(
                actionType = type,
                title = title,
                target = result.fallbackUrl ?: target,
                status = if (result.launched) ActionStatus.LAUNCHED else ActionStatus.PENDING,
            )
        }
    }

    fun launchInstalledApp(context: Context, app: InstalledAppItem) {
        val ok = DeviceAppsHelper.launchInstalledApp(context, app.packageName)
        _statusBanner.value = if (ok) "Launched ${app.label}" else "Could not open ${app.label}"
        viewModelScope.launch {
            repository.logAction(
                actionType = ActionType.OPEN_APP,
                title = "Open ${app.label}",
                target = app.packageName,
                status = if (ok) ActionStatus.LAUNCHED else ActionStatus.PENDING,
            )
        }
    }

    fun selectMode(mode: AgentMode) {
        _activeMode.value = mode
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun dismissError() {
        _agentError.value = null
    }

    fun sendAgentCommand(
        context: Context,
        rawInput: String,
        onSpeakReply: (String) -> Unit,
    ) {
        val input = rawInput.trim()
        if (input.isEmpty() || _isAgentBusy.value) return

        val profile = (profileState.value as? UiState.Success)?.data
        val mode = _activeMode.value
        val existingMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val nextSeq = (existingMessages.maxOfOrNull { it.orderSeq } ?: 0L) + 1L

        _isAgentBusy.value = true
        _agentError.value = null
        _streamingReply.value = ""

        viewModelScope.launch {
            try {
                repository.addMessage(
                    role = "user",
                    text = input,
                    mode = mode,
                    orderSeq = nextSeq,
                )

                // 1. Instant sub-second local greeting activation when user says "Hi" / "Hey" / "Hello" / "MyGen"
                if (isPureGreeting(input)) {
                    val reply = "Hi! MyGen is active on Android ${android.os.Build.VERSION.RELEASE}. Say or type what you need—open apps, toggle flashlight, order items, continue code, or ask anything."
                    repository.addMessage(
                        role = "model",
                        text = reply,
                        mode = AgentMode.FAST,
                        orderSeq = nextSeq + 1L,
                    )
                    _statusBanner.value = "MyGen Activated"
                    if (profile?.autoSpeak != false) onSpeakReply(reply)
                    return@launch
                }

                // 2. Instant sub-second local Android app / system control matching (zero latency, works offline!)
                val fastLocal = tryFastLocalAction(input)
                if (fastLocal != null) {
                    val (type, title, target) = fastLocal
                    val exec = AgentIntentExecutor.execute(context.applicationContext, type, target)
                    _torchOn.value = DeviceAppsHelper.isTorchOn()
                    repository.logAction(
                        actionType = type,
                        title = title,
                        target = exec.fallbackUrl ?: target,
                        status = if (exec.launched) ActionStatus.LAUNCHED else ActionStatus.PENDING,
                    )
                    val reply = exec.statusText
                    repository.addMessage(
                        role = "model",
                        text = reply,
                        mode = AgentMode.FAST,
                        orderSeq = nextSeq + 1L,
                        actionType = type.name,
                        actionTarget = exec.fallbackUrl ?: target,
                        actionLabel = title,
                    )
                    _statusBanner.value = exec.statusText
                    if (profile?.autoSpeak != false) onSpeakReply(reply)
                    return@launch
                }

                // 3. Gemini structured intent router
                val plan = runCatching { aiService.routeIntent(input) }.getOrNull()
                val detectedAction = plan?.actionType

                if (detectedAction != null && detectedAction != ActionType.CONTINUE_CODE) {
                    val exec = AgentIntentExecutor.execute(
                        context = context.applicationContext,
                        type = detectedAction,
                        target = plan.target,
                        vendor = plan.vendor,
                        detail = plan.detail,
                    )
                    _torchOn.value = DeviceAppsHelper.isTorchOn()
                    repository.logAction(
                        actionType = detectedAction,
                        title = plan.title,
                        target = exec.fallbackUrl ?: plan.target,
                        detail = plan.detail,
                        vendor = plan.vendor,
                        status = if (exec.launched) ActionStatus.LAUNCHED else ActionStatus.PENDING,
                    )
                    val replyText = buildString {
                        append(plan.spokenReply.ifBlank { exec.statusText })
                        if (exec.statusText.isNotBlank() && !plan.spokenReply.contains(exec.statusText, ignoreCase = true)) {
                            append("\n\n${exec.statusText}")
                        }
                    }
                    repository.addMessage(
                        role = "model",
                        text = replyText,
                        mode = AgentMode.FAST,
                        orderSeq = nextSeq + 1L,
                        actionType = detectedAction.name,
                        actionTarget = exec.fallbackUrl ?: plan.target,
                        actionLabel = plan.title,
                    )
                    _statusBanner.value = exec.statusText
                    if (profile?.autoSpeak != false) onSpeakReply(plan.spokenReply.ifBlank { exec.statusText })
                } else {
                    // 4. Streaming multi-turn Gemini response
                    val streamed = aiService.streamChatReply(
                        historyMessages = existingMessages,
                        userPrompt = input,
                        mode = mode,
                        personaNote = profile?.personaNote,
                        onDelta = { partial -> _streamingReply.value = partial },
                    )
                    val finalReply = streamed.ifBlank { "I couldn't generate a response for that request." }
                    val extractedCode = extractFirstCodeBlock(finalReply)
                    if (detectedAction == ActionType.CONTINUE_CODE && extractedCode != null) {
                        repository.saveSnippet(
                            title = plan.title.ifBlank { "Agent Code" },
                            language = extractedCode.first.ifBlank { "Kotlin" },
                            sourceCode = input,
                            continuation = extractedCode.second,
                        )
                    }
                    repository.addMessage(
                        role = "model",
                        text = finalReply,
                        mode = mode,
                        orderSeq = nextSeq + 1L,
                        actionType = if (detectedAction == ActionType.CONTINUE_CODE) ActionType.CONTINUE_CODE.name else null,
                        actionLabel = if (detectedAction == ActionType.CONTINUE_CODE) "Saved to Code Vault" else null,
                        codeBlock = extractedCode?.second,
                        codeLanguage = extractedCode?.first,
                    )
                    if (profile?.autoSpeak != false && finalReply.isNotBlank()) {
                        onSpeakReply(finalReply)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Agent request timed out", e)
                _agentError.value = "MyGen timed out. Try Fast mode or re-send your request."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent request failed", e)
                _agentError.value = e.localizedMessage ?: "MyGen encountered an error."
            } finally {
                _streamingReply.value = ""
                _isAgentBusy.value = false
            }
        }
    }

    private fun isPureGreeting(input: String): Boolean =
        GREETING_REGEX.matches(input.trim())

    private fun tryFastLocalAction(input: String): Triple<ActionType, String, String>? {
        val lower = input.lowercase().trim()
        // Flashlight instant controls
        if ("flashlight" in lower || "torch" in lower) {
            return when {
                "off" in lower -> Triple(ActionType.SYSTEM_CONTROL, "Flashlight Off", "flashlight off")
                "on" in lower -> Triple(ActionType.SYSTEM_CONTROL, "Flashlight On", "flashlight on")
                else -> Triple(ActionType.SYSTEM_CONTROL, "Toggle Flashlight", "flashlight")
            }
        }
        // Direct "open <app/control>" commands
        val openMatch = OPEN_CMD_REGEX.find(lower)
        if (openMatch != null) {
            val target = openMatch.groupValues[1].trim()
            if (target.isNotEmpty() && target.length <= 40) {
                val isSys = listOf("wifi", "wi-fi", "bluetooth", "settings", "battery", "display", "sound", "storage", "assistant")
                    .any { it in target }
                val type = if (isSys) ActionType.SYSTEM_CONTROL else ActionType.OPEN_APP
                val pretty = target.replaceFirstChar { it.uppercase() }
                return Triple(type, "Open $pretty", target)
            }
        }
        return null
    }

    fun clearConversation() {
        viewModelScope.launch {
            repository.clearMessages().onSuccess {
                _statusBanner.value = "Conversation cleared"
            }
        }
    }

    fun updateActionStatus(actionId: String, status: ActionStatus) {
        viewModelScope.launch {
            repository.updateActionStatus(actionId, status)
        }
    }

    fun deleteAction(actionId: String) {
        viewModelScope.launch {
            repository.deleteAction(actionId)
        }
    }

    fun continueCodeSnippet(
        title: String,
        language: String,
        sourceCode: String,
        instruction: String,
    ) {
        if (sourceCode.isBlank()) return
        _codeState.value = StreamToolState.Loading
        viewModelScope.launch {
            try {
                val output = aiService.continueCode(
                    language = language,
                    sourceCode = sourceCode,
                    instruction = instruction.ifBlank { "Continue and complete this code cleanly." },
                    onDelta = { partial -> _codeState.value = StreamToolState.Streaming(partial) },
                )
                val codeOnly = extractFirstCodeBlock(output)?.second ?: output
                _codeState.value = StreamToolState.Success(output)
                repository.saveSnippet(
                    title = title.ifBlank { "$language Continuation" },
                    language = language,
                    sourceCode = sourceCode,
                    continuation = codeOnly,
                )
                _statusBanner.value = "Saved continuation to Code Vault"
            } catch (e: TimeoutCancellationException) {
                _codeState.value = StreamToolState.Error("Code generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code continuation failed", e)
                _codeState.value = StreamToolState.Error(e.localizedMessage ?: "Failed to continue code.")
            }
        }
    }

    fun deleteSnippet(snippetId: String) {
        viewModelScope.launch {
            repository.deleteSnippet(snippetId)
        }
    }

    fun generateStudioImage(
        prompt: String,
        ratio: MyGenAspectRatio,
        size: MyGenImageSize,
        referenceBitmap: Bitmap?,
    ) {
        if (prompt.isBlank()) return
        _imageState.value = ImageStudioState.Loading
        viewModelScope.launch {
            try {
                val bitmap = aiService.generateOrEditImage(
                    prompt = prompt,
                    aspectRatio = ratio,
                    imageSize = size,
                    referenceBitmap = referenceBitmap,
                )
                if (bitmap != null) {
                    _imageState.value = ImageStudioState.Success(bitmap, prompt)
                    repository.addStudioRecord(
                        tool = StudioTool.IMAGE,
                        prompt = prompt,
                        resultSummary = "Generated ${ratio.label} image at ${size.label}",
                        aspectRatio = ratio.label,
                        resolution = size.label,
                    )
                } else {
                    _imageState.value = ImageStudioState.Error("No image was returned by the model.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageState.value = ImageStudioState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image studio failed", e)
                _imageState.value = ImageStudioState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun analyzeSelectedImage(bitmap: Bitmap, prompt: String) {
        _mediaAnalysisState.value = StreamToolState.Loading
        viewModelScope.launch {
            try {
                val result = aiService.analyzeImage(
                    bitmap = bitmap,
                    question = prompt,
                    onDelta = { _mediaAnalysisState.value = StreamToolState.Streaming(it) },
                )
                _mediaAnalysisState.value = StreamToolState.Success(result)
                repository.addStudioRecord(
                    tool = StudioTool.VISION,
                    prompt = prompt.ifBlank { "Image analysis" },
                    resultSummary = result.take(1500),
                )
            } catch (e: TimeoutCancellationException) {
                _mediaAnalysisState.value = StreamToolState.Error("Analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mediaAnalysisState.value = StreamToolState.Error(e.localizedMessage ?: "Image analysis failed.")
            }
        }
    }

    fun analyzeVideoBytes(bytes: ByteArray, mimeType: String, prompt: String) {
        if (bytes.size > 20 * 1024 * 1024) {
            _mediaAnalysisState.value = StreamToolState.Error("Video exceeds 20 MB inline limit. Pick a shorter clip.")
            return
        }
        _mediaAnalysisState.value = StreamToolState.Loading
        viewModelScope.launch {
            try {
                val q = prompt.ifBlank { "Summarize the key events, objects, text, and insights from this video." }
                val result = aiService.analyzeMediaBytes(
                    bytes = bytes,
                    mimeType = mimeType,
                    question = q,
                    onDelta = { _mediaAnalysisState.value = StreamToolState.Streaming(it) },
                )
                _mediaAnalysisState.value = StreamToolState.Success(result)
                repository.addStudioRecord(
                    tool = StudioTool.VISION,
                    prompt = q,
                    resultSummary = result.take(1500),
                )
            } catch (e: TimeoutCancellationException) {
                _mediaAnalysisState.value = StreamToolState.Error("Video analysis timed out. Try a shorter clip.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mediaAnalysisState.value = StreamToolState.Error(e.localizedMessage ?: "Video analysis failed.")
            }
        }
    }

    fun transcribeAudioBytes(bytes: ByteArray, mimeType: String) {
        if (bytes.size > 20 * 1024 * 1024) {
            _audioState.value = StreamToolState.Error("Audio file exceeds 20 MB limit.")
            return
        }
        _audioState.value = StreamToolState.Loading
        viewModelScope.launch {
            try {
                val result = aiService.analyzeMediaBytes(
                    bytes = bytes,
                    mimeType = mimeType,
                    question = "Transcribe this audio accurately with speaker breaks if present, then provide a brief 2-bullet summary and any action items.",
                    onDelta = { _audioState.value = StreamToolState.Streaming(it) },
                )
                _audioState.value = StreamToolState.Success(result)
                repository.addStudioRecord(
                    tool = StudioTool.AUDIO,
                    prompt = "Audio transcription ($mimeType)",
                    resultSummary = result.take(1500),
                )
            } catch (e: TimeoutCancellationException) {
                _audioState.value = StreamToolState.Error("Transcription timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _audioState.value = StreamToolState.Error(e.localizedMessage ?: "Audio transcription failed.")
            }
        }
    }

    fun searchPlaces(query: String) {
        if (query.isBlank()) return
        _mapsState.value = StreamToolState.Loading
        viewModelScope.launch {
            try {
                val raw = aiService.queryPlaces(
                    query = query,
                    onDelta = { _mapsState.value = StreamToolState.Streaming(it) },
                )
                val markerIdx = raw.indexOf("MAPS_QUERY:")
                val mapsQuery = if (markerIdx >= 0) {
                    raw.substring(markerIdx + "MAPS_QUERY:".length).lineSequence().firstOrNull()?.trim().orEmpty()
                } else query
                val display = if (markerIdx >= 0) raw.substring(0, markerIdx).trim() else raw
                _mapsState.value = StreamToolState.Success(display, mapsQuery.ifBlank { query })
                repository.addStudioRecord(
                    tool = StudioTool.MAPS,
                    prompt = query,
                    resultSummary = display.take(1500),
                )
            } catch (e: TimeoutCancellationException) {
                _mapsState.value = StreamToolState.Error("Places lookup timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mapsState.value = StreamToolState.Error(e.localizedMessage ?: "Places lookup failed.")
            }
        }
    }

    fun saveSettings(
        wakeWordEnabled: Boolean,
        autoSpeak: Boolean,
        defaultMode: AgentMode,
        voiceSpeed: Double,
        voicePitch: Double,
        personaNote: String,
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                wakeWordEnabled = wakeWordEnabled,
                autoSpeak = autoSpeak,
                defaultMode = defaultMode,
                voiceSpeed = voiceSpeed,
                voicePitch = voicePitch,
                personaNote = personaNote,
            ).onSuccess {
                _activeMode.value = defaultMode
                _statusBanner.value = "Settings saved"
            }.onFailure {
                _agentError.value = it.localizedMessage ?: "Could not save settings."
            }
        }
    }

    private fun extractFirstCodeBlock(text: String): Pair<String, String>? {
        val match = CODE_FENCE_REGEX.find(text) ?: return null
        val lang = match.groupValues[1].trim().ifEmpty { "Code" }
        val code = match.groupValues[2].trim()
        return if (code.isNotEmpty()) lang to code else null
    }

    private companion object {
        const val TAG = "MyGenVM"
        val CODE_FENCE_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
        val GREETING_REGEX = Regex(
            "^(?:hi|hey|hello|yo|hi\\s+my\\s?gen|hey\\s+my\\s?gen|hello\\s+my\\s?gen|my\\s?gen)[\\s!?.]*$",
            RegexOption.IGNORE_CASE,
        )
        val OPEN_CMD_REGEX = Regex("^(?:please\\s+)?(?:open|launch|start)\\s+(?:the\\s+)?(.+?)(?:\\s+app)?[.!?]*$")
    }
}
