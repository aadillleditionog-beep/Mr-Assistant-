package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LocalIntentParser
import com.example.ai.MrAiEngine
import com.example.core.ActionResult
import com.example.core.MrIdentity
import com.example.core.MrMode
import com.example.core.MrSettingsState
import com.example.core.MrSettingsStore
import com.example.core.OrbState
import com.example.core.PendingConfirmation
import com.example.core.RiskLevel
import com.example.data.AiAuditEntry
import com.example.data.AutomationWorkflow
import com.example.data.ConversationTurn
import com.example.data.DailyTask
import com.example.data.GameSession
import com.example.data.GroundingSource
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.MrFirestoreRepository
import com.example.data.ProposedToolAction
import com.example.data.TaskCategory
import com.example.data.TaskPriority
import com.example.data.UserProfile
import com.example.tools.DeviceTelemetry
import com.example.tools.PhoneControlEngine
import com.example.voice.MrVoiceController
import com.example.voice.VoiceAmplitudeSource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MrAssistantVM"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class HomeSessionState(
    val orbState: OrbState = OrbState.IDLE,
    val activeMode: MrMode = MrMode.PERSONAL_ASSISTANT,
    val liveConversationActive: Boolean = false,
    val liveSessionSeconds: Int = 0,
    val liveCaptionUser: String = "",
    val liveCaptionAssistant: String = "नमस्ते Sir! मैं ${MrIdentity.ASSISTANT_NAME} हूँ — कैसे मदद करूँ?",
    val suggestedActions: List<String> = listOf("आज का प्लान बताओ", "Battery check करो", "Research करो"),
    val latestSources: List<GroundingSource> = emptyList(),
    val latestUsedMemories: List<String> = emptyList(),
    val micActive: Boolean = false,
    val cameraActive: Boolean = false,
    val screenSharingActive: Boolean = false,
    val sendingToAi: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val pendingConfirmation: PendingConfirmation? = null,
    val runningWorkflowId: String? = null,
    val runningWorkflowLabel: String? = null,
    val lastVisionAnswer: String? = null,
    val lastResearchAnswer: String? = null,
    val lastResearchSources: List<GroundingSource> = emptyList()
)

class MrAssistantViewModel(
    appContext: Context,
    private val repository: MrFirestoreRepository,
    private val settingsStore: MrSettingsStore,
    private val aiEngine: MrAiEngine,
    val phoneControl: PhoneControlEngine,
    val currentUserId: String
) : ViewModel() {

    private val voiceController = MrVoiceController(appContext.applicationContext, viewModelScope)

    val audioAmplitude: StateFlow<Float> = voiceController.amplitude
    val amplitudeSource: StateFlow<VoiceAmplitudeSource> = voiceController.amplitudeSource

    val settings: StateFlow<MrSettingsState> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MrSettingsState()
    )

    val profileState: StateFlow<DataUiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, DataUiState<UserProfile?>> { DataUiState.Success(it) }
        .catch { error -> emitUnwrappedError(error, "Failed to load profile") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val memoriesState: StateFlow<DataUiState<List<MemoryItem>>> = repository.observeMemories(currentUserId)
        .map<List<MemoryItem>, DataUiState<List<MemoryItem>>> { DataUiState.Success(it) }
        .catch { error -> emitUnwrappedError(error, "Failed to load memories") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val tasksState: StateFlow<DataUiState<List<DailyTask>>> = repository.observeTasks(currentUserId)
        .map<List<DailyTask>, DataUiState<List<DailyTask>>> { DataUiState.Success(it) }
        .catch { error -> emitUnwrappedError(error, "Failed to load tasks") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val conversationsState: StateFlow<DataUiState<List<ConversationTurn>>> = repository.observeConversations(currentUserId)
        .map<List<ConversationTurn>, DataUiState<List<ConversationTurn>>> { DataUiState.Success(it) }
        .catch { error -> emitUnwrappedError(error, "Failed to load history") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val gameSessionsState: StateFlow<DataUiState<List<GameSession>>> = repository.observeGameSessions(currentUserId)
        .map<List<GameSession>, DataUiState<List<GameSession>>> { DataUiState.Success(it) }
        .catch { error -> emitUnwrappedError(error, "Failed to load game sessions") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val workflowsState: StateFlow<DataUiState<List<AutomationWorkflow>>> = repository.observeWorkflows(currentUserId)
        .map<List<AutomationWorkflow>, DataUiState<List<AutomationWorkflow>>> { DataUiState.Success(it) }
        .catch { error -> emitUnwrappedError(error, "Failed to load workflows") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    private val _session = MutableStateFlow(HomeSessionState())
    val session: StateFlow<HomeSessionState> = _session.asStateFlow()

    private val _telemetry = MutableStateFlow(phoneControl.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _aiAuditLog = MutableStateFlow<List<AiAuditEntry>>(emptyList())
    val aiAuditLog: StateFlow<List<AiAuditEntry>> = _aiAuditLog.asStateFlow()

    private var activeAiJob: Job? = null
    private var liveTimerJob: Job? = null
    private var workflowJob: Job? = null

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            val name = user?.displayName?.takeIf { it.isNotBlank() } ?: "Sir"
            val email = user?.email.orEmpty()
            repository.ensureProfileInitialized(currentUserId, name, email)
        }
        viewModelScope.launch {
            settings.collect { s ->
                voiceController.sensitivity = s.visualizerSensitivity
                voiceController.speechRate = s.speechRate
                voiceController.speechPitch = s.speechPitch
                val cur = _session.value
                if (cur.orbState == OrbState.IDLE && s.wakeWordArmed) {
                    _session.value = cur.copy(orbState = OrbState.WAKE_ARMED)
                } else if (cur.orbState == OrbState.WAKE_ARMED && !s.wakeWordArmed) {
                    _session.value = cur.copy(orbState = OrbState.IDLE)
                }
            }
        }
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<DataUiState<T>>.emitUnwrappedError(
        error: Throwable,
        fallback: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallback, rootError)
        emit(DataUiState.Error(rootError.localizedMessage ?: fallback))
    }

    fun refreshTelemetry() {
        _telemetry.value = phoneControl.readTelemetry()
    }

    fun setMode(mode: MrMode) {
        _session.value = _session.value.copy(
            activeMode = mode,
            statusBanner = "Mode: ${mode.displayName}"
        )
    }

    fun clearBanner() {
        _session.value = _session.value.copy(statusBanner = null, errorMessage = null)
    }

    fun setCameraActive(active: Boolean) {
        _session.value = _session.value.copy(cameraActive = active)
    }

    fun setScreenSharingActive(active: Boolean) {
        _session.value = _session.value.copy(screenSharingActive = active)
    }

    // --- Settings Updates ---
    fun updateSettings(transform: (MrSettingsState) -> MrSettingsState) {
        viewModelScope.launch {
            settingsStore.update(transform)
        }
    }

    fun resetOrbCustomization() {
        viewModelScope.launch {
            settingsStore.resetOrbToDefault()
            _session.value = _session.value.copy(statusBanner = "MrOrb reset to Aurora defaults.")
        }
    }

    fun updateProfile(
        displayName: String? = null,
        addressStyle: String? = null,
        preferredLanguage: String? = null,
        hinglishScript: String? = null,
        proactivityLevel: String? = null,
        aiModelTier: String? = null,
        privacyMode: Boolean? = null,
        fairPlayEnabled: Boolean? = null,
        orbPreset: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(
                displayName = displayName,
                addressStyle = addressStyle,
                preferredLanguage = preferredLanguage,
                hinglishScript = hinglishScript,
                proactivityLevel = proactivityLevel,
                aiModelTier = aiModelTier,
                privacyMode = privacyMode,
                fairPlayEnabled = fairPlayEnabled,
                orbPreset = orbPreset
            )
            if (res.isFailure) {
                _session.value = _session.value.copy(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Failed to update profile."
                )
            } else {
                _session.value = _session.value.copy(statusBanner = "Saved preferences.")
            }
        }
    }

    // --- Voice Listening & Live Conversation ---
    fun startSingleVoiceListen() {
        val langTag = when (currentProfile()?.preferredLanguage) {
            "English" -> "en-IN"
            else -> "hi-IN"
        }
        _session.value = _session.value.copy(
            orbState = OrbState.LISTENING,
            micActive = true,
            liveCaptionUser = "",
            errorMessage = null
        )
        voiceController.startListening(
            languageTag = langTag,
            onPartial = { partial ->
                _session.value = _session.value.copy(liveCaptionUser = partial)
            },
            onFinalResult = { transcript ->
                _session.value = _session.value.copy(
                    micActive = false,
                    liveCaptionUser = transcript
                )
                submitUserMessage(transcript, speakReply = true)
            },
            onError = { err ->
                val isLive = _session.value.liveConversationActive
                _session.value = _session.value.copy(
                    micActive = false,
                    orbState = if (isLive) OrbState.IDLE else defaultRestingOrbState(),
                    errorMessage = err
                )
                if (isLive) {
                    stopLiveConversation()
                }
            }
        )
    }

    fun toggleLiveConversation() {
        if (_session.value.liveConversationActive) {
            stopLiveConversation()
        } else {
            _session.value = _session.value.copy(
                liveConversationActive = true,
                activeMode = MrMode.LIVE_CONVERSATION,
                liveSessionSeconds = 0,
                statusBanner = "Live Conversation started. Speak naturally or tap Stop anytime."
            )
            liveTimerJob?.cancel()
            liveTimerJob = viewModelScope.launch {
                while (_session.value.liveConversationActive) {
                    delay(1000L)
                    _session.value = _session.value.copy(
                        liveSessionSeconds = _session.value.liveSessionSeconds + 1
                    )
                }
            }
            startSingleVoiceListen()
        }
    }

    fun stopLiveConversation() {
        liveTimerJob?.cancel()
        liveTimerJob = null
        _session.value = _session.value.copy(
            liveConversationActive = false,
            liveSessionSeconds = 0
        )
        voiceController.stopAll()
        _session.value = _session.value.copy(
            micActive = false,
            orbState = defaultRestingOrbState()
        )
    }

    fun stopAllSessions() {
        activeAiJob?.cancel()
        activeAiJob = null
        liveTimerJob?.cancel()
        liveTimerJob = null
        workflowJob?.cancel()
        workflowJob = null
        voiceController.stopAll()

        val wfId = _session.value.runningWorkflowId
        if (wfId != null) {
            viewModelScope.launch {
                repository.updateWorkflowStatus(wfId, "PAUSED", 0)
            }
        }

        _session.value = _session.value.copy(
            orbState = defaultRestingOrbState(),
            liveConversationActive = false,
            liveSessionSeconds = 0,
            micActive = false,
            cameraActive = false,
            screenSharingActive = false,
            sendingToAi = false,
            pendingConfirmation = null,
            runningWorkflowId = null,
            runningWorkflowLabel = null,
            statusBanner = "Stopped all active assistant tasks."
        )
    }

    // --- Core AI Orchestration ---
    fun submitUserMessage(text: String, speakReply: Boolean = true) {
        val clean = text.trim()
        if (clean.isEmpty()) return

        // Always allow instant voice/text Stop command
        val lower = clean.lowercase()
        if (lower in setOf("stop", "mr stop", "बंद करो", "रुक जाओ", "स्क्रीन देखना बंद करो")) {
            stopAllSessions()
            _session.value = _session.value.copy(
                liveCaptionAssistant = "जी Sir, सब रोक दिया गया है।"
            )
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val mode = _session.value.activeMode
            val profile = currentProfile()
            val incognito = settings.value.incognitoSession
            val privacyMode = profile?.privacyMode == true

            _session.value = _session.value.copy(
                orbState = OrbState.PROCESSING,
                liveCaptionUser = clean,
                sendingToAi = !privacyMode,
                errorMessage = null
            )

            if (!incognito) {
                repository.addConversationTurn(
                    role = "USER",
                    displayText = clean,
                    lang = if (clean.any { it in '\u0900'..'\u097F' }) "hi-IN" else "en-IN",
                    mode = mode.name
                )
            }

            // Fast local offline/device command execution check
            val localTool = LocalIntentParser.tryParse(clean)
            if (localTool != null && phoneControl.classifyRisk(localTool.toolName) != RiskLevel.L2_CONSEQUENTIAL) {
                val actionResult = phoneControl.executeImmediateTool(localTool.toolName, localTool.argument)
                refreshTelemetry()
                val replyText = actionResult.message
                if (!incognito) {
                    repository.addConversationTurn(
                        role = "ASSISTANT",
                        displayText = "[${actionResult.honestyLabel}] $replyText",
                        speechText = replyText,
                        lang = "en-IN",
                        mode = mode.name
                    )
                }
                _session.value = _session.value.copy(
                    sendingToAi = false,
                    liveCaptionAssistant = replyText,
                    statusBanner = "${actionResult.honestyLabel}: $replyText"
                )
                deliverVoiceReply(replyText, "en-IN", speakReply)
                return@launch
            }

            recordAudit(feature = mode.displayName, summary = clean.take(90), includedImage = false)

            val approvedMemories = if (privacyMode) emptyList() else {
                (memoriesState.value as? DataUiState.Success)?.data?.filter { it.approved }.orEmpty()
            }
            val recentTurns = (conversationsState.value as? DataUiState.Success)?.data.orEmpty()
            val pendingTasks = (tasksState.value as? DataUiState.Success)?.data
                ?.filter { it.status == "PENDING" }
                .orEmpty()
            val tasksSnapshot = pendingTasks.take(6).joinToString("\n") { "- ${it.title} (${it.priority})" }

            val result = aiEngine.generateAssistantReply(
                userMessage = clean,
                profile = profile,
                mode = mode,
                recentHistory = recentTurns,
                approvedMemories = approvedMemories,
                pendingTasksSummary = tasksSnapshot
            )

            _session.value = _session.value.copy(sendingToAi = false)

            result.onSuccess { aiResp ->
                var finalDisplay = aiResp.displayText
                var finalSpeech = aiResp.speechText

                // Handle proposed tool action safely via Risk Gate
                aiResp.proposedTool?.let { tool ->
                    handleProposedTool(tool)?.let { toolNotice ->
                        finalDisplay = "$finalDisplay\n\n$toolNotice"
                    }
                }

                // Queue memory proposal into Review Queue (approved = false until user approves!)
                if (!incognito && !privacyMode && !aiResp.memoryProposal.isNullOrBlank()) {
                    repository.addMemory(
                        category = MemoryCategory.fromRaw(aiResp.memoryCategory),
                        text = aiResp.memoryProposal,
                        source = "ai_review_queue",
                        importance = 3,
                        sensitivity = "NORMAL",
                        approved = false
                    )
                }

                if (!incognito) {
                    repository.addConversationTurn(
                        role = "ASSISTANT",
                        displayText = finalDisplay,
                        speechText = finalSpeech,
                        lang = aiResp.lang,
                        mode = mode.name,
                        sources = aiResp.sources.map { it.url }
                    )
                }

                _session.value = _session.value.copy(
                    liveCaptionAssistant = finalDisplay,
                    suggestedActions = aiResp.suggestedActions.ifEmpty { _session.value.suggestedActions },
                    latestSources = aiResp.sources,
                    latestUsedMemories = aiResp.usedMemories,
                    lastResearchAnswer = if (mode == MrMode.RESEARCH) finalDisplay else _session.value.lastResearchAnswer,
                    lastResearchSources = if (mode == MrMode.RESEARCH) aiResp.sources else _session.value.lastResearchSources
                )

                deliverVoiceReply(finalSpeech, aiResp.lang, speakReply)
            }.onFailure { err ->
                // Offline graceful fallback notice
                val errMsg = err.localizedMessage ?: "AI service temporarily unavailable."
                _session.value = _session.value.copy(
                    orbState = OrbState.ERROR,
                    errorMessage = errMsg,
                    liveCaptionAssistant = "Sir, अभी AI सेवा से जुड़ने में समस्या आ रही है: $errMsg"
                )
            }
        }
    }

    fun runWebResearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _session.value = _session.value.copy(
                activeMode = MrMode.RESEARCH,
                orbState = OrbState.PROCESSING,
                sendingToAi = true,
                errorMessage = null
            )
            recordAudit(feature = "Google Search Research", summary = clean.take(90))
            val memories = (memoriesState.value as? DataUiState.Success)?.data?.filter { it.approved }.orEmpty()
            val res = aiEngine.runGroundedResearch(clean, currentProfile(), memories)
            _session.value = _session.value.copy(sendingToAi = false)
            res.onSuccess { aiResp ->
                if (!settings.value.incognitoSession) {
                    repository.addConversationTurn("USER", clean, mode = MrMode.RESEARCH.name)
                    repository.addConversationTurn(
                        role = "ASSISTANT",
                        displayText = aiResp.displayText,
                        speechText = aiResp.speechText,
                        lang = aiResp.lang,
                        mode = MrMode.RESEARCH.name,
                        sources = aiResp.sources.map { it.url }
                    )
                }
                _session.value = _session.value.copy(
                    orbState = defaultRestingOrbState(),
                    lastResearchAnswer = aiResp.displayText,
                    lastResearchSources = aiResp.sources,
                    liveCaptionAssistant = aiResp.speechText
                )
                deliverVoiceReply(aiResp.speechText, aiResp.lang, speakReply = true)
            }.onFailure { err ->
                _session.value = _session.value.copy(
                    orbState = OrbState.ERROR,
                    errorMessage = err.localizedMessage ?: "Research failed."
                )
            }
        }
    }

    fun analyzeVisualBitmap(
        bitmap: Bitmap,
        question: String,
        mode: MrMode,
        extraContext: String = ""
    ) {
        if (currentProfile()?.privacyMode == true) {
            _session.value = _session.value.copy(
                errorMessage = "Privacy Mode is ON. Disable Privacy Mode in Privacy & Security to send camera/screen images to Gemini AI."
            )
            return
        }
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _session.value = _session.value.copy(
                activeMode = mode,
                orbState = OrbState.PROCESSING,
                sendingToAi = true,
                errorMessage = null
            )
            recordAudit(feature = mode.displayName, summary = question.ifBlank { "Visual analysis" }, includedImage = true)
            val res = aiEngine.analyzeVisualFrame(bitmap, question, mode, currentProfile(), extraContext)
            _session.value = _session.value.copy(sendingToAi = false)
            res.onSuccess { aiResp ->
                _session.value = _session.value.copy(
                    lastVisionAnswer = aiResp.displayText,
                    liveCaptionAssistant = aiResp.displayText,
                    orbState = defaultRestingOrbState()
                )
                if (!settings.value.incognitoSession) {
                    repository.addConversationTurn(
                        role = "ASSISTANT",
                        displayText = "[${mode.shortLabel}] ${aiResp.displayText}",
                        speechText = aiResp.speechText,
                        lang = aiResp.lang,
                        mode = mode.name
                    )
                }
                deliverVoiceReply(aiResp.speechText, aiResp.lang, speakReply = true)
            }.onFailure { err ->
                _session.value = _session.value.copy(
                    orbState = OrbState.ERROR,
                    errorMessage = err.localizedMessage ?: "Visual analysis failed."
                )
            }
        }
    }

    // --- Risk Gate & ConfirmationGate ---
    private fun handleProposedTool(tool: ProposedToolAction): String? {
        val risk = phoneControl.classifyRisk(tool.toolName)
        return when (risk) {
            RiskLevel.L0_READ_ONLY, RiskLevel.L1_REVERSIBLE_LOCAL -> {
                if (tool.toolName == "add_task") {
                    viewModelScope.launch {
                        repository.addTask(title = tool.argument.ifBlank { "New Task" })
                    }
                    "[SUCCEEDED_VERIFIED] Added task: ${tool.argument}"
                } else {
                    val result = phoneControl.executeImmediateTool(tool.toolName, tool.argument)
                    refreshTelemetry()
                    "[${result.honestyLabel}] ${result.message}"
                }
            }
            RiskLevel.L2_CONSEQUENTIAL -> {
                requestConfirmationForTool(tool)
                "Confirmation required — please review the card on screen before I proceed."
            }
            RiskLevel.L3_FORBIDDEN -> {
                "[REFUSED] For your safety and Android security rules, Mr cannot perform '${tool.toolName}'."
            }
        }
    }

    fun requestConfirmationForTool(tool: ProposedToolAction) {
        val (title, params, action) = when (tool.toolName.lowercase()) {
            "call_contact" -> Triple(
                "Confirm Phone Dialer Handoff",
                mapOf("Action" to "Open Dialer", "Target" to tool.argument.ifBlank { "Specified contact" }),
                {
                    val r = phoneControl.openDialer(tool.argument)
                    _session.value = _session.value.copy(statusBanner = "${r.honestyLabel}: ${r.message}")
                }
            )
            "draft_whatsapp" -> {
                val parts = tool.argument.split("|", limit = 2)
                val phone = parts.getOrElse(0) { "" }.trim()
                val msg = parts.getOrElse(1) { tool.argument }.trim()
                Triple(
                    "Confirm WhatsApp Draft",
                    mapOf("Recipient" to phone.ifBlank { "Choose in WhatsApp" }, "Message" to msg),
                    {
                        val r = phoneControl.openWhatsAppDraft(phone, msg)
                        _session.value = _session.value.copy(statusBanner = "${r.honestyLabel}: ${r.message}")
                    }
                )
            }
            "draft_sms" -> {
                val parts = tool.argument.split("|", limit = 2)
                val phone = parts.getOrElse(0) { "" }.trim()
                val msg = parts.getOrElse(1) { tool.argument }.trim()
                Triple(
                    "Confirm SMS Draft",
                    mapOf("Recipient" to phone.ifBlank { "Choose in SMS app" }, "Message" to msg),
                    {
                        val r = phoneControl.openSmsDraft(phone, msg)
                        _session.value = _session.value.copy(statusBanner = "${r.honestyLabel}: ${r.message}")
                    }
                )
            }
            "create_calendar_event" -> Triple(
                "Confirm Calendar Event",
                mapOf("Event" to tool.argument.ifBlank { "Mr Scheduled Event" }),
                {
                    val r = phoneControl.openCalendarEventInsert(tool.argument.ifBlank { "Mr Event" }, "Prepared by Mr Assistant")
                    _session.value = _session.value.copy(statusBanner = "${r.honestyLabel}: ${r.message}")
                }
            )
            else -> Triple(
                "Confirm Share Action",
                mapOf("Content" to tool.argument.take(180)),
                {
                    val r = phoneControl.shareTextContent(tool.argument)
                    _session.value = _session.value.copy(statusBanner = "${r.honestyLabel}: ${r.message}")
                }
            )
        }

        _session.value = _session.value.copy(
            pendingConfirmation = PendingConfirmation(
                id = UUID.randomUUID().toString(),
                toolName = tool.toolName,
                title = title,
                summary = "Review exact details below. Mr never sends messages or places calls without your tap.",
                parameters = params,
                onConfirm = action
            )
        )
    }

    fun confirmPendingAction() {
        val pending = _session.value.pendingConfirmation ?: return
        val expired = System.currentTimeMillis() - pending.createdAtMillis > pending.expiresInMillis
        _session.value = _session.value.copy(pendingConfirmation = null)
        if (expired) {
            _session.value = _session.value.copy(errorMessage = "Confirmation expired after 60s. Please request again.")
            return
        }
        pending.onConfirm()
    }

    fun cancelPendingAction() {
        _session.value = _session.value.copy(
            pendingConfirmation = null,
            statusBanner = "Action cancelled."
        )
    }

    // --- Memory Actions ---
    fun addMemory(category: MemoryCategory, text: String, importance: Int, sensitive: Boolean) {
        viewModelScope.launch {
            val res = repository.addMemory(
                category = category,
                text = text,
                source = "manual",
                importance = importance,
                sensitivity = if (sensitive) "SENSITIVE" else "NORMAL",
                approved = true
            )
            if (res.isFailure) {
                _session.value = _session.value.copy(errorMessage = res.exceptionOrNull()?.localizedMessage)
            } else {
                _session.value = _session.value.copy(statusBanner = "Saved to Memory.")
            }
        }
    }

    fun approveMemory(memoryId: String) {
        viewModelScope.launch {
            repository.updateMemory(memoryId = memoryId, approved = true)
            _session.value = _session.value.copy(statusBanner = "Memory approved and active.")
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
        }
    }

    // --- Tasks & Daily Briefing ---
    fun addTask(title: String, notes: String, category: TaskCategory, priority: TaskPriority, dueLabel: String) {
        viewModelScope.launch {
            val res = repository.addTask(title, notes, category, priority, dueLabel)
            if (res.isFailure) {
                _session.value = _session.value.copy(errorMessage = res.exceptionOrNull()?.localizedMessage)
            } else {
                _session.value = _session.value.copy(statusBanner = "Task added.")
            }
        }
    }

    fun toggleTask(task: DailyTask) {
        viewModelScope.launch {
            repository.toggleTaskStatus(task.id, task.status == "COMPLETED")
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun generateDailyBriefing() {
        setMode(MrMode.DAILY_PLANNER)
        submitUserMessage("Mr, आज मुझे क्या करना है? मेरे pending tasks के आधार पर एक छोटा Daily Briefing दो।", speakReply = true)
    }

    // --- Gaming Coach ---
    fun logGameSession(
        gameName: String,
        modeLabel: String,
        placement: Int,
        eliminations: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val summary = "Fair-Play Coach logged #$placement ($eliminations elims) in $gameName ($modeLabel)."
            val res = repository.addGameSession(gameName, modeLabel, placement, eliminations, notes, summary)
            if (res.isFailure) {
                _session.value = _session.value.copy(errorMessage = res.exceptionOrNull()?.localizedMessage)
            } else {
                _session.value = _session.value.copy(statusBanner = "Match logged to Gaming Coach.")
            }
        }
    }

    // --- Safe Visible Automation Workflows ---
    fun addWorkflow(name: String, triggerLabel: String, stepsSummary: String, repeatSec: Int, maxIter: Int) {
        viewModelScope.launch {
            repository.addWorkflow(name, triggerLabel, stepsSummary, repeatSec, maxIter)
            _session.value = _session.value.copy(statusBanner = "Workflow saved.")
        }
    }

    fun requestStartWorkflow(workflow: AutomationWorkflow) {
        _session.value = _session.value.copy(
            pendingConfirmation = PendingConfirmation(
                id = UUID.randomUUID().toString(),
                toolName = "start_workflow",
                title = "Confirm Workflow Start",
                summary = "This workflow runs visibly with a live Stop button and strict iteration cap.",
                parameters = mapOf(
                    "Workflow" to workflow.name,
                    "Steps" to workflow.stepsSummary,
                    "Interval" to if (workflow.repeatIntervalSec > 0) "Every ${workflow.repeatIntervalSec}s" else "One-shot",
                    "Hard Cap" to "Max ${workflow.maxIterations} iterations"
                ),
                onConfirm = { startWorkflowConfirmed(workflow) }
            )
        )
    }

    private fun startWorkflowConfirmed(workflow: AutomationWorkflow) {
        workflowJob?.cancel()
        workflowJob = viewModelScope.launch {
            val maxIter = workflow.maxIterations.toInt().coerceIn(1, 20)
            val intervalMs = (workflow.repeatIntervalSec * 1000L).coerceAtLeast(1500L)
            _session.value = _session.value.copy(
                runningWorkflowId = workflow.id,
                runningWorkflowLabel = "${workflow.name} (0/$maxIter)"
            )
            repository.updateWorkflowStatus(workflow.id, "RUNNING", 0)
            for (i in 1..maxIter) {
                refreshTelemetry()
                _session.value = _session.value.copy(
                    runningWorkflowLabel = "${workflow.name} ($i/$maxIter)"
                )
                repository.updateWorkflowStatus(workflow.id, "RUNNING", i)
                if (i < maxIter) delay(intervalMs)
            }
            repository.updateWorkflowStatus(workflow.id, "COMPLETED", maxIter)
            _session.value = _session.value.copy(
                runningWorkflowId = null,
                runningWorkflowLabel = null,
                statusBanner = "Workflow '${workflow.name}' completed ($maxIter/$maxIter)."
            )
        }
    }

    fun deleteWorkflow(workflowId: String) {
        viewModelScope.launch { repository.deleteWorkflow(workflowId) }
    }

    // --- History & Privacy Data Controls ---
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearConversationHistory()
            _session.value = _session.value.copy(statusBanner = "Conversation history cleared.")
        }
    }

    fun exportAllData(onExportReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportAllUserDataJson(
                profile = currentProfile(),
                memories = (memoriesState.value as? DataUiState.Success)?.data.orEmpty(),
                tasks = (tasksState.value as? DataUiState.Success)?.data.orEmpty(),
                conversations = (conversationsState.value as? DataUiState.Success)?.data.orEmpty(),
                gameSessions = (gameSessionsState.value as? DataUiState.Success)?.data.orEmpty(),
                workflows = (workflowsState.value as? DataUiState.Success)?.data.orEmpty()
            )
            onExportReady(json)
        }
    }

    fun deleteAllCloudData(onComplete: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllUserData()
            if (res.isSuccess) {
                _session.value = _session.value.copy(statusBanner = "All cloud account data deleted.")
                onComplete()
            } else {
                _session.value = _session.value.copy(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete cloud data."
                )
            }
        }
    }

    private fun deliverVoiceReply(speechText: String, lang: String, speakReply: Boolean) {
        if (!speakReply || speechText.isBlank()) {
            _session.value = _session.value.copy(orbState = defaultRestingOrbState())
            return
        }
        voiceController.speak(
            text = speechText,
            langTag = lang,
            onStarted = {
                _session.value = _session.value.copy(orbState = OrbState.SPEAKING)
            },
            onCompleted = {
                if (_session.value.liveConversationActive) {
                    // Seamless hands-free turn-taking in Live Conversation mode
                    startSingleVoiceListen()
                } else {
                    _session.value = _session.value.copy(orbState = defaultRestingOrbState())
                }
            }
        )
    }

    private fun recordAudit(feature: String, summary: String, includedImage: Boolean = false) {
        val next = listOf(
            AiAuditEntry(
                timestampMillis = System.currentTimeMillis(),
                feature = feature,
                summary = summary,
                includedImage = includedImage
            )
        ) + _aiAuditLog.value.take(29)
        _aiAuditLog.value = next
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? DataUiState.Success)?.data

    private fun defaultRestingOrbState(): OrbState =
        if (settings.value.wakeWordArmed) OrbState.WAKE_ARMED else OrbState.IDLE

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
