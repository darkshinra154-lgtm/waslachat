package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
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
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.ReportStatus
import com.example.data.model.SenderRole
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private fun sanitizeId(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "id_${System.currentTimeMillis()}" }

class WasilFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context, auth: FirebaseAuth) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals("darkshinra154@gmail.com", ignoreCase = true)
    }

    suspend fun ensureUserBootstrapped(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "مستخدم واصل")
                .trim().take(60).ifBlank { "مستخدم واصل" }
            val email = (user.email ?: "").take(120)
            val photoUrl = user.photoUrl?.toString()?.take(500)

            val publicRef = db.collection("users_public").document(uid)
            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    put("about", "متاح على WasilChat الذكي")
                    if (!photoUrl.isNullOrBlank()) put("photoUrl", photoUrl)
                    put("online", true)
                    put("verified", false)
                    put("banned", false)
                    put("lastSeen", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                publicRef.set(payload).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("online", true)
                    put("lastSeen", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                publicRef.update(updateMap).await()
            }

            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "preferredLanguage" to "ar",
                    "aiAssistantEnabled" to true,
                    "smartRepliesEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privatePayload).await()
            }

            val configRef = db.collection("users").document(uid).collection("server_config").document("primary")
            val configSnap = configRef.get().await()
            if (!configSnap.exists()) {
                val defaultConfig = mapOf(
                    "userId" to uid,
                    "nodeName" to "WasilCloud Node-01",
                    "aiPersona" to "أنت المساعد الذكي لمنصة WasilChat. أجب بذكاء وإيجاز واحترافية باللغة العربية أو لغة المستخدم.",
                    "smartRepliesEnabled" to true,
                    "autoTranslateEnabled" to false,
                    "targetLanguage" to "Arabic",
                    "moderationKeywords" to "spam,scam,phishing",
                    "maintenanceMode" to false,
                    "webhookEndpoint" to "https://wasilchat.cloud/api/v1/webhook",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                configRef.set(defaultConfig).await()
            }

            // Ensure personal Smart AI Assistant chat exists
            val aiChatId = sanitizeId("ai_$uid")
            val aiChatRef = db.collection("chats").document(aiChatId)
            val aiChatSnap = aiChatRef.get().await()
            if (!aiChatSnap.exists()) {
                val chatPayload = mapOf(
                    "title" to "المساعد الذكي Wasil AI",
                    "chatType" to ChatType.AI.name,
                    "memberUids" to listOf(uid),
                    "peerName" to "Wasil AI • Gemini",
                    "createdBy" to uid,
                    "lastMessageText" to "مرحباً $displayName! أنا جاهز لمساعدتك وتلخيص محادثاتك.",
                    "lastMessageSenderId" to uid,
                    "pinned" to true,
                    "muted" to false,
                    "unreadCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                aiChatRef.set(chatPayload).await()

                val welcomeMsgRef = aiChatRef.collection("messages").document()
                welcomeMsgRef.set(
                    mapOf(
                        "chatId" to aiChatId,
                        "authorUid" to uid,
                        "senderName" to "Wasil AI",
                        "senderRole" to SenderRole.AI.name,
                        "text" to "أهلاً بك يا $displayName في منصة WasilChat! يمكنك سؤالي عن أي شيء، إرسال صور لتحليلها، أو استخدام أزرار التلخيص والردود الذكية داخل أي محادثة.",
                        "messageType" to MessageType.TEXT.name,
                        "voiceDurationSec" to 0L,
                        "status" to MessageStatus.READ.name,
                        "memberUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun <T> Flow<T>.guardFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    fun observeChats(uid: String): Flow<List<Chat>> = flow {
        val activeUid = requireUserId()
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", activeUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Chat> { it.pinned }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "chats")
        )
    }

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val activeUid = requireUserId()
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", activeUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "chats/$chatId/messages")
        )
    }

    fun observePublicUsers(uid: String, adminMode: Boolean): Flow<List<PublicUser>> = flow {
        requireUserId()
        val query = if (adminMode) {
            db.collection("users_public")
        } else {
            db.collection("users_public").whereEqualTo("banned", false)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PublicUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.online }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "users_public")
        )
    }

    fun observePrivateUser(uid: String): Flow<PrivateUser?> = flow {
        val activeUid = requireUserId()
        emitAll(
            db.collection("users").document(activeUid)
                .snapshots()
                .map { snap ->
                    snap.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.GET, "users/$activeUid")
        )
    }

    fun observeStatuses(uid: String): Flow<List<StatusStory>> = flow {
        requireUserId()
        emitAll(
            db.collection("statuses")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StatusStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "statuses")
        )
    }

    fun observeBroadcasts(uid: String): Flow<List<BroadcastAnnouncement>> = flow {
        requireUserId()
        emitAll(
            db.collection("broadcasts")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BroadcastAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "broadcasts")
        )
    }

    fun observeCallLogs(uid: String): Flow<List<CallRecord>> = flow {
        val activeUid = requireUserId()
        emitAll(
            db.collection("users").document(activeUid).collection("calls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "users/$activeUid/calls")
        )
    }

    fun observeServerConfig(uid: String): Flow<ServerNodeConfig> = flow {
        val activeUid = requireUserId()
        emitAll(
            db.collection("users").document(activeUid).collection("server_config").document("primary")
                .snapshots()
                .map { snap ->
                    snap.toObject(ServerNodeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: ServerNodeConfig(id = "primary", userId = activeUid)
                }
                .guardFirestoreErrors(uid, OperationType.GET, "users/$activeUid/server_config/primary")
        )
    }

    fun observeReports(uid: String, adminMode: Boolean): Flow<List<ModerationReport>> = flow {
        val activeUid = requireUserId()
        val query = if (adminMode) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterUid", activeUid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "reports")
        )
    }

    suspend fun createChat(
        title: String,
        chatType: ChatType,
        memberUids: List<String>,
        peerName: String
    ): Result<String> {
        var path = "chats"
        return try {
            val uid = requireUserId()
            val cleanMembers = (memberUids + uid).distinct().take(20)
            val cleanTitle = title.trim().take(80).ifBlank { "محادثة جديدة" }
            val cleanPeer = peerName.trim().take(80).ifBlank { cleanTitle }
            val docRef = db.collection("chats").document()
            path = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "chatType" to chatType.name,
                "memberUids" to cleanMembers,
                "peerName" to cleanPeer,
                "createdBy" to uid,
                "lastMessageText" to "تم إنشاء المحادثة",
                "lastMessageSenderId" to uid,
                "pinned" to false,
                "muted" to false,
                "unreadCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chat: Chat,
        senderName: String,
        senderRole: SenderRole,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        mediaPreview: String? = null,
        voiceDurationSec: Long = 0L,
        replyToText: String? = null
    ): Result<String> {
        var path = "chats/${chat.id}/messages"
        return try {
            val uid = requireUserId()
            require(chat.id.isNotBlank()) { "Chat ID must not be blank" }
            val cleanText = text.trim().take(4000)
            val cleanSender = senderName.trim().take(60).ifBlank { "مستخدم" }
            val members = if (uid in chat.memberUids) chat.memberUids else (chat.memberUids + uid).distinct()
            val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
            path = msgRef.path

            val msgPayload = buildMap<String, Any> {
                put("chatId", chat.id)
                put("authorUid", uid)
                put("senderName", cleanSender)
                put("senderRole", senderRole.name)
                put("text", cleanText)
                put("messageType", messageType.name)
                if (!mediaPreview.isNullOrBlank()) put("mediaPreview", mediaPreview.take(500))
                put("voiceDurationSec", voiceDurationSec.coerceIn(0L, 600L))
                if (!replyToText.isNullOrBlank()) put("replyToText", replyToText.take(200))
                put("status", if (senderRole == SenderRole.AI) MessageStatus.READ.name else MessageStatus.DELIVERED.name)
                put("memberUids", members)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            msgRef.set(msgPayload).await()

            val preview = when (messageType) {
                MessageType.VOICE -> "رسالة صوتية (${voiceDurationSec}ث)"
                MessageType.IMAGE -> if (cleanText.isNotBlank()) "صورة: $cleanText" else "صورة مرفقة"
                MessageType.POLL -> "استطلاع رأي جديد"
                else -> cleanText
            }.take(500)

            db.collection("chats").document(chat.id).update(
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageSenderId" to uid,
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(chatId: String, messageId: String, reaction: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "reaction" to reaction.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChatPinMute(chatId: String, pinned: Boolean? = null, muted: Boolean? = null): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                pinned?.let { put("pinned", it) }
                muted?.let { put("muted", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createStatus(authorName: String, caption: String, bgColorHex: String): Result<Unit> {
        var path = "statuses"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(300)
            require(cleanCaption.isNotEmpty()) { "Status caption cannot be empty" }
            val ref = db.collection("statuses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().take(60).ifBlank { "مستخدم" },
                    "caption" to cleanCaption,
                    "bgColorHex" to bgColorHex.take(16),
                    "active" to true,
                    "viewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementStatusView(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logCall(
        peerId: String,
        peerName: String,
        callType: CallType,
        direction: CallDirection,
        durationSeconds: Long
    ): Result<Unit> {
        var path = "users/calls"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("calls").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "peerId" to sanitizeId(peerId),
                    "peerName" to peerName.trim().take(60).ifBlank { "جهة اتصال" },
                    "callType" to callType.name,
                    "direction" to direction.name,
                    "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishBroadcast(
        channelName: String,
        title: String,
        body: String,
        priority: BroadcastPriority
    ): Result<Unit> {
        var path = "broadcasts"
        return try {
            val uid = requireUserId()
            val ref = db.collection("broadcasts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "channelName" to channelName.trim().take(60).ifBlank { "Wasil Official" },
                    "title" to title.trim().take(100),
                    "body" to body.trim().take(1000),
                    "priority" to priority.name,
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveServerConfig(config: ServerNodeConfig): Result<Unit> {
        var path = "users/server_config/primary"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("server_config").document("primary")
            path = ref.path
            ref.update(
                mapOf(
                    "nodeName" to config.nodeName.trim().take(60).ifBlank { "WasilCloud Node-01" },
                    "aiPersona" to config.aiPersona.trim().take(500).ifBlank { "مساعد WasilChat الذكي" },
                    "smartRepliesEnabled" to config.smartRepliesEnabled,
                    "autoTranslateEnabled" to config.autoTranslateEnabled,
                    "targetLanguage" to config.targetLanguage.trim().take(20).ifBlank { "Arabic" },
                    "moderationKeywords" to config.moderationKeywords.trim().take(300),
                    "maintenanceMode" to config.maintenanceMode,
                    "webhookEndpoint" to config.webhookEndpoint.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createReport(targetChatId: String, reason: String, severity: ReportSeverity): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "targetChatId" to sanitizeId(targetChatId),
                    "reason" to reason.trim().take(300).ifBlank { "بلاغ محتوى" },
                    "severity" to severity.name,
                    "status" to ReportStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, status: ReportStatus): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserFlags(targetUid: String, verified: Boolean? = null, banned: Boolean? = null): Result<Unit> {
        val path = "users_public/$targetUid"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                verified?.let { put("verified", it) }
                banned?.let { put("banned", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(displayName: String, about: String): Result<Unit> {
        var path = "users_public"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60).ifBlank { "مستخدم" }
            val cleanAbout = about.trim().take(140)
            path = "users_public/$uid"
            db.document(path).update(
                mapOf(
                    "displayName" to cleanName,
                    "about" to cleanAbout,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
