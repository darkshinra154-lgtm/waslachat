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
import com.example.data.model.CommunityInfo
import com.example.data.model.ContactCodec
import com.example.data.model.LocationCodec
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType
import com.example.data.model.ModerationReport
import com.example.data.model.PollCodec
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.ReportStatus
import com.example.data.model.SenderRole
import com.example.data.model.StatusStory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Provides realistic initial WhatsApp seed data for the isolated Local Workspace mode
 * so users can experience every screen and feature immediately before connecting Node.js.
 */
object LocalWorkspaceSeed {
    private fun nowTime(): String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

    fun initialCommunities(): List<CommunityInfo> {
        val now = System.currentTimeMillis()
        return listOf(
            CommunityInfo(
                id = "local_comm_wasil",
                name = "مجتمع مطوري WasilChat",
                description = "المجتمع الرئيسي لمناقشة التحديثات، تصميم الواجهات، وإدارة خادم Node.js.",
                announcementChatId = "local_comm_announce",
                linkedGroupIds = listOf("local_team_group", "local_friends_group"),
                memberCount = 128,
                createdBy = "peer_sara",
                createdAtMs = now - 86_400_000L * 4
            ),
            CommunityInfo(
                id = "local_comm_design",
                name = "نادي التصميم وتجربة المستخدم",
                description = "مشاركة أفكار التصميم والخطوط العربية والخلفيات.",
                announcementChatId = "local_comm_announce",
                linkedGroupIds = listOf("local_friends_group"),
                memberCount = 64,
                createdBy = "peer_omar",
                createdAtMs = now - 86_400_000L * 2
            )
        )
    }

    fun initialChats(localUid: String, displayName: String): Pair<List<Chat>, Map<String, List<ChatMessage>>> {
        val now = System.currentTimeMillis()
        val notesId = "local_direct_notes"
        val saraId = "local_direct_sara"
        val omarId = "local_direct_omar"
        val teamId = "local_team_group"
        val friendsId = "local_friends_group"
        val commAnnounceId = "local_comm_announce"

        val chats = listOf(
            Chat(
                id = notesId,
                title = "الرسائل المحفوظة (أنت)",
                chatType = ChatType.NOTES.name,
                memberUids = listOf(localUid),
                peerName = displayName,
                createdBy = localUid,
                lastMessageText = "احتفظ بملاحظاتك وروابطك والصور هنا.",
                lastMessageSenderId = localUid,
                pinned = true,
                muted = false,
                unreadCount = 0L,
                createdAtMs = now - 7_200_000L,
                updatedAtMs = now - 60_000L
            ),
            Chat(
                id = saraId,
                title = "سارة أحمد",
                chatType = ChatType.DIRECT.name,
                memberUids = listOf(localUid, "peer_sara"),
                peerName = "متصلة الآن",
                createdBy = "peer_sara",
                lastMessageText = "أرسلت لك موقع الاجتماع الجديد على الخريطة!",
                lastMessageSenderId = "peer_sara",
                pinned = true,
                muted = false,
                unreadCount = 2L,
                createdAtMs = now - 36_000_000L,
                updatedAtMs = now - 180_000L
            ),
            Chat(
                id = teamId,
                title = "فريق تطوير WasilChat",
                chatType = ChatType.GROUP.name,
                memberUids = listOf(localUid, "peer_sara", "peer_omar", "peer_youssef"),
                peerName = "4 أعضاء",
                createdBy = localUid,
                lastMessageText = "عمر: ما هي أهم ميزة في التحديث القادم؟",
                lastMessageSenderId = "peer_omar",
                pinned = false,
                muted = false,
                unreadCount = 3L,
                createdAtMs = now - 86_400_000L,
                updatedAtMs = now - 900_000L
            ),
            Chat(
                id = commAnnounceId,
                title = "إعلانات مجتمع WasilChat",
                chatType = ChatType.COMMUNITY.name,
                memberUids = listOf(localUid, "peer_sara", "peer_omar"),
                peerName = "قناة إعلانات المجتمع",
                createdBy = "peer_sara",
                lastMessageText = "تم فصل الخادم بالكامل ليعتمد على Node.js + JSON!",
                lastMessageSenderId = "peer_sara",
                pinned = false,
                muted = false,
                unreadCount = 1L,
                createdAtMs = now - 86_400_000L * 2,
                updatedAtMs = now - 3_600_000L
            ),
            Chat(
                id = omarId,
                title = "عمر خالد",
                chatType = ChatType.DIRECT.name,
                memberUids = listOf(localUid, "peer_omar"),
                peerName = "آخر ظهور اليوم",
                createdBy = localUid,
                lastMessageText = "تمام، سأشغل خادم Node.js الآن ونجرب المزامنة.",
                lastMessageSenderId = localUid,
                pinned = false,
                muted = false,
                unreadCount = 0L,
                createdAtMs = now - 86_400_000L,
                updatedAtMs = now - 7_200_000L
            ),
            Chat(
                id = friendsId,
                title = "مجموعة الأصدقاء",
                chatType = ChatType.GROUP.name,
                memberUids = listOf(localUid, "peer_youssef", "peer_mona"),
                peerName = "3 أعضاء",
                createdBy = "peer_youssef",
                lastMessageText = "منى: هل نجتمع الليلة؟",
                lastMessageSenderId = "peer_mona",
                pinned = false,
                muted = true,
                unreadCount = 0L,
                createdAtMs = now - 86_400_000L * 3,
                updatedAtMs = now - 86_400_000L
            )
        )

        val pollText = PollCodec.encode(
            "ما هي أهم ميزة نطورها في التحديث القادم؟",
            listOf("مكالمات جماعية مرئية", "ربط خادم Node.js بالسحابة", "تخصيص الثيمات والخلفيات")
        )
        val locText = LocationCodec.encode(
            "مقر الاجتماع الرئيسي",
            "القاهرة • التجمع الخامس، شارع التسعين",
            "30.0259, 31.4748"
        )
        val contactText = ContactCodec.encode(
            "دعم WasilChat التقني",
            "+20 100 555 0199",
            "متاح طوال الأسبوع لمساعدتك"
        )

        val messages = mapOf(
            notesId to listOf(
                ChatMessage(
                    id = "m_note_1",
                    chatId = notesId,
                    authorUid = localUid,
                    senderName = displayName,
                    senderRole = SenderRole.USER.name,
                    text = "قائمة مهام الأسبوع:\n• تشغيل خادم Node.js على الكمبيوتر أو Termux\n• مراجعة لوحة تحكم الويب\n• إضافة تسجيل جوجل مستقبلاً عند الحاجة",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 120_000L,
                    updatedAtMs = now - 120_000L
                )
            ),
            saraId to listOf(
                ChatMessage(
                    id = "m_sara_1",
                    chatId = saraId,
                    authorUid = "peer_sara",
                    senderName = "سارة أحمد",
                    text = "أهلاً $displayName! الواجهة الجديدة تشبه واتساب الرسمي فعلاً وتعمل بسلاسة ممتازة.",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 600_000L,
                    updatedAtMs = now - 600_000L
                ),
                ChatMessage(
                    id = "m_sara_2",
                    chatId = saraId,
                    authorUid = localUid,
                    senderName = displayName,
                    text = "فعلاً! وتم إلغاء فايرباس بالكامل وأصبحت قاعدة البيانات في خادم Node.js.",
                    messageType = MessageType.TEXT.name,
                    reaction = "🔥",
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 480_000L,
                    updatedAtMs = now - 480_000L
                ),
                ChatMessage(
                    id = "m_sara_3",
                    chatId = saraId,
                    authorUid = "peer_sara",
                    senderName = "سارة أحمد",
                    text = locText,
                    messageType = MessageType.LOCATION.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 180_000L,
                    updatedAtMs = now - 180_000L
                )
            ),
            teamId to listOf(
                ChatMessage(
                    id = "m_team_1",
                    chatId = teamId,
                    authorUid = "peer_sara",
                    senderName = "سارة أحمد",
                    text = "أهلاً بالجميع! تم تفعيل تعديل وحذف الرسائل، إعادة التوجيه، الاستطلاعات، وإرسال الموقع وجهات الاتصال.",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 2_400_000L,
                    updatedAtMs = now - 2_400_000L
                ),
                ChatMessage(
                    id = "m_team_2",
                    chatId = teamId,
                    authorUid = "peer_youssef",
                    senderName = "يوسف علي",
                    text = contactText,
                    messageType = MessageType.CONTACT.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 1_500_000L,
                    updatedAtMs = now - 1_500_000L
                ),
                ChatMessage(
                    id = "m_team_3",
                    chatId = teamId,
                    authorUid = "peer_omar",
                    senderName = "عمر خالد",
                    text = pollText,
                    messageType = MessageType.POLL.name,
                    pollVotes = mapOf(0 to 2, 1 to 5, 2 to 1),
                    myVote = 1,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 900_000L,
                    updatedAtMs = now - 900_000L
                )
            ),
            commAnnounceId to listOf(
                ChatMessage(
                    id = "m_comm_1",
                    chatId = commAnnounceId,
                    authorUid = "peer_sara",
                    senderName = "إدارة المجتمع",
                    senderRole = SenderRole.SYSTEM.name,
                    text = "📢 إعلان مهم: أصبح تطبيق WasilChat مستقلاً تماماً عن فايرباس ويعمل مع خادم Node.js الخاص بك مع لوحة تحكم ويب كاملة.",
                    messageType = MessageType.TEXT.name,
                    reaction = "❤️",
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 3_600_000L,
                    updatedAtMs = now - 3_600_000L
                )
            ),
            omarId to listOf(
                ChatMessage(
                    id = "m_omar_1",
                    chatId = omarId,
                    authorUid = "peer_omar",
                    senderName = "عمر خالد",
                    text = "هل يمكنك إرسال رابط خادم Node.js بعد رفعه؟",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 7_500_000L,
                    updatedAtMs = now - 7_500_000L
                ),
                ChatMessage(
                    id = "m_omar_2",
                    chatId = omarId,
                    authorUid = localUid,
                    senderName = displayName,
                    text = "تمام، سأشغل خادم Node.js الآن ونجرب المزامنة.",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.DELIVERED.name,
                    createdAtMs = now - 7_200_000L,
                    updatedAtMs = now - 7_200_000L
                )
            ),
            friendsId to listOf(
                ChatMessage(
                    id = "m_fr_1",
                    chatId = friendsId,
                    authorUid = "peer_mona",
                    senderName = "منى حسن",
                    text = "هل نجتمع الليلة؟",
                    messageType = MessageType.TEXT.name,
                    status = MessageStatus.READ.name,
                    createdAtMs = now - 86_400_000L,
                    updatedAtMs = now - 86_400_000L
                )
            )
        )

        return chats to messages
    }

    fun initialStatuses(localUid: String, displayName: String): List<StatusStory> {
        val now = System.currentTimeMillis()
        return listOf(
            StatusStory(
                id = "st_1",
                userId = "peer_sara",
                authorName = "سارة أحمد",
                caption = "الإصدار الجديد من WasilChat جاهز مع خادم Node.js ولوحة تحكم ويب! 🚀",
                bgColorHex = "#0B3E2F",
                active = true,
                viewCount = 42L,
                createdAtMs = now - 900_000L,
                updatedAtMs = now - 900_000L
            ),
            StatusStory(
                id = "st_2",
                userId = "peer_omar",
                authorName = "عمر خالد",
                caption = "صباح الخير جميعاً ☀️ يوم سعيد وإنتاجية عالية.",
                bgColorHex = "#1E3A8A",
                active = true,
                viewCount = 19L,
                createdAtMs = now - 3_600_000L,
                updatedAtMs = now - 3_600_000L
            ),
            StatusStory(
                id = "st_3",
                userId = localUid,
                authorName = displayName,
                caption = "تجربة منصة WasilChat الجديدة — سريعة ومستقلة تماماً ✨",
                bgColorHex = "#6D28D9",
                active = true,
                viewCount = 8L,
                createdAtMs = now - 5_400_000L,
                updatedAtMs = now - 5_400_000L
            )
        )
    }

    fun initialBroadcasts(): List<BroadcastAnnouncement> {
        val now = System.currentTimeMillis()
        return listOf(
            BroadcastAnnouncement(
                id = "bc_1",
                authorUid = "system",
                channelName = "قناة Wasil الرسمية",
                title = "تحديث شامل بدون فايرباس",
                body = "تم بناء التطبيق بالكامل ليتصل بخادم Node.js مستقل بقاعدة بيانات JSON مع لوحة تحكم ويب ومزايا واتساب الكاملة.",
                priority = BroadcastPriority.UPDATE.name,
                published = true,
                followerCount = 1240,
                isFollowing = true,
                createdAtMs = now - 1_800_000L,
                updatedAtMs = now - 1_800_000L
            ),
            BroadcastAnnouncement(
                id = "bc_2",
                authorUid = "system",
                channelName = "أخبار التقنية العربية",
                title = "نصائح لتأمين خادم Node.js",
                body = "احرص على استخدام HTTPS عند الرفع على استضافة مثل Render أو Railway واختيار كلمة مرور قوية للمسؤول.",
                priority = BroadcastPriority.INFO.name,
                published = true,
                followerCount = 890,
                isFollowing = false,
                createdAtMs = now - 86_400_000L,
                updatedAtMs = now - 86_400_000L
            )
        )
    }

    fun initialUsers(localUid: String, displayName: String, handle: String): List<PublicUser> {
        val now = System.currentTimeMillis()
        return listOf(
            PublicUser(
                id = localUid,
                userId = localUid,
                displayName = displayName,
                about = "متاح على WasilChat",
                email = handle,
                online = true,
                verified = true,
                lastSeenMs = now,
                createdAtMs = now,
                updatedAtMs = now
            ),
            PublicUser(
                id = "peer_sara",
                userId = "peer_sara",
                displayName = "سارة أحمد",
                about = "متصلة الآن",
                email = "sara@wasil.local",
                online = true,
                verified = true,
                lastSeenMs = now,
                createdAtMs = now,
                updatedAtMs = now
            ),
            PublicUser(
                id = "peer_omar",
                userId = "peer_omar",
                displayName = "عمر خالد",
                about = "مهندس نظم وخوادم",
                email = "omar@wasil.local",
                online = false,
                verified = false,
                lastSeenMs = now - 1_800_000L,
                createdAtMs = now,
                updatedAtMs = now
            ),
            PublicUser(
                id = "peer_youssef",
                userId = "peer_youssef",
                displayName = "يوسف علي",
                about = "مصمم واجهات",
                email = "youssef@wasil.local",
                online = true,
                verified = false,
                lastSeenMs = now,
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    fun initialCalls(localUid: String): List<CallRecord> {
        val now = System.currentTimeMillis()
        return listOf(
            CallRecord(
                id = "call_1",
                userId = localUid,
                peerId = "peer_sara",
                peerName = "سارة أحمد",
                callType = CallType.VIDEO.name,
                direction = CallDirection.INCOMING.name,
                durationSeconds = 185L,
                createdAtMs = now - 1_200_000L
            ),
            CallRecord(
                id = "call_2",
                userId = localUid,
                peerId = "peer_omar",
                peerName = "عمر خالد",
                callType = CallType.VOICE.name,
                direction = CallDirection.MISSED.name,
                durationSeconds = 0L,
                createdAtMs = now - 5_400_000L
            ),
            CallRecord(
                id = "call_3",
                userId = localUid,
                peerId = "peer_youssef",
                peerName = "يوسف علي",
                callType = CallType.VOICE.name,
                direction = CallDirection.OUTGOING.name,
                durationSeconds = 74L,
                createdAtMs = now - 86_400_000L
            )
        )
    }

    fun initialReports(localUid: String): List<ModerationReport> {
        val now = System.currentTimeMillis()
        return listOf(
            ModerationReport(
                id = "rep_local_1",
                reporterUid = localUid,
                targetChatId = "local_team_group",
                reason = "مراجعة دورية لقواعد الحماية التلقائية",
                severity = ReportSeverity.LOW.name,
                status = ReportStatus.OPEN.name,
                createdAtMs = now - 86_400_000L,
                updatedAtMs = now - 86_400_000L
            )
        )
    }

    fun initialAuditLogs(): List<AuditLogEntry> = listOf(
        AuditLogEntry(
            id = UUID.randomUUID().toString(),
            title = "تشغيل الوضع المحلي",
            detail = "جاهز للتجربة الفورية أو الربط بخادم Node.js الخاص بك.",
            timeLabel = nowTime()
        )
    )
}
