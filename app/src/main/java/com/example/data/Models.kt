package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AgentMode(val label: String, val modelTag: String, val description: String) {
    FAST("Fast", "flash-lite", "Sub-second quick routing & replies"),
    AGENT("Agent", "hydrogen", "Balanced multi-turn intelligence"),
    DEEP_THINK("Deep Think", "hydrogen HIGH", "Deep reasoning & architecture");

    companion object {
        fun fromRaw(raw: String?): AgentMode =
            entries.firstOrNull { it.name == raw } ?: AGENT
    }
}

enum class ActionType(val label: String) {
    OPEN_APP("Open App"),
    SYSTEM_CONTROL("System"),
    ORDER_ITEM("Order"),
    WEB_SEARCH("Web Search"),
    NAVIGATE_MAPS("Navigate"),
    SET_ALARM("Set Alarm"),
    CALL_PHONE("Call"),
    SEND_EMAIL("Email"),
    CONTINUE_CODE("Code");

    companion object {
        fun fromRaw(raw: String?): ActionType =
            entries.firstOrNull { it.name == raw } ?: WEB_SEARCH
    }
}

enum class ActionStatus(val label: String) {
    PENDING("Pending"),
    LAUNCHED("Launched"),
    COMPLETED("Done");

    companion object {
        fun fromRaw(raw: String?): ActionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class StudioTool(val label: String) {
    IMAGE("Create Image"),
    VISION("Analyze"),
    AUDIO("Transcribe"),
    TTS("Voice Synth"),
    MAPS("Places");

    companion object {
        fun fromRaw(raw: String?): StudioTool =
            entries.firstOrNull { it.name == raw } ?: IMAGE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val wakeWordEnabled: Boolean = true,
    val autoSpeak: Boolean = true,
    val defaultMode: String = AgentMode.AGENT.name,
    val voiceSpeed: Double = 1.0,
    val voicePitch: Double = 1.0,
    val personaNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AgentMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val mode: String = AgentMode.AGENT.name,
    val actionType: String? = null,
    val actionTarget: String? = null,
    val actionLabel: String? = null,
    val codeBlock: String? = null,
    val codeLanguage: String? = null,
    val orderSeq: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AgentAction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actionType: String = ActionType.OPEN_APP.name,
    val title: String = "",
    val target: String = "",
    val detail: String? = null,
    val vendor: String? = null,
    val status: String = ActionStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CodeSnippet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val language: String = "Kotlin",
    val sourceCode: String = "",
    val continuation: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudioRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tool: String = StudioTool.IMAGE.name,
    val prompt: String = "",
    val resultSummary: String = "",
    val aspectRatio: String? = null,
    val resolution: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
