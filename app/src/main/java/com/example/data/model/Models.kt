package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

inline fun <reified T : Enum<T>> safeEnum(raw: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default

enum class ChatType { DIRECT, GROUP, AI }
enum class SenderRole { USER, AI, SYSTEM }
enum class MessageType { TEXT, IMAGE, VOICE, POLL, SYSTEM }
enum class MessageStatus { SENT, DELIVERED, READ }
enum class CallType { VOICE, VIDEO }
enum class CallDirection { OUTGOING, INCOMING, MISSED }
enum class BroadcastPriority { INFO, ALERT, UPDATE }
enum class ReportSeverity { LOW, MEDIUM, HIGH }
enum class ReportStatus { OPEN, RESOLVED, DISMISSED }

@Keep
@IgnoreExtraProperties
data class PublicUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val about: String = "",
    val photoUrl: String? = null,
    val online: Boolean = false,
    val verified: Boolean = false,
    val banned: Boolean = false,
    @ServerTimestamp val lastSeen: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneLabel: String? = null,
    val preferredLanguage: String = "ar",
    val aiAssistantEnabled: Boolean = true,
    val smartRepliesEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chat(
    @DocumentId val id: String = "",
    val title: String = "",
    val chatType: String = ChatType.DIRECT.name,
    val memberUids: List<String> = emptyList(),
    val peerName: String = "",
    val createdBy: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedChatType: ChatType get() = safeEnum(chatType, ChatType.DIRECT)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val authorUid: String = "",
    val senderName: String = "",
    val senderRole: String = SenderRole.USER.name,
    val text: String = "",
    val messageType: String = MessageType.TEXT.name,
    val mediaPreview: String? = null,
    val voiceDurationSec: Long = 0L,
    val replyToText: String? = null,
    val reaction: String? = null,
    val status: String = MessageStatus.SENT.name,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSenderRole: SenderRole get() = safeEnum(senderRole, SenderRole.USER)
    val parsedMessageType: MessageType get() = safeEnum(messageType, MessageType.TEXT)
    val parsedStatus: MessageStatus get() = safeEnum(status, MessageStatus.SENT)
}

@Keep
@IgnoreExtraProperties
data class StatusStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val bgColorHex: String = "#0B3E2F",
    val active: Boolean = true,
    val viewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val callType: String = CallType.VOICE.name,
    val direction: String = CallDirection.OUTGOING.name,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedCallType: CallType get() = safeEnum(callType, CallType.VOICE)
    val parsedDirection: CallDirection get() = safeEnum(direction, CallDirection.OUTGOING)
}

@Keep
@IgnoreExtraProperties
data class BroadcastAnnouncement(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val channelName: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = BroadcastPriority.INFO.name,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPriority: BroadcastPriority get() = safeEnum(priority, BroadcastPriority.INFO)
}

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetChatId: String = "",
    val reason: String = "",
    val severity: String = ReportSeverity.MEDIUM.name,
    val status: String = ReportStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSeverity: ReportSeverity get() = safeEnum(severity, ReportSeverity.MEDIUM)
    val parsedStatus: ReportStatus get() = safeEnum(status, ReportStatus.OPEN)
}

@Keep
@IgnoreExtraProperties
data class ServerNodeConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nodeName: String = "WasilCloud Primary",
    val aiPersona: String = "أنت المساعد الذكي لمنصة WasilChat. أجب بوضوح واختصار واحترافية باللغة العربية أو لغة المستخدم.",
    val smartRepliesEnabled: Boolean = true,
    val autoTranslateEnabled: Boolean = false,
    val targetLanguage: String = "Arabic",
    val moderationKeywords: String = "spam,scam,phishing",
    val maintenanceMode: Boolean = false,
    val webhookEndpoint: String = "https://wasilchat.cloud/api/v1/webhook",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PollState(
    val question: String,
    val options: List<String>,
    val votesByOption: Map<Int, Int> = emptyMap(),
    val userSelectedIndex: Int? = null
)

data class AuditLogEntry(
    val id: String,
    val title: String,
    val detail: String,
    val timeLabel: String
)

data class DisappearingDuration(val label: String, val hours: Int) {
    companion object {
        val OFF = DisappearingDuration("معطّل", 0)
        val H24 = DisappearingDuration("24 ساعة", 24)
        val D7 = DisappearingDuration("7 أيام", 168)
        val ALL = listOf(OFF, H24, D7)
    }
}

object PollCodec {
    private const val PREFIX = "[POLL]|"

    fun encode(question: String, options: List<String>): String {
        val cleanQ = question.replace("|", " ").trim()
        val cleanOpts = options.map { it.replace("|", " ").trim() }.filter { it.isNotBlank() }.take(5)
        return "$PREFIX$cleanQ|${cleanOpts.joinToString("|")}"
    }

    fun isPollText(text: String): Boolean = text.startsWith(PREFIX)

    fun decode(text: String): PollState? {
        if (!isPollText(text)) return null
        val parts = text.removePrefix(PREFIX).split("|").filter { it.isNotBlank() }
        if (parts.size < 3) return null
        return PollState(
            question = parts.first(),
            options = parts.drop(1)
        )
    }
}
