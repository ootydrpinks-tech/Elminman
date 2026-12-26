package com.example.data.ai

import com.example.data.model.PlatformCredentialEntry
import com.example.data.model.QuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Supports user-supplied OpenAI-compatible HTTPS endpoints (OpenAI, DeepSeek, custom servers)
 * using keys decrypted strictly in memory from Android Keystore.
 */
object CustomApiClient {

    suspend fun chatWithUserApi(
        entry: PlatformCredentialEntry,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = entry.decryptedKey().trim()
        val rawBase = entry.baseUrl.trim().trimEnd('/')
        if (apiKey.isEmpty()) return@withContext Result.failure(IllegalStateException("Enter an API key for ${entry.platformName} first."))
        if (!rawBase.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalStateException("Endpoint must use https:// for security."))
        }
        val endpoint = if (rawBase.endsWith("/chat/completions")) rawBase else "$rawBase/chat/completions"
        val model = entry.modelName.trim().ifBlank { "gpt-4o-mini" }

        runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            val body = JSONObject()
                .put("model", model)
                .put(
                    "messages",
                    JSONArray().put(
                        JSONObject().put("role", "user").put("content", prompt)
                    )
                )
            conn.outputStream.use { os ->
                os.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                error("HTTP $code from ${entry.platformName}: ${text.take(240)}")
            }
            val json = JSONObject(text)
            val reply = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (reply.isBlank()) error("Empty response from ${entry.platformName}.")
            reply.trim()
        }
    }

    fun parseQuizJson(rawText: String): List<QuizQuestion> {
        val cleaned = rawText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        val slice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        val arr = JSONArray(slice)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val optsArr = obj.optJSONArray("options") ?: continue
                val opts = buildList {
                    for (j in 0 until optsArr.length()) add(optsArr.optString(j).trim())
                }.filter { it.isNotEmpty() }
                val question = obj.optString("question").trim()
                if (question.isNotEmpty() && opts.size >= 2) {
                    val idx = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
                    add(
                        QuizQuestion(
                            question = question,
                            options = opts,
                            correctIndex = idx,
                            explanation = obj.optString("explanation", "").trim()
                        )
                    )
                }
            }
        }
    }
}
