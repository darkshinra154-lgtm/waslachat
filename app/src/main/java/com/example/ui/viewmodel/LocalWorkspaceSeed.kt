package com.example.ui.viewmodel

import com.example.data.model.AuditLogEntry
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.BroadcastPriority
import com.example.data.model.CallDirection
import com.example.data.model.CallRecord
import com.example.data.model.CallType
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatType
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType
import com.example.data.model.ModerationReport
import com.example.data.model.PollCodec
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.ReportStatus
import com.example.data.model.SenderRole
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Provides clean initial seed data for the isolated Local Workspace mode ONLY
 * (never written to Firestore and never touches FirebaseAuth).
 */
object LocalWorkspaceSeed {
    private fun nowTime(): String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

    fun initialChats(localUid: String, displayName: String): Pair<List<Chat>, Map<String, List<ChatMessage>>> {
        val now = Timestamp.now()
        val aiChatId = "local_ai_chat"
        val teamChatId = "local_team_group"
        val directChatId = "local_direct_notes"

        val chats = listOf(
            Chat(
                id = aiChatId,
                title = "المساعد الذكي Wasil AI",
                chatType = ChatType.AI.name,
                memberUids = listOf(localUid),
                peerName = "Wasil AI • Gemini",
                createdBy = localUid,
                lastMessageText = "أهلاً $displayName! أنا جاهز للرد وتلخيص المحادثات.",
                lastMessageSenderId = "ai",
                pinned = true,
                muted = false,
                unreadCount = 1L,
                createdAt = now,
                updatedAt = now
            ),
            Chat(
                id = teamChatId,
                title = "فريق تطوير WasilChat",
                chatType = ChatType.GROUP.name,
                memberUids = listOf(localUid, "peer_sara", "peer_omar"),
                peerName = "مجموعة (3 أعضاء)",
                createdBy = localUid,
                lastMessageText = "تم إطلاق ميزة الاستطلاعات والرسائل المميزة بنجمة!",
                lastMessageSenderId = "peer_sara",
                pinned = false,
                muted = false,
                unreadCount = 2L,
                createdAt = now,
                updatedAt = now
            ),
            Chat(
                id = directChatId,
                title = "ملاحظاتي المحفوظة",
                chatType = ChatType.DIRECT.name,
                memberUids = listOf(localUid),
                peerName = displayName,
                createdBy = localUid,
                lastMessageText = "يمكنك استخدام هذه المساحة لحفظ رسائلك والملفات.",
                lastMessageSenderId = localUid,
                pinned = false,
                muted = false,
                unreadCount = 0L,
                createdAt = now,
                updatedAt = now
            )
        )

        val pollText = PollCodec.encode(
            "ما هي أهم ميزة نطورها في التحديث القادم؟",
            listOf("مكالمات جماعية مرئية", "البوتات والأتمتة الذكية", "تخصيص الثيمات والألوان")
        )

        val messages = mapOf(
            aiChatId to listOf(
                ChatMessage(
                    id = "m_ai_1",
                    chatId = aiChatId,
                    authorUid = "ai",
                    senderName = "Wasil AI",
                    senderRole = SenderRole.AI.name,
                    text = "مرحباً بك يا $displayName في الوضع المحلي الفوري! يمكنك تجربة كل ميزات المنصة الآن: الاستطلاعات، البحث داخل الدردشة، النجمة، الترجمة، التلخيص، ولوحة التحكم بالإحصائيات. ويمكنك ربط حساب Google للمزامنة السحابية في أي وقت.",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    memberUids = listOf(localUid),
                    createdAt = now,
                    updatedAt = now
                )
            ),
            teamChatId to listOf(
                ChatMessage(
                    id = "m_team_1",
                    chatId = teamChatId,
                    authorUid = "peer_sara",
                    senderName = "سارة (دعم)",
                    senderRole = SenderRole.USER.name,
                    text = "أهلاً بالجميع! أضفنا في التحديث الجديد الاستطلاعات التفاعلية، البحث داخل المحادثات، وميزة الرسائل ذاتية الاختفاء.",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    memberUids = listOf(localUid),
                    createdAt = now,
                    updatedAt = now
                ),
                ChatMessage(
                    id = "m_team_2",
                    chatId = teamChatId,
                    authorUid = "peer_omar",
                    senderName = "عمر (مهندس)",
                    senderRole = SenderRole.USER.name,
                    text = pollText,
                    messageType = MessageType.POLL.name,
                    status = MessageStatus.READ.name,
                    memberUids = listOf(localUid),
                    createdAt = now,
                    updatedAt = now
                )
            ),
            directChatId to listOf(
                ChatMessage(
                    id = "m_dir_1",
                    chatId = directChatId,
                    authorUid = localUid,
                    senderName = displayName,
                    senderRole = SenderRole.USER.name,
                    text = "مساحة ملاحظاتي الشخصية جاهزة — يمكنك إضافة تذكيراتك وروابطك هنا.",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    memberUids = listOf(localUid),
                    createdAt = now,
                    updatedAt = now
                )
            )
        )

        return chats to messages
    }

    fun initialStatuses(localUid: String, displayName: String): List<StatusStory> {
        val now = Timestamp.now()
        return listOf(
            StatusStory(
                id = "st_1",
                userId = "peer_sara",
                authorName = "فريق Wasil",
                caption = "الإصدار الجديد WasilChat Pro متاح الآن مع الاستطلاعات ولوحة التحكم البيانية!",
                bgColorHex = "#0B3E2F",
                active = true,
                viewCount = 42L,
                createdAt = now,
                updatedAt = now
            ),
            StatusStory(
                id = "st_2",
                userId = localUid,
                authorName = displayName,
                caption = "تجربة منصة WasilChat الذكية 🚀",
                bgColorHex = "#6D28D9",
                active = true,
                viewCount = 8L,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun initialBroadcasts(): List<BroadcastAnnouncement> {
        val now = Timestamp.now()
        return listOf(
            BroadcastAnnouncement(
                id = "bc_1",
                authorUid = "system",
                channelName = "قناة Wasil الرسمية",
                title = "مرحباً بك في التحديث الشامل",
                body = "تم تفعيل الاستطلاعات، البحث داخل الدردشات، الرسائل المميزة بنجمة، الرسائل المؤقتة، والإحصائيات البيانية في لوحة التحكم.",
                priority = BroadcastPriority.UPDATE.name,
                published = true,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun initialUsers(localUid: String, displayName: String, handle: String): List<PublicUser> {
        val now = Timestamp.now()
        return listOf(
            PublicUser(
                id = localUid,
                userId = localUid,
                displayName = displayName,
                about = "متاح • $handle",
                online = true,
                verified = true,
                banned = false,
                lastSeen = now,
                createdAt = now,
                updatedAt = now
            ),
            PublicUser(
                id = "peer_sara",
                userId = "peer_sara",
                displayName = "سارة (دعم فني)",
                about = "متصلة الآن للمساعدة",
                online = true,
                verified = true,
                banned = false,
                lastSeen = now,
                createdAt = now,
                updatedAt = now
            ),
            PublicUser(
                id = "peer_omar",
                userId = "peer_omar",
                displayName = "عمر (مهندس النظم)",
                about = "إدارة الخوادم والسحابة",
                online = false,
                verified = false,
                banned = false,
                lastSeen = now,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun initialCalls(localUid: String): List<CallRecord> {
        val now = Timestamp.now()
        return listOf(
            CallRecord(
                id = "call_1",
                userId = localUid,
                peerId = "peer_sara",
                peerName = "سارة (دعم فني)",
                callType = CallType.VIDEO.name,
                direction = CallDirection.INCOMING.name,
                durationSeconds = 185L,
                createdAt = now
            )
        )
    }

    fun initialReports(localUid: String): List<ModerationReport> {
        val now = Timestamp.now()
        return listOf(
            ModerationReport(
                id = "rep_local_1",
                reporterUid = localUid,
                targetChatId = "local_team_group",
                reason = "مراجعة دورية لقواعد الحماية التلقائية",
                severity = ReportSeverity.LOW.name,
                status = ReportStatus.OPEN.name,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun initialAuditLogs(): List<AuditLogEntry> = listOf(
        AuditLogEntry(
            id = UUID.randomUUID().toString(),
            title = "تشغيل الوضع المحلي الآمن",
            detail = "تم إنشاء بيئة محلية معزولة بدون اتصال بقاعدة البيانات السحابية.",
            timeLabel = nowTime()
        )
    )
}
