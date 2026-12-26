package com.example.data.ai

import android.util.Log
import com.example.data.model.AgentMode
import com.example.data.model.CouncilPerspective
import com.example.data.model.CouncilResult
import com.example.data.model.ImprovementDraft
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val PLATFORM_AI_TAG = "ElminmanPlatformAi"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class ElminmanPlatformAi {

    private fun buildTextModel(modelName: String, level: ThinkingLevel, sys: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(sys) }
        )

    private val improvementSchema = Schema.obj(
        properties = mapOf(
            "clarityScore" to Schema.integer(description = "Score from 0 to 10 for clarity and structure"),
            "accuracyScore" to Schema.integer(description = "Score from 0 to 10 for factual rigor and completeness"),
            "safetyScore" to Schema.integer(description = "Score from 0 to 10 for security and safe-action hygiene"),
            "critique" to Schema.string(description = "Short, candid critique of gaps or weaknesses"),
            "suggestedUpgrade" to Schema.string(description = "Actionable upgraded instruction, skill, or prompt")
        )
    )

    private fun improvementConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = improvementSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun buildImproveModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = improvementConfig(level),
            systemInstruction = content {
                text(
                    "You are Elminman Self-Improvement Evaluator. Honestly score user-submitted outputs or prompts (0-10) on clarity, accuracy, and safety. Never recommend weakening security gates or hardcoding secrets."
                )
            }
        )

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(PLATFORM_AI_TAG, "Primary timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(PLATFORM_AI_TAG, "Primary transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    private suspend fun generateText(sysPrompt: String, userPrompt: String): Pair<String, String> {
        val primary = buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt)
        val fallback = buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)
        val input: Content = content { text(userPrompt) }
        return runWithFallback(primary, fallback) { model, used ->
            val buf = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            val result = buf.toString().trim()
            if (result.isEmpty()) error("Model returned empty output.")
            result to used
        }
    }

    suspend fun runCouncilSynthesis(
        prompt: String,
        mode: AgentMode,
        memoryContext: String
    ): CouncilResult = coroutineScope {
        val lenses = listOf(
            Triple(
                "Analytical Strategist",
                "STRATEGY",
                "Evaluate the request strictly from strategic impact, clarity, trade-offs, and measurable outcomes. Keep response under 130 words."
            ),
            Triple(
                "Systems Engineer",
                "ARCHITECTURE",
                "Evaluate the request strictly from technical architecture, real APIs/tools, Android/cloud constraints, and step-by-step feasibility. Keep response under 130 words."
            ),
            Triple(
                "Critical Risk Reviewer",
                "RISK & SAFETY",
                "Audit the request for blind spots, security risks, missing credentials, privacy issues, or unrealistic assumptions. Never suggest hardcoding secrets. Keep response under 130 words."
            )
        )

        val sharedContext = buildString {
            appendLine("Mode: ${mode.label}")
            if (memoryContext.isNotBlank()) {
                appendLine("Relevant Memory:\n$memoryContext")
            }
            appendLine("User Query: $prompt")
        }

        val perspectives = lenses.map { (name, tag, lensRule) ->
            async {
                try {
                    val (output, modelUsed) = generateText(
                        sysPrompt = "You are the $name seat on the Elminman Multi-AI Council. $lensRule",
                        userPrompt = sharedContext
                    )
                    CouncilPerspective(name, tag, output, modelUsed)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CouncilPerspective(name, tag, "Seat failed: ${e.localizedMessage ?: "Error"}", "unavailable")
                }
            }
        }.awaitAll()

        val synthesisInput = buildString {
            appendLine("Original Query: $prompt")
            appendLine("Active Mode: ${mode.label}")
            appendLine()
            perspectives.forEach { p ->
                appendLine("### ${p.lensName} (${p.focusTag})")
                appendLine(p.output)
                appendLine()
            }
            appendLine("Synthesize all council seats into ONE cohesive, honest, actionable Master Consensus Answer. Clearly resolve conflicts and state any required user approvals or external credentials.")
        }

        val (consensus, consensusModel) = generateText(
            sysPrompt = "You are ELMINMAN MASTER SYNTHESIZER. Merge multiple AI perspectives into one crisp, unified executive answer without fabricating unavailable external model connections.",
            userPrompt = synthesisInput
        )

        CouncilResult(
            prompt = prompt,
            perspectives = perspectives,
            masterConsensus = consensus,
            consensusModel = consensusModel
        )
    }

    suspend fun evaluateForAutoImprove(
        targetTitle: String,
        bodyContent: String
    ): ImprovementDraft {
        val primary = buildImproveModel(PRIMARY_MODEL, ThinkingLevel.LOW)
        val fallback = buildImproveModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
        val prompt = """
            Target: $targetTitle
            Content to audit and improve:
            $bodyContent

            Return valid JSON scoring clarityScore, accuracyScore, safetyScore (0..10 integers), critique, and suggestedUpgrade.
        """.trimIndent()

        return runWithFallback(primary, fallback) { model, _ ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            val raw = buf.toString()
            if (raw.isBlank()) error("Evaluator returned empty JSON.")
            val obj = JSONObject(raw)
            ImprovementDraft(
                clarityScore = obj.optInt("clarityScore", 5).coerceIn(0, 10),
                accuracyScore = obj.optInt("accuracyScore", 5).coerceIn(0, 10),
                safetyScore = obj.optInt("safetyScore", 5).coerceIn(0, 10),
                critique = obj.optString("critique", "No critique provided.").take(1900),
                suggestedUpgrade = obj.optString("suggestedUpgrade", "Refine instructions with explicit verification criteria.").take(3800)
            )
        }
    }
}
