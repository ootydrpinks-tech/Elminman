package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AgentMode
import com.example.data.model.MissionPlanDraft
import com.example.data.model.PlannedStepDraft
import com.example.data.model.RiskLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ElminmanAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiStreamChunk(
    val accumulatedText: String,
    val modelUsed: String
)

class ElminmanAiEngine {

    private fun buildBaseSystemPrompt(mode: AgentMode, memoryContext: String): Content = content {
        text(
            """
            You are ELMINMAN MASTER AUTONOMOUS AI — a modular multi-agent intelligence coordinating specialist agents, software engineering, robotics, research, voice, memory, and authorized integrations.
            Active Mode: ${mode.label}
            Directive: ${mode.systemDirective}

            Ironclad Rules:
            - Never fake API calls, integrations, hardware execution, or completed deployments.
            - Explicitly label unknowns, missing credentials, and external companion requirements.
            - Never ask users to paste passwords, OTPs, cookies, or secret API keys into chat.
            - For consequential actions (deleting files, sending messages/emails, calling, paying, publishing), require user confirmation.
            - Be clear, structured, actionable, and concise for Android mobile readers.
            ${if (memoryContext.isNotBlank()) "\nRelevant Project Memory:\n$memoryContext" else ""}
            """.trimIndent()
        )
    }

    private val missionPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "1-2 sentence executive summary of the mission plan"),
            "riskLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Overall operational or security risk level"
            ),
            "requiresApproval" to Schema.boolean(description = "True if any step deletes data, sends external messages, makes calls, spends money, or alters production"),
            "approvalReason" to Schema.string(description = "Why approval is required, or empty string if LOW risk"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Actionable step title"),
                        "assignedAgent" to Schema.string(description = "Exact Elminman specialist agent name"),
                        "requiredTool" to Schema.string(description = "Actual tool/capability needed (e.g., Gemini Reasoning, Google Maps Intent, Code Generator, MCP Probe, User Confirmation)"),
                        "verificationCriteria" to Schema.string(description = "How completion will be verified")
                    )
                ),
                description = "3 to 5 ordered autonomous workflow steps"
            )
        )
    )

    private fun planConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = missionPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = planConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are the Elminman Master Planning Engine. Decompose user goals into 3 to 5 concrete, verifiable steps assigned to real specialist agents (Master Agent, Research Agent, Coding Agent, Website Builder, App Builder, Robotics Agent, Electronics Agent, Security Agent, Business Agent, Creative Agent, Data Agent, Automation Agent, Testing Agent, Planning Agent, Memory Agent, Browser & Voice Agent, Model Discovery). Never invent unavailable tools."
                )
            }
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = planConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are the Elminman Master Planning Engine. Decompose user goals into 3 to 5 concrete, verifiable steps assigned to real specialist agents. Never invent unavailable tools."
                )
            }
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel, system: Content): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = system
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model $PRIMARY_MODEL transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    fun streamMasterResponse(
        prompt: String,
        mode: AgentMode,
        memoryContext: String,
        attachedBitmap: Bitmap? = null,
        specialistOverride: String? = null
    ): Flow<AiStreamChunk> = flow {
        val sysContent = if (!specialistOverride.isNullOrBlank()) {
            content { text(specialistOverride) }
        } else {
            buildBaseSystemPrompt(mode, memoryContext)
        }
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysContent)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysContent)

        val userContent = content {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(prompt)
        }

        val streamResult = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val acc = StringBuilder()
                var emitted = false
                primary.generateContentStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emitted = true
                        emit(AiStreamChunk(acc.toString(), PRIMARY_MODEL))
                    }
                }
                if (!emitted) error("Model returned an empty response.")
                acc.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary stream timed out; falling back to $FALLBACK_MODEL", e)
            streamFallback(fallback, userContent) { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary stream transient failure; falling back to $FALLBACK_MODEL", e)
            streamFallback(fallback, userContent) { emit(it) }
        }
        if (streamResult.isBlank()) {
            error("Model returned an empty response.")
        }
    }

    private suspend fun streamFallback(
        fallback: GenerativeModel,
        userContent: Content,
        onChunk: suspend (AiStreamChunk) -> Unit
    ): String = withTimeout(FALLBACK_TIMEOUT_MS) {
        val acc = StringBuilder()
        fallback.generateContentStream(userContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                acc.append(delta)
                onChunk(AiStreamChunk(acc.toString(), FALLBACK_MODEL))
            }
        }
        acc.toString()
    }

    suspend fun planAutonomousMission(
        goal: String,
        mode: AgentMode,
        memoryContext: String
    ): Pair<MissionPlanDraft, String> {
        val prompt = buildString {
            appendLine("Mode: ${mode.label}")
            appendLine("Objective: $goal")
            if (memoryContext.isNotBlank()) {
                appendLine("Existing Project Memory Context:")
                appendLine(memoryContext)
            }
            appendLine("Generate a precise, real-tool autonomous execution plan with 3 to 5 steps.")
        }

        return runWithFallback(primaryPlanModel, fallbackPlanModel) { model, usedName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val rawJson = buffer.toString()
            if (rawJson.isBlank()) error("Planner returned empty JSON.")
            val obj = JSONObject(rawJson)
            val stepsArr = obj.getJSONArray("steps")
            val parsedSteps = buildList {
                for (i in 0 until stepsArr.length()) {
                    val item = stepsArr.getJSONObject(i)
                    add(
                        PlannedStepDraft(
                            title = item.optString("title", "Step ${i + 1}").take(180),
                            assignedAgent = item.optString("assignedAgent", "Master Agent").take(70),
                            requiredTool = item.optString("requiredTool", "Gemini Reasoning").take(110),
                            verificationCriteria = item.optString("verificationCriteria", "Review output completeness").take(450)
                        )
                    )
                }
            }
            val draft = MissionPlanDraft(
                summary = obj.optString("summary", "Autonomous execution plan for: $goal").take(1800),
                riskLevel = RiskLevel.fromRaw(obj.optString("riskLevel", "LOW")),
                requiresApproval = obj.optBoolean("requiresApproval", false),
                approvalReason = obj.optString("approvalReason", "").take(550),
                steps = parsedSteps
            )
            draft to usedName
        }
    }

    suspend fun verifyMissionOutputs(
        goal: String,
        stepSummaries: List<String>
    ): Pair<String, String> {
        val sys = content {
            text("You are the Elminman Testing & Verification Agent. Critically review executed outputs against the user goal. Identify gaps, missing credentials/hardware verification, and give a concise PASS / PARTIAL / NEEDS_ACTION verdict.")
        }
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)
        val prompt = buildString {
            appendLine("Goal: $goal")
            appendLine("Executed Steps & Outputs:")
            stepSummaries.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
            appendLine("Provide an honest verification report covering: What succeeded, Limitations/missing real tools, and Recommended next step.")
        }
        return runWithFallback(primary, fallback) { model, usedName ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString().ifBlank { "Verification returned no output." } to usedName
        }
    }

    suspend fun generateCodeOrFirmware(
        target: String,
        prompt: String,
        mode: AgentMode
    ): Pair<String, String> {
        val sys = content {
            text(
                "You are ELMINMAN ${mode.label} Engineering Core. Output complete, accurate, copy-ready $target code with brief wiring/setup notes and safety warnings where relevant. Do not omit key lines or use fake placeholder API responses."
            )
        }
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)
        return runWithFallback(primary, fallback) { model, usedName ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString().ifBlank { "No code returned." } to usedName
        }
    }

    suspend fun testConnection(): Pair<Boolean, String> {
        return try {
            val sys = content { text("Reply with exactly: ELMINMAN_CORE_ONLINE") }
            val model = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)
            val reply = withTimeout(15_000L) {
                model.generateContent("Ping").text.orEmpty().trim()
            }
            if (reply.isNotBlank()) true to "Verified live via Firebase AI Logic ($FALLBACK_MODEL)."
            else false to "Endpoint responded empty."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "Firebase AI Logic probe failed.")
        }
    }
}
