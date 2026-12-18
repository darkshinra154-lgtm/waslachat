package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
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
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.ReportStatus
import com.example.data.model.SenderRole
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.example.data.repository.WasilAiRepository
import com.example.data.repository.WasilFirestoreRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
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

private const val TAG = "WasilViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class ActiveCallSession(
    val peerId: String,
    val peerName: String,
    val callType: CallType,
    val startTimeMs: Long = System.currentTimeMillis()
)

class WasilViewModel(
    private val firestoreRepo: WasilFirestoreRepository,
    private val aiRepo: WasilAiRepository,
    private val currentUserId: String,
    private val auth: FirebaseAuth
) : ViewModel() {

    val isAdminOperator: Boolean = firestoreRepo.isCurrentUserBootstrappedAdmin()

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

    init {
        viewModelScope.launch {
            auth.currentUser?.let { user ->
                firestoreRepo.ensureUserBootstrapped(user).onFailure { err ->
                    _actionBanner.value = "تعذر تهيئة الحساب السحابي: ${err.localizedMessage ?: "خطأ"}"
                }
            }
        }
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

    val chatsState: StateFlow<UiState<List<Chat>>> =
        firestoreRepo.observeChats(currentUserId).toUiStateFlow("المحادثات")

    val publicUsersState: StateFlow<UiState<List<PublicUser>>> =
        firestoreRepo.observePublicUsers(currentUserId, isAdminOperator).toUiStateFlow("المستخدمين")

    val privateUserState: StateFlow<UiState<PrivateUser?>> =
        firestoreRepo.observePrivateUser(currentUserId).toUiStateFlow("الملف الشخصي")

    val statusesState: StateFlow<UiState<List<StatusStory>>> =
        firestoreRepo.observeStatuses(currentUserId).toUiStateFlow("الحالات")

    val broadcastsState: StateFlow<UiState<List<BroadcastAnnouncement>>> =
        firestoreRepo.observeBroadcasts(currentUserId).toUiStateFlow("البث العام")

    val callLogsState: StateFlow<UiState<List<CallRecord>>> =
        firestoreRepo.observeCallLogs(currentUserId).toUiStateFlow("سجل المكالمات")

    val serverConfigState: StateFlow<UiState<ServerNodeConfig>> =
        firestoreRepo.observeServerConfig(currentUserId).toUiStateFlow("إعدادات الخادم")

    val reportsState: StateFlow<UiState<List<ModerationReport>>> =
        firestoreRepo.observeReports(currentUserId, isAdminOperator).toUiStateFlow("البلاغات")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                firestoreRepo.observeMessages(chatId, currentUserId)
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

    fun clearActionBanner() {
        _actionBanner.value = null
    }

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
        _smartReplies.value = emptyList()
        _chatSummaryState.value = null
        _aiStreamingText.value = null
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
        val senderName = auth.currentUser?.displayName ?: "أنا"
        val config = (serverConfigState.value as? UiState.Success)?.data ?: ServerNodeConfig(userId = currentUserId)

        // Check operator moderation keywords
        val blockedWords = config.moderationKeywords.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (blockedWords.any { text.contains(it, ignoreCase = true) }) {
            _actionBanner.value = "تم حظر الرسالة بواسطة فلتر الرقابة المفعّل في لوحة التحكم."
            return
        }

        viewModelScope.launch {
            val sendRes = firestoreRepo.sendMessage(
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
            } else if (config.smartRepliesEnabled && text.isNotBlank()) {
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
                firestoreRepo.sendMessage(
                    chat = chat,
                    senderName = "Wasil AI",
                    senderRole = SenderRole.AI,
                    text = finalReply
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI chat timed out", e)
            _actionBanner.value = "انتهت مهلة استجابة الذكاء الاصطناعي، حاول مرة أخرى."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI chat failed", e)
            _actionBanner.value = "خطأ من المساعد الذكي: ${e.localizedMessage ?: "تعذر التوليد"}"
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
        viewModelScope.launch {
            firestoreRepo.reactToMessage(chatId, messageId, emoji)
                .onFailure { _actionBanner.value = "تعذر إضافة التفاعل" }
        }
    }

    fun createNewChat(
        title: String,
        chatType: ChatType,
        memberUids: List<String>,
        peerName: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            firestoreRepo.createChat(title, chatType, memberUids, peerName)
                .onSuccess { newId ->
                    onCreated(newId)
                }
                .onFailure { err ->
                    _actionBanner.value = "تعذر إنشاء المحادثة: ${err.localizedMessage ?: "خطأ"}"
                }
        }
    }

    fun togglePin(chat: Chat) {
        viewModelScope.launch {
            firestoreRepo.toggleChatPinMute(chat.id, pinned = !chat.pinned)
        }
    }

    fun toggleMute(chat: Chat) {
        viewModelScope.launch {
            firestoreRepo.toggleChatPinMute(chat.id, muted = !chat.muted)
        }
    }

    fun postStatus(caption: String, bgColorHex: String) {
        val author = auth.currentUser?.displayName ?: "مستخدم واصل"
        viewModelScope.launch {
            firestoreRepo.createStatus(author, caption, bgColorHex)
                .onSuccess { _actionBanner.value = "تم نشر الحالة بنجاح" }
                .onFailure { err -> _actionBanner.value = "فشل نشر الحالة: ${err.localizedMessage}" }
        }
    }

    fun markStatusViewed(statusId: String) {
        viewModelScope.launch {
            firestoreRepo.incrementStatusView(statusId)
        }
    }

    fun startCall(peerId: String, peerName: String, callType: CallType) {
        _activeCall.value = ActiveCallSession(peerId = peerId, peerName = peerName, callType = callType)
    }

    fun endCall() {
        val session = _activeCall.value ?: return
        _activeCall.value = null
        val durationSec = ((System.currentTimeMillis() - session.startTimeMs) / 1000L).coerceAtLeast(1L)
        viewModelScope.launch {
            firestoreRepo.logCall(
                peerId = session.peerId,
                peerName = session.peerName,
                callType = session.callType,
                direction = CallDirection.OUTGOING,
                durationSeconds = durationSec
            )
        }
    }

    fun publishBroadcast(channelName: String, title: String, body: String, priority: BroadcastPriority) {
        viewModelScope.launch {
            firestoreRepo.publishBroadcast(channelName, title, body, priority)
                .onSuccess { _actionBanner.value = "تم إرسال البث المباشر لجميع المشتركين" }
                .onFailure { err -> _actionBanner.value = "فشل نشر البث: ${err.localizedMessage}" }
        }
    }

    fun saveServerConfig(config: ServerNodeConfig) {
        viewModelScope.launch {
            firestoreRepo.saveServerConfig(config)
                .onSuccess { _actionBanner.value = "تم حفظ إعدادات الخادم والذكاء الاصطناعي" }
                .onFailure { err -> _actionBanner.value = "فشل الحفظ: ${err.localizedMessage}" }
        }
    }

    fun testAiModeration(sampleText: String, keywords: String) {
        viewModelScope.launch {
            _moderationTestState.value = UiState.Loading
            aiRepo.analyzeModerationText(sampleText, keywords)
                .onSuccess { _moderationTestState.value = UiState.Success(it) }
                .onFailure { err -> _moderationTestState.value = UiState.Error(err.localizedMessage ?: "فشل الفحص") }
        }
    }

    fun createReport(targetChatId: String, reason: String, severity: ReportSeverity) {
        viewModelScope.launch {
            firestoreRepo.createReport(targetChatId, reason, severity)
                .onSuccess { _actionBanner.value = "تم رفع البلاغ إلى لوحة الرقابة" }
                .onFailure { err -> _actionBanner.value = "فشل رفع البلاغ: ${err.localizedMessage}" }
        }
    }

    fun updateReportStatus(reportId: String, status: ReportStatus) {
        viewModelScope.launch {
            firestoreRepo.updateReportStatus(reportId, status)
                .onSuccess { _actionBanner.value = "تم تحديث حالة البلاغ" }
                .onFailure { err -> _actionBanner.value = "تحديث الحالة متاح لمسؤول النظام فقط" }
        }
    }

    fun toggleUserVerified(user: PublicUser) {
        viewModelScope.launch {
            firestoreRepo.adminToggleUserFlags(user.userId, verified = !user.verified)
                .onSuccess { _actionBanner.value = "تم تحديث شارة التوثيق" }
                .onFailure { _actionBanner.value = "توثيق المستخدمين يتطلب صلاحية المسؤول العام" }
        }
    }

    fun toggleUserBanned(user: PublicUser) {
        viewModelScope.launch {
            firestoreRepo.adminToggleUserFlags(user.userId, banned = !user.banned)
                .onSuccess { _actionBanner.value = if (!user.banned) "تم حظر المستخدم" else "تم فك الحظر" }
                .onFailure { _actionBanner.value = "إدارة الحظر تتطلب صلاحية المسؤول العام" }
        }
    }

    fun updateProfile(displayName: String, about: String) {
        viewModelScope.launch {
            firestoreRepo.updateOwnProfile(displayName, about)
                .onSuccess { _actionBanner.value = "تم تحديث الملف الشخصي" }
                .onFailure { err -> _actionBanner.value = "فشل التحديث: ${err.localizedMessage}" }
        }
    }
}
