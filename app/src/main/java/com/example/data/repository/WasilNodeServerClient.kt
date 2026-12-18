package com.example.data.repository

import com.example.data.model.AuditLogEntry
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.BroadcastPriority
import com.example.data.model.CallDirection
import com.example.data.model.CallRecord
import com.example.data.model.CallType
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatType
import com.example.data.model.MessageType
import com.example.data.model.ModerationReport
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.ReportStatus
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.concurrent.TimeUnit

data class ServerAuthSession(
    val baseUrl: String,
    val token: String,
    val userId: String,
    val displayName: String,
    val email: String,
    val isAdmin: Boolean
)

data class ServerHealthInfo(
    val serverName: String,
    val needsAdminSetup: Boolean,
    val usersCount: Int,
    val chatsCount: Int
)

data class ServerBootstrapData(
    val users: List<PublicUser>,
    val chats: List<Chat>,
    val messagesByChat: Map<String, List<ChatMessage>>,
    val statuses: List<StatusStory>,
    val broadcasts: List<BroadcastAnnouncement>,
    val calls: List<CallRecord>,
    val reports: List<ModerationReport>,
    val config: ServerNodeConfig,
    val auditLogs: List<AuditLogEntry>
)

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

object WasilNodeServerClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return null
        return trimmed
    }

    private fun ts(ms: Long): Timestamp = Timestamp(Date(if (ms > 0L) ms else System.currentTimeMillis()))

    suspend fun checkHealth(rawBaseUrl: String): Result<ServerHealthInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(rawBaseUrl)
                ?: throw IllegalArgumentException("أدخل رابط خادم يبدأ بـ http:// أو https://")
            val req = Request.Builder().url("$base/api/health").get().build()
            client.newCall(req).execute().use { res ->
                val bodyStr = res.body?.string().orEmpty()
                val json = JSONObject(bodyStr.ifBlank { "{}" })
                if (!res.isSuccessful) {
                    throw IllegalStateException(json.optString("error", "تعذر الاتصال بالخادم"))
                }
                ServerHealthInfo(
                    serverName = json.optString("server", "WasilChat Node Server"),
                    needsAdminSetup = json.optBoolean("needsAdminSetup", false),
                    usersCount = json.optInt("usersCount", 0),
                    chatsCount = json.optInt("chatsCount", 0)
                )
            }
        }
    }

    suspend fun authenticate(
        rawBaseUrl: String,
        isRegister: Boolean,
        displayName: String,
        identifier: String,
        password: String
    ): Result<ServerAuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(rawBaseUrl)
                ?: throw IllegalArgumentException("أدخل رابط خادم يبدأ بـ http:// أو https://")
            val endpoint = if (isRegister) "/api/auth/register" else "/api/auth/login"
            val payload = JSONObject().apply {
                if (isRegister) put("displayName", displayName.trim())
                put("identifier", identifier.trim())
                put("password", password)
            }
            val json = executeJson(base + endpoint, "POST", payload, null)
            val token = json.getString("token")
            val user = json.getJSONObject("user")
            ServerAuthSession(
                baseUrl = base,
                token = token,
                userId = user.getString("userId"),
                displayName = user.optString("displayName", "مستخدم"),
                email = user.optString("email", identifier),
                isAdmin = user.optString("role", "USER") == "ADMIN"
            )
        }
    }

    suspend fun fetchBootstrap(session: ServerAuthSession): Result<ServerBootstrapData> = withContext(Dispatchers.IO) {
        runCatching {
            val json = executeJson("${session.baseUrl}/api/bootstrap", "GET", null, session.token)
            val users = parseUsers(json.optJSONArray("users"))
            val chats = parseChats(json.optJSONArray("chats"))
            val messagesObj = json.optJSONObject("messages") ?: JSONObject()
            val messagesByChat = buildMap<String, List<ChatMessage>> {
                val keys = messagesObj.keys()
                while (keys.hasNext()) {
                    val chatId = keys.next()
                    put(chatId, parseMessages(messagesObj.optJSONArray(chatId)))
                }
            }
            val statuses = parseStatuses(json.optJSONArray("statuses"))
            val broadcasts = parseBroadcasts(json.optJSONArray("broadcasts"))
            val calls = parseCalls(json.optJSONArray("calls"))
            val reports = parseReports(json.optJSONArray("reports"))
            val config = parseConfig(json.optJSONObject("config"), session.userId)
            val auditLogs = parseAuditLogs(json.optJSONArray("auditLogs"))

            ServerBootstrapData(
                users = users,
                chats = chats,
                messagesByChat = messagesByChat,
                statuses = statuses,
                broadcasts = broadcasts,
                calls = calls,
                reports = reports,
                config = config,
                auditLogs = auditLogs
            )
        }
    }

    suspend fun createChat(
        session: ServerAuthSession,
        title: String,
        chatType: ChatType,
        memberUids: List<String>,
        peerName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("title", title)
                put("chatType", chatType.name)
                put("peerName", peerName)
                put("memberUids", JSONArray(memberUids))
            }
            val json = executeJson("${session.baseUrl}/api/chats", "POST", payload, session.token)
            json.getJSONObject("chat").getString("id")
        }
    }

    suspend fun sendMessage(
        session: ServerAuthSession,
        chatId: String,
        text: String,
        messageType: MessageType,
        mediaPreview: String?,
        voiceDurationSec: Long,
        replyToText: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("text", text)
                put("messageType", messageType.name)
                if (!mediaPreview.isNullOrBlank()) put("mediaPreview", mediaPreview)
                put("voiceDurationSec", voiceDurationSec)
                if (!replyToText.isNullOrBlank()) put("replyToText", replyToText)
            }
            executeJson("${session.baseUrl}/api/chats/$chatId/messages", "POST", payload, session.token)
            Unit
        }
    }

    suspend fun toggleChatFlags(
        session: ServerAuthSession,
        chatId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                pinned?.let { put("pinned", it) }
                muted?.let { put("muted", it) }
            }
            executeJson("${session.baseUrl}/api/chats/$chatId/flags", "PATCH", payload, session.token)
            Unit
        }
    }

    suspend fun reactToMessage(
        session: ServerAuthSession,
        chatId: String,
        messageId: String,
        reaction: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().put("reaction", reaction)
            executeJson("${session.baseUrl}/api/chats/$chatId/messages/$messageId/react", "PATCH", payload, session.token)
            Unit
        }
    }

    suspend fun postStatus(session: ServerAuthSession, caption: String, bgColorHex: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("caption", caption).put("bgColorHex", bgColorHex)
                executeJson("${session.baseUrl}/api/statuses", "POST", payload, session.token)
                Unit
            }
        }

    suspend fun viewStatus(session: ServerAuthSession, statusId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeJson("${session.baseUrl}/api/statuses/$statusId/view", "POST", JSONObject(), session.token)
                Unit
            }
        }

    suspend fun logCall(
        session: ServerAuthSession,
        peerId: String,
        peerName: String,
        callType: CallType,
        direction: CallDirection,
        durationSeconds: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("peerId", peerId)
                put("peerName", peerName)
                put("callType", callType.name)
                put("direction", direction.name)
                put("durationSeconds", durationSeconds)
            }
            executeJson("${session.baseUrl}/api/calls", "POST", payload, session.token)
            Unit
        }
    }

    suspend fun publishBroadcast(
        session: ServerAuthSession,
        channelName: String,
        title: String,
        body: String,
        priority: BroadcastPriority
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("channelName", channelName)
                put("title", title)
                put("body", body)
                put("priority", priority.name)
            }
            executeJson("${session.baseUrl}/api/broadcasts", "POST", payload, session.token)
            Unit
        }
    }

    suspend fun createReport(
        session: ServerAuthSession,
        targetChatId: String,
        reason: String,
        severity: ReportSeverity
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("targetChatId", targetChatId)
                put("reason", reason)
                put("severity", severity.name)
            }
            executeJson("${session.baseUrl}/api/reports", "POST", payload, session.token)
            Unit
        }
    }

    suspend fun updateReportStatus(session: ServerAuthSession, reportId: String, status: ReportStatus): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("status", status.name)
                executeJson("${session.baseUrl}/api/reports/$reportId", "PATCH", payload, session.token)
                Unit
            }
        }

    suspend fun toggleUserFlags(
        session: ServerAuthSession,
        userId: String,
        verified: Boolean? = null,
        banned: Boolean? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                verified?.let { put("verified", it) }
                banned?.let { put("banned", it) }
            }
            executeJson("${session.baseUrl}/api/users/$userId/flags", "PATCH", payload, session.token)
            Unit
        }
    }

    suspend fun updateProfile(session: ServerAuthSession, displayName: String, about: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("displayName", displayName).put("about", about)
                executeJson("${session.baseUrl}/api/profile", "PATCH", payload, session.token)
                Unit
            }
        }

    suspend fun saveConfig(session: ServerAuthSession, config: ServerNodeConfig): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("nodeName", config.nodeName)
                    put("aiPersona", config.aiPersona)
                    put("smartRepliesEnabled", config.smartRepliesEnabled)
                    put("autoTranslateEnabled", config.autoTranslateEnabled)
                    put("targetLanguage", config.targetLanguage)
                    put("moderationKeywords", config.moderationKeywords)
                    put("maintenanceMode", config.maintenanceMode)
                    put("webhookEndpoint", config.webhookEndpoint)
                }
                executeJson("${session.baseUrl}/api/config", "PATCH", payload, session.token)
                Unit
            }
        }

    private fun executeJson(url: String, method: String, body: JSONObject?, token: String?): JSONObject {
        val builder = Request.Builder().url(url)
        if (!token.isNullOrBlank()) {
            builder.addHeader("Authorization", "Bearer $token")
        }
        val reqBody = body?.toString()?.toRequestBody(JSON_MEDIA_TYPE)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(reqBody ?: "{}".toRequestBody(JSON_MEDIA_TYPE))
            "PATCH" -> builder.patch(reqBody ?: "{}".toRequestBody(JSON_MEDIA_TYPE))
            "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(JSON_MEDIA_TYPE))
            "DELETE" -> builder.delete(reqBody)
        }
        client.newCall(builder.build()).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            val json = runCatching { JSONObject(raw.ifBlank { "{}" }) }.getOrDefault(JSONObject())
            if (!res.isSuccessful) {
                throw IllegalStateException(json.optString("error", "خطأ من الخادم (${res.code})"))
            }
            return json
        }
    }

    private fun parseUsers(arr: JSONArray?): List<PublicUser> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PublicUser(
                id = o.optString("userId"),
                userId = o.optString("userId"),
                displayName = o.optString("displayName", "مستخدم"),
                about = o.optString("about", ""),
                online = o.optBoolean("online", false),
                verified = o.optBoolean("verified", false),
                banned = o.optBoolean("banned", false),
                lastSeen = ts(o.optLong("lastSeenMs")),
                createdAt = ts(o.optLong("createdAtMs")),
                updatedAt = ts(o.optLong("updatedAtMs"))
            )
        }
    }

    private fun parseChats(arr: JSONArray?): List<Chat> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val membersArr = o.optJSONArray("memberUids") ?: JSONArray()
            Chat(
                id = o.optString("id"),
                title = o.optString("title", "محادثة"),
                chatType = o.optString("chatType", ChatType.DIRECT.name),
                memberUids = List(membersArr.length()) { idx -> membersArr.optString(idx) },
                peerName = o.optString("peerName", ""),
                createdBy = o.optString("createdBy", ""),
                lastMessageText = o.optString("lastMessageText", ""),
                lastMessageSenderId = o.optString("lastMessageSenderId", ""),
                pinned = o.optBoolean("pinned", false),
                muted = o.optBoolean("muted", false),
                unreadCount = o.optLong("unreadCount", 0L),
                createdAt = ts(o.optLong("createdAtMs")),
                updatedAt = ts(o.optLong("updatedAtMs"))
            )
        }
    }

    private fun parseMessages(arr: JSONArray?): List<ChatMessage> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ChatMessage(
                id = o.optString("id"),
                chatId = o.optString("chatId"),
                authorUid = o.optString("authorUid"),
                senderName = o.optString("senderName", "مستخدم"),
                senderRole = o.optString("senderRole", "USER"),
                text = o.optString("text", ""),
                messageType = o.optString("messageType", MessageType.TEXT.name),
                mediaPreview = if (o.isNull("mediaPreview")) null else o.optString("mediaPreview"),
                voiceDurationSec = o.optLong("voiceDurationSec", 0L),
                replyToText = if (o.isNull("replyToText")) null else o.optString("replyToText"),
                reaction = if (o.isNull("reaction")) null else o.optString("reaction"),
                status = o.optString("status", "DELIVERED"),
                createdAt = ts(o.optLong("createdAtMs")),
                updatedAt = ts(o.optLong("updatedAtMs"))
            )
        }
    }

    private fun parseStatuses(arr: JSONArray?): List<StatusStory> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            StatusStory(
                id = o.optString("id"),
                userId = o.optString("userId"),
                authorName = o.optString("authorName", "مستخدم"),
                caption = o.optString("caption", ""),
                bgColorHex = o.optString("bgColorHex", "#0B3E2F"),
                active = o.optBoolean("active", true),
                viewCount = o.optLong("viewCount", 0L),
                createdAt = ts(o.optLong("createdAtMs")),
                updatedAt = ts(o.optLong("updatedAtMs"))
            )
        }
    }

    private fun parseBroadcasts(arr: JSONArray?): List<BroadcastAnnouncement> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            BroadcastAnnouncement(
                id = o.optString("id"),
                authorUid = o.optString("authorUid"),
                channelName = o.optString("channelName", "قناة Wasil"),
                title = o.optString("title", ""),
                body = o.optString("body", ""),
                priority = o.optString("priority", BroadcastPriority.INFO.name),
                published = o.optBoolean("published", true),
                createdAt = ts(o.optLong("createdAtMs")),
                updatedAt = ts(o.optLong("updatedAtMs"))
            )
        }
    }

    private fun parseCalls(arr: JSONArray?): List<CallRecord> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CallRecord(
                id = o.optString("id"),
                userId = o.optString("userId"),
                peerId = o.optString("peerId"),
                peerName = o.optString("peerName", "جهة اتصال"),
                callType = o.optString("callType", CallType.VOICE.name),
                direction = o.optString("direction", CallDirection.OUTGOING.name),
                durationSeconds = o.optLong("durationSeconds", 0L),
                createdAt = ts(o.optLong("createdAtMs"))
            )
        }
    }

    private fun parseReports(arr: JSONArray?): List<ModerationReport> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ModerationReport(
                id = o.optString("id"),
                reporterUid = o.optString("reporterUid"),
                targetChatId = o.optString("targetChatId"),
                reason = o.optString("reason", ""),
                severity = o.optString("severity", ReportSeverity.MEDIUM.name),
                status = o.optString("status", ReportStatus.OPEN.name),
                createdAt = ts(o.optLong("createdAtMs")),
                updatedAt = ts(o.optLong("updatedAtMs"))
            )
        }
    }

    private fun parseConfig(o: JSONObject?, userId: String): ServerNodeConfig {
        if (o == null) return ServerNodeConfig(userId = userId)
        return ServerNodeConfig(
            id = "primary",
            userId = userId,
            nodeName = o.optString("nodeName", "WasilChat Node-JSON Server"),
            aiPersona = o.optString("aiPersona", "أنت المساعد الذكي لمنصة WasilChat."),
            smartRepliesEnabled = o.optBoolean("smartRepliesEnabled", true),
            autoTranslateEnabled = o.optBoolean("autoTranslateEnabled", false),
            targetLanguage = o.optString("targetLanguage", "Arabic"),
            moderationKeywords = o.optString("moderationKeywords", "spam,scam,phishing"),
            maintenanceMode = o.optBoolean("maintenanceMode", false),
            webhookEndpoint = o.optString("webhookEndpoint", ""),
            updatedAt = ts(o.optLong("updatedAtMs"))
        )
    }

    private fun parseAuditLogs(arr: JSONArray?): List<AuditLogEntry> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            AuditLogEntry(
                id = o.optString("id", "aud_$i"),
                title = o.optString("title", "عملية"),
                detail = o.optString("detail", ""),
                timeLabel = o.optString("timeLabel", "")
            )
        }
    }
}
