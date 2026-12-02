package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class MrFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        defaultName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = defaultName.trim().ifBlank { "User" }.take(80)
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(200).takeIf { it.isNotBlank() },
                    "addressStyle" to "Sir",
                    "preferredLanguage" to "Hinglish",
                    "hinglishScript" to "Devanagari",
                    "proactivityLevel" to "NORMAL",
                    "aiModelTier" to "AUTO",
                    "privacyMode" to false,
                    "fairPlayEnabled" to true,
                    "orbPreset" to "Aurora",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String? = null,
        addressStyle: String? = null,
        preferredLanguage: String? = null,
        hinglishScript: String? = null,
        proactivityLevel: String? = null,
        aiModelTier: String? = null,
        privacyMode: Boolean? = null,
        fairPlayEnabled: Boolean? = null,
        orbPreset: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["displayName"] = it.take(80) }
            addressStyle?.takeIf { it in setOf("Sir", "Madam", "Name", "None") }?.let { updates["addressStyle"] = it }
            preferredLanguage?.takeIf { it in setOf("Hinglish", "Hindi", "English") }?.let { updates["preferredLanguage"] = it }
            hinglishScript?.takeIf { it in setOf("Devanagari", "Roman") }?.let { updates["hinglishScript"] = it }
            proactivityLevel?.takeIf { it in setOf("OFF", "LOW", "NORMAL") }?.let { updates["proactivityLevel"] = it }
            aiModelTier?.takeIf { it in setOf("AUTO", "FAST", "DEEP") }?.let { updates["aiModelTier"] = it }
            privacyMode?.let { updates["privacyMode"] = it }
            fairPlayEnabled?.let { updates["fairPlayEnabled"] = it }
            orbPreset?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["orbPreset"] = it.take(60) }

            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Memories ---
    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/memories"
        emitAll(
            userDoc(uid).collection("memories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    suspend fun addMemory(
        category: MemoryCategory,
        text: String,
        source: String = "manual",
        importance: Int = 3,
        sensitivity: String = "NORMAL",
        approved: Boolean = true
    ): Result<Unit> {
        var path = "users/unknown/memories"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.isNotEmpty()) { "Memory text cannot be empty." }
            val ref = userDoc(uid).collection("memories").document()
            path = ref.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "category" to category.name,
                "text" to trimmed.take(1000),
                "source" to source.trim().ifBlank { "manual" }.take(100),
                "importance" to importance.coerceIn(1, 5),
                "sensitivity" to if (sensitivity == "SENSITIVE") "SENSITIVE" else "NORMAL",
                "approved" to approved,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        text: String? = null,
        category: MemoryCategory? = null,
        approved: Boolean? = null,
        importance: Int? = null
    ): Result<Unit> {
        var path = "users/unknown/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID required." }
            val ref = userDoc(uid).collection("memories").document(memoryId)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            text?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["text"] = it.take(1000) }
            category?.let { updates["category"] = it.name }
            approved?.let { updates["approved"] = it }
            importance?.let { updates["importance"] = it.coerceIn(1, 5) }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/unknown/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank())
            val ref = userDoc(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Daily Tasks ---
    fun observeTasks(userId: String): Flow<List<DailyTask>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    suspend fun addTask(
        title: String,
        notes: String = "",
        category: TaskCategory = TaskCategory.PERSONAL,
        priority: TaskPriority = TaskPriority.MEDIUM,
        dueLabel: String = "",
        reminderTimeMillis: Long = 0L
    ): Result<Unit> {
        var path = "users/unknown/tasks"
        return try {
            val uid = requireUserId()
            val trimmed = title.trim()
            require(trimmed.isNotEmpty()) { "Task title cannot be empty." }
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to trimmed.take(200),
                "notes" to notes.trim().take(1000).takeIf { it.isNotEmpty() },
                "category" to category.name,
                "priority" to priority.name,
                "status" to "PENDING",
                "dueLabel" to dueLabel.trim().take(80).takeIf { it.isNotEmpty() },
                "reminderTimeMillis" to reminderTimeMillis.takeIf { it > 0L },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskStatus(taskId: String, currentlyCompleted: Boolean): Result<Unit> {
        var path = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to if (currentlyCompleted) "PENDING" else "COMPLETED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Conversations ---
    fun observeConversations(userId: String): Flow<List<ConversationTurn>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/conversations"
        emitAll(
            userDoc(uid).collection("conversations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(ConversationTurn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    suspend fun addConversationTurn(
        role: String,
        displayText: String,
        speechText: String = "",
        lang: String = "hi-IN",
        mode: String = "PERSONAL_ASSISTANT",
        sources: List<String> = emptyList()
    ): Result<Unit> {
        var path = "users/unknown/conversations"
        return try {
            val uid = requireUserId()
            val trimmed = displayText.trim()
            require(trimmed.isNotEmpty())
            val ref = userDoc(uid).collection("conversations").document()
            path = ref.path
            val safeRole = if (role in setOf("USER", "ASSISTANT", "SYSTEM")) role else "ASSISTANT"
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "role" to safeRole,
                "displayText" to trimmed.take(8000),
                "speechText" to speechText.trim().take(4000).takeIf { it.isNotEmpty() },
                "lang" to lang.trim().ifBlank { "hi-IN" }.take(20),
                "mode" to mode.trim().ifBlank { "PERSONAL_ASSISTANT" }.take(40),
                "sources" to sources.take(10).takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearConversationHistory(): Result<Unit> {
        var path = "users/unknown/conversations"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations"
            val docs = userDoc(uid).collection("conversations").get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Gaming Coach Sessions ---
    fun observeGameSessions(userId: String): Flow<List<GameSession>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/gameSessions"
        emitAll(
            userDoc(uid).collection("gameSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(GameSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    suspend fun addGameSession(
        gameName: String,
        modeLabel: String,
        placement: Int,
        eliminations: Int,
        notes: String,
        coachingSummary: String = ""
    ): Result<Unit> {
        var path = "users/unknown/gameSessions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("gameSessions").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "gameName" to gameName.trim().ifBlank { "Free Fire MAX" }.take(80),
                "modeLabel" to modeLabel.trim().ifBlank { "Battle Royale" }.take(60),
                "placement" to placement.coerceIn(0, 100),
                "eliminations" to eliminations.coerceIn(0, 99),
                "notes" to notes.trim().take(2000),
                "coachingSummary" to coachingSummary.trim().take(4000).takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Automation Workflows ---
    fun observeWorkflows(userId: String): Flow<List<AutomationWorkflow>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/workflows"
        emitAll(
            userDoc(uid).collection("workflows")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(AutomationWorkflow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    suspend fun addWorkflow(
        name: String,
        triggerLabel: String,
        stepsSummary: String,
        repeatIntervalSec: Int = 0,
        maxIterations: Int = 1
    ): Result<Unit> {
        var path = "users/unknown/workflows"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("workflows").document()
            path = ref.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "name" to name.trim().ifBlank { "Routine" }.take(120),
                "triggerLabel" to triggerLabel.trim().ifBlank { "Manual" }.take(120),
                "stepsSummary" to stepsSummary.trim().ifBlank { "Check status" }.take(1000),
                "status" to "IDLE",
                "repeatIntervalSec" to repeatIntervalSec.coerceIn(0, 86400),
                "maxIterations" to maxIterations.coerceIn(1, 100),
                "completedIterations" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorkflowStatus(
        workflowId: String,
        status: String,
        completedIterations: Int
    ): Result<Unit> {
        var path = "users/unknown/workflows/$workflowId"
        return try {
            val uid = requireUserId()
            require(workflowId.isNotBlank())
            val safeStatus = if (status in setOf("IDLE", "RUNNING", "PAUSED", "INTERRUPTED", "COMPLETED")) status else "IDLE"
            val ref = userDoc(uid).collection("workflows").document(workflowId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to safeStatus,
                    "completedIterations" to completedIterations.coerceIn(0, 100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkflow(workflowId: String): Result<Unit> {
        var path = "users/unknown/workflows/$workflowId"
        return try {
            val uid = requireUserId()
            require(workflowId.isNotBlank())
            val ref = userDoc(uid).collection("workflows").document(workflowId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Privacy: Export & Delete All Cloud Data ---
    suspend fun exportAllUserDataJson(
        profile: UserProfile?,
        memories: List<MemoryItem>,
        tasks: List<DailyTask>,
        conversations: List<ConversationTurn>,
        gameSessions: List<GameSession>,
        workflows: List<AutomationWorkflow>
    ): String {
        val root = JSONObject()
        root.put("assistant", "Mr")
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("profile", JSONObject().apply {
            put("displayName", profile?.displayName ?: "")
            put("addressStyle", profile?.addressStyle ?: "Sir")
            put("preferredLanguage", profile?.preferredLanguage ?: "Hinglish")
        })
        root.put("memories", JSONArray(memories.map {
            JSONObject().apply {
                put("category", it.category)
                put("text", it.text)
                put("approved", it.approved)
            }
        }))
        root.put("tasks", JSONArray(tasks.map {
            JSONObject().apply {
                put("title", it.title)
                put("category", it.category)
                put("status", it.status)
            }
        }))
        root.put("conversationsCount", conversations.size)
        root.put("gameSessionsCount", gameSessions.size)
        root.put("workflowsCount", workflows.size)
        return root.toString(2)
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val subcollections = listOf("memories", "tasks", "conversations", "gameSessions", "workflows")
            for (sub in subcollections) {
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
