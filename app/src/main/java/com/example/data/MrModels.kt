package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MemoryCategory(val displayName: String) {
    PERSONAL_PREFERENCES("Personal Preferences"),
    CONVERSATION_CONTEXT("Conversation Context"),
    USER_GOALS("User Goals"),
    DAILY_ROUTINE("Daily Routine"),
    ONGOING_PROJECTS("Ongoing Projects"),
    PENDING_TASKS("Pending Tasks"),
    COMPLETED_TASKS("Completed Tasks"),
    LEARNING_PREFERENCES("Learning Preferences"),
    LONG_TERM_CONTEXT("Useful Long-Term Context"),
    USER_FEEDBACK("User Feedback");

    companion object {
        fun fromRaw(raw: String): MemoryCategory =
            entries.firstOrNull { it.name == raw } ?: LONG_TERM_CONTEXT
    }
}

enum class TaskCategory(val displayName: String) {
    PERSONAL("Personal"),
    WORK("Work"),
    STUDY("Study"),
    CONTENT("Content");

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class TaskPriority(val displayName: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "User",
    val email: String = "",
    val addressStyle: String = "Sir",
    val preferredLanguage: String = "Hinglish",
    val hinglishScript: String = "Devanagari",
    val proactivityLevel: String = "NORMAL",
    val aiModelTier: String = "AUTO",
    val privacyMode: Boolean = false,
    val fairPlayEnabled: Boolean = true,
    val orbPreset: String = "Aurora",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveHonorific(): String = when (addressStyle) {
        "Sir" -> "Sir"
        "Madam" -> "Madam"
        "Name" -> displayName.ifBlank { "Friend" }
        else -> ""
    }
}

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.LONG_TERM_CONTEXT.name,
    val text: String = "",
    val source: String = "manual",
    val importance: Long = 3L,
    val sensitivity: String = "NORMAL",
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = TaskCategory.PERSONAL.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = "PENDING",
    val dueLabel: String = "",
    val reminderTimeMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationTurn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val displayText: String = "",
    val speechText: String = "",
    val lang: String = "hi-IN",
    val mode: String = "PERSONAL_ASSISTANT",
    val sources: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameName: String = "Free Fire MAX",
    val modeLabel: String = "Battle Royale",
    val placement: Long = 1L,
    val eliminations: Long = 0L,
    val notes: String = "",
    val coachingSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutomationWorkflow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val triggerLabel: String = "Manual",
    val stepsSummary: String = "",
    val status: String = "IDLE",
    val repeatIntervalSec: Long = 0L,
    val maxIterations: Long = 1L,
    val completedIterations: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GroundingSource(
    val title: String,
    val url: String
)

data class ProposedToolAction(
    val toolName: String,
    val argument: String
)

data class MrAiResponse(
    val displayText: String,
    val speechText: String,
    val lang: String,
    val followUpExpected: Boolean = false,
    val suggestedActions: List<String> = emptyList(),
    val sources: List<GroundingSource> = emptyList(),
    val memoryProposal: String? = null,
    val memoryCategory: String = MemoryCategory.LONG_TERM_CONTEXT.name,
    val proposedTool: ProposedToolAction? = null,
    val usedMemories: List<String> = emptyList()
)

data class AiAuditEntry(
    val timestampMillis: Long,
    val feature: String,
    val summary: String,
    val includedImage: Boolean = false
)
