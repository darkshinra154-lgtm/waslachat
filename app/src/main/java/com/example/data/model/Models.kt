package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

inline fun <reified T : Enum<T>> safeEnum(raw: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default

enum class ChatType { DIRECT, GROUP, COMMUNITY, CHANNEL, NOTES }
enum class SenderRole { USER, SYSTEM }
enum class MessageType { TEXT, IMAGE, VOICE, POLL, LOCATION, CONTACT, SYSTEM }
enum class MessageStatus { SENT, DELIVERED, READ }
enum class CallType { VOICE, VIDEO }
enum class CallDirection { OUTGOING, INCOMING, MISSED }
enum class BroadcastPriority { INFO, ALERT, UPDATE }
enum class ReportSeverity { LOW, MEDIUM, HIGH }
enum class ReportStatus { OPEN, RESOLVED, DISMISSED }

enum class ChatWallpaperPreset(val label: String) {
    DOODLE("واتساب الأصلي"),
    EMERALD("زمردي هادئ"),
    OCEAN("أزرق محيطي"),
    OBSIDIAN("داكن فاخر"),
    CLASSIC_LIGHT("فاتح كلاسيكي")
}

enum class AppFontScale(val label: String, val multiplier: Float) {
    SMALL("صغير", 0.92f),
    MEDIUM("عادي", 1.0f),
    LARGE("كبير", 1.12f)
}

data class UserPrivacySettings(
    val lastSeenVisible: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val defaultDisappearingHours: Int = 0,
    val aboutText: String = "مرحباً، أنا أستخدم WasilChat!",
    val phoneLabel: String = "+20 100 000 0000"
)

data class PublicUser(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val about: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = "USER",
    val online: Boolean = false,
    val verified: Boolean = false,
    val banned: Boolean = false,
    val lastSeenMs: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

data class CommunityInfo(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val announcementChatId: String = "",
    val linkedGroupIds: List<String> = emptyList(),
    val memberCount: Int = 1,
    val createdBy: String = "",
    val createdAtMs: Long = 0L
)

data class Chat(
    val id: String = "",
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
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val parsedChatType: ChatType get() = safeEnum(chatType, ChatType.DIRECT)
}

data class ChatMessage(
    val id: String = "",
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
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val forwarded: Boolean = false,
    val pollVotes: Map<Int, Int> = emptyMap(),
    val myVote: Int? = null,
    val status: String = MessageStatus.SENT.name,
    val memberUids: List<String> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val parsedSenderRole: SenderRole get() = safeEnum(senderRole, SenderRole.USER)
    val parsedMessageType: MessageType get() = safeEnum(messageType, MessageType.TEXT)
    val parsedStatus: MessageStatus get() = safeEnum(status, MessageStatus.SENT)
}

data class StatusStory(
    val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val bgColorHex: String = "#0B3E2F",
    val active: Boolean = true,
    val viewCount: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

data class CallRecord(
    val id: String = "",
    val userId: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val callType: String = CallType.VOICE.name,
    val direction: String = CallDirection.OUTGOING.name,
    val durationSeconds: Long = 0L,
    val createdAtMs: Long = 0L
) {
    val parsedCallType: CallType get() = safeEnum(callType, CallType.VOICE)
    val parsedDirection: CallDirection get() = safeEnum(direction, CallDirection.OUTGOING)
}

data class BroadcastAnnouncement(
    val id: String = "",
    val authorUid: String = "",
    val channelName: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = BroadcastPriority.INFO.name,
    val published: Boolean = true,
    val followerCount: Int = 0,
    val isFollowing: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val parsedPriority: BroadcastPriority get() = safeEnum(priority, BroadcastPriority.INFO)
}

data class ModerationReport(
    val id: String = "",
    val reporterUid: String = "",
    val targetChatId: String = "",
    val reason: String = "",
    val severity: String = ReportSeverity.MEDIUM.name,
    val status: String = ReportStatus.OPEN.name,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val parsedSeverity: ReportSeverity get() = safeEnum(severity, ReportSeverity.MEDIUM)
    val parsedStatus: ReportStatus get() = safeEnum(status, ReportStatus.OPEN)
}

data class ServerNodeConfig(
    val id: String = "primary",
    val userId: String = "",
    val nodeName: String = "WasilChat Node-JSON Server",
    val aiPersona: String = "خادم تواصل مستقل يعمل بقاعدة بيانات JSON.",
    val smartRepliesEnabled: Boolean = true,
    val autoTranslateEnabled: Boolean = false,
    val targetLanguage: String = "Arabic",
    val moderationKeywords: String = "spam,scam,phishing",
    val maintenanceMode: Boolean = false,
    val webhookEndpoint: String = "http://localhost:3000/api/webhook",
    val updatedAtMs: Long = 0L
)

data class PollState(
    val question: String,
    val options: List<String>,
    val votesByOption: Map<Int, Int> = emptyMap(),
    val userSelectedIndex: Int? = null
)

data class LocationPayload(
    val title: String,
    val address: String,
    val coordinates: String
)

data class ContactPayload(
    val fullName: String,
    val phone: String,
    val note: String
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
        val D90 = DisappearingDuration("90 يوماً", 2160)
        val ALL = listOf(OFF, H24, D7, D90)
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

object LocationCodec {
    private const val PREFIX = "[LOC]|"

    fun encode(title: String, address: String, coordinates: String): String =
        "$PREFIX${title.replace("|", " ").trim()}|${address.replace("|", " ").trim()}|${coordinates.replace("|", " ").trim()}"

    fun decode(text: String): LocationPayload? {
        if (!text.startsWith(PREFIX)) return null
        val parts = text.removePrefix(PREFIX).split("|")
        if (parts.size < 3) return null
        return LocationPayload(parts[0], parts[1], parts[2])
    }
}

object ContactCodec {
    private const val PREFIX = "[CONTACT]|"

    fun encode(fullName: String, phone: String, note: String): String =
        "$PREFIX${fullName.replace("|", " ").trim()}|${phone.replace("|", " ").trim()}|${note.replace("|", " ").trim()}"

    fun decode(text: String): ContactPayload? {
        if (!text.startsWith(PREFIX)) return null
        val parts = text.removePrefix(PREFIX).split("|")
        if (parts.size < 2) return null
        return ContactPayload(parts[0], parts[1], parts.getOrElse(2) { "" })
    }
}

fun formatClockTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(epochMs))
}

fun formatChatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val diff = System.currentTimeMillis() - epochMs
    return when {
        diff < 60_000L -> "الآن"
        diff < 24 * 60 * 60_000L -> formatClockTime(epochMs)
        diff < 48 * 60 * 60_000L -> "أمس"
        else -> SimpleDateFormat("d/M", Locale.getDefault()).format(Date(epochMs))
    }
}
