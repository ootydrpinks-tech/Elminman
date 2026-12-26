package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SecurityGuard
import com.example.data.ai.ElminmanPlatformAi
import com.example.data.mcp.McpClient
import com.example.data.model.AgentMode
import com.example.data.model.AppVersion
import com.example.data.model.AuditSeverity
import com.example.data.model.CloudServer
import com.example.data.model.CouncilResult
import com.example.data.model.CustomAi
import com.example.data.model.HandoffSession
import com.example.data.model.ImprovementProposal
import com.example.data.model.LifecycleStatus
import com.example.data.model.OwnerConfig
import com.example.data.model.PlatformTemplates
import com.example.data.model.PluginRecord
import com.example.data.model.SkillRecord
import com.example.data.model.WebSiteRecord
import com.example.data.repository.PlatformRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class PlatformViewModel(
    private val repository: PlatformRepository,
    private val platformAi: ElminmanPlatformAi,
    private val mcpClient: McpClient,
    val currentUserId: String,
    val userEmail: String,
    val isEmailVerified: Boolean,
    private val onAuditLog: (eventType: String, summary: String, outcome: String, severity: AuditSeverity) -> Unit = { _, _, _, _ -> }
) : ViewModel() {

    private companion object {
        const val TAG = "PlatformVM"
        const val STOP_MS = 5000L
    }

    val isVerifiedOwner: Boolean = OwnerConfig.isVerifiedOwnerEmail(userEmail, isEmailVerified)

    private val _activeSessionId = MutableStateFlow("sess-${UUID.randomUUID().toString().replace("-", "").take(12)}")
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    private val _activeAgentId = MutableStateFlow("elminman-master")
    val activeAgentId: StateFlow<String> = _activeAgentId.asStateFlow()

    private val _generatedToken = MutableStateFlow<String?>(null)
    val generatedToken: StateFlow<String?> = _generatedToken.asStateFlow()

    private fun <T> Flow<T>.toDataState(): StateFlow<DataState<T>> =
        map<T, DataState<T>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error", root)
                emit(DataState.Error(root.message ?: "Failed to load platform data."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DataState.Loading)

    val customAis: StateFlow<DataState<List<CustomAi>>> =
        repository.observeCustomAis(currentUserId).toDataState()

    val plugins: StateFlow<DataState<List<PluginRecord>>> =
        repository.observePlugins(currentUserId).toDataState()

    val skills: StateFlow<DataState<List<SkillRecord>>> =
        repository.observeSkills(currentUserId).toDataState()

    val improvements: StateFlow<DataState<List<ImprovementProposal>>> =
        repository.observeImprovements(currentUserId).toDataState()

    val webSites: StateFlow<DataState<List<WebSiteRecord>>> =
        repository.observeWebSites(currentUserId).toDataState()

    val cloudServers: StateFlow<DataState<List<CloudServer>>> =
        repository.observeCloudServers(currentUserId).toDataState()

    val handoffSessions: StateFlow<DataState<List<HandoffSession>>> =
        repository.observeHandoffSessions(currentUserId).toDataState()

    val appVersions: StateFlow<DataState<List<AppVersion>>> =
        repository.observeAppVersions().toDataState()

    private val _isCouncilRunning = MutableStateFlow(false)
    val isCouncilRunning: StateFlow<Boolean> = _isCouncilRunning.asStateFlow()

    private val _councilResult = MutableStateFlow<CouncilResult?>(null)
    val councilResult: StateFlow<CouncilResult?> = _councilResult.asStateFlow()

    private val _isEvaluating = MutableStateFlow(false)
    val isEvaluating: StateFlow<Boolean> = _isEvaluating.asStateFlow()

    private val _probingServerId = MutableStateFlow<String?>(null)
    val probingServerId: StateFlow<String?> = _probingServerId.asStateFlow()

    private val _latestHandoff = MutableStateFlow<HandoffSession?>(null)
    val latestHandoff: StateFlow<HandoffSession?> = _latestHandoff.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedPlatformDefaultsIfEmpty(currentUserId).onFailure {
                Log.w(TAG, "Platform seed warning: ${it.message}")
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun notify(message: String) {
        _toastMessage.value = message
    }

    fun setActiveAgentId(agentId: String) {
        _activeAgentId.value = agentId
    }

    fun generateEphemeralToken() {
        _generatedToken.value = PlatformTemplates.generateSecureToken(32)
        _toastMessage.value = "Generated one-time 256-bit MCP token in memory (never saved to cloud)."
    }

    fun clearEphemeralToken() {
        _generatedToken.value = null
    }

    // Custom AI Creator
    fun createCustomAi(
        name: String,
        tagline: String,
        systemPrompt: String,
        mode: String,
        modelTier: String,
        attachedSkills: List<String>,
        attachedPlugins: List<String>
    ): Boolean {
        if (name.trim().length < 2 || systemPrompt.trim().length < 10) {
            _toastMessage.value = "Enter a name and instructions (10+ characters)."
            return false
        }
        val scan = SecurityGuard.scanForSecrets("$name\n$tagline\n$systemPrompt")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret detected. Never store API keys in a Custom AI prompt."
            return false
        }
        viewModelScope.launch {
            repository.createCustomAi(
                currentUserId, name, tagline, systemPrompt, mode, modelTier, attachedSkills, attachedPlugins
            ).onSuccess { _toastMessage.value = "Custom AI '$name' saved." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save Custom AI." }
        }
        return true
    }

    fun deleteCustomAi(aiId: String) {
        viewModelScope.launch {
            repository.deleteCustomAi(currentUserId, aiId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    // Plugins
    fun createPlugin(name: String, description: String, endpointUrl: String, scope: String): Boolean {
        if (name.trim().length < 2) {
            _toastMessage.value = "Plugin name must be at least 2 characters."
            return false
        }
        val scan = SecurityGuard.scanForSecrets("$name\n$description\n$endpointUrl")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret in plugin metadata."
            return false
        }
        viewModelScope.launch {
            repository.createPlugin(currentUserId, name, description, endpointUrl, scope)
                .onSuccess { _toastMessage.value = "Plugin '$name' added." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add plugin." }
        }
        return true
    }

    fun togglePlugin(plugin: PluginRecord, enabled: Boolean) {
        viewModelScope.launch {
            repository.togglePlugin(currentUserId, plugin.id, enabled)
        }
    }

    fun deletePlugin(pluginId: String) {
        viewModelScope.launch {
            repository.deletePlugin(currentUserId, pluginId)
        }
    }

    // Skills
    fun createSkill(name: String, category: String, instructions: String): Boolean {
        if (name.trim().length < 2 || instructions.trim().length < 5) {
            _toastMessage.value = "Enter skill name and instructions."
            return false
        }
        val scan = SecurityGuard.scanForSecrets("$name\n$instructions")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret in skill instructions."
            return false
        }
        viewModelScope.launch {
            repository.createSkill(currentUserId, name, category, instructions)
                .onSuccess { _toastMessage.value = "Skill '$name' created." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to create skill." }
        }
        return true
    }

    fun toggleSkill(skill: SkillRecord, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleSkill(currentUserId, skill.id, enabled)
        }
    }

    fun deleteSkill(skillId: String) {
        viewModelScope.launch {
            repository.deleteSkill(currentUserId, skillId)
        }
    }

    // Multi-AI Council Synthesizer
    fun runCouncil(prompt: String, mode: AgentMode, memoryContext: String) {
        val clean = prompt.trim()
        if (clean.length < 3 || _isCouncilRunning.value) return
        val scan = SecurityGuard.scanForSecrets(clean)
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret before sending to Council."
            return
        }
        _isCouncilRunning.value = true
        viewModelScope.launch {
            try {
                _councilResult.value = platformAi.runCouncilSynthesis(clean, mode, memoryContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "Council synthesis failed."
            } finally {
                _isCouncilRunning.value = false
            }
        }
    }

    // Auto-Improve Engine
    fun evaluateAndSaveImprovement(targetTitle: String, content: String): Boolean {
        val title = targetTitle.trim()
        val body = content.trim()
        if (title.length < 2 || body.length < 10 || _isEvaluating.value) {
            _toastMessage.value = "Provide a title and at least 10 characters to evaluate."
            return false
        }
        val scan = SecurityGuard.scanForSecrets("$title\n$body")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret before evaluation."
            return false
        }
        _isEvaluating.value = true
        viewModelScope.launch {
            try {
                val draft = platformAi.evaluateForAutoImprove(title, body)
                repository.saveImprovement(currentUserId, title, draft)
                    .onSuccess { _toastMessage.value = "Auto-Improve audit saved for approval." }
                    .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save audit." }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "Auto-Improve evaluation failed."
            } finally {
                _isEvaluating.value = false
            }
        }
        return true
    }

    fun approveImprovementAsSkill(proposal: ImprovementProposal) {
        viewModelScope.launch {
            repository.createSkill(
                userId = currentUserId,
                name = proposal.targetTitle.take(70),
                category = "Auto-Improved",
                instructions = proposal.suggestedUpgrade
            ).onSuccess {
                repository.updateImprovementStatus(currentUserId, proposal.id, LifecycleStatus.CONFIRMED.name)
                _toastMessage.value = "Approved and applied as an active Skill."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not apply skill."
            }
        }
    }

    fun dismissImprovement(proposalId: String) {
        viewModelScope.launch {
            repository.updateImprovementStatus(currentUserId, proposalId, LifecycleStatus.FAILED.name)
        }
    }

    fun markImprovementConfirmed(proposalId: String) {
        viewModelScope.launch {
            repository.updateImprovementStatus(currentUserId, proposalId, LifecycleStatus.CONFIRMED.name)
        }
    }

    // Web Vault (.elminman.ai.studio preview metadata)
    fun saveWebSite(title: String, slug: String, htmlContent: String): Boolean {
        if (title.trim().length < 2 || htmlContent.trim().length < 10) {
            _toastMessage.value = "Enter a site title and valid HTML."
            return false
        }
        val scan = SecurityGuard.scanForSecrets("$title\n$htmlContent")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret inside HTML payload."
            return false
        }
        viewModelScope.launch {
            repository.saveWebSite(currentUserId, title, slug, htmlContent)
                .onSuccess { _toastMessage.value = "Saved preview build to Web Vault." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save site." }
        }
        return true
    }

    fun deleteWebSite(siteId: String) {
        viewModelScope.launch {
            repository.deleteWebSite(currentUserId, siteId)
        }
    }

    // Cloud Server Registry (metadata only — optional ephemeral token passed only during probe)
    fun addCloudServer(name: String, url: String, envHint: String, notes: String): Boolean {
        val cleanUrl = url.trim()
        if (name.trim().length < 2 || (!cleanUrl.startsWith("https://", true) && !cleanUrl.startsWith("http://", true))) {
            _toastMessage.value = "Enter a server name and a valid https:// URL."
            return false
        }
        val scan = SecurityGuard.scanForSecrets("$name\n$cleanUrl\n$envHint\n$notes")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret! Put only the env variable name (e.g. ELMINMAN_MCP_TOKEN), never the password."
            return false
        }
        viewModelScope.launch {
            val insecureWarning = if (cleanUrl.startsWith("http://", true)) " (HTTP warning: use HTTPS outside local LAN testing)" else ""
            repository.saveCloudServer(currentUserId, name, cleanUrl, envHint, notes)
                .onSuccess {
                    onAuditLog("CLOUD_SERVER_ADDED", "Registered cloud server '$name'$insecureWarning", "PROPOSED",
                        if (insecureWarning.isNotEmpty()) AuditSeverity.WARNING else AuditSeverity.INFO)
                    _toastMessage.value = "Cloud server registered (credentials stay off Firestore).$insecureWarning"
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save server." }
        }
        return true
    }

    fun probeCloudServer(server: CloudServer, ephemeralBearerToken: String?) {
        if (_probingServerId.value != null) return
        _probingServerId.value = server.id
        viewModelScope.launch {
            try {
                val res = mcpClient.probeEndpoint(server.serverUrl, ephemeralBearerToken)
                val status = when {
                    res.discoveredTools.isNotEmpty() -> LifecycleStatus.TESTED
                    res.statusCode == 401 || res.statusCode == 403 -> LifecycleStatus.AWAITING_AUTHORIZATION
                    res.reachable -> LifecycleStatus.CONFIRMED
                    else -> LifecycleStatus.FAILED
                }
                val summary = if (res.discoveredTools.isNotEmpty()) {
                    "${res.message} Tools: ${res.discoveredTools.take(5).joinToString(", ")}"
                } else res.message
                repository.updateCloudServerProbe(currentUserId, server.id, status, res.latencyMs, summary)
                onAuditLog(
                    "CLOUD_SERVER_PROBED",
                    "${server.name}: $summary",
                    status.name,
                    if (res.reachable) AuditSeverity.INFO else AuditSeverity.WARNING
                )
                _toastMessage.value = summary
            } finally {
                _probingServerId.value = null
            }
        }
    }

    fun deleteCloudServer(serverId: String) {
        viewModelScope.launch {
            repository.deleteCloudServer(currentUserId, serverId)
        }
    }

    // Cross-Device Continue Handoff Links
    fun createContinueLink(
        title: String,
        mode: AgentMode,
        goalSnapshot: String,
        transcriptSummary: String
    ) {
        val scan = SecurityGuard.scanForSecrets("$title\n$goalSnapshot\n$transcriptSummary")
        if (!scan.safe) {
            _toastMessage.value = "Blocked secret inside continue handoff snapshot."
            return
        }
        viewModelScope.launch {
            repository.createHandoffSession(
                userId = currentUserId,
                title = title,
                mode = mode.id,
                agentId = _activeAgentId.value,
                goalSnapshot = goalSnapshot,
                transcriptSummary = transcriptSummary
            ).onSuccess { session ->
                _latestHandoff.value = session
                _activeSessionId.value = session.code
                onAuditLog("HANDOFF_CREATED", "Created continue link ${session.continueUrl} for '${session.title}'", "CONFIRMED", AuditSeverity.INFO)
                _toastMessage.value = "Continue link ready: ${session.continueUrl}"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to create continue link."
            }
        }
    }

    fun restoreHandoffByCode(code: String, onRestored: (HandoffSession) -> Unit) {
        viewModelScope.launch {
            repository.getHandoffSession(currentUserId, code)
                .onSuccess { session ->
                    if (session == null) {
                        _toastMessage.value = "No continue session found for code '$code'."
                    } else {
                        _activeAgentId.value = session.agentId
                        _activeSessionId.value = session.code
                        _latestHandoff.value = session
                        onRestored(session)
                        _toastMessage.value = "Restored session '${session.title}'."
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not restore session." }
        }
    }

    // Owner Console & Versioning
    fun createAppVersion(tag: String, changelog: String, status: String): Boolean {
        if (!isVerifiedOwner) {
            _toastMessage.value = "Owner Google Sign-In required."
            return false
        }
        if (tag.trim().isEmpty() || changelog.trim().length < 2) {
            _toastMessage.value = "Enter a version tag and changelog."
            return false
        }
        viewModelScope.launch {
            repository.createAppVersion(tag, changelog, status)
                .onSuccess {
                    onAuditLog("APP_VERSION_CREATED", "Owner created version $tag ($status)", "CONFIRMED", AuditSeverity.WARNING)
                    _toastMessage.value = "Version '$tag' published."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Owner write denied by Firestore." }
        }
        return true
    }

    fun updateAppVersionStatus(version: AppVersion, newStatus: String) {
        if (!isVerifiedOwner) {
            _toastMessage.value = "Owner Google Sign-In required."
            return
        }
        viewModelScope.launch {
            repository.updateAppVersionStatus(version.id, newStatus)
                .onSuccess {
                    onAuditLog("APP_VERSION_UPDATED", "Owner changed ${version.versionTag} to $newStatus", "CONFIRMED", AuditSeverity.WARNING)
                    _toastMessage.value = "${version.versionTag} marked $newStatus."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Status update failed." }
        }
    }

    fun deleteAppVersion(version: AppVersion) {
        if (!isVerifiedOwner) {
            _toastMessage.value = "Owner Google Sign-In required."
            return
        }
        viewModelScope.launch {
            repository.deleteAppVersion(version.id)
                .onSuccess {
                    onAuditLog("APP_VERSION_DELETED", "Owner deleted version ${version.versionTag}", "CONFIRMED", AuditSeverity.WARNING)
                    _toastMessage.value = "Deleted ${version.versionTag}."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }
}
