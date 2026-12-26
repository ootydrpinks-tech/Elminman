package com.example.data.mcp

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class McpProbeResult(
    val reachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val message: String,
    val discoveredTools: List<String> = emptyList()
)

class McpClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun probeEndpoint(url: String, bearerToken: String? = null): McpProbeResult = withContext(Dispatchers.IO) {
        val cleaned = url.trim()
        if (cleaned.startsWith("firebase://")) {
            return@withContext McpProbeResult(
                reachable = true,
                statusCode = 200,
                latencyMs = 1L,
                message = "Native Firebase AI Logic adapter (use AI Test button to verify live inference)."
            )
        }
        if (cleaned.startsWith("android-intent://")) {
            return@withContext McpProbeResult(
                reachable = true,
                statusCode = 200,
                latencyMs = 1L,
                message = "Native Android zero-permission intent bridge ready."
            )
        }
        if (!cleaned.startsWith("https://", true) && !cleaned.startsWith("http://", true)) {
            return@withContext McpProbeResult(
                reachable = false,
                statusCode = 0,
                latencyMs = 0L,
                message = "Enter a valid https:// MCP server or API endpoint URL."
            )
        }

        val start = SystemClock.elapsedRealtime()
        val token = bearerToken?.trim().orEmpty()
        try {
            // Real MCP JSON-RPC 2.0 tools/list probe
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 1)
                put("method", "tools/list")
                put("params", JSONObject())
            }.toString()

            val postBuilder = Request.Builder()
                .url(cleaned)
                .header("Accept", "application/json, text/event-stream")
                .post(payload.toRequestBody(jsonMediaType))
            if (token.isNotEmpty()) {
                postBuilder.header("Authorization", "Bearer $token")
            }
            val postReq = postBuilder.build()

            httpClient.newCall(postReq).execute().use { resp ->
                val latency = SystemClock.elapsedRealtime() - start
                val code = resp.code
                val body = resp.body?.string().orEmpty().take(4000)

                val tools = extractToolNames(body)
                if (resp.isSuccessful && tools.isNotEmpty()) {
                    return@withContext McpProbeResult(
                        reachable = true,
                        statusCode = code,
                        latencyMs = latency,
                        message = "MCP verified: discovered ${tools.size} tool(s) in ${latency}ms.",
                        discoveredTools = tools
                    )
                }

                // Clear, honest diagnostic when server responds with auth or non-MCP HTTP
                if (code == 404 || code == 405) {
                    return@withContext fallbackGetProbe(cleaned, start, token)
                }
                val detailMessage = when (code) {
                    401, 403 -> "Reachable (HTTP $code): endpoint requires authorization/Bearer token (${latency}ms)."
                    in 200..299 -> "HTTP $code reachable (${latency}ms). No MCP JSON-RPC tools returned."
                    else -> "HTTP $code returned (${latency}ms). Check URL or auth configuration."
                }
                return@withContext McpProbeResult(
                    reachable = code in 200..299 || code == 401 || code == 403,
                    statusCode = code,
                    latencyMs = latency,
                    message = detailMessage
                )
            }
        } catch (e: Exception) {
            val latency = SystemClock.elapsedRealtime() - start
            McpProbeResult(
                reachable = false,
                statusCode = 0,
                latencyMs = latency,
                message = "Connection failed (${latency}ms): ${e.localizedMessage ?: "Network error"}"
            )
        }
    }

    private fun fallbackGetProbe(url: String, startMs: Long, token: String): McpProbeResult {
        return try {
            val reqBuilder = Request.Builder().url(url).get()
            if (token.isNotEmpty()) {
                reqBuilder.header("Authorization", "Bearer $token")
            }
            val req = reqBuilder.build()
            httpClient.newCall(req).execute().use { resp ->
                val latency = SystemClock.elapsedRealtime() - startMs
                val code = resp.code
                val message = when (code) {
                    in 200..299 -> "GET HTTP $code reachable (${latency}ms), not a POST JSON-RPC MCP endpoint."
                    401, 403 -> "GET HTTP $code: host reachable, authorization/API key required (${latency}ms)."
                    else -> "GET HTTP $code (${latency}ms). Verify MCP server URL."
                }
                McpProbeResult(
                    reachable = code in 200..299 || code == 401 || code == 403,
                    statusCode = code,
                    latencyMs = latency,
                    message = message
                )
            }
        } catch (e: Exception) {
            val latency = SystemClock.elapsedRealtime() - startMs
            McpProbeResult(
                reachable = false,
                statusCode = 0,
                latencyMs = latency,
                message = "GET probe failed (${latency}ms): ${e.localizedMessage ?: "Unreachable"}"
            )
        }
    }

    private fun extractToolNames(rawBody: String): List<String> {
        return try {
            val obj = JSONObject(rawBody)
            val result = obj.optJSONObject("result") ?: return emptyList()
            val arr = result.optJSONArray("tools") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length().coerceAtMost(20)) {
                    val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                    if (name.isNotBlank()) add(name)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
