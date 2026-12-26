package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AgentDefinition
import com.example.data.model.AgentMode
import com.example.data.model.ApprovalStatus
import com.example.data.model.AuditLog
import com.example.data.model.AuditSeverity
import com.example.data.model.ConnectorRecord
import com.example.data.model.ConnectorType
import com.example.data.model.ElminmanCatalog
import com.example.data.model.LifecycleStatus
import com.example.data.model.MemoryRecord
import com.example.data.model.MemoryType
import com.example.data.model.Mission
import com.example.data.model.MissionStep
import com.example.data.model.RiskLevel
import com.example.data.model.UserPreference
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ElminmanRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    // In-memory backing store used exclusively when db == null (no-account Guest Mode).
    private val guestPrefs = MutableStateFlow<UserPreference?>(null)
    private val guestAgents = MutableStateFlow<List<AgentDefinition>>(emptyList())
    private val guestMissions = MutableStateFlow<List<Mission>>(emptyList())
    private val guestSteps = MutableStateFlow<List<MissionStep>>(emptyList())
    private val guestMemories = MutableStateFlow<List<MemoryRecord>>(emptyList())
    private val guestConnectors = MutableStateFlow<List<ConnectorRecord>>(emptyList())
    private val guestLogs = MutableStateFlow<List<AuditLog>>(emptyList())

    private fun newLocalId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Firestore unavailable in local Guest Mode.")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = requireDb().collection("users").document(uid)

    private fun <T> observeSafe(
        path: String,
        uid: String,
        source: Flow<T>
    ): Flow<T> = source.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val logErr = firestoreError ?: (error as? Exception)
        if (logErr != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(logErr, OperationType.LIST, path)
        }
        throw error
    }

    fun observePreferences(uid: String): Flow<UserPreference?> =
        if (db == null) guestPrefs else flow {
            val path = "users/$uid/preferences/profile"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("preferences").document("profile")
                        .snapshots()
                        .map { it.toObject(UserPreference::class.java, est) }
                )
            )
        }

    fun observeAgents(uid: String): Flow<List<AgentDefinition>> =
        if (db == null) guestAgents else flow {
            val path = "users/$uid/agents"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("agents")
                        .snapshots()
                        .map { snap ->
                            snap.toObjects(AgentDefinition::class.java, est)
                                .sortedWith(compareByDescending<AgentDefinition> { it.builtIn }.thenBy { it.name })
                        }
                )
            )
        }

    fun observeMissions(uid: String): Flow<List<Mission>> =
        if (db == null) guestMissions else flow {
            val path = "users/$uid/missions"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("missions")
                        .snapshots()
                        .map { snap ->
                            snap.toObjects(Mission::class.java, est)
                                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        }
                )
            )
        }

    fun observeMissionSteps(uid: String): Flow<List<MissionStep>> =
        if (db == null) guestSteps else flow {
            val path = "users/$uid/mission_steps"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("mission_steps")
                        .snapshots()
                        .map { snap ->
                            snap.toObjects(MissionStep::class.java, est)
                                .sortedBy { it.stepOrder }
                        }
                )
            )
        }

    fun observeMemories(uid: String): Flow<List<MemoryRecord>> =
        if (db == null) guestMemories else flow {
            val path = "users/$uid/memories"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("memories")
                        .snapshots()
                        .map { snap ->
                            snap.toObjects(MemoryRecord::class.java, est)
                                .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        }
                )
            )
        }

    fun observeConnectors(uid: String): Flow<List<ConnectorRecord>> =
        if (db == null) guestConnectors else flow {
            val path = "users/$uid/connectors"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("connectors")
                        .snapshots()
                        .map { snap ->
                            snap.toObjects(ConnectorRecord::class.java, est)
                                .sortedBy { it.name }
                        }
                )
            )
        }

    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> =
        if (db == null) guestLogs else flow {
            val path = "users/$uid/audit_logs"
            emitAll(
                observeSafe(
                    path, uid,
                    userDoc(uid).collection("audit_logs")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(100)
                        .snapshots()
                        .map { snap -> snap.toObjects(AuditLog::class.java, est) }
                )
            )
        }

    suspend fun seedDefaultsIfEmpty(userId: String): Result<Unit> {
        if (db == null) {
            val now = Timestamp.now()
            if (guestPrefs.value == null) {
                guestPrefs.value = UserPreference(
                    id = "profile",
                    userId = userId,
                    activeMode = AgentMode.JARVIS.id,
                    activeProvider = "GEMINI_FIREBASE",
                    voiceAutoSpeak = false,
                    requireApprovalForActions = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            if (guestAgents.value.isEmpty()) {
                guestAgents.value = ElminmanCatalog.defaultAgents.map { seed ->
                    AgentDefinition(
                        id = seed.id,
                        userId = userId,
                        name = seed.name,
                        role = seed.role,
                        category = seed.category,
                        systemPrompt = seed.systemPrompt,
                        capabilities = seed.capabilities,
                        status = LifecycleStatus.CONFIRMED.name,
                        enabled = true,
                        builtIn = true,
                        createdAt = now,
                        updatedAt = now
                    )
                }.sortedWith(compareByDescending<AgentDefinition> { it.builtIn }.thenBy { it.name })
            }
            if (guestConnectors.value.isEmpty()) {
                guestConnectors.value = ElminmanCatalog.defaultConnectors.map { seed ->
                    ConnectorRecord(
                        id = seed.id,
                        userId = userId,
                        name = seed.name,
                        connectorType = seed.type.name,
                        endpointUrl = seed.endpointUrl,
                        description = seed.description,
                        connectionStatus = seed.status.name,
                        credentialHint = seed.credentialHint,
                        lastProbeMessage = "",
                        lastLatencyMs = 0L,
                        createdAt = now,
                        updatedAt = now
                    )
                }.sortedBy { it.name }
                logAuditEvent(
                    userId = userId,
                    eventType = "GUEST_SESSION_STARTED",
                    severity = AuditSeverity.INFO,
                    actor = "Master Agent",
                    summary = "Started local Guest Mode with all Elminman agents and AI tools ready.",
                    outcome = "LOCAL_ONLY"
                )
            }
            return Result.success(Unit)
        }

        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val prefRef = userDoc(uid).collection("preferences").document("profile")
            val prefSnap = prefRef.get().await()
            if (!prefSnap.exists()) {
                prefRef.set(
                    mapOf(
                        "userId" to uid,
                        "activeMode" to AgentMode.JARVIS.id,
                        "activeProvider" to "GEMINI_FIREBASE",
                        "voiceAutoSpeak" to false,
                        "requireApprovalForActions" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val agentsCol = userDoc(uid).collection("agents")
            val existingAgents = agentsCol.limit(1).get().await()
            if (existingAgents.isEmpty) {
                val batch = db.batch()
                ElminmanCatalog.defaultAgents.forEach { seed ->
                    batch.set(
                        agentsCol.document(seed.id),
                        mapOf(
                            "userId" to uid,
                            "name" to seed.name,
                            "role" to seed.role,
                            "category" to seed.category,
                            "systemPrompt" to seed.systemPrompt,
                            "capabilities" to seed.capabilities,
                            "status" to LifecycleStatus.CONFIRMED.name,
                            "enabled" to true,
                            "builtIn" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            val connCol = userDoc(uid).collection("connectors")
            val existingConns = connCol.limit(1).get().await()
            if (existingConns.isEmpty) {
                val batch = db.batch()
                ElminmanCatalog.defaultConnectors.forEach { seed ->
                    batch.set(
                        connCol.document(seed.id),
                        mapOf(
                            "userId" to uid,
                            "name" to seed.name,
                            "connectorType" to seed.type.name,
                            "endpointUrl" to seed.endpointUrl,
                            "description" to seed.description,
                            "connectionStatus" to seed.status.name,
                            "credentialHint" to seed.credentialHint,
                            "lastProbeMessage" to "",
                            "lastLatencyMs" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                logAuditEvent(
                    userId = uid,
                    eventType = "SYSTEM_INITIALIZED",
                    severity = AuditSeverity.INFO,
                    actor = "Master Agent",
                    summary = "Initialized Elminman specialist agents and universal connector registry.",
                    outcome = "SUCCESS"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/seed")
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        activeMode: String? = null,
        activeProvider: String? = null,
        voiceAutoSpeak: Boolean? = null,
        requireApprovalForActions: Boolean? = null
    ): Result<Unit> {
        if (db == null) {
            guestPrefs.update { cur ->
                val base = cur ?: UserPreference(id = "profile", userId = userId, createdAt = Timestamp.now())
                base.copy(
                    activeMode = activeMode?.take(60) ?: base.activeMode,
                    activeProvider = activeProvider?.take(80) ?: base.activeProvider,
                    voiceAutoSpeak = voiceAutoSpeak ?: base.voiceAutoSpeak,
                    requireApprovalForActions = requireApprovalForActions ?: base.requireApprovalForActions,
                    updatedAt = Timestamp.now()
                )
            }
            return Result.success(Unit)
        }
        val path = "users/$userId/preferences/profile"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            activeMode?.let { updates["activeMode"] = it.take(60) }
            activeProvider?.let { updates["activeProvider"] = it.take(80) }
            voiceAutoSpeak?.let { updates["voiceAutoSpeak"] = it }
            requireApprovalForActions?.let { updates["requireApprovalForActions"] = it }
            userDoc(uid).collection("preferences").document("profile").update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMission(
        userId: String,
        goal: String,
        summary: String,
        mode: AgentMode,
        modelUsed: String,
        riskLevel: RiskLevel,
        requiresApproval: Boolean,
        approvalReason: String,
        approvalStatus: ApprovalStatus,
        status: LifecycleStatus
    ): Result<String> {
        if (db == null) {
            val id = newLocalId("mis")
            val now = Timestamp.now()
            val mission = Mission(
                id = id,
                userId = userId,
                goal = goal.trim().take(1950),
                summary = summary.trim().take(1950),
                mode = mode.id,
                provider = "GEMINI_FIREBASE",
                modelUsed = modelUsed.take(115),
                riskLevel = riskLevel.name,
                requiresApproval = requiresApproval,
                approvalReason = approvalReason.take(580),
                approvalStatus = approvalStatus.name,
                status = status.name,
                verificationReport = "",
                createdAt = now,
                updatedAt = now
            )
            guestMissions.update { listOf(mission) + it }
            return Result.success(id)
        }
        val path = "users/$userId/missions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = userDoc(uid).collection("missions").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "goal" to goal.trim().take(1950),
                    "summary" to summary.trim().take(1950),
                    "mode" to mode.id,
                    "provider" to "GEMINI_FIREBASE",
                    "modelUsed" to modelUsed.take(115),
                    "riskLevel" to riskLevel.name,
                    "requiresApproval" to requiresApproval,
                    "approvalReason" to approvalReason.take(580),
                    "approvalStatus" to approvalStatus.name,
                    "status" to status.name,
                    "verificationReport" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMission(
        userId: String,
        missionId: String,
        approvalStatus: ApprovalStatus? = null,
        status: LifecycleStatus? = null,
        verificationReport: String? = null
    ): Result<Unit> {
        if (db == null) {
            guestMissions.update { list ->
                list.map { m ->
                    if (m.id == missionId) m.copy(
                        approvalStatus = approvalStatus?.name ?: m.approvalStatus,
                        status = status?.name ?: m.status,
                        verificationReport = verificationReport?.take(5900) ?: m.verificationReport,
                        updatedAt = Timestamp.now()
                    ) else m
                }
            }
            return Result.success(Unit)
        }
        val path = "users/$userId/missions/$missionId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            approvalStatus?.let { updates["approvalStatus"] = it.name }
            status?.let { updates["status"] = it.name }
            verificationReport?.let { updates["verificationReport"] = it.take(5900) }
            userDoc(uid).collection("missions").document(missionId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMissionStep(
        userId: String,
        missionId: String,
        order: Int,
        title: String,
        assignedAgent: String,
        requiredTool: String,
        verificationCriteria: String,
        status: LifecycleStatus
    ): Result<String> {
        if (db == null) {
            val id = newLocalId("stp")
            val now = Timestamp.now()
            val step = MissionStep(
                id = id,
                userId = userId,
                missionId = missionId,
                stepOrder = order.coerceIn(0, 50).toLong(),
                title = title.trim().take(190),
                assignedAgent = assignedAgent.trim().take(75),
                requiredTool = requiredTool.trim().take(115),
                verificationCriteria = verificationCriteria.trim().take(480),
                output = "",
                status = status.name,
                createdAt = now,
                updatedAt = now
            )
            guestSteps.update { (it + step).sortedBy { s -> s.stepOrder } }
            return Result.success(id)
        }
        val path = "users/$userId/mission_steps"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = userDoc(uid).collection("mission_steps").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "missionId" to missionId,
                    "stepOrder" to order.coerceIn(0, 50),
                    "title" to title.trim().take(190),
                    "assignedAgent" to assignedAgent.trim().take(75),
                    "requiredTool" to requiredTool.trim().take(115),
                    "verificationCriteria" to verificationCriteria.trim().take(480),
                    "output" to "",
                    "status" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMissionStep(
        userId: String,
        stepId: String,
        output: String,
        status: LifecycleStatus
    ): Result<Unit> {
        if (db == null) {
            guestSteps.update { list ->
                list.map { s ->
                    if (s.id == stepId) s.copy(
                        output = output.take(11800),
                        status = status.name,
                        updatedAt = Timestamp.now()
                    ) else s
                }
            }
            return Result.success(Unit)
        }
        val path = "users/$userId/mission_steps/$stepId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("mission_steps").document(stepId).update(
                mapOf(
                    "output" to output.take(11800),
                    "status" to status.name,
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

    suspend fun addCustomAgent(
        userId: String,
        name: String,
        role: String,
        category: String,
        systemPrompt: String,
        capabilities: List<String>
    ): Result<Unit> {
        if (db == null) {
            return try {
                require(name.trim().length >= 2) { "Agent name must be at least 2 characters." }
                require(role.trim().length >= 2) { "Role must be at least 2 characters." }
                require(systemPrompt.trim().length >= 10) { "System prompt must be at least 10 characters." }
                val now = Timestamp.now()
                val agent = AgentDefinition(
                    id = newLocalId("agt"),
                    userId = userId,
                    name = name.trim().take(78),
                    role = role.trim().take(118),
                    category = category.trim().ifBlank { "Custom" }.take(58),
                    systemPrompt = systemPrompt.trim().take(3900),
                    capabilities = capabilities.map { it.trim() }.filter { it.isNotBlank() }.take(12),
                    status = LifecycleStatus.PROPOSED.name,
                    enabled = true,
                    builtIn = false,
                    createdAt = now,
                    updatedAt = now
                )
                guestAgents.update { (it + agent).sortedWith(compareByDescending<AgentDefinition> { a -> a.builtIn }.thenBy { a -> a.name }) }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        val path = "users/$userId/agents"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(name.trim().length >= 2) { "Agent name must be at least 2 characters." }
            require(role.trim().length >= 2) { "Role must be at least 2 characters." }
            require(systemPrompt.trim().length >= 10) { "System prompt must be at least 10 characters." }
            userDoc(uid).collection("agents").document().set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(78),
                    "role" to role.trim().take(118),
                    "category" to category.trim().ifBlank { "Custom" }.take(58),
                    "systemPrompt" to systemPrompt.trim().take(3900),
                    "capabilities" to capabilities.map { it.trim() }.filter { it.isNotBlank() }.take(12),
                    "status" to LifecycleStatus.PROPOSED.name,
                    "enabled" to true,
                    "builtIn" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAgent(userId: String, agentId: String, enabled: Boolean): Result<Unit> {
        if (db == null) {
            guestAgents.update { list ->
                list.map { if (it.id == agentId) it.copy(enabled = enabled, updatedAt = Timestamp.now()) else it }
            }
            return Result.success(Unit)
        }
        val path = "users/$userId/agents/$agentId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("agents").document(agentId).update(
                mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemory(
        userId: String,
        title: String,
        content: String,
        memoryType: MemoryType,
        status: LifecycleStatus,
        area: String
    ): Result<Unit> {
        if (db == null) {
            return try {
                require(title.trim().length >= 2) { "Title must be at least 2 characters." }
                require(content.trim().isNotEmpty()) { "Content cannot be empty." }
                val now = Timestamp.now()
                val rec = MemoryRecord(
                    id = newLocalId("mem"),
                    userId = userId,
                    title = title.trim().take(155),
                    content = content.trim().take(7900),
                    memoryType = memoryType.name,
                    status = status.name,
                    area = area.trim().ifBlank { "Core Brain" }.take(78),
                    createdAt = now,
                    updatedAt = now
                )
                guestMemories.update { listOf(rec) + it }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(title.trim().length >= 2) { "Title must be at least 2 characters." }
            require(content.trim().isNotEmpty()) { "Content cannot be empty." }
            userDoc(uid).collection("memories").document().set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(155),
                    "content" to content.trim().take(7900),
                    "memoryType" to memoryType.name,
                    "status" to status.name,
                    "area" to area.trim().ifBlank { "Core Brain" }.take(78),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        if (db == null) {
            guestMemories.update { list -> list.filterNot { it.id == memoryId } }
            return Result.success(Unit)
        }
        val path = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addConnector(
        userId: String,
        name: String,
        type: ConnectorType,
        endpointUrl: String,
        description: String,
        credentialHint: String
    ): Result<Unit> {
        if (db == null) {
            return try {
                require(name.trim().length >= 2) { "Connector name must be at least 2 characters." }
                val now = Timestamp.now()
                val conn = ConnectorRecord(
                    id = newLocalId("con"),
                    userId = userId,
                    name = name.trim().take(98),
                    connectorType = type.name,
                    endpointUrl = endpointUrl.trim().take(490),
                    description = description.trim().take(590),
                    connectionStatus = LifecycleStatus.PROPOSED.name,
                    credentialHint = credentialHint.trim().take(195),
                    lastProbeMessage = "",
                    lastLatencyMs = 0L,
                    createdAt = now,
                    updatedAt = now
                )
                guestConnectors.update { (it + conn).sortedBy { c -> c.name } }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        val path = "users/$userId/connectors"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(name.trim().length >= 2) { "Connector name must be at least 2 characters." }
            userDoc(uid).collection("connectors").document().set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(98),
                    "connectorType" to type.name,
                    "endpointUrl" to endpointUrl.trim().take(490),
                    "description" to description.trim().take(590),
                    "connectionStatus" to LifecycleStatus.PROPOSED.name,
                    "credentialHint" to credentialHint.trim().take(195),
                    "lastProbeMessage" to "",
                    "lastLatencyMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConnectorProbe(
        userId: String,
        connectorId: String,
        status: LifecycleStatus,
        message: String,
        latencyMs: Long
    ): Result<Unit> {
        if (db == null) {
            guestConnectors.update { list ->
                list.map {
                    if (it.id == connectorId) it.copy(
                        connectionStatus = status.name,
                        lastProbeMessage = message.take(490),
                        lastLatencyMs = latencyMs.coerceIn(0L, 120_000L),
                        updatedAt = Timestamp.now()
                    ) else it
                }
            }
            return Result.success(Unit)
        }
        val path = "users/$userId/connectors/$connectorId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("connectors").document(connectorId).update(
                mapOf(
                    "connectionStatus" to status.name,
                    "lastProbeMessage" to message.take(490),
                    "lastLatencyMs" to latencyMs.coerceIn(0L, 120_000L),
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

    suspend fun deleteConnector(userId: String, connectorId: String): Result<Unit> {
        if (db == null) {
            guestConnectors.update { list -> list.filterNot { it.id == connectorId } }
            return Result.success(Unit)
        }
        val path = "users/$userId/connectors/$connectorId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("connectors").document(connectorId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logAuditEvent(
        userId: String,
        eventType: String,
        severity: AuditSeverity,
        actor: String,
        summary: String,
        outcome: String
    ): Result<Unit> {
        if (db == null) {
            val log = AuditLog(
                id = newLocalId("log"),
                userId = userId,
                eventType = eventType.take(78),
                severity = severity.name,
                actor = actor.take(98),
                summary = summary.take(590),
                outcome = outcome.take(118),
                createdAt = Timestamp.now()
            )
            guestLogs.update { (listOf(log) + it).take(100) }
            return Result.success(Unit)
        }
        val path = "users/$userId/audit_logs"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            userDoc(uid).collection("audit_logs").document().set(
                mapOf(
                    "userId" to uid,
                    "eventType" to eventType.take(78),
                    "severity" to severity.name,
                    "actor" to actor.take(98),
                    "summary" to summary.take(590),
                    "outcome" to outcome.take(118),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
