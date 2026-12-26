package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SecurityGuard
import com.example.data.ai.ElminmanAiEngine
import com.example.data.mcp.McpClient
import com.example.data.model.AgentDefinition
import com.example.data.model.AgentMode
import com.example.data.model.ApprovalStatus
import com.example.data.model.AuditLog
import com.example.data.model.AuditSeverity
import com.example.data.model.ChatMessage
import com.example.data.model.ConnectorRecord
import com.example.data.model.ConnectorType
import com.example.data.model.LifecycleStatus
import com.example.data.model.MemoryRecord
import com.example.data.model.MemoryType
import com.example.data.model.Mission
import com.example.data.model.MissionStep
import com.example.data.model.RiskLevel
import com.example.data.model.UserPreference
import com.example.data.repository.ElminmanRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

data class MissionWorkbenchState(
    val isPlanning: Boolean = false,
    val executingStepId: String? = null,
    val isVerifyingMissionId: String? = null,
    val statusBanner: String? = null,
    val error: String? = null
)

data class PlaygroundState(
    val isGenerating: Boolean = false,
    val output: String = "",
    val modelUsed: String = "",
    val error: String? = null
)

class ElminmanViewModel(
    private val repository: ElminmanRepository,
    private val aiEngine: ElminmanAiEngine,
    private val mcpClient: McpClient,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ElminmanVM"
        const val STOP_MS = 5000L
    }

    private fun <T> Flow<T>.toDataState(): StateFlow<DataState<T>> =
        map<T, DataState<T>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error", root)
                emit(DataState.Error(root.message ?: "Failed to load data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataState.Loading)

    val preferences: StateFlow<DataState<UserPreference?>> =
        repository.observePreferences(currentUserId).toDataState()

    val agents: StateFlow<DataState<List<AgentDefinition>>> =
        repository.observeAgents(currentUserId).toDataState()

    val missions: StateFlow<DataState<List<Mission>>> =
        repository.observeMissions(currentUserId).toDataState()

    val missionSteps: StateFlow<DataState<List<MissionStep>>> =
        repository.observeMissionSteps(currentUserId).toDataState()

    val memories: StateFlow<DataState<List<MemoryRecord>>> =
        repository.observeMemories(currentUserId).toDataState()

    val connectors: StateFlow<DataState<List<ConnectorRecord>>> =
        repository.observeConnectors(currentUserId).toDataState()

    val auditLogs: StateFlow<DataState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).toDataState()

    private val _activeMode = MutableStateFlow(AgentMode.JARVIS)
    val activeMode: StateFlow<AgentMode> = _activeMode.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                agentName = "ELMINMAN",
                modeLabel = "JARVIS",
                text = "Elminman Master Intelligence Core online via Firebase AI Logic. Select an agent mode, send an objective, or trigger Plan Mission to orchestrate specialist agents with verification gates."
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isChatBusy = MutableStateFlow(false)
    val isChatBusy: StateFlow<Boolean> = _isChatBusy.asStateFlow()

    private val _missionWorkbench = MutableStateFlow(MissionWorkbenchState())
    val missionWorkbench: StateFlow<MissionWorkbenchState> = _missionWorkbench.asStateFlow()

    private val _codingState = MutableStateFlow(PlaygroundState())
    val codingState: StateFlow<PlaygroundState> = _codingState.asStateFlow()

    private val _roboticsState = MutableStateFlow(PlaygroundState())
    val roboticsState: StateFlow<PlaygroundState> = _roboticsState.asStateFlow()

    private val _probingConnectorId = MutableStateFlow<String?>(null)
    val probingConnectorId: StateFlow<String?> = _probingConnectorId.asStateFlow()

    private val _activeCustomAiName = MutableStateFlow<String?>(null)
    val activeCustomAiName: StateFlow<String?> = _activeCustomAiName.asStateFlow()

    private val _activeCustomAiDirective = MutableStateFlow<String?>(null)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDefaultsIfEmpty(currentUserId).onFailure {
                _toastMessage.value = "Cloud sync warning: ${it.localizedMessage}"
            }
        }
        viewModelScope.launch {
            preferences.collect { state ->
                if (state is DataState.Success) {
                    state.data?.activeMode?.let { _activeMode.value = AgentMode.fromId(it) }
                }
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun notifyMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun setMode(mode: AgentMode) {
        _activeMode.value = mode
        viewModelScope.launch {
            repository.updatePreferences(currentUserId, activeMode = mode.id)
            repository.logAuditEvent(
                currentUserId, "MODE_CHANGED", AuditSeverity.INFO,
                "User", "Switched Elminman mode to ${mode.label}.", "CONFIRMED"
            )
        }
    }

    fun activateCustomAi(name: String, directive: String, modeId: String) {
        val mode = AgentMode.fromId(modeId)
        _activeMode.value = mode
        _activeCustomAiName.value = name
        _activeCustomAiDirective.value = directive
        _messages.update {
            it + ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                agentName = name,
                modeLabel = "CUSTOM AI · ${mode.label}",
                text = "Custom AI persona '$name' is now active. Send a message to chat with its instructions and attached capabilities."
            )
        }
    }

    fun clearCustomAi() {
        _activeCustomAiName.value = null
        _activeCustomAiDirective.value = null
    }

    fun restoreHandoffContext(title: String, modeId: String, goal: String, summary: String) {
        val mode = AgentMode.fromId(modeId)
        _activeMode.value = mode
        _messages.update {
            it + ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                agentName = "ELMINMAN HANDOFF",
                modeLabel = mode.label,
                text = buildString {
                    appendLine("Restored session: $title")
                    if (goal.isNotBlank()) appendLine("Goal: $goal")
                    if (summary.isNotBlank()) appendLine("Last context: $summary")
                }.trim()
            )
        }
    }

    fun toggleVoiceAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(currentUserId, voiceAutoSpeak = enabled)
        }
    }

    fun toggleRequireApproval(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(currentUserId, requireApprovalForActions = enabled)
            repository.logAuditEvent(
                currentUserId, "SECURITY_POLICY_UPDATED", AuditSeverity.WARNING,
                "User", "Require approval for consequential actions set to $enabled.", "CONFIRMED"
            )
        }
    }

    private fun buildMemoryContext(): String {
        val current = (memories.value as? DataState.Success)?.data.orEmpty()
        return current.take(6).joinToString("\n") {
            "- [${it.memoryType}/${it.status}] ${it.title}: ${it.content.take(180)}"
        }
    }

    fun sendMasterMessage(
        prompt: String,
        attachedBitmap: Bitmap? = null,
        onCompletedReply: ((String) -> Unit)? = null
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _isChatBusy.value) return

        val secretScan = SecurityGuard.scanForSecrets(clean)
        val injectionScan = SecurityGuard.scanForPromptInjection(clean)
        if (!secretScan.safe) {
            viewModelScope.launch {
                repository.logAuditEvent(
                    currentUserId, "SECRET_DETECTED_IN_PROMPT", AuditSeverity.CRITICAL,
                    "SecurityGuard", secretScan.findings.joinToString("; "), "BLOCKED"
                )
            }
            _messages.update {
                it + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    agentName = "Security Agent",
                    modeLabel = "SHIELD",
                    isError = true,
                    text = "Blocked before sending to AI: ${secretScan.findings.joinToString(", ")}. Never paste API keys, tokens, or private keys into chat. Store credentials in a secure backend proxy or AI Studio Secrets panel."
                )
            }
            return
        }

        if (!injectionScan.safe) {
            viewModelScope.launch {
                repository.logAuditEvent(
                    currentUserId, "PROMPT_INJECTION_FLAGGED", AuditSeverity.WARNING,
                    "SecurityGuard", injectionScan.findings.joinToString("; "), "ISOLATED"
                )
            }
        }

        val mode = _activeMode.value
        val activeName = _activeCustomAiName.value ?: "ELMINMAN"
        val activeDirective = _activeCustomAiDirective.value
        val userMsgId = UUID.randomUUID().toString()
        val assistantMsgId = UUID.randomUUID().toString()
        _messages.update {
            it + ChatMessage(id = userMsgId, isUser = true, text = clean, hasImage = attachedBitmap != null) +
                ChatMessage(
                    id = assistantMsgId,
                    isUser = false,
                    agentName = activeName,
                    modeLabel = mode.label,
                    text = "",
                    isStreaming = true
                )
        }
        _isChatBusy.value = true

        viewModelScope.launch {
            try {
                var finalReply = ""
                var modelName = ""
                aiEngine.streamMasterResponse(
                    prompt = clean,
                    mode = mode,
                    memoryContext = buildMemoryContext(),
                    attachedBitmap = attachedBitmap,
                    specialistOverride = activeDirective
                ).collect { chunk ->
                    finalReply = chunk.accumulatedText
                    modelName = chunk.modelUsed
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(
                                    text = finalReply,
                                    isStreaming = true,
                                    modeLabel = "${mode.label} · $modelName"
                                )
                            } else msg
                        }
                    }
                }
                _messages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(isStreaming = false, modeLabel = "${mode.label} · $modelName")
                        } else msg
                    }
                }
                if (finalReply.isNotBlank()) onCompletedReply?.invoke(finalReply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Master AI stream timed out", e)
                failMessage(assistantMsgId, "Request timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Master AI stream failed", e)
                failMessage(assistantMsgId, e.localizedMessage ?: "AI request failed.")
            } finally {
                _isChatBusy.value = false
            }
        }
    }

    private fun failMessage(id: String, errorText: String) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == id) msg.copy(text = errorText, isError = true, isStreaming = false)
                else msg
            }
        }
    }

    fun planAndCreateMission(goal: String) {
        val clean = goal.trim()
        if (clean.length < 3 || _missionWorkbench.value.isPlanning) return

        val secretScan = SecurityGuard.scanForSecrets(clean)
        if (!secretScan.safe) {
            _missionWorkbench.update { it.copy(error = "Blocked: remove secret/API key before planning.") }
            return
        }

        val (localHighRisk, localReason) = SecurityGuard.evaluateActionRisk(clean)
        val mode = _activeMode.value
        _missionWorkbench.update {
            it.copy(isPlanning = true, error = null, statusBanner = "Analyzing objective & decomposing tasks...")
        }

        viewModelScope.launch {
            try {
                val (draft, modelUsed) = aiEngine.planAutonomousMission(clean, mode, buildMemoryContext())
                val needsApproval = draft.requiresApproval || localHighRisk
                val reason = draft.approvalReason.ifBlank { localReason }
                val risk = if (localHighRisk && draft.riskLevel == RiskLevel.LOW) RiskLevel.HIGH else draft.riskLevel

                val missionStatus = if (needsApproval) LifecycleStatus.AWAITING_AUTHORIZATION else LifecycleStatus.PROPOSED
                val approvalStatus = if (needsApproval) ApprovalStatus.PENDING else ApprovalStatus.NOT_REQUIRED

                val createdId = repository.createMission(
                    userId = currentUserId,
                    goal = clean,
                    summary = draft.summary,
                    mode = mode,
                    modelUsed = modelUsed,
                    riskLevel = risk,
                    requiresApproval = needsApproval,
                    approvalReason = reason,
                    approvalStatus = approvalStatus,
                    status = missionStatus
                ).getOrThrow()

                draft.steps.forEachIndexed { idx, step ->
                    repository.createMissionStep(
                        userId = currentUserId,
                        missionId = createdId,
                        order = idx,
                        title = step.title,
                        assignedAgent = step.assignedAgent,
                        requiredTool = step.requiredTool,
                        verificationCriteria = step.verificationCriteria,
                        status = if (needsApproval) LifecycleStatus.AWAITING_AUTHORIZATION else LifecycleStatus.PROPOSED
                    )
                }

                repository.logAuditEvent(
                    currentUserId,
                    "MISSION_PLANNED",
                    if (needsApproval) AuditSeverity.WARNING else AuditSeverity.INFO,
                    "Master Agent",
                    "Planned ${draft.steps.size} steps for: ${clean.take(120)}",
                    if (needsApproval) "AWAITING_AUTHORIZATION" else "PROPOSED"
                )

                _missionWorkbench.update {
                    it.copy(
                        isPlanning = false,
                        statusBanner = "Mission planned (${draft.steps.size} specialist steps via $modelUsed)."
                    )
                }
                _toastMessage.value = if (needsApproval) "Approval required before executing high-risk steps." else "Mission plan ready."
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Planning timed out", e)
                _missionWorkbench.update { it.copy(isPlanning = false, error = "Planning timed out. Try again.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Planning failed", e)
                _missionWorkbench.update { it.copy(isPlanning = false, error = e.localizedMessage ?: "Planning failed.") }
            }
        }
    }

    fun approveMission(mission: Mission, steps: List<MissionStep>) {
        viewModelScope.launch {
            repository.updateMission(
                currentUserId, mission.id,
                approvalStatus = ApprovalStatus.APPROVED,
                status = LifecycleStatus.IN_DEVELOPMENT
            )
            steps.filter { it.status == LifecycleStatus.AWAITING_AUTHORIZATION.name }.forEach { step ->
                repository.updateMissionStep(currentUserId, step.id, step.output, LifecycleStatus.PROPOSED)
            }
            repository.logAuditEvent(
                currentUserId, "MISSION_APPROVED", AuditSeverity.WARNING,
                "User", "Approved mission: ${mission.goal.take(120)}", "APPROVED"
            )
            _toastMessage.value = "Mission authorized for execution."
        }
    }

    fun denyMission(mission: Mission) {
        viewModelScope.launch {
            repository.updateMission(
                currentUserId, mission.id,
                approvalStatus = ApprovalStatus.DENIED,
                status = LifecycleStatus.FAILED,
                verificationReport = "Execution denied by user security gate."
            )
            repository.logAuditEvent(
                currentUserId, "MISSION_DENIED", AuditSeverity.WARNING,
                "User", "Denied mission: ${mission.goal.take(120)}", "DENIED"
            )
            _toastMessage.value = "Mission denied and logged."
        }
    }

    fun executeMissionStep(mission: Mission, step: MissionStep) {
        val requireGate = (preferences.value as? DataState.Success)?.data?.requireApprovalForActions ?: true
        if (requireGate && mission.requiresApproval && mission.approvalStatus != ApprovalStatus.APPROVED.name) {
            _toastMessage.value = "Approve this mission first before executing steps."
            return
        }
        if (_missionWorkbench.value.executingStepId != null) return

        val matchedAgent = (agents.value as? DataState.Success)?.data
            ?.firstOrNull { it.name.equals(step.assignedAgent, ignoreCase = true) }

        val specialistPrompt = """
            You are ${step.assignedAgent}, a specialist operating under ELMINMAN MASTER AGENT.
            Role Directive: ${matchedAgent?.systemPrompt ?: "Execute the delegated subtask accurately and honestly."}
            Do not pretend external APIs or hardware actions ran if not directly available here. Provide concrete, usable output.
        """.trimIndent()

        _missionWorkbench.update { it.copy(executingStepId = step.id, error = null) }
        viewModelScope.launch {
            try {
                repository.updateMission(currentUserId, mission.id, status = LifecycleStatus.IN_DEVELOPMENT)
                repository.updateMissionStep(currentUserId, step.id, "Running...", LifecycleStatus.IN_DEVELOPMENT)
                val prompt = "Overall Goal: ${mission.goal}\nTask: ${step.title}\nRequired Tool: ${step.requiredTool}\nVerification Criteria: ${step.verificationCriteria}"
                var result = ""
                aiEngine.streamMasterResponse(
                    prompt = prompt,
                    mode = AgentMode.fromId(mission.mode),
                    memoryContext = buildMemoryContext(),
                    specialistOverride = specialistPrompt
                ).collect { result = it.accumulatedText }
                repository.updateMissionStep(currentUserId, step.id, result, LifecycleStatus.TESTED)
                repository.logAuditEvent(
                    currentUserId, "STEP_EXECUTED", AuditSeverity.INFO,
                    step.assignedAgent, "Completed step: ${step.title}", "TESTED"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Step execution failed", e)
                repository.updateMissionStep(
                    currentUserId, step.id,
                    "Execution failed: ${e.localizedMessage ?: "Unknown error"}",
                    LifecycleStatus.FAILED
                )
                _missionWorkbench.update { it.copy(error = e.localizedMessage ?: "Step failed.") }
            } finally {
                _missionWorkbench.update { it.copy(executingStepId = null) }
            }
        }
    }

    fun verifyMission(mission: Mission, steps: List<MissionStep>) {
        if (_missionWorkbench.value.isVerifyingMissionId != null) return
        _missionWorkbench.update { it.copy(isVerifyingMissionId = mission.id, error = null) }
        viewModelScope.launch {
            try {
                val summaries = steps.map { "[${it.assignedAgent} / ${it.status}] ${it.title}: ${it.output.take(400)}" }
                val (report, usedModel) = aiEngine.verifyMissionOutputs(mission.goal, summaries)
                val allDone = steps.isNotEmpty() && steps.all { it.status == LifecycleStatus.TESTED.name }
                repository.updateMission(
                    currentUserId, mission.id,
                    status = if (allDone) LifecycleStatus.TESTED else LifecycleStatus.IN_DEVELOPMENT,
                    verificationReport = "$report\n\n(Verified via $usedModel)"
                )
                repository.logAuditEvent(
                    currentUserId, "MISSION_VERIFIED", AuditSeverity.INFO,
                    "Testing Agent", "Verification complete for: ${mission.goal.take(100)}",
                    if (allDone) "TESTED" else "PARTIAL"
                )
                _toastMessage.value = "Verification report saved."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Verification failed", e)
                _missionWorkbench.update { it.copy(error = e.localizedMessage ?: "Verification failed.") }
            } finally {
                _missionWorkbench.update { it.copy(isVerifyingMissionId = null) }
            }
        }
    }

    fun addCustomAgent(name: String, role: String, category: String, prompt: String, capabilitiesRaw: String) {
        val caps = capabilitiesRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        viewModelScope.launch {
            repository.addCustomAgent(currentUserId, name, role, category, prompt, caps)
                .onSuccess {
                    repository.logAuditEvent(
                        currentUserId, "AGENT_CREATED", AuditSeverity.INFO,
                        "User", "Registered custom agent: $name", "CONFIRMED"
                    )
                    _toastMessage.value = "Agent '$name' registered."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to create agent." }
        }
    }

    fun toggleAgent(agent: AgentDefinition, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAgent(currentUserId, agent.id, enabled)
        }
    }

    fun addMemory(title: String, content: String, type: MemoryType, status: LifecycleStatus, area: String): Boolean {
        val scan = SecurityGuard.scanForSecrets("$title\n$content")
        if (!scan.safe) {
            viewModelScope.launch {
                repository.logAuditEvent(
                    currentUserId, "SECRET_MEMORY_BLOCKED", AuditSeverity.CRITICAL,
                    "SecurityGuard", "Blocked secret in memory '$title': ${scan.findings.joinToString()}", "BLOCKED"
                )
            }
            _toastMessage.value = "Secret blocked! Never store API keys in ordinary memory."
            return false
        }
        viewModelScope.launch {
            repository.addMemory(currentUserId, title, content, type, status, area)
                .onSuccess {
                    repository.logAuditEvent(
                        currentUserId, "MEMORY_SAVED", AuditSeverity.INFO,
                        "Memory Agent", "Saved ${type.label}: $title", status.name
                    )
                    _toastMessage.value = "Saved to project memory."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save memory." }
        }
        return true
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
                .onSuccess {
                    repository.logAuditEvent(
                        currentUserId, "MEMORY_DELETED", AuditSeverity.WARNING,
                        "User", "Deleted memory record $memoryId", "CONFIRMED"
                    )
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete memory." }
        }
    }

    fun addConnector(name: String, type: ConnectorType, url: String, description: String, hint: String) {
        val scan = SecurityGuard.scanForSecrets("$name $url $description $hint")
        if (!scan.safe) {
            _toastMessage.value = "Blocked: do not store secret API keys in connector metadata."
            return
        }
        viewModelScope.launch {
            repository.addConnector(currentUserId, name, type, url, description, hint)
                .onSuccess {
                    repository.logAuditEvent(
                        currentUserId, "CONNECTOR_ADDED", AuditSeverity.INFO,
                        "User", "Added connector: $name ($type)", "PROPOSED"
                    )
                    _toastMessage.value = "Connector '$name' added."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add connector." }
        }
    }

    fun probeConnector(connector: ConnectorRecord) {
        if (_probingConnectorId.value != null) return
        _probingConnectorId.value = connector.id
        viewModelScope.launch {
            try {
                if (connector.id == "gemini_firebase" || connector.endpointUrl.startsWith("firebase://")) {
                    val (ok, msg) = aiEngine.testConnection()
                    val status = if (ok) LifecycleStatus.TESTED else LifecycleStatus.FAILED
                    repository.updateConnectorProbe(currentUserId, connector.id, status, msg, 0L)
                    repository.logAuditEvent(
                        currentUserId, "AI_PROVIDER_PROBED",
                        if (ok) AuditSeverity.INFO else AuditSeverity.WARNING,
                        "Model Discovery", msg, if (ok) "TESTED" else "FAILED"
                    )
                    _toastMessage.value = msg
                } else if (connector.endpointUrl.isBlank()) {
                    val msg = "No endpoint URL configured yet."
                    repository.updateConnectorProbe(currentUserId, connector.id, LifecycleStatus.AWAITING_AUTHORIZATION, msg, 0L)
                    _toastMessage.value = msg
                } else {
                    val res = mcpClient.probeEndpoint(connector.endpointUrl)
                    val status = when {
                        res.discoveredTools.isNotEmpty() -> LifecycleStatus.TESTED
                        res.statusCode == 401 || res.statusCode == 403 -> LifecycleStatus.AWAITING_AUTHORIZATION
                        res.reachable -> LifecycleStatus.CONFIRMED
                        else -> LifecycleStatus.FAILED
                    }
                    val fullMsg = if (res.discoveredTools.isNotEmpty()) {
                        "${res.message} Tools: ${res.discoveredTools.take(5).joinToString(", ")}"
                    } else res.message
                    repository.updateConnectorProbe(currentUserId, connector.id, status, fullMsg, res.latencyMs)
                    repository.logAuditEvent(
                        currentUserId, "MCP_PROBED",
                        if (res.reachable) AuditSeverity.INFO else AuditSeverity.WARNING,
                        "Automation Agent", "${connector.name}: $fullMsg", status.name
                    )
                    _toastMessage.value = fullMsg
                }
            } finally {
                _probingConnectorId.value = null
            }
        }
    }

    fun deleteConnector(connectorId: String) {
        viewModelScope.launch {
            repository.deleteConnector(currentUserId, connectorId)
        }
    }

    fun generateCode(language: String, prompt: String) {
        if (prompt.isBlank() || _codingState.value.isGenerating) return
        _codingState.value = PlaygroundState(isGenerating = true)
        viewModelScope.launch {
            try {
                val (output, modelUsed) = aiEngine.generateCodeOrFirmware(language, prompt, AgentMode.DEVELOPER)
                _codingState.value = PlaygroundState(isGenerating = false, output = output, modelUsed = modelUsed)
                repository.logAuditEvent(
                    currentUserId, "CODE_GENERATED", AuditSeverity.INFO,
                    "Coding Agent", "Generated $language code via $modelUsed", "TESTED"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _codingState.value = PlaygroundState(isGenerating = false, error = e.localizedMessage ?: "Code generation failed.")
            }
        }
    }

    fun generateRobotics(boardName: String, prompt: String) {
        if (prompt.isBlank() || _roboticsState.value.isGenerating) return
        _roboticsState.value = PlaygroundState(isGenerating = true)
        viewModelScope.launch {
            try {
                val (output, modelUsed) = aiEngine.generateCodeOrFirmware(
                    "$boardName firmware & wiring guide",
                    prompt,
                    AgentMode.ROBOTICS
                )
                _roboticsState.value = PlaygroundState(isGenerating = false, output = output, modelUsed = modelUsed)
                repository.logAuditEvent(
                    currentUserId, "ROBOTICS_GENERATED", AuditSeverity.INFO,
                    "Robotics Agent", "Generated $boardName design via $modelUsed", "TESTED"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _roboticsState.value = PlaygroundState(isGenerating = false, error = e.localizedMessage ?: "Generation failed.")
            }
        }
    }

    fun logDeviceAction(eventType: String, summary: String, outcome: String, severity: AuditSeverity = AuditSeverity.INFO) {
        viewModelScope.launch {
            repository.logAuditEvent(currentUserId, eventType, severity, "Device Bridge", summary, outcome)
        }
    }
}
