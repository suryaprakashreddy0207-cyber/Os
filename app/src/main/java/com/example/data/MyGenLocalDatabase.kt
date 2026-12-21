package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "user_profile")
data class ProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val wakeWordEnabled: Boolean = true,
    val autoSpeak: Boolean = true,
    val defaultMode: String = AgentMode.AGENT.name,
    val voiceSpeed: Double = 1.0,
    val voicePitch: Double = 1.0,
    val personaNote: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val text: String,
    val mode: String,
    val actionType: String? = null,
    val actionTarget: String? = null,
    val actionLabel: String? = null,
    val codeBlock: String? = null,
    val codeLanguage: String? = null,
    val orderSeq: Long,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "actions")
data class ActionEntity(
    @PrimaryKey val id: String,
    val actionType: String,
    val title: String,
    val target: String,
    val detail: String? = null,
    val vendor: String? = null,
    val status: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "snippets")
data class SnippetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val language: String,
    val sourceCode: String,
    val continuation: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "studio_records")
data class StudioRecordEntity(
    @PrimaryKey val id: String,
    val tool: String,
    val prompt: String,
    val resultSummary: String,
    val aspectRatio: String? = null,
    val resolution: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface MyGenDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("SELECT * FROM messages ORDER BY orderSeq ASC")
    fun observeMessages(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageEntity)

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM actions ORDER BY createdAtMs DESC")
    fun observeActions(): Flow<List<ActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: ActionEntity)

    @Query("UPDATE actions SET status = :status, updatedAtMs = :updatedAt WHERE id = :id")
    suspend fun updateActionStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM actions WHERE id = :id")
    suspend fun deleteAction(id: String)

    @Query("SELECT * FROM snippets ORDER BY updatedAtMs DESC")
    fun observeSnippets(): Flow<List<SnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnippet(snippet: SnippetEntity)

    @Query("DELETE FROM snippets WHERE id = :id")
    suspend fun deleteSnippet(id: String)

    @Query("SELECT * FROM studio_records ORDER BY createdAtMs DESC")
    fun observeStudioRecords(): Flow<List<StudioRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudioRecord(record: StudioRecordEntity)
}

@Database(
    entities = [
        ProfileEntity::class,
        MessageEntity::class,
        ActionEntity::class,
        SnippetEntity::class,
        StudioRecordEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MyGenDatabase : RoomDatabase() {
    abstract fun myGenDao(): MyGenDao

    companion object {
        @Volatile
        private var INSTANCE: MyGenDatabase? = null

        fun getInstance(context: Context): MyGenDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyGenDatabase::class.java,
                    "mygen_agent_os.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}

class LocalMyGenRepository(private val dao: MyGenDao) {

    fun observeProfile(): Flow<UserProfile?> = dao.observeProfile().map { entity ->
        entity?.let {
            UserProfile(
                id = it.id,
                userId = "local_user",
                wakeWordEnabled = it.wakeWordEnabled,
                autoSpeak = it.autoSpeak,
                defaultMode = it.defaultMode,
                voiceSpeed = it.voiceSpeed,
                voicePitch = it.voicePitch,
                personaNote = it.personaNote,
            )
        }
    }

    suspend fun ensureDefaultProfile() {
        dao.upsertProfile(ProfileEntity())
    }

    suspend fun updateProfile(
        wakeWordEnabled: Boolean,
        autoSpeak: Boolean,
        defaultMode: AgentMode,
        voiceSpeed: Double,
        voicePitch: Double,
        personaNote: String?,
    ): Result<Unit> = runCatching {
        dao.upsertProfile(
            ProfileEntity(
                id = "local_user",
                wakeWordEnabled = wakeWordEnabled,
                autoSpeak = autoSpeak,
                defaultMode = defaultMode.name,
                voiceSpeed = voiceSpeed.coerceIn(0.5, 2.0),
                voicePitch = voicePitch.coerceIn(0.5, 2.0),
                personaNote = personaNote?.trim()?.take(500)?.ifBlank { null },
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    fun observeMessages(): Flow<List<AgentMessage>> = dao.observeMessages().map { list ->
        list.map {
            AgentMessage(
                id = it.id,
                userId = "local_user",
                role = it.role,
                text = it.text,
                mode = it.mode,
                actionType = it.actionType,
                actionTarget = it.actionTarget,
                actionLabel = it.actionLabel,
                codeBlock = it.codeBlock,
                codeLanguage = it.codeLanguage,
                orderSeq = it.orderSeq,
            )
        }
    }

    suspend fun addMessage(
        role: String,
        text: String,
        mode: AgentMode,
        orderSeq: Long,
        actionType: String? = null,
        actionTarget: String? = null,
        actionLabel: String? = null,
        codeBlock: String? = null,
        codeLanguage: String? = null,
    ): Result<String> = runCatching {
        val id = java.util.UUID.randomUUID().toString()
        dao.insertMessage(
            MessageEntity(
                id = id,
                role = if (role == "model") "model" else "user",
                text = text,
                mode = mode.name,
                actionType = actionType,
                actionTarget = actionTarget,
                actionLabel = actionLabel,
                codeBlock = codeBlock,
                codeLanguage = codeLanguage,
                orderSeq = orderSeq,
            )
        )
        id
    }

    suspend fun clearMessages(): Result<Unit> = runCatching { dao.clearMessages() }

    fun observeActions(): Flow<List<AgentAction>> = dao.observeActions().map { list ->
        list.map {
            AgentAction(
                id = it.id,
                userId = "local_user",
                actionType = it.actionType,
                title = it.title,
                target = it.target,
                detail = it.detail,
                vendor = it.vendor,
                status = it.status,
            )
        }
    }

    suspend fun logAction(
        actionType: ActionType,
        title: String,
        target: String,
        detail: String? = null,
        vendor: String? = null,
        status: ActionStatus = ActionStatus.PENDING,
    ): Result<String> = runCatching {
        val id = java.util.UUID.randomUUID().toString()
        dao.insertAction(
            ActionEntity(
                id = id,
                actionType = actionType.name,
                title = title.trim().ifEmpty { actionType.label },
                target = target,
                detail = detail?.ifBlank { null },
                vendor = vendor?.ifBlank { null },
                status = status.name,
            )
        )
        id
    }

    suspend fun updateActionStatus(actionId: String, status: ActionStatus): Result<Unit> =
        runCatching { dao.updateActionStatus(actionId, status.name) }

    suspend fun deleteAction(actionId: String): Result<Unit> =
        runCatching { dao.deleteAction(actionId) }

    fun observeSnippets(): Flow<List<CodeSnippet>> = dao.observeSnippets().map { list ->
        list.map {
            CodeSnippet(
                id = it.id,
                userId = "local_user",
                title = it.title,
                language = it.language,
                sourceCode = it.sourceCode,
                continuation = it.continuation,
            )
        }
    }

    suspend fun saveSnippet(
        title: String,
        language: String,
        sourceCode: String,
        continuation: String?,
        existingId: String? = null,
    ): Result<String> = runCatching {
        val id = existingId?.takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString()
        dao.upsertSnippet(
            SnippetEntity(
                id = id,
                title = title.trim().ifEmpty { "$language Snippet" },
                language = language.trim().ifEmpty { "Kotlin" },
                sourceCode = sourceCode,
                continuation = continuation?.ifBlank { null },
                updatedAtMs = System.currentTimeMillis(),
            )
        )
        id
    }

    suspend fun deleteSnippet(snippetId: String): Result<Unit> =
        runCatching { dao.deleteSnippet(snippetId) }

    fun observeStudioRecords(): Flow<List<StudioRecord>> = dao.observeStudioRecords().map { list ->
        list.map {
            StudioRecord(
                id = it.id,
                userId = "local_user",
                tool = it.tool,
                prompt = it.prompt,
                resultSummary = it.resultSummary,
                aspectRatio = it.aspectRatio,
                resolution = it.resolution,
            )
        }
    }

    suspend fun addStudioRecord(
        tool: StudioTool,
        prompt: String,
        resultSummary: String,
        aspectRatio: String? = null,
        resolution: String? = null,
    ): Result<String> = runCatching {
        val id = java.util.UUID.randomUUID().toString()
        dao.insertStudioRecord(
            StudioRecordEntity(
                id = id,
                tool = tool.name,
                prompt = prompt.trim().ifEmpty { tool.label },
                resultSummary = resultSummary,
                aspectRatio = aspectRatio,
                resolution = resolution,
            )
        )
        id
    }
}
