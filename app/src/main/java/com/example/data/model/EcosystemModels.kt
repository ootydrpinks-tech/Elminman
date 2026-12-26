package com.example.data.model

import android.content.Context
import com.example.core.SecureVaultCrypto
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID

// ---------------- API & Platform Vault ----------------

data class PlatformCredentialEntry(
    val id: String = UUID.randomUUID().toString().take(8),
    val platformName: String,
    val category: String,
    val accountName: String = "",
    val baseUrl: String = "",
    val modelName: String = "",
    val encryptedApiKey: String = "",
    val encryptedNoteOrLabel: String = "",
    val isBuiltIn: Boolean = false
) {
    val hasKey: Boolean get() = encryptedApiKey.isNotBlank()
    fun decryptedKey(): String = SecureVaultCrypto.decrypt(encryptedApiKey)
    fun decryptedLabel(): String = SecureVaultCrypto.decrypt(encryptedNoteOrLabel)
    fun maskedKey(): String {
        val raw = decryptedKey()
        if (raw.isBlank()) return "Not entered"
        return if (raw.length <= 6) "••••••" else "${raw.take(3)}••••${raw.takeLast(3)}"
    }
}

object DefaultPlatformCatalog {
    val starters: List<PlatformCredentialEntry> = listOf(
        PlatformCredentialEntry(
            id = "plat_gemini",
            platformName = "Google Gemini (Built-in)",
            category = "Google AI",
            accountName = "Firebase AI Logic + App Check",
            modelName = "gemini-4-hydrogen",
            isBuiltIn = true
        ),
        PlatformCredentialEntry(
            id = "plat_gmaps",
            platformName = "Google Maps",
            category = "Google",
            baseUrl = "https://maps.googleapis.com",
            modelName = "Maps API / Zero-Key Intents"
        ),
        PlatformCredentialEntry(
            id = "plat_youtube",
            platformName = "YouTube Data API",
            category = "Google",
            baseUrl = "https://www.googleapis.com/youtube/v3"
        ),
        PlatformCredentialEntry(
            id = "plat_gmail",
            platformName = "Gmail API",
            category = "Google",
            baseUrl = "https://gmail.googleapis.com"
        ),
        PlatformCredentialEntry(
            id = "plat_gdrive",
            platformName = "Google Drive / Docs / Calendar",
            category = "Google",
            baseUrl = "https://www.googleapis.com"
        ),
        PlatformCredentialEntry(
            id = "plat_openai",
            platformName = "OpenAI",
            category = "AI Models",
            baseUrl = "https://api.openai.com/v1",
            modelName = "gpt-4o-mini"
        ),
        PlatformCredentialEntry(
            id = "plat_claude",
            platformName = "Anthropic Claude",
            category = "AI Models",
            baseUrl = "https://api.anthropic.com/v1",
            modelName = "claude-3-5-sonnet-latest"
        ),
        PlatformCredentialEntry(
            id = "plat_deepseek",
            platformName = "DeepSeek",
            category = "AI Models",
            baseUrl = "https://api.deepseek.com/v1",
            modelName = "deepseek-chat"
        ),
        PlatformCredentialEntry(
            id = "plat_github",
            platformName = "GitHub",
            category = "Developer",
            baseUrl = "https://api.github.com"
        ),
        PlatformCredentialEntry(
            id = "plat_huggingface",
            platformName = "Hugging Face",
            category = "AI Models",
            baseUrl = "https://api-inference.huggingface.co"
        ),
        PlatformCredentialEntry(
            id = "plat_calling",
            platformName = "Twilio / Calling Bridge",
            category = "Calling",
            baseUrl = "https://api.twilio.com"
        )
    )
}

// ---------------- ELMINMAN YouTube Studio ----------------

enum class MediaPostType(val label: String) {
    VIDEO("Video"),
    PHOTO("Photo"),
    AD("Ad")
}

data class ElminmanMediaPost(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: MediaPostType,
    val title: String,
    val description: String,
    val tags: String = "",
    val mediaUri: String = "",
    val ctaUrl: String = "",
    val likes: Int = 0,
    val views: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis()
)

// ---------------- ELMINMAN Gmail Hub ----------------

enum class MailFolder(val label: String) {
    INBOX("Inbox"),
    SENT("Sent"),
    DRAFTS("Drafts")
}

data class ElminmanMailMessage(
    val id: String = UUID.randomUUID().toString().take(8),
    val folder: MailFolder,
    val from: String,
    val to: String,
    val subject: String,
    val body: String,
    val attachmentName: String = "",
    val attachmentUri: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

// ---------------- Calls & Messaging (5 or 7 digit numbers) ----------------

enum class AttachmentKind(val label: String) {
    NONE("Text"),
    PHOTO("Photo"),
    VIDEO("Video"),
    DOCUMENT("Document"),
    FILE("File")
}

data class ElminmanChatMsg(
    val id: String = UUID.randomUUID().toString().take(8),
    val peerNumber: String,
    val senderLabel: String,
    val isOutgoing: Boolean,
    val text: String,
    val attachmentKind: AttachmentKind = AttachmentKind.NONE,
    val attachmentName: String = "",
    val attachmentUri: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class ElminmanCallRecord(
    val id: String = UUID.randomUUID().toString().take(8),
    val targetNumber: String,
    val targetLabel: String,
    val callUrl: String,
    val isAiCall: Boolean = false,
    val durationSec: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

// ---------------- Saved Maps Places ----------------

data class SavedMapPlace(
    val id: String = UUID.randomUUID().toString().take(8),
    val label: String,
    val query: String
)

// ---------------- Quiz Creator ----------------

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class SavedQuiz(
    val id: String = UUID.randomUUID().toString().take(8),
    val topic: String,
    val difficulty: String,
    val questions: List<QuizQuestion>,
    val createdAtMs: Long = System.currentTimeMillis()
)

// ---------------- Unified Local Persistence Store ----------------

class EcosystemLocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("elminman_ecosystem_store", Context.MODE_PRIVATE)
    private val rng = SecureRandom()

    fun getOrCreateUserNumber(digits: Int = 7): String {
        val existing = prefs.getString("user_number", null)
        if (!existing.isNullOrBlank() && (existing.length == 5 || existing.length == 7)) return existing
        return regenerateUserNumber(digits)
    }

    fun regenerateUserNumber(digits: Int): String {
        val len = if (digits == 5) 5 else 7
        val num = buildString {
            repeat(len) { idx ->
                append(if (idx == 0) 1 + rng.nextInt(9) else rng.nextInt(10))
            }
        }
        prefs.edit().putString("user_number", num).apply()
        return num
    }

    fun getSelectedModelId(): String = prefs.getString("selected_model_id", "plat_gemini") ?: "plat_gemini"
    fun setSelectedModelId(id: String) {
        prefs.edit().putString("selected_model_id", id).apply()
    }

    // --- API Vault (keys AES-256-GCM encrypted via Android Keystore) ---
    fun loadCredentials(): List<PlatformCredentialEntry> {
        val raw = prefs.getString("credentials_json", null) ?: return DefaultPlatformCatalog.starters
        return try {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PlatformCredentialEntry(
                            id = o.optString("id"),
                            platformName = o.optString("platformName"),
                            category = o.optString("category", "Custom"),
                            accountName = o.optString("accountName"),
                            baseUrl = o.optString("baseUrl"),
                            modelName = o.optString("modelName"),
                            encryptedApiKey = o.optString("encryptedApiKey"),
                            encryptedNoteOrLabel = o.optString("encryptedNoteOrLabel"),
                            isBuiltIn = o.optBoolean("isBuiltIn", false)
                        )
                    )
                }
            }
            if (list.isEmpty()) DefaultPlatformCatalog.starters else list
        } catch (_: Exception) {
            DefaultPlatformCatalog.starters
        }
    }

    fun saveCredentials(list: List<PlatformCredentialEntry>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("platformName", c.platformName)
                    .put("category", c.category)
                    .put("accountName", c.accountName)
                    .put("baseUrl", c.baseUrl)
                    .put("modelName", c.modelName)
                    .put("encryptedApiKey", c.encryptedApiKey)
                    .put("encryptedNoteOrLabel", c.encryptedNoteOrLabel)
                    .put("isBuiltIn", c.isBuiltIn)
            )
        }
        prefs.edit().putString("credentials_json", arr.toString()).apply()
    }

    // --- YouTube Studio Posts ---
    fun loadMediaPosts(): List<ElminmanMediaPost> {
        val raw = prefs.getString("media_posts_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ElminmanMediaPost(
                            id = o.optString("id"),
                            type = runCatching { MediaPostType.valueOf(o.optString("type")) }.getOrDefault(MediaPostType.VIDEO),
                            title = o.optString("title"),
                            description = o.optString("description"),
                            tags = o.optString("tags"),
                            mediaUri = o.optString("mediaUri"),
                            ctaUrl = o.optString("ctaUrl"),
                            likes = o.optInt("likes", 0),
                            views = o.optInt("views", 1),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveMediaPosts(list: List<ElminmanMediaPost>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("type", p.type.name)
                    .put("title", p.title)
                    .put("description", p.description)
                    .put("tags", p.tags)
                    .put("mediaUri", p.mediaUri)
                    .put("ctaUrl", p.ctaUrl)
                    .put("likes", p.likes)
                    .put("views", p.views)
                    .put("createdAtMs", p.createdAtMs)
            )
        }
        prefs.edit().putString("media_posts_json", arr.toString()).apply()
    }

    // --- ELMINMAN Gmail ---
    fun loadMail(): List<ElminmanMailMessage> {
        val raw = prefs.getString("mail_json", null) ?: return listOf(
            ElminmanMailMessage(
                id = "mail_welcome",
                folder = MailFolder.INBOX,
                from = "system@elminman.local",
                to = "you@elminman.local",
                subject = "Welcome to ELMINMAN Mail",
                body = "Compose drafts with AI assistance, attach documents/photos/videos, or open directly in your real Gmail app with one tap."
            )
        )
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ElminmanMailMessage(
                            id = o.optString("id"),
                            folder = runCatching { MailFolder.valueOf(o.optString("folder")) }.getOrDefault(MailFolder.INBOX),
                            from = o.optString("from"),
                            to = o.optString("to"),
                            subject = o.optString("subject"),
                            body = o.optString("body"),
                            attachmentName = o.optString("attachmentName"),
                            attachmentUri = o.optString("attachmentUri"),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveMail(list: List<ElminmanMailMessage>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("folder", m.folder.name)
                    .put("from", m.from)
                    .put("to", m.to)
                    .put("subject", m.subject)
                    .put("body", m.body)
                    .put("attachmentName", m.attachmentName)
                    .put("attachmentUri", m.attachmentUri)
                    .put("timestampMs", m.timestampMs)
            )
        }
        prefs.edit().putString("mail_json", arr.toString()).apply()
    }

    // --- Calls & Messaging ---
    fun loadMessages(): List<ElminmanChatMsg> {
        val raw = prefs.getString("comm_msgs_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ElminmanChatMsg(
                            id = o.optString("id"),
                            peerNumber = o.optString("peerNumber"),
                            senderLabel = o.optString("senderLabel"),
                            isOutgoing = o.optBoolean("isOutgoing", true),
                            text = o.optString("text"),
                            attachmentKind = runCatching { AttachmentKind.valueOf(o.optString("attachmentKind")) }.getOrDefault(AttachmentKind.NONE),
                            attachmentName = o.optString("attachmentName"),
                            attachmentUri = o.optString("attachmentUri"),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveMessages(list: List<ElminmanChatMsg>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("peerNumber", m.peerNumber)
                    .put("senderLabel", m.senderLabel)
                    .put("isOutgoing", m.isOutgoing)
                    .put("text", m.text)
                    .put("attachmentKind", m.attachmentKind.name)
                    .put("attachmentName", m.attachmentName)
                    .put("attachmentUri", m.attachmentUri)
                    .put("timestampMs", m.timestampMs)
            )
        }
        prefs.edit().putString("comm_msgs_json", arr.toString()).apply()
    }

    fun loadCallHistory(): List<ElminmanCallRecord> {
        val raw = prefs.getString("call_history_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ElminmanCallRecord(
                            id = o.optString("id"),
                            targetNumber = o.optString("targetNumber"),
                            targetLabel = o.optString("targetLabel"),
                            callUrl = o.optString("callUrl"),
                            isAiCall = o.optBoolean("isAiCall", false),
                            durationSec = o.optInt("durationSec", 0),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveCallHistory(list: List<ElminmanCallRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("targetNumber", r.targetNumber)
                    .put("targetLabel", r.targetLabel)
                    .put("callUrl", r.callUrl)
                    .put("isAiCall", r.isAiCall)
                    .put("durationSec", r.durationSec)
                    .put("timestampMs", r.timestampMs)
            )
        }
        prefs.edit().putString("call_history_json", arr.toString()).apply()
    }

    // --- Saved Maps Places ---
    fun loadSavedPlaces(): List<SavedMapPlace> {
        val raw = prefs.getString("saved_places_json", null) ?: return listOf(
            SavedMapPlace("p_home", "Googleplex", "1600 Amphitheatre Parkway, Mountain View, CA"),
            SavedMapPlace("p_airport", "Nearest Airport", "airport near me")
        )
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(SavedMapPlace(o.optString("id"), o.optString("label"), o.optString("query")))
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveSavedPlaces(list: List<SavedMapPlace>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("label", p.label).put("query", p.query))
        }
        prefs.edit().putString("saved_places_json", arr.toString()).apply()
    }

    // --- Saved Quizzes ---
    fun loadQuizzes(): List<SavedQuiz> {
        val raw = prefs.getString("quizzes_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val qArr = o.optJSONArray("questions") ?: JSONArray()
                    val qs = buildList {
                        for (j in 0 until qArr.length()) {
                            val qo = qArr.optJSONObject(j) ?: continue
                            val optArr = qo.optJSONArray("options") ?: JSONArray()
                            val opts = buildList {
                                for (k in 0 until optArr.length()) add(optArr.optString(k))
                            }
                            add(
                                QuizQuestion(
                                    question = qo.optString("question"),
                                    options = opts,
                                    correctIndex = qo.optInt("correctIndex", 0),
                                    explanation = qo.optString("explanation")
                                )
                            )
                        }
                    }
                    add(
                        SavedQuiz(
                            id = o.optString("id"),
                            topic = o.optString("topic"),
                            difficulty = o.optString("difficulty", "Medium"),
                            questions = qs,
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveQuizzes(list: List<SavedQuiz>) {
        val arr = JSONArray()
        list.forEach { quiz ->
            val qArr = JSONArray()
            quiz.questions.forEach { q ->
                val optArr = JSONArray()
                q.options.forEach { optArr.put(it) }
                qArr.put(
                    JSONObject()
                        .put("question", q.question)
                        .put("options", optArr)
                        .put("correctIndex", q.correctIndex)
                        .put("explanation", q.explanation)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", quiz.id)
                    .put("topic", quiz.topic)
                    .put("difficulty", quiz.difficulty)
                    .put("questions", qArr)
                    .put("createdAtMs", quiz.createdAtMs)
            )
        }
        prefs.edit().putString("quizzes_json", arr.toString()).apply()
    }
}
