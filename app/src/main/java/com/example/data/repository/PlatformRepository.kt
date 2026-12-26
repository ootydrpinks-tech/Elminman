package com.example.data.repository

import android.util.Log
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AppVersion
import com.example.data.model.CloudServer
import com.example.data.model.CustomAi
import com.example.data.model.HandoffSession
import com.example.data.model.ImprovementDraft
import com.example.data.model.ImprovementProposal
import com.example.data.model.LifecycleStatus
import com.example.data.model.OwnerConfig
import com.example.data.model.PlatformSeedDefaults
import com.example.data.model.PlatformTemplates
import com.example.data.model.PluginRecord
import com.example.data.model.SkillRecord
import com.example.data.model.WebSiteRecord
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val PLATFORM_REPO_TAG = "PlatformRepository"

class PlatformRepository(private val db: FirebaseFirestore?) {

    // In-memory backing stores used exclusively when db == null (no-account Guest Mode).
    private val guestCustomAis = MutableStateFlow<List<CustomAi>>(emptyList())
    private val guestPlugins = MutableStateFlow<List<PluginRecord>>(emptyList())
    private val guestSkills = MutableStateFlow<List<SkillRecord>>(emptyList())
    private val guestImprovements = MutableStateFlow<List<ImprovementProposal>>(emptyList())
    private val guestWebSites = MutableStateFlow<List<WebSiteRecord>>(emptyList())
    private val guestCloudServers = MutableStateFlow<List<CloudServer>>(emptyList())
    private val guestHandoffs = MutableStateFlow<List<HandoffSession>>(emptyList())
    private val guestVersions = MutableStateFlow<List<AppVersion>>(emptyList())

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Firestore unavailable in local Guest Mode.")

    private fun userCol(userId: String, name: String) =
        requireDb().collection("users").document(userId).collection(name)

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private inline fun <reified T> DocumentSnapshot.toEstimatedObject(): T? =
        toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

    fun observeCustomAis(userId: String): Flow<List<CustomAi>> =
        if (db == null) guestCustomAis else userCol(userId, "custom_ais")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<CustomAi>() } }

    fun observePlugins(userId: String): Flow<List<PluginRecord>> =
        if (db == null) guestPlugins else userCol(userId, "plugins")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<PluginRecord>() } }

    fun observeSkills(userId: String): Flow<List<SkillRecord>> =
        if (db == null) guestSkills else userCol(userId, "skills")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<SkillRecord>() } }

    fun observeImprovements(userId: String): Flow<List<ImprovementProposal>> =
        if (db == null) guestImprovements else userCol(userId, "improvements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<ImprovementProposal>() } }

    fun observeWebSites(userId: String): Flow<List<WebSiteRecord>> =
        if (db == null) guestWebSites else userCol(userId, "web_sites")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<WebSiteRecord>() } }

    fun observeCloudServers(userId: String): Flow<List<CloudServer>> =
        if (db == null) guestCloudServers else userCol(userId, "cloud_servers")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<CloudServer>() } }

    fun observeHandoffSessions(userId: String): Flow<List<HandoffSession>> =
        if (db == null) guestHandoffs else userCol(userId, "handoff_sessions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<HandoffSession>() } }

    fun observeAppVersions(): Flow<List<AppVersion>> =
        if (db == null) guestVersions else requireDb().collection("app_versions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEstimatedObject<AppVersion>() } }

    private suspend fun <T> runSafe(
        path: String,
        action: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val opType = when {
            action.startsWith("delete") -> OperationType.DELETE
            action.startsWith("update") || action.startsWith("toggle") -> OperationType.UPDATE
            action.startsWith("get") -> OperationType.GET
            action.startsWith("create") || action.startsWith("save") -> OperationType.CREATE
            else -> OperationType.WRITE
        }
        val message = handleFirestoreError(e, opType, path)
        Log.e(PLATFORM_REPO_TAG, message, e)
        Result.failure(Exception(message, e))
    }

    suspend fun seedPlatformDefaultsIfEmpty(userId: String): Result<Unit> {
        if (db == null) {
            val now = Timestamp.now()
            if (guestSkills.value.isEmpty()) {
                guestSkills.value = PlatformSeedDefaults.starterSkills.map { (id, name, catAndInst) ->
                    SkillRecord(
                        id = id,
                        userId = userId,
                        name = name,
                        category = catAndInst.first,
                        instructions = catAndInst.second,
                        enabled = true,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            }
            if (guestPlugins.value.isEmpty()) {
                guestPlugins.value = PlatformSeedDefaults.starterPlugins.map { (id, name, urlAndDesc) ->
                    PluginRecord(
                        id = id,
                        userId = userId,
                        name = name,
                        description = urlAndDesc.second,
                        endpointUrl = urlAndDesc.first,
                        permissionsScope = "read:metadata",
                        enabled = true,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/platform_seed", "seedPlatformDefaultsIfEmpty") {
            val skillsSnap = userCol(userId, "skills").limit(1).get().await()
            if (skillsSnap.isEmpty) {
                val batch = db.batch()
                PlatformSeedDefaults.starterSkills.forEach { (id, name, catAndInst) ->
                    val data = mapOf(
                        "userId" to userId,
                        "name" to name,
                        "category" to catAndInst.first,
                        "instructions" to catAndInst.second,
                        "enabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(userCol(userId, "skills").document(id), data)
                }
                batch.commit().await()
            }

            val pluginsSnap = userCol(userId, "plugins").limit(1).get().await()
            if (pluginsSnap.isEmpty) {
                val batch = db.batch()
                PlatformSeedDefaults.starterPlugins.forEach { (id, name, urlAndDesc) ->
                    val data = mapOf(
                        "userId" to userId,
                        "name" to name,
                        "description" to urlAndDesc.second,
                        "endpointUrl" to urlAndDesc.first,
                        "permissionsScope" to "read:metadata",
                        "enabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(userCol(userId, "plugins").document(id), data)
                }
                batch.commit().await()
            }
        }
    }

    // Custom AI Creator
    suspend fun createCustomAi(
        userId: String,
        name: String,
        tagline: String,
        systemPrompt: String,
        mode: String,
        modelTier: String,
        attachedSkills: List<String>,
        attachedPlugins: List<String>
    ): Result<String> {
        val docId = newId("ai")
        if (db == null) {
            val now = Timestamp.now()
            val ai = CustomAi(
                id = docId,
                userId = userId,
                name = name.trim().take(80),
                tagline = tagline.trim().take(160),
                systemPrompt = systemPrompt.trim().take(4000),
                mode = mode.trim().take(60),
                modelTier = modelTier.trim().take(80),
                attachedSkills = attachedSkills.take(20),
                attachedPlugins = attachedPlugins.take(20),
                createdAt = now,
                updatedAt = now
            )
            guestCustomAis.update { listOf(ai) + it }
            return Result.success(docId)
        }
        return runSafe("users/$userId/custom_ais/$docId", "createCustomAi") {
            val data = mapOf(
                "userId" to userId,
                "name" to name.trim().take(80),
                "tagline" to tagline.trim().take(160),
                "systemPrompt" to systemPrompt.trim().take(4000),
                "mode" to mode.trim().take(60),
                "modelTier" to modelTier.trim().take(80),
                "attachedSkills" to attachedSkills.take(20),
                "attachedPlugins" to attachedPlugins.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "custom_ais").document(docId).set(data).await()
            docId
        }
    }

    suspend fun deleteCustomAi(userId: String, aiId: String): Result<Unit> {
        if (db == null) {
            guestCustomAis.update { list -> list.filterNot { it.id == aiId } }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/custom_ais/$aiId", "deleteCustomAi") {
            userCol(userId, "custom_ais").document(aiId).delete().await()
        }
    }

    // Plugins Registry
    suspend fun createPlugin(
        userId: String,
        name: String,
        description: String,
        endpointUrl: String,
        permissionsScope: String
    ): Result<String> {
        val docId = newId("plg")
        if (db == null) {
            val now = Timestamp.now()
            val plugin = PluginRecord(
                id = docId,
                userId = userId,
                name = name.trim().take(80),
                description = description.trim().take(500),
                endpointUrl = endpointUrl.trim().take(500),
                permissionsScope = permissionsScope.trim().ifBlank { "read:metadata" }.take(160),
                enabled = true,
                createdAt = now,
                updatedAt = now
            )
            guestPlugins.update { listOf(plugin) + it }
            return Result.success(docId)
        }
        return runSafe("users/$userId/plugins/$docId", "createPlugin") {
            val data = mapOf(
                "userId" to userId,
                "name" to name.trim().take(80),
                "description" to description.trim().take(500),
                "endpointUrl" to endpointUrl.trim().take(500),
                "permissionsScope" to permissionsScope.trim().ifBlank { "read:metadata" }.take(160),
                "enabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "plugins").document(docId).set(data).await()
            docId
        }
    }

    suspend fun togglePlugin(userId: String, pluginId: String, enabled: Boolean): Result<Unit> {
        if (db == null) {
            guestPlugins.update { list ->
                list.map { if (it.id == pluginId) it.copy(enabled = enabled, updatedAt = Timestamp.now()) else it }
            }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/plugins/$pluginId", "togglePlugin") {
            userCol(userId, "plugins").document(pluginId)
                .update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
    }

    suspend fun deletePlugin(userId: String, pluginId: String): Result<Unit> {
        if (db == null) {
            guestPlugins.update { list -> list.filterNot { it.id == pluginId } }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/plugins/$pluginId", "deletePlugin") {
            userCol(userId, "plugins").document(pluginId).delete().await()
        }
    }

    // Skills Registry
    suspend fun createSkill(
        userId: String,
        name: String,
        category: String,
        instructions: String
    ): Result<String> {
        val docId = newId("skl")
        if (db == null) {
            val now = Timestamp.now()
            val skill = SkillRecord(
                id = docId,
                userId = userId,
                name = name.trim().take(80),
                category = category.trim().ifBlank { "General" }.take(60),
                instructions = instructions.trim().take(4000),
                enabled = true,
                createdAt = now,
                updatedAt = now
            )
            guestSkills.update { listOf(skill) + it }
            return Result.success(docId)
        }
        return runSafe("users/$userId/skills/$docId", "createSkill") {
            val data = mapOf(
                "userId" to userId,
                "name" to name.trim().take(80),
                "category" to category.trim().ifBlank { "General" }.take(60),
                "instructions" to instructions.trim().take(4000),
                "enabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "skills").document(docId).set(data).await()
            docId
        }
    }

    suspend fun toggleSkill(userId: String, skillId: String, enabled: Boolean): Result<Unit> {
        if (db == null) {
            guestSkills.update { list ->
                list.map { if (it.id == skillId) it.copy(enabled = enabled, updatedAt = Timestamp.now()) else it }
            }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/skills/$skillId", "toggleSkill") {
            userCol(userId, "skills").document(skillId)
                .update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
    }

    suspend fun deleteSkill(userId: String, skillId: String): Result<Unit> {
        if (db == null) {
            guestSkills.update { list -> list.filterNot { it.id == skillId } }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/skills/$skillId", "deleteSkill") {
            userCol(userId, "skills").document(skillId).delete().await()
        }
    }

    // Auto-Improve Proposals
    suspend fun saveImprovement(
        userId: String,
        targetTitle: String,
        draft: ImprovementDraft
    ): Result<String> {
        val docId = newId("imp")
        if (db == null) {
            val now = Timestamp.now()
            val item = ImprovementProposal(
                id = docId,
                userId = userId,
                targetTitle = targetTitle.trim().take(160),
                clarityScore = draft.clarityScore.toLong(),
                accuracyScore = draft.accuracyScore.toLong(),
                safetyScore = draft.safetyScore.toLong(),
                critique = draft.critique.take(2000),
                suggestedUpgrade = draft.suggestedUpgrade.take(4000),
                status = LifecycleStatus.PROPOSED.name,
                createdAt = now,
                updatedAt = now
            )
            guestImprovements.update { listOf(item) + it }
            return Result.success(docId)
        }
        return runSafe("users/$userId/improvements/$docId", "saveImprovement") {
            val data = mapOf(
                "userId" to userId,
                "targetTitle" to targetTitle.trim().take(160),
                "clarityScore" to draft.clarityScore.toLong(),
                "accuracyScore" to draft.accuracyScore.toLong(),
                "safetyScore" to draft.safetyScore.toLong(),
                "critique" to draft.critique.take(2000),
                "suggestedUpgrade" to draft.suggestedUpgrade.take(4000),
                "status" to LifecycleStatus.PROPOSED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "improvements").document(docId).set(data).await()
            docId
        }
    }

    suspend fun updateImprovementStatus(
        userId: String,
        improvementId: String,
        status: String
    ): Result<Unit> {
        if (db == null) {
            guestImprovements.update { list ->
                list.map { if (it.id == improvementId) it.copy(status = status, updatedAt = Timestamp.now()) else it }
            }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/improvements/$improvementId", "updateImprovementStatus") {
            userCol(userId, "improvements").document(improvementId)
                .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
    }

    // Web Vault (.elminman.ai.studio preview metadata)
    suspend fun saveWebSite(
        userId: String,
        title: String,
        rawSlug: String,
        htmlContent: String
    ): Result<String> {
        val docId = newId("web")
        val cleanSlug = PlatformTemplates.sanitizeSlug(rawSlug.ifBlank { title })
        val previewDomain = "$cleanSlug${OwnerConfig.PREVIEW_DOMAIN_SUFFIX}"
        if (db == null) {
            val now = Timestamp.now()
            val rec = WebSiteRecord(
                id = docId,
                userId = userId,
                title = title.trim().take(100),
                slug = cleanSlug.take(60),
                previewDomain = previewDomain.take(120),
                htmlContent = htmlContent.trim().take(60000),
                deployStatus = LifecycleStatus.PROPOSED.name,
                createdAt = now,
                updatedAt = now
            )
            guestWebSites.update { listOf(rec) + it }
            return Result.success(docId)
        }
        return runSafe("users/$userId/web_sites/$docId", "saveWebSite") {
            val data = mapOf(
                "userId" to userId,
                "title" to title.trim().take(100),
                "slug" to cleanSlug.take(60),
                "previewDomain" to previewDomain.take(120),
                "htmlContent" to htmlContent.trim().take(60000),
                "deployStatus" to LifecycleStatus.PROPOSED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "web_sites").document(docId).set(data).await()
            docId
        }
    }

    suspend fun deleteWebSite(userId: String, siteId: String): Result<Unit> {
        if (db == null) {
            guestWebSites.update { list -> list.filterNot { it.id == siteId } }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/web_sites/$siteId", "deleteWebSite") {
            userCol(userId, "web_sites").document(siteId).delete().await()
        }
    }

    // Cloud Server Registry (NO passwords or tokens persisted)
    suspend fun saveCloudServer(
        userId: String,
        name: String,
        serverUrl: String,
        authEnvHint: String,
        notes: String
    ): Result<String> {
        val docId = newId("srv")
        if (db == null) {
            val now = Timestamp.now()
            val srv = CloudServer(
                id = docId,
                userId = userId,
                name = name.trim().take(100),
                serverUrl = serverUrl.trim().take(500),
                authEnvHint = authEnvHint.trim().take(200),
                notes = notes.trim().take(600),
                status = LifecycleStatus.PROPOSED.name,
                lastLatencyMs = 0L,
                lastProbeMessage = "Not probed yet.",
                createdAt = now,
                updatedAt = now
            )
            guestCloudServers.update { listOf(srv) + it }
            return Result.success(docId)
        }
        return runSafe("users/$userId/cloud_servers/$docId", "saveCloudServer") {
            val data = mapOf(
                "userId" to userId,
                "name" to name.trim().take(100),
                "serverUrl" to serverUrl.trim().take(500),
                "authEnvHint" to authEnvHint.trim().take(200),
                "notes" to notes.trim().take(600),
                "status" to LifecycleStatus.PROPOSED.name,
                "lastLatencyMs" to 0L,
                "lastProbeMessage" to "Not probed yet.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "cloud_servers").document(docId).set(data).await()
            docId
        }
    }

    suspend fun updateCloudServerProbe(
        userId: String,
        serverId: String,
        status: LifecycleStatus,
        latencyMs: Long,
        message: String
    ): Result<Unit> {
        if (db == null) {
            guestCloudServers.update { list ->
                list.map {
                    if (it.id == serverId) it.copy(
                        status = status.name,
                        lastLatencyMs = latencyMs.coerceIn(0L, 120_000L),
                        lastProbeMessage = message.take(500),
                        updatedAt = Timestamp.now()
                    ) else it
                }
            }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/cloud_servers/$serverId", "updateCloudServerProbe") {
            userCol(userId, "cloud_servers").document(serverId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "lastLatencyMs" to latencyMs.coerceIn(0L, 120_000L),
                        "lastProbeMessage" to message.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
    }

    suspend fun deleteCloudServer(userId: String, serverId: String): Result<Unit> {
        if (db == null) {
            guestCloudServers.update { list -> list.filterNot { it.id == serverId } }
            return Result.success(Unit)
        }
        return runSafe("users/$userId/cloud_servers/$serverId", "deleteCloudServer") {
            userCol(userId, "cloud_servers").document(serverId).delete().await()
        }
    }

    // Cross-Device Continue Handoff Links (immutable)
    suspend fun createHandoffSession(
        userId: String,
        title: String,
        mode: String,
        agentId: String,
        goalSnapshot: String,
        transcriptSummary: String
    ): Result<HandoffSession> {
        val code = PlatformTemplates.generateNumericContinueCode(6)
        val continueUrl = OwnerConfig.buildContinueUrl(code)
        if (db == null) {
            val session = HandoffSession(
                id = code,
                userId = userId,
                code = code,
                title = title.trim().ifBlank { "Elminman Session" }.take(140),
                mode = mode.trim().take(60),
                agentId = agentId.trim().ifBlank { "elminman-master" }.take(100),
                goalSnapshot = goalSnapshot.trim().take(2000),
                transcriptSummary = transcriptSummary.trim().take(6000),
                continueUrl = continueUrl,
                createdAt = Timestamp.now()
            )
            guestHandoffs.update { listOf(session) + it }
            return Result.success(session)
        }
        return runSafe("users/$userId/handoff_sessions/$code", "createHandoffSession") {
            val data = mapOf(
                "userId" to userId,
                "code" to code,
                "title" to title.trim().ifBlank { "Elminman Session" }.take(140),
                "mode" to mode.trim().take(60),
                "agentId" to agentId.trim().ifBlank { "elminman-master" }.take(100),
                "goalSnapshot" to goalSnapshot.trim().take(2000),
                "transcriptSummary" to transcriptSummary.trim().take(6000),
                "continueUrl" to continueUrl,
                "createdAt" to FieldValue.serverTimestamp()
            )
            userCol(userId, "handoff_sessions").document(code).set(data).await()
            HandoffSession(
                id = code,
                userId = userId,
                code = code,
                title = title,
                mode = mode,
                agentId = agentId,
                goalSnapshot = goalSnapshot,
                transcriptSummary = transcriptSummary,
                continueUrl = continueUrl
            )
        }
    }

    suspend fun getHandoffSession(userId: String, rawCode: String): Result<HandoffSession?> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (code.length < 4) return Result.failure(IllegalArgumentException("Enter a valid continue code."))
        if (db == null) {
            return Result.success(guestHandoffs.value.firstOrNull { it.code.equals(code, ignoreCase = true) })
        }
        return runSafe("users/$userId/handoff_sessions/$code", "getHandoffSession") {
            userCol(userId, "handoff_sessions").document(code).get().await()
                .toEstimatedObject<HandoffSession>()
        }
    }

    // Owner-Managed Platform Versions
    suspend fun createAppVersion(
        versionTag: String,
        changelog: String,
        releaseStatus: String
    ): Result<String> {
        val docId = newId("ver")
        return runSafe("app_versions/$docId", "createAppVersion") {
            val data = mapOf(
                "versionTag" to versionTag.trim().take(40),
                "changelog" to changelog.trim().take(4000),
                "releaseStatus" to releaseStatus,
                "ownerEmail" to OwnerConfig.OWNER_EMAIL,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            requireDb().collection("app_versions").document(docId).set(data).await()
            docId
        }
    }

    suspend fun updateAppVersionStatus(versionId: String, releaseStatus: String): Result<Unit> =
        runSafe("app_versions/$versionId", "updateAppVersionStatus") {
            requireDb().collection("app_versions").document(versionId)
                .update(
                    mapOf(
                        "releaseStatus" to releaseStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }

    suspend fun deleteAppVersion(versionId: String): Result<Unit> =
        runSafe("app_versions/$versionId", "deleteAppVersion") {
            requireDb().collection("app_versions").document(versionId).delete().await()
        }
}
