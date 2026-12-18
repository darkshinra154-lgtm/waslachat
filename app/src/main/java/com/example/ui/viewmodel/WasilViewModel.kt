package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.data.model.AuditLogEntry
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.BroadcastPriority
import com.example.data.model.CallDirection
import com.example.data.model.CallRecord
import com.example.data.model.CallType
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatType
import com.example.data.model.DisappearingDuration
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType
import com.example.data.model.ModerationReport
import com.example.data.model.PollCodec
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.ReportStatus
import com.example.data.model.SenderRole
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.example.data.repository.ServerAuthSession
import com.example.data.repository.WasilAiRepository
import com.example.data.repository.WasilFirestoreRepository
import com.example.data.repository.WasilNodeServerClient
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "WasilViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class ActiveCallSession(
    val peerId: String,
    val peerName: String,
    val callType: CallType,
    val startTimeMs: Long = System.currentTimeMillis()
)

class WasilViewModel(
    private val firestoreRepo: WasilFirestoreRepository?,
    private val aiRepo: WasilAiRepository,
    val currentUserId: String,
    private val auth: FirebaseAuth?,
    val isLocalMode: Boolean = false,
    private val localDisplayName: String = "مستخدم محلي",
    private val localHandle: String = "local_user",
    val serverSession: ServerAuthSession? = null
) : ViewModel() {

    val isServerMode: Boolean = serverSession != null
    val isAdminOperator: Boolean = when {
        serverSession != null -> serverSession.isAdmin
        isLocalMode -> true
        else -> firestoreRepo?.isCurrentUserBootstrappedAdmin() == true
    }

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _smartReplies = MutableStateFlow<List<String>>(emptyList())
    val smartReplies: StateFlow<List<String>> = _smartReplies.asStateFlow()

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _chatSummaryState = MutableStateFlow<UiState<String>?>(null)
    val chatSummaryState: StateFlow<UiState<String>?> = _chatSummaryState.asStateFlow()

    private val _translatedMessages = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedMessages: StateFlow<Map<String, String>> = _translatedMessages.asStateFlow()

    private val _moderationTestState = MutableStateFlow<UiState<String>?>(null)
    val moderationTestState: StateFlow<UiState<String>?> = _moderationTestState.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    // New Pro Features state (works seamlessly in both Cloud & Local modes)
    private val _starredMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val starredMessageIds: StateFlow<Set<String>> = _starredMessageIds.asStateFlow()

    private val _archivedChatIds = MutableStateFlow<Set<String>>(emptySet())
    val archivedChatIds: StateFlow<Set<String>> = _archivedChatIds.asStateFlow()

    private val _disappearingByChat = MutableStateFlow<Map<String, DisappearingDuration>>(emptyMap())
    val disappearingByChat: StateFlow<Map<String, DisappearingDuration>> = _disappearingByChat.asStateFlow()

    private val _pollVotesByMessageId = MutableStateFlow<Map<String, Map<Int, Int>>>(emptyMap())
    val pollVotesByMessageId: StateFlow<Map<String, Map<Int, Int>>> = _pollVotesByMessageId.asStateFlow()

    private val _userPollChoice = MutableStateFlow<Map<String, Int>>(emptyMap())
    val userPollChoice: StateFlow<Map<String, Int>> = _userPollChoice.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(LocalWorkspaceSeed.initialAuditLogs())
    val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    // Isolated Local Mode backing flows (ZERO Firestore calls when isLocalMode == true)
    private val _localChats = MutableStateFlow<List<Chat>>(emptyList())
    private val _localMessages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _localUsers = MutableStateFlow<List<PublicUser>>(emptyList())
    private val _localStatuses = MutableStateFlow<List<StatusStory>>(emptyList())
    private val _localBroadcasts = MutableStateFlow<List<BroadcastAnnouncement>>(emptyList())
    private val _localCalls = MutableStateFlow<List<CallRecord>>(emptyList())
    private val _localReports = MutableStateFlow<List<ModerationReport>>(emptyList())
    private val _localConfig = MutableStateFlow(ServerNodeConfig(userId = currentUserId))

    init {
        when {
            isServerMode -> {
                startServerSyncLoop()
            }
            isLocalMode -> {
                val (seedChats, seedMsgs) = LocalWorkspaceSeed.initialChats(currentUserId, localDisplayName)
                _localChats.value = seedChats
                _localMessages.value = seedMsgs
                _localUsers.value = LocalWorkspaceSeed.initialUsers(currentUserId, localDisplayName, localHandle)
                _localStatuses.value = LocalWorkspaceSeed.initialStatuses(currentUserId, localDisplayName)
                _localBroadcasts.value = LocalWorkspaceSeed.initialBroadcasts()
                _localCalls.value = LocalWorkspaceSeed.initialCalls(currentUserId)
                _localReports.value = LocalWorkspaceSeed.initialReports(currentUserId)
            }
            else -> {
                viewModelScope.launch {
                    auth?.currentUser?.let { user ->
                        firestoreRepo?.ensureUserBootstrapped(user)?.onFailure { err ->
                            _actionBanner.value = "تعذر تهيئة الحساب السحابي: ${err.localizedMessage ?: "خطأ"}"
                        }
                    }
                }
                recordAudit("اتصال بالسحابة", "تم فتح جلسة Firestore الموثقة بحساب Google.")
            }
        }
    }

    private fun startServerSyncLoop() {
        val session = serverSession ?: return
        viewModelScope.launch {
            while (true) {
                syncFromNodeServer(session)
                delay(3000L)
            }
        }
    }

    private suspend fun syncFromNodeServer(session: ServerAuthSession) {
        WasilNodeServerClient.fetchBootstrap(session).onSuccess { data ->
            _localChats.value = data.chats
            _localMessages.value = data.messagesByChat
            _localUsers.value = data.users
            _localStatuses.value = data.statuses
            _localBroadcasts.value = data.broadcasts
            _localCalls.value = data.calls
            _localReports.value = data.reports
            _localConfig.value = data.config
            _auditLogs.value = data.auditLogs
        }
    }

    private fun refreshNodeSoon() {
        val session = serverSession ?: return
        viewModelScope.launch { syncFromNodeServer(session) }
    }

    private fun recordAudit(title: String, detail: String) {
        val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val entry = AuditLogEntry(id = UUID.randomUUID().toString(), title = title, detail = detail, timeLabel = time)
        _auditLogs.value = (listOf(entry) + _auditLogs.value).take(25)
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val useInMemoryFlows: Boolean = isLocalMode || isServerMode

    val chatsState: StateFlow<UiState<List<Chat>>> =
        if (useInMemoryFlows) _localChats.map<List<Chat>, UiState<List<Chat>>> { list ->
            UiState.Success(list.sortedWith(compareByDescending<Chat> { it.pinned }.thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observeChats(currentUserId).toUiStateFlow("المحادثات")

    val publicUsersState: StateFlow<UiState<List<PublicUser>>> =
        if (useInMemoryFlows) _localUsers.map<List<PublicUser>, UiState<List<PublicUser>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observePublicUsers(currentUserId, isAdminOperator).toUiStateFlow("المستخدمين")

    val privateUserState: StateFlow<UiState<PrivateUser?>> =
        if (useInMemoryFlows) flowOf<UiState<PrivateUser?>>(
            UiState.Success(
                PrivateUser(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = serverSession?.displayName ?: localDisplayName,
                    email = serverSession?.email ?: localHandle
                )
            )
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observePrivateUser(currentUserId).toUiStateFlow("الملف الشخصي")

    val statusesState: StateFlow<UiState<List<StatusStory>>> =
        if (useInMemoryFlows) _localStatuses.map<List<StatusStory>, UiState<List<StatusStory>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observeStatuses(currentUserId).toUiStateFlow("الحالات")

    val broadcastsState: StateFlow<UiState<List<BroadcastAnnouncement>>> =
        if (useInMemoryFlows) _localBroadcasts.map<List<BroadcastAnnouncement>, UiState<List<BroadcastAnnouncement>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observeBroadcasts(currentUserId).toUiStateFlow("البث العام")

    val callLogsState: StateFlow<UiState<List<CallRecord>>> =
        if (useInMemoryFlows) _localCalls.map<List<CallRecord>, UiState<List<CallRecord>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observeCallLogs(currentUserId).toUiStateFlow("سجل المكالمات")

    val serverConfigState: StateFlow<UiState<ServerNodeConfig>> =
        if (useInMemoryFlows) _localConfig.map<ServerNodeConfig, UiState<ServerNodeConfig>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observeServerConfig(currentUserId).toUiStateFlow("إعدادات الخادم")

    val reportsState: StateFlow<UiState<List<ModerationReport>>> =
        if (useInMemoryFlows) _localReports.map<List<ModerationReport>, UiState<List<ModerationReport>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        else firestoreRepo!!.observeReports(currentUserId, isAdminOperator).toUiStateFlow("البلاغات")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else if (useInMemoryFlows) {
                _localMessages.map<Map<String, List<ChatMessage>>, UiState<List<ChatMessage>>> { map ->
                    UiState.Success(map[chatId].orEmpty())
                }
            } else {
                firestoreRepo!!.observeMessages(chatId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل الرسائل"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private fun activeSenderName(): String =
        serverSession?.displayName ?: if (isLocalMode) localDisplayName else (auth?.currentUser?.displayName ?: "أنا")

    fun clearActionBanner() {
        _actionBanner.value = null
    }

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
        _smartReplies.value = emptyList()
        _chatSummaryState.value = null
        _aiStreamingText.value = null
    }

    fun toggleStarMessage(messageId: String) {
        val current = _starredMessageIds.value
        _starredMessageIds.value = if (messageId in current) current - messageId else current + messageId
        _actionBanner.value = if (messageId in current) "تمت إزالة النجمة" else "تم تمييز الرسالة بنجمة ⭐"
    }

    fun toggleArchiveChat(chatId: String) {
        val current = _archivedChatIds.value
        val archiving = chatId !in current
        _archivedChatIds.value = if (archiving) current + chatId else current - chatId
        _actionBanner.value = if (archiving) "تم نقل المحادثة إلى الأرشيف" else "تم استعادة المحادثة من الأرشيف"
    }

    fun setDisappearingDuration(chatId: String, duration: DisappearingDuration) {
        _disappearingByChat.value = _disappearingByChat.value + (chatId to duration)
        _actionBanner.value = "الرسائل ذاتية الاختفاء: ${duration.label}"
        recordAudit("إعداد خصوصية", "تم ضبط الرسائل المؤقتة على (${duration.label})")
    }

    fun votePoll(messageId: String, optionIndex: Int) {
        val prevChoice = _userPollChoice.value[messageId]
        val currentVotes = _pollVotesByMessageId.value[messageId].orEmpty().toMutableMap()
        if (prevChoice != null && prevChoice != optionIndex) {
            currentVotes[prevChoice] = ((currentVotes[prevChoice] ?: 1) - 1).coerceAtLeast(0)
        }
        if (prevChoice != optionIndex) {
            currentVotes[optionIndex] = (currentVotes[optionIndex] ?: 0) + 1
            _userPollChoice.value = _userPollChoice.value + (messageId to optionIndex)
        }
        _pollVotesByMessageId.value = _pollVotesByMessageId.value + (messageId to currentVotes)
    }

    fun sendPoll(chat: Chat, question: String, options: List<String>) {
        val encoded = PollCodec.encode(question, options)
        sendMessage(
            chat = chat,
            text = encoded,
            messageType = MessageType.POLL
        )
        recordAudit("إنشاء استطلاع", "استطلاع جديد في (${chat.title}): $question")
    }

    fun sendMessage(
        chat: Chat,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        mediaPreview: String? = null,
        voiceDurationSec: Long = 0L,
        replyToText: String? = null,
        attachedImageForAi: Bitmap? = null,
        currentHistory: List<ChatMessage> = emptyList()
    ) {
        val senderName = activeSenderName()
        val config = (serverConfigState.value as? UiState.Success)?.data ?: ServerNodeConfig(userId = currentUserId)

        val blockedWords = config.moderationKeywords.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (messageType == MessageType.TEXT && blockedWords.any { text.contains(it, ignoreCase = true) }) {
            _actionBanner.value = "تم حظر الرسالة بواسطة فلتر الرقابة المفعّل في لوحة التحكم."
            recordAudit("حظر رسالة تلقائي", "تم رصد كلمة محظورة في محادثة ${chat.title}")
            return
        }

        if (isServerMode) {
            val session = serverSession!!
            viewModelScope.launch {
                WasilNodeServerClient.sendMessage(
                    session = session,
                    chatId = chat.id,
                    text = text,
                    messageType = messageType,
                    mediaPreview = mediaPreview,
                    voiceDurationSec = voiceDurationSec,
                    replyToText = replyToText
                ).onSuccess {
                    syncFromNodeServer(session)
                    if (chat.parsedChatType == ChatType.AI) {
                        streamAiResponseIntoChat(chat, config.aiPersona, currentHistory, text, attachedImageForAi)
                    }
                }.onFailure { err ->
                    _actionBanner.value = "فشل الإرسال للخادم: ${err.localizedMessage ?: "خطأ"}"
                }
            }
            return
        }

        if (isLocalMode) {
            val newId = "loc_${UUID.randomUUID().toString().take(8)}"
            val now = Timestamp.now()
            val msg = ChatMessage(
                id = newId,
                chatId = chat.id,
                authorUid = currentUserId,
                senderName = senderName,
                senderRole = SenderRole.USER.name,
                text = text.trim(),
                messageType = messageType.name,
                mediaPreview = mediaPreview,
                voiceDurationSec = voiceDurationSec,
                replyToText = replyToText,
                status = MessageStatus.READ.name,
                memberUids = listOf(currentUserId),
                createdAt = now,
                updatedAt = now
            )
            val prev = _localMessages.value[chat.id].orEmpty()
            _localMessages.value = _localMessages.value + (chat.id to (prev + msg))
            val preview = when (messageType) {
                MessageType.VOICE -> "رسالة صوتية (${voiceDurationSec}ث)"
                MessageType.IMAGE -> "صورة مرفقة"
                MessageType.POLL -> "استطلاع رأي جديد"
                else -> text.trim()
            }
            _localChats.value = _localChats.value.map {
                if (it.id == chat.id) it.copy(lastMessageText = preview, lastMessageSenderId = currentUserId, updatedAt = now, unreadCount = 0L)
                else it
            }

            if (chat.parsedChatType == ChatType.AI) {
                viewModelScope.launch {
                    streamAiResponseIntoChat(chat, config.aiPersona, currentHistory, text, attachedImageForAi)
                }
            }
            return
        }

        viewModelScope.launch {
            val sendRes = firestoreRepo!!.sendMessage(
                chat = chat,
                senderName = senderName,
                senderRole = SenderRole.USER,
                text = text,
                messageType = messageType,
                mediaPreview = mediaPreview,
                voiceDurationSec = voiceDurationSec,
                replyToText = replyToText
            )
            sendRes.onFailure { err ->
                _actionBanner.value = "فشل الإرسال: ${err.localizedMessage ?: "تحقق من الاتصال"}"
                return@launch
            }

            if (chat.parsedChatType == ChatType.AI) {
                streamAiResponseIntoChat(chat, config.aiPersona, currentHistory, text, attachedImageForAi)
            } else if (config.smartRepliesEnabled && messageType == MessageType.TEXT && text.isNotBlank()) {
                refreshSmartReplies(currentHistory + ChatMessage(senderName = senderName, text = text))
            }
        }
    }

    private suspend fun streamAiResponseIntoChat(
        chat: Chat,
        persona: String,
        history: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap?
    ) {
        _aiLoading.value = true
        _aiStreamingText.value = ""
        try {
            var finalReply = ""
            aiRepo.streamAssistantReply(persona, history, userPrompt, attachedImage).collect { partial ->
                finalReply = partial
                _aiStreamingText.value = partial
            }
            if (finalReply.isNotBlank()) {
                if (isServerMode && serverSession != null) {
                    WasilNodeServerClient.sendMessage(
                        session = serverSession,
                        chatId = chat.id,
                        text = finalReply,
                        messageType = MessageType.TEXT,
                        mediaPreview = null,
                        voiceDurationSec = 0L,
                        replyToText = null
                    )
                    syncFromNodeServer(serverSession)
                } else if (isLocalMode) {
                    val now = Timestamp.now()
                    val aiMsg = ChatMessage(
                        id = "ai_${UUID.randomUUID().toString().take(8)}",
                        chatId = chat.id,
                        authorUid = "ai",
                        senderName = "Wasil AI",
                        senderRole = SenderRole.AI.name,
                        text = finalReply,
                        messageType = MessageType.TEXT.name,
                        status = MessageStatus.READ.name,
                        memberUids = listOf(currentUserId),
                        createdAt = now,
                        updatedAt = now
                    )
                    val prev = _localMessages.value[chat.id].orEmpty()
                    _localMessages.value = _localMessages.value + (chat.id to (prev + aiMsg))
                    _localChats.value = _localChats.value.map {
                        if (it.id == chat.id) it.copy(lastMessageText = finalReply.take(120), lastMessageSenderId = "ai", updatedAt = now)
                        else it
                    }
                } else {
                    firestoreRepo?.sendMessage(
                        chat = chat,
                        senderName = "Wasil AI",
                        senderRole = SenderRole.AI,
                        text = finalReply
                    )
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI chat timed out", e)
            _actionBanner.value = "انتهت مهلة استجابة الذكاء الاصطناعي، حاول مرة أخرى."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI chat failed", e)
            _actionBanner.value = "تعذر الاتصال بالمساعد الذكي حالياً: ${e.localizedMessage ?: "تحقق من الشبكة"}"
        } finally {
            _aiLoading.value = false
            _aiStreamingText.value = null
        }
    }

    fun refreshSmartReplies(messages: List<ChatMessage>) {
        if (messages.isEmpty()) return
        viewModelScope.launch {
            aiRepo.generateSmartReplies(messages).onSuccess { suggestions ->
                _smartReplies.value = suggestions
            }
        }
    }

    fun summarizeChat(messages: List<ChatMessage>) {
        val targetLang = (serverConfigState.value as? UiState.Success)?.data?.targetLanguage ?: "Arabic"
        viewModelScope.launch {
            _chatSummaryState.value = UiState.Loading
            aiRepo.summarizeConversation(messages, targetLang)
                .onSuccess { summary -> _chatSummaryState.value = UiState.Success(summary) }
                .onFailure { err -> _chatSummaryState.value = UiState.Error(err.localizedMessage ?: "فشل التلخيص") }
        }
    }

    fun dismissSummary() {
        _chatSummaryState.value = null
    }

    fun translateMessage(message: ChatMessage) {
        val targetLang = (serverConfigState.value as? UiState.Success)?.data?.targetLanguage ?: "Arabic"
        viewModelScope.launch {
            aiRepo.translateMessage(message.text, targetLang)
                .onSuccess { translated ->
                    _translatedMessages.value = _translatedMessages.value + (message.id to translated)
                }
                .onFailure { err ->
                    _actionBanner.value = "فشل الترجمة: ${err.localizedMessage ?: "خطأ"}"
                }
        }
    }

    fun reactToMessage(chatId: String, messageId: String, emoji: String) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.reactToMessage(serverSession, chatId, messageId, emoji)
                    .onSuccess { refreshNodeSoon() }
                    .onFailure { _actionBanner.value = "تعذر إضافة التفاعل" }
            }
            return
        }
        if (isLocalMode) {
            val updated = _localMessages.value[chatId].orEmpty().map {
                if (it.id == messageId) it.copy(reaction = emoji) else it
            }
            _localMessages.value = _localMessages.value + (chatId to updated)
            return
        }
        viewModelScope.launch {
            firestoreRepo?.reactToMessage(chatId, messageId, emoji)
                ?.onFailure { _actionBanner.value = "تعذر إضافة التفاعل" }
        }
    }

    fun createNewChat(
        title: String,
        chatType: ChatType,
        memberUids: List<String>,
        peerName: String,
        onCreated: (String) -> Unit
    ) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.createChat(serverSession, title, chatType, memberUids, peerName)
                    .onSuccess { newId ->
                        syncFromNodeServer(serverSession)
                        onCreated(newId)
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "تعذر إنشاء المحادثة" }
            }
            return
        }
        if (isLocalMode) {
            val id = "loc_chat_${UUID.randomUUID().toString().take(8)}"
            val now = Timestamp.now()
            val chat = Chat(
                id = id,
                title = title.ifBlank { "محادثة جديدة" },
                chatType = chatType.name,
                memberUids = (memberUids + currentUserId).distinct(),
                peerName = peerName,
                createdBy = currentUserId,
                lastMessageText = "تم إنشاء المحادثة",
                lastMessageSenderId = currentUserId,
                createdAt = now,
                updatedAt = now
            )
            _localChats.value = listOf(chat) + _localChats.value
            _localMessages.value = _localMessages.value + (id to emptyList())
            recordAudit("محادثة جديدة", "تم إنشاء (${chat.title})")
            onCreated(id)
            return
        }
        viewModelScope.launch {
            firestoreRepo?.createChat(title, chatType, memberUids, peerName)
                ?.onSuccess { newId ->
                    recordAudit("محادثة جديدة", "تم إنشاء ($title)")
                    onCreated(newId)
                }
                ?.onFailure { err ->
                    _actionBanner.value = "تعذر إنشاء المحادثة: ${err.localizedMessage ?: "خطأ"}"
                }
        }
    }

    fun togglePin(chat: Chat) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.toggleChatFlags(serverSession, chat.id, pinned = !chat.pinned)
                    .onSuccess { refreshNodeSoon() }
            }
            return
        }
        if (isLocalMode) {
            _localChats.value = _localChats.value.map { if (it.id == chat.id) it.copy(pinned = !it.pinned) else it }
            return
        }
        viewModelScope.launch {
            firestoreRepo?.toggleChatPinMute(chat.id, pinned = !chat.pinned)
        }
    }

    fun toggleMute(chat: Chat) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.toggleChatFlags(serverSession, chat.id, muted = !chat.muted)
                    .onSuccess { refreshNodeSoon() }
            }
            return
        }
        if (isLocalMode) {
            _localChats.value = _localChats.value.map { if (it.id == chat.id) it.copy(muted = !it.muted) else it }
            return
        }
        viewModelScope.launch {
            firestoreRepo?.toggleChatPinMute(chat.id, muted = !chat.muted)
        }
    }

    fun postStatus(caption: String, bgColorHex: String) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.postStatus(serverSession, caption, bgColorHex)
                    .onSuccess {
                        _actionBanner.value = "تم نشر الحالة على خادم Node.js"
                        refreshNodeSoon()
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "فشل نشر الحالة" }
            }
            return
        }
        val author = activeSenderName()
        if (isLocalMode) {
            val now = Timestamp.now()
            val story = StatusStory(
                id = "st_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                authorName = author,
                caption = caption,
                bgColorHex = bgColorHex,
                active = true,
                viewCount = 1L,
                createdAt = now,
                updatedAt = now
            )
            _localStatuses.value = listOf(story) + _localStatuses.value
            _actionBanner.value = "تم نشر الحالة محلياً"
            recordAudit("نشر حالة", "تم نشر حالة نصية جديدة")
            return
        }
        viewModelScope.launch {
            firestoreRepo?.createStatus(author, caption, bgColorHex)
                ?.onSuccess {
                    _actionBanner.value = "تم نشر الحالة بنجاح"
                    recordAudit("نشر حالة", "تم نشر حالة جديدة على السحابة")
                }
                ?.onFailure { err -> _actionBanner.value = "فشل نشر الحالة: ${err.localizedMessage}" }
        }
    }

    fun markStatusViewed(statusId: String) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.viewStatus(serverSession, statusId).onSuccess { refreshNodeSoon() }
            }
            return
        }
        if (isLocalMode) {
            _localStatuses.value = _localStatuses.value.map {
                if (it.id == statusId) it.copy(viewCount = it.viewCount + 1) else it
            }
            return
        }
        viewModelScope.launch {
            firestoreRepo?.incrementStatusView(statusId)
        }
    }

    fun startCall(peerId: String, peerName: String, callType: CallType) {
        _activeCall.value = ActiveCallSession(peerId = peerId, peerName = peerName, callType = callType)
    }

    fun endCall() {
        val session = _activeCall.value ?: return
        _activeCall.value = null
        val durationSec = ((System.currentTimeMillis() - session.startTimeMs) / 1000L).coerceAtLeast(1L)
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.logCall(
                    session = serverSession,
                    peerId = session.peerId,
                    peerName = session.peerName,
                    callType = session.callType,
                    direction = CallDirection.OUTGOING,
                    durationSeconds = durationSec
                ).onSuccess { refreshNodeSoon() }
            }
            return
        }
        if (isLocalMode) {
            val rec = CallRecord(
                id = "call_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                peerId = session.peerId,
                peerName = session.peerName,
                callType = session.callType.name,
                direction = CallDirection.OUTGOING.name,
                durationSeconds = durationSec,
                createdAt = Timestamp.now()
            )
            _localCalls.value = listOf(rec) + _localCalls.value
            recordAudit("سجل مكالمة", "${session.callType.name} مع ${session.peerName} (${durationSec}ث)")
            return
        }
        viewModelScope.launch {
            firestoreRepo?.logCall(
                peerId = session.peerId,
                peerName = session.peerName,
                callType = session.callType,
                direction = CallDirection.OUTGOING,
                durationSeconds = durationSec
            )
        }
    }

    fun publishBroadcast(channelName: String, title: String, body: String, priority: BroadcastPriority) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.publishBroadcast(serverSession, channelName, title, body, priority)
                    .onSuccess {
                        _actionBanner.value = "تم نشر البث على خادم Node.js"
                        refreshNodeSoon()
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "يتطلب صلاحية المسؤول" }
            }
            return
        }
        if (isLocalMode) {
            val now = Timestamp.now()
            val item = BroadcastAnnouncement(
                id = "bc_${UUID.randomUUID().toString().take(8)}",
                authorUid = currentUserId,
                channelName = channelName,
                title = title,
                body = body,
                priority = priority.name,
                published = true,
                createdAt = now,
                updatedAt = now
            )
            _localBroadcasts.value = listOf(item) + _localBroadcasts.value
            _actionBanner.value = "تم نشر البث محلياً"
            recordAudit("بث رسمي", "[$priority] $title")
            return
        }
        viewModelScope.launch {
            firestoreRepo?.publishBroadcast(channelName, title, body, priority)
                ?.onSuccess {
                    _actionBanner.value = "تم إرسال البث المباشر لجميع المشتركين"
                    recordAudit("بث رسمي", "[$priority] $title")
                }
                ?.onFailure { err -> _actionBanner.value = "فشل نشر البث: ${err.localizedMessage}" }
        }
    }

    fun saveServerConfig(config: ServerNodeConfig) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.saveConfig(serverSession, config)
                    .onSuccess {
                        _actionBanner.value = "تم حفظ إعدادات خادم Node.js"
                        refreshNodeSoon()
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "يتطلب صلاحية المسؤول" }
            }
            return
        }
        if (isLocalMode) {
            _localConfig.value = config.copy(updatedAt = Timestamp.now())
            _actionBanner.value = "تم تحديث إعدادات العقدة المحلية"
            recordAudit("تحديث الخادم", "تم حفظ إعدادات (${config.nodeName})")
            return
        }
        viewModelScope.launch {
            firestoreRepo?.saveServerConfig(config)
                ?.onSuccess {
                    _actionBanner.value = "تم حفظ إعدادات الخادم والذكاء الاصطناعي"
                    recordAudit("تحديث الخادم", "تم حفظ إعدادات (${config.nodeName})")
                }
                ?.onFailure { err -> _actionBanner.value = "فشل الحفظ: ${err.localizedMessage}" }
        }
    }

    fun testAiModeration(sampleText: String, keywords: String) {
        viewModelScope.launch {
            _moderationTestState.value = UiState.Loading
            aiRepo.analyzeModerationText(sampleText, keywords)
                .onSuccess {
                    _moderationTestState.value = UiState.Success(it)
                    recordAudit("فحص أمان AI", "تم فحص نص بنجاح")
                }
                .onFailure { err -> _moderationTestState.value = UiState.Error(err.localizedMessage ?: "فشل الفحص") }
        }
    }

    fun createReport(targetChatId: String, reason: String, severity: ReportSeverity) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.createReport(serverSession, targetChatId, reason, severity)
                    .onSuccess {
                        _actionBanner.value = "تم رفع البلاغ إلى لوحة تحكم الويب"
                        refreshNodeSoon()
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "فشل رفع البلاغ" }
            }
            return
        }
        if (isLocalMode) {
            val now = Timestamp.now()
            val rep = ModerationReport(
                id = "rep_${UUID.randomUUID().toString().take(8)}",
                reporterUid = currentUserId,
                targetChatId = targetChatId,
                reason = reason,
                severity = severity.name,
                status = ReportStatus.OPEN.name,
                createdAt = now,
                updatedAt = now
            )
            _localReports.value = listOf(rep) + _localReports.value
            _actionBanner.value = "تم رفع البلاغ في الوضع المحلي"
            recordAudit("بلاغ جديد", "($severity) $reason")
            return
        }
        viewModelScope.launch {
            firestoreRepo?.createReport(targetChatId, reason, severity)
                ?.onSuccess {
                    _actionBanner.value = "تم رفع البلاغ إلى لوحة الرقابة"
                    recordAudit("بلاغ جديد", "($severity) $reason")
                }
                ?.onFailure { err -> _actionBanner.value = "فشل رفع البلاغ: ${err.localizedMessage}" }
        }
    }

    fun updateReportStatus(reportId: String, status: ReportStatus) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.updateReportStatus(serverSession, reportId, status)
                    .onSuccess {
                        _actionBanner.value = "تم تحديث حالة البلاغ على الخادم"
                        refreshNodeSoon()
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "يتطلب صلاحية المسؤول" }
            }
            return
        }
        if (isLocalMode) {
            _localReports.value = _localReports.value.map {
                if (it.id == reportId) it.copy(status = status.name) else it
            }
            recordAudit("تحديث بلاغ", "تم تغيير حالة البلاغ إلى ${status.name}")
            return
        }
        viewModelScope.launch {
            firestoreRepo?.updateReportStatus(reportId, status)
                ?.onSuccess {
                    _actionBanner.value = "تم تحديث حالة البلاغ"
                    recordAudit("تحديث بلاغ", "الحالة الجديدة: ${status.name}")
                }
                ?.onFailure { _actionBanner.value = "تحديث الحالة متاح لمسؤول النظام فقط" }
        }
    }

    fun toggleUserVerified(user: PublicUser) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.toggleUserFlags(serverSession, user.userId, verified = !user.verified)
                    .onSuccess { refreshNodeSoon() }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "يتطلب صلاحية المسؤول" }
            }
            return
        }
        if (isLocalMode) {
            _localUsers.value = _localUsers.value.map {
                if (it.userId == user.userId) it.copy(verified = !it.verified) else it
            }
            recordAudit("توثيق مستخدم", user.displayName)
            return
        }
        viewModelScope.launch {
            firestoreRepo?.adminToggleUserFlags(user.userId, verified = !user.verified)
                ?.onSuccess { _actionBanner.value = "تم تحديث شارة التوثيق" }
                ?.onFailure { _actionBanner.value = "توثيق المستخدمين يتطلب صلاحية المسؤول العام" }
        }
    }

    fun toggleUserBanned(user: PublicUser) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.toggleUserFlags(serverSession, user.userId, banned = !user.banned)
                    .onSuccess { refreshNodeSoon() }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "يتطلب صلاحية المسؤول" }
            }
            return
        }
        if (isLocalMode) {
            _localUsers.value = _localUsers.value.map {
                if (it.userId == user.userId) it.copy(banned = !it.banned) else it
            }
            recordAudit("تحديث حظر", user.displayName)
            return
        }
        viewModelScope.launch {
            firestoreRepo?.adminToggleUserFlags(user.userId, banned = !user.banned)
                ?.onSuccess { _actionBanner.value = if (!user.banned) "تم حظر المستخدم" else "تم فك الحظر" }
                ?.onFailure { _actionBanner.value = "إدارة الحظر تتطلب صلاحية المسؤول العام" }
        }
    }

    fun updateProfile(displayName: String, about: String) {
        if (isServerMode && serverSession != null) {
            viewModelScope.launch {
                WasilNodeServerClient.updateProfile(serverSession, displayName, about)
                    .onSuccess {
                        _actionBanner.value = "تم تحديث الملف الشخصي على الخادم"
                        refreshNodeSoon()
                    }
                    .onFailure { err -> _actionBanner.value = err.localizedMessage ?: "فشل التحديث" }
            }
            return
        }
        if (isLocalMode) {
            _localUsers.value = _localUsers.value.map {
                if (it.userId == currentUserId) it.copy(displayName = displayName, about = about) else it
            }
            _actionBanner.value = "تم تحديث الملف الشخصي محلياً"
            return
        }
        viewModelScope.launch {
            firestoreRepo?.updateOwnProfile(displayName, about)
                ?.onSuccess { _actionBanner.value = "تم تحديث الملف الشخصي" }
                ?.onFailure { err -> _actionBanner.value = "فشل التحديث: ${err.localizedMessage}" }
        }
    }
}
