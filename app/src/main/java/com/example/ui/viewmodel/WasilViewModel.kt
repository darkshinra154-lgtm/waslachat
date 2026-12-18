package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppFontScale
import com.example.data.model.AuditLogEntry
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.CallDirection
import com.example.data.model.CallRecord
import com.example.data.model.CallType
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatType
import com.example.data.model.ChatWallpaperPreset
import com.example.data.model.CommunityInfo
import com.example.data.model.ContactCodec
import com.example.data.model.LocationCodec
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType
import com.example.data.model.ModerationReport
import com.example.data.model.PollCodec
import com.example.data.model.PublicUser
import com.example.data.model.ReportSeverity
import com.example.data.model.SenderRole
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.example.data.model.UserPrivacySettings
import com.example.data.repository.ServerAuthSession
import com.example.data.repository.ServerHealthInfo
import com.example.data.repository.WasilNodeServerClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ActiveCallSession(
    val peerName: String,
    val peerId: String,
    val callType: CallType,
    val startedAtMs: Long
)

data class WasilUiState(
    val isSignedIn: Boolean = false,
    val isLocalMode: Boolean = false,
    val isNodeServerMode: Boolean = false,
    val nodeServerUrl: String = "http://192.168.1.100:3000",
    val nodeServerHealth: ServerHealthInfo? = null,
    val isCheckingNodeServer: Boolean = false,
    val isAdminUser: Boolean = false,
    val isBusyAuth: Boolean = false,
    val isSyncing: Boolean = false,
    val currentUserId: String = "",
    val currentDisplayName: String = "",
    val currentEmail: String = "",
    val privacySettings: UserPrivacySettings = UserPrivacySettings(),
    val wallpaperPreset: ChatWallpaperPreset = ChatWallpaperPreset.DOODLE,
    val fontScale: AppFontScale = AppFontScale.MEDIUM,
    val chats: List<Chat> = emptyList(),
    val communities: List<CommunityInfo> = emptyList(),
    val selectedChatId: String? = null,
    val messagesByChat: Map<String, List<ChatMessage>> = emptyMap(),
    val statuses: List<StatusStory> = emptyList(),
    val viewedStatusIds: Set<String> = emptySet(),
    val broadcasts: List<BroadcastAnnouncement> = emptyList(),
    val calls: List<CallRecord> = emptyList(),
    val reports: List<ModerationReport> = emptyList(),
    val usersDirectory: List<PublicUser> = emptyList(),
    val serverConfig: ServerNodeConfig = ServerNodeConfig(),
    val starredMessageIds: Set<String> = emptySet(),
    val favoriteChatIds: Set<String> = emptySet(),
    val archivedChatIds: Set<String> = emptySet(),
    val disappearingHoursByChat: Map<String, Int> = emptyMap(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val smartSuggestions: List<String> = emptyList(),
    val activeCall: ActiveCallSession? = null,
    val snackbarMessage: String? = null,
    val errorBanner: String? = null,
    val isDarkTheme: Boolean = true,
    val showSettingsScreen: Boolean = false,
    val typingIndicatorText: String? = null
)

private const val PREFS_NAME = "wasilchat_prefs"
private const val KEY_SERVER_URL = "server_url"
private const val KEY_DARK_THEME = "dark_theme"
private const val KEY_WALLPAPER = "wallpaper"
private const val KEY_FONT_SCALE = "font_scale"
private const val KEY_LAST_SEEN = "privacy_last_seen"
private const val KEY_READ_RECEIPTS = "privacy_read_receipts"
private const val KEY_ABOUT = "privacy_about"
private const val KEY_PHONE = "privacy_phone"

class WasilViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadInitialUiState())
    val uiState: StateFlow<WasilUiState> = _uiState.asStateFlow()

    private var serverSession: ServerAuthSession? = null
    private var serverPollJob: Job? = null

    private fun loadInitialUiState(): WasilUiState {
        val savedUrl = prefs.getString(KEY_SERVER_URL, "http://192.168.1.100:3000") ?: "http://192.168.1.100:3000"
        val dark = prefs.getBoolean(KEY_DARK_THEME, true)
        val wpName = prefs.getString(KEY_WALLPAPER, ChatWallpaperPreset.DOODLE.name) ?: ChatWallpaperPreset.DOODLE.name
        val wp = ChatWallpaperPreset.entries.firstOrNull { it.name == wpName } ?: ChatWallpaperPreset.DOODLE
        val fsName = prefs.getString(KEY_FONT_SCALE, AppFontScale.MEDIUM.name) ?: AppFontScale.MEDIUM.name
        val fs = AppFontScale.entries.firstOrNull { it.name == fsName } ?: AppFontScale.MEDIUM
        val privacy = UserPrivacySettings(
            lastSeenVisible = prefs.getBoolean(KEY_LAST_SEEN, true),
            readReceiptsEnabled = prefs.getBoolean(KEY_READ_RECEIPTS, true),
            aboutText = prefs.getString(KEY_ABOUT, "مرحباً، أنا أستخدم WasilChat!") ?: "مرحباً، أنا أستخدم WasilChat!",
            phoneLabel = prefs.getString(KEY_PHONE, "+20 100 000 0000") ?: "+20 100 000 0000"
        )
        return WasilUiState(
            nodeServerUrl = savedUrl,
            isDarkTheme = dark,
            wallpaperPreset = wp,
            fontScale = fs,
            privacySettings = privacy
        )
    }

    private fun currentTimeLabel(): String =
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

    private fun appendAudit(title: String, detail: String) {
        val entry = AuditLogEntry(
            id = UUID.randomUUID().toString(),
            title = title,
            detail = detail,
            timeLabel = currentTimeLabel()
        )
        _uiState.update { it.copy(auditLogs = (listOf(entry) + it.auditLogs).take(40)) }
    }

    private fun computeSmartReplies(messages: List<ChatMessage>): List<String> {
        val lastIncoming = messages.lastOrNull {
            !it.deleted && it.authorUid != _uiState.value.currentUserId && it.parsedMessageType == MessageType.TEXT
        }?.text?.lowercase().orEmpty()
        return when {
            lastIncoming.contains("?") || lastIncoming.contains("؟") ->
                listOf("نعم بالتأكيد!", "دقيقة وأرد عليك", "خليني أراجع وأخبرك")
            lastIncoming.contains("موقع") || lastIncoming.contains("مكان") ->
                listOf("تم استلام الموقع 👍", "في طريقي الآن", "شكراً لك")
            lastIncoming.contains("اجتماع") || lastIncoming.contains("نجتمع") ->
                listOf("مناسب جداً", "ممكن نؤجلها ساعة؟", "سأكون متاحاً")
            lastIncoming.isNotBlank() ->
                listOf("تمام 👍", "شكراً جزيلاً", "ممتاز جداً")
            else -> emptyList()
        }
    }

    // ---------------- Node.js Server Auth & Live Sync ----------------

    fun updateNodeServerUrl(url: String) {
        prefs.edit().putString(KEY_SERVER_URL, url).apply()
        _uiState.update { it.copy(nodeServerUrl = url, errorBanner = null) }
    }

    fun checkNodeServerHealth(url: String = _uiState.value.nodeServerUrl) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingNodeServer = true, nodeServerUrl = url, errorBanner = null) }
            val result = WasilNodeServerClient.checkHealth(url)
            result.onSuccess { info ->
                prefs.edit().putString(KEY_SERVER_URL, url).apply()
                _uiState.update {
                    it.copy(
                        isCheckingNodeServer = false,
                        nodeServerHealth = info,
                        snackbarMessage = "متصل بالخادم: ${info.serverName}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingNodeServer = false,
                        nodeServerHealth = null,
                        errorBanner = err.localizedMessage ?: "تعذر الوصول إلى خادم Node.js"
                    )
                }
            }
        }
    }

    fun authenticateWithNodeServer(
        serverUrl: String,
        displayName: String,
        identifier: String,
        password: String,
        isRegister: Boolean
    ) {
        viewModelScope.launch {
            if (identifier.isBlank() || password.length < 6) {
                _uiState.update { it.copy(errorBanner = "أدخل الحساب وكلمة مرور من 6 أحرف على الأقل.") }
                return@launch
            }
            if (isRegister && displayName.isBlank()) {
                _uiState.update { it.copy(errorBanner = "أدخل الاسم الظاهر لإنشاء الحساب.") }
                return@launch
            }
            _uiState.update { it.copy(isBusyAuth = true, errorBanner = null, nodeServerUrl = serverUrl) }
            val result = WasilNodeServerClient.authenticate(
                rawBaseUrl = serverUrl,
                isRegister = isRegister,
                displayName = displayName,
                identifier = identifier,
                password = password
            )
            result.onSuccess { session ->
                serverSession = session
                prefs.edit().putString(KEY_SERVER_URL, session.baseUrl).apply()
                _uiState.update {
                    it.copy(
                        isSignedIn = true,
                        isLocalMode = false,
                        isNodeServerMode = true,
                        nodeServerUrl = session.baseUrl,
                        isAdminUser = session.isAdmin,
                        isBusyAuth = false,
                        currentUserId = session.userId,
                        currentDisplayName = session.displayName,
                        currentEmail = session.email,
                        snackbarMessage = "تم الاتصال بخادم Node.js بنجاح"
                    )
                }
                syncFromNodeServer(showSpinner = true)
                startNodeServerPolling()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusyAuth = false,
                        errorBanner = err.localizedMessage ?: "تعذر تسجيل الدخول إلى الخادم."
                    )
                }
            }
        }
    }

    fun syncFromNodeServer(showSpinner: Boolean = false) {
        val session = serverSession ?: return
        viewModelScope.launch {
            if (showSpinner) _uiState.update { it.copy(isSyncing = true) }
            val res = WasilNodeServerClient.fetchBootstrap(session)
            res.onSuccess { data ->
                _uiState.update { cur ->
                    val activeChat = cur.selectedChatId
                    val msgs = activeChat?.let { data.messagesByChat[it] }.orEmpty()
                    cur.copy(
                        isSyncing = false,
                        usersDirectory = data.users,
                        communities = data.communities,
                        chats = data.chats,
                        messagesByChat = data.messagesByChat,
                        statuses = data.statuses,
                        broadcasts = data.broadcasts,
                        calls = data.calls,
                        reports = data.reports,
                        serverConfig = data.config,
                        auditLogs = data.auditLogs,
                        smartSuggestions = computeSmartReplies(msgs)
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorBanner = if (showSpinner) err.localizedMessage ?: "تعذرت المزامنة مع الخادم." else it.errorBanner
                    )
                }
            }
        }
    }

    private fun startNodeServerPolling() {
        serverPollJob?.cancel()
        serverPollJob = viewModelScope.launch {
            while (isActive && serverSession != null) {
                delay(3000L)
                syncFromNodeServer(showSpinner = false)
            }
        }
    }

    // ---------------- Local Instant Mode ----------------

    fun enterLocalWorkspace(displayNameInput: String, handleInput: String) {
        serverPollJob?.cancel()
        serverSession = null
        val displayName = displayNameInput.trim().ifBlank { "مستخدم Wasil" }
        val handle = handleInput.trim().ifBlank { "محلي • بدون خادم" }
        val localUid = "local_user"
        val (chats, messages) = LocalWorkspaceSeed.initialChats(localUid, displayName)
        _uiState.update {
            it.copy(
                isSignedIn = true,
                isLocalMode = true,
                isNodeServerMode = false,
                isAdminUser = false,
                isBusyAuth = false,
                currentUserId = localUid,
                currentDisplayName = displayName,
                currentEmail = handle,
                chats = chats,
                communities = LocalWorkspaceSeed.initialCommunities(),
                selectedChatId = null,
                messagesByChat = messages,
                statuses = LocalWorkspaceSeed.initialStatuses(localUid, displayName),
                broadcasts = LocalWorkspaceSeed.initialBroadcasts(),
                usersDirectory = LocalWorkspaceSeed.initialUsers(localUid, displayName, handle),
                calls = LocalWorkspaceSeed.initialCalls(localUid),
                reports = LocalWorkspaceSeed.initialReports(localUid),
                auditLogs = LocalWorkspaceSeed.initialAuditLogs(),
                snackbarMessage = "تم الدخول بالوضع المحلي الفوري — يمكنك ربط خادم Node.js لاحقاً",
                errorBanner = null
            )
        }
    }

    fun signOut() {
        serverPollJob?.cancel()
        serverSession = null
        val savedUrl = _uiState.value.nodeServerUrl
        val dark = _uiState.value.isDarkTheme
        val wp = _uiState.value.wallpaperPreset
        val fs = _uiState.value.fontScale
        val privacy = _uiState.value.privacySettings
        _uiState.value = WasilUiState(
            nodeServerUrl = savedUrl,
            isDarkTheme = dark,
            wallpaperPreset = wp,
            fontScale = fs,
            privacySettings = privacy
        )
    }

    // ---------------- UI Navigation & Preferences ----------------

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        prefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun setWallpaperPreset(preset: ChatWallpaperPreset) {
        prefs.edit().putString(KEY_WALLPAPER, preset.name).apply()
        _uiState.update { it.copy(wallpaperPreset = preset, snackbarMessage = "تم تغيير خلفية الدردشات") }
    }

    fun setFontScale(scale: AppFontScale) {
        prefs.edit().putString(KEY_FONT_SCALE, scale.name).apply()
        _uiState.update { it.copy(fontScale = scale, snackbarMessage = "تم ضبط حجم الخط: ${scale.label}") }
    }

    fun openSettingsScreen() {
        _uiState.update { it.copy(showSettingsScreen = true) }
    }

    fun closeSettingsScreen() {
        _uiState.update { it.copy(showSettingsScreen = false) }
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
    fun clearError() = _uiState.update { it.copy(errorBanner = null) }
    fun showMessage(msg: String) = _uiState.update { it.copy(snackbarMessage = msg) }

    fun updatePrivacySettings(updated: UserPrivacySettings) {
        prefs.edit()
            .putBoolean(KEY_LAST_SEEN, updated.lastSeenVisible)
            .putBoolean(KEY_READ_RECEIPTS, updated.readReceiptsEnabled)
            .putString(KEY_ABOUT, updated.aboutText)
            .putString(KEY_PHONE, updated.phoneLabel)
            .apply()
        _uiState.update { it.copy(privacySettings = updated, snackbarMessage = "تم حفظ إعدادات الخصوصية") }
    }

    fun updateProfile(displayName: String, about: String) {
        val cleanName = displayName.trim().ifBlank { _uiState.value.currentDisplayName }
        val cleanAbout = about.trim().ifBlank { _uiState.value.privacySettings.aboutText }
        val updatedPrivacy = _uiState.value.privacySettings.copy(aboutText = cleanAbout)
        prefs.edit().putString(KEY_ABOUT, cleanAbout).apply()
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.updateProfile(session, cleanName, cleanAbout)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                currentDisplayName = cleanName,
                                privacySettings = updatedPrivacy,
                                snackbarMessage = "تم تحديث الملف الشخصي على الخادم"
                            )
                        }
                        syncFromNodeServer()
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(errorBanner = err.localizedMessage) }
                    }
            }
        } else {
            _uiState.update {
                it.copy(
                    currentDisplayName = cleanName,
                    privacySettings = updatedPrivacy,
                    snackbarMessage = "تم تحديث الملف الشخصي محلياً"
                )
            }
        }
    }

    // ---------------- Chats & Communities ----------------

    fun openChat(chatId: String) {
        val msgs = _uiState.value.messagesByChat[chatId].orEmpty()
        _uiState.update { cur ->
            cur.copy(
                selectedChatId = chatId,
                showSettingsScreen = false,
                chats = cur.chats.map { c -> if (c.id == chatId) c.copy(unreadCount = 0L) else c },
                smartSuggestions = computeSmartReplies(msgs),
                typingIndicatorText = null
            )
        }
    }

    fun closeChat() {
        _uiState.update { it.copy(selectedChatId = null, smartSuggestions = emptyList(), typingIndicatorText = null) }
    }

    fun createChat(title: String, chatType: ChatType, peerName: String = title) {
        val cleanTitle = title.trim().ifBlank { "محادثة جديدة" }
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.createChat(session, cleanTitle, chatType, emptyList(), peerName)
                    .onSuccess { newId ->
                        syncFromNodeServer()
                        openChat(newId)
                        _uiState.update { it.copy(snackbarMessage = "تم إنشاء المحادثة على الخادم") }
                    }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        val now = System.currentTimeMillis()
        val id = "chat_${UUID.randomUUID().toString().take(8)}"
        val chat = Chat(
            id = id,
            title = cleanTitle,
            chatType = chatType.name,
            memberUids = listOf(_uiState.value.currentUserId),
            peerName = peerName,
            createdBy = _uiState.value.currentUserId,
            lastMessageText = "تم إنشاء المحادثة",
            lastMessageSenderId = _uiState.value.currentUserId,
            createdAtMs = now,
            updatedAtMs = now
        )
        _uiState.update {
            it.copy(
                chats = listOf(chat) + it.chats,
                messagesByChat = it.messagesByChat + (id to emptyList()),
                selectedChatId = id,
                snackbarMessage = "تم إنشاء المحادثة"
            )
        }
        appendAudit("محادثة جديدة", cleanTitle)
    }

    fun createCommunity(name: String, description: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cleanDesc = description.trim().ifBlank { "مجتمع للتواصل والإعلانات المنظمة." }
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.createCommunity(session, cleanName, cleanDesc)
                    .onSuccess {
                        syncFromNodeServer(showSpinner = true)
                        _uiState.update { it.copy(snackbarMessage = "تم إنشاء المجتمع على الخادم") }
                    }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        val now = System.currentTimeMillis()
        val chatId = "comm_chat_${UUID.randomUUID().toString().take(6)}"
        val announceChat = Chat(
            id = chatId,
            title = "إعلانات $cleanName",
            chatType = ChatType.COMMUNITY.name,
            memberUids = listOf(_uiState.value.currentUserId),
            peerName = cleanName,
            createdBy = _uiState.value.currentUserId,
            lastMessageText = cleanDesc,
            lastMessageSenderId = _uiState.value.currentUserId,
            createdAtMs = now,
            updatedAtMs = now
        )
        val comm = CommunityInfo(
            id = "comm_${UUID.randomUUID().toString().take(6)}",
            name = cleanName,
            description = cleanDesc,
            announcementChatId = chatId,
            linkedGroupIds = emptyList(),
            memberCount = 1,
            createdBy = _uiState.value.currentUserId,
            createdAtMs = now
        )
        _uiState.update {
            it.copy(
                communities = listOf(comm) + it.communities,
                chats = listOf(announceChat) + it.chats,
                messagesByChat = it.messagesByChat + (chatId to listOf(
                    ChatMessage(
                        id = "sys_${UUID.randomUUID().toString().take(6)}",
                        chatId = chatId,
                        authorUid = _uiState.value.currentUserId,
                        senderName = _uiState.value.currentDisplayName,
                        senderRole = SenderRole.SYSTEM.name,
                        text = "أهلاً بكم في مجتمع \"$cleanName\"! $cleanDesc",
                        messageType = MessageType.SYSTEM.name,
                        status = MessageStatus.READ.name,
                        createdAtMs = now,
                        updatedAtMs = now
                    )
                )),
                snackbarMessage = "تم إنشاء مجتمع \"$cleanName\""
            )
        }
    }

    fun toggleChatPin(chat: Chat) {
        val next = !chat.pinned
        _uiState.update { cur ->
            cur.copy(chats = cur.chats.map { if (it.id == chat.id) it.copy(pinned = next) else it })
        }
        serverSession?.let { session ->
            viewModelScope.launch { WasilNodeServerClient.toggleChatFlags(session, chat.id, pinned = next) }
        }
    }

    fun toggleChatMute(chat: Chat) {
        val next = !chat.muted
        _uiState.update { cur ->
            cur.copy(chats = cur.chats.map { if (it.id == chat.id) it.copy(muted = next) else it })
        }
        serverSession?.let { session ->
            viewModelScope.launch { WasilNodeServerClient.toggleChatFlags(session, chat.id, muted = next) }
        }
    }

    fun toggleFavoriteChat(chatId: String) {
        _uiState.update { cur ->
            val next = if (chatId in cur.favoriteChatIds) cur.favoriteChatIds - chatId else cur.favoriteChatIds + chatId
            cur.copy(favoriteChatIds = next)
        }
    }

    fun toggleArchiveChat(chatId: String) {
        _uiState.update { cur ->
            val archived = chatId in cur.archivedChatIds
            val next = if (archived) cur.archivedChatIds - chatId else cur.archivedChatIds + chatId
            cur.copy(
                archivedChatIds = next,
                snackbarMessage = if (archived) "تم إلغاء أرشفة المحادثة" else "تمت أرشفة المحادثة"
            )
        }
    }

    fun markChatUnread(chatId: String) {
        _uiState.update { cur ->
            cur.copy(
                chats = cur.chats.map { c ->
                    if (c.id == chatId) c.copy(unreadCount = if (c.unreadCount > 0L) 0L else 1L) else c
                }
            )
        }
    }

    fun clearChatMessages(chatId: String) {
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.clearChatMessages(session, chatId)
                    .onSuccess {
                        syncFromNodeServer()
                        _uiState.update { it.copy(snackbarMessage = "تم مسح جميع رسائل المحادثة") }
                    }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        _uiState.update { cur ->
            cur.copy(
                messagesByChat = cur.messagesByChat + (chatId to emptyList()),
                chats = cur.chats.map { if (it.id == chatId) it.copy(lastMessageText = "تم مسح الرسائل") else it },
                snackbarMessage = "تم مسح جميع رسائل المحادثة"
            )
        }
    }

    fun deleteChat(chatId: String) {
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.deleteChat(session, chatId)
                    .onSuccess {
                        if (_uiState.value.selectedChatId == chatId) closeChat()
                        syncFromNodeServer()
                        _uiState.update { it.copy(snackbarMessage = "تم حذف المحادثة") }
                    }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        _uiState.update { cur ->
            cur.copy(
                chats = cur.chats.filterNot { it.id == chatId },
                messagesByChat = cur.messagesByChat - chatId,
                selectedChatId = if (cur.selectedChatId == chatId) null else cur.selectedChatId,
                snackbarMessage = "تم حذف المحادثة"
            )
        }
    }

    fun setChatDisappearingTimer(chatId: String, hours: Int) {
        _uiState.update { cur ->
            cur.copy(
                disappearingHoursByChat = cur.disappearingHoursByChat + (chatId to hours),
                snackbarMessage = if (hours == 0) "تم تعطيل الرسائل المؤقتة" else "تم تفعيل الرسائل المؤقتة"
            )
        }
    }

    // ---------------- Messaging ----------------

    fun sendMessage(
        chatId: String,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        mediaPreview: String? = null,
        voiceDurationSec: Long = 0L,
        replyToText: String? = null,
        forwarded: Boolean = false
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.sendMessage(
                    session = session,
                    chatId = chatId,
                    text = cleanText,
                    messageType = messageType,
                    mediaPreview = mediaPreview,
                    voiceDurationSec = voiceDurationSec,
                    replyToText = replyToText,
                    forwarded = forwarded
                ).onSuccess {
                    syncFromNodeServer()
                }.onFailure { err ->
                    _uiState.update { it.copy(errorBanner = err.localizedMessage ?: "فشل إرسال الرسالة") }
                }
            }
            return
        }
        val now = System.currentTimeMillis()
        val msg = ChatMessage(
            id = "m_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            authorUid = _uiState.value.currentUserId,
            senderName = _uiState.value.currentDisplayName,
            senderRole = SenderRole.USER.name,
            text = cleanText,
            messageType = messageType.name,
            mediaPreview = mediaPreview,
            voiceDurationSec = voiceDurationSec,
            replyToText = replyToText,
            forwarded = forwarded,
            status = MessageStatus.READ.name,
            createdAtMs = now,
            updatedAtMs = now
        )
        val preview = when (messageType) {
            MessageType.POLL -> "📊 استطلاع رأي جديد"
            MessageType.VOICE -> "🎤 رسالة صوتية (${voiceDurationSec}ث)"
            MessageType.IMAGE -> "📷 صورة مرفقة"
            MessageType.LOCATION -> "📍 موقع جغرافي"
            MessageType.CONTACT -> "👤 جهة اتصال"
            else -> cleanText.take(90)
        }
        _uiState.update { cur ->
            val updatedList = cur.messagesByChat[chatId].orEmpty() + msg
            cur.copy(
                messagesByChat = cur.messagesByChat + (chatId to updatedList),
                chats = cur.chats.map { c ->
                    if (c.id == chatId) c.copy(lastMessageText = preview, lastMessageSenderId = cur.currentUserId, updatedAtMs = now)
                    else c
                }
            )
        }
    }

    fun sendPoll(chatId: String, question: String, options: List<String>) {
        val encoded = PollCodec.encode(question, options)
        sendMessage(chatId = chatId, text = encoded, messageType = MessageType.POLL)
    }

    fun sendLocation(chatId: String, title: String, address: String, coordinates: String) {
        val encoded = LocationCodec.encode(title, address, coordinates)
        sendMessage(chatId = chatId, text = encoded, messageType = MessageType.LOCATION)
    }

    fun sendContact(chatId: String, fullName: String, phone: String, note: String) {
        val encoded = ContactCodec.encode(fullName, phone, note)
        sendMessage(chatId = chatId, text = encoded, messageType = MessageType.CONTACT)
    }

    fun forwardMessage(message: ChatMessage, targetChatId: String) {
        sendMessage(
            chatId = targetChatId,
            text = message.text,
            messageType = message.parsedMessageType,
            mediaPreview = message.mediaPreview,
            voiceDurationSec = message.voiceDurationSec,
            forwarded = true
        )
        _uiState.update { it.copy(snackbarMessage = "تمت إعادة توجيه الرسالة") }
    }

    fun editMessage(chatId: String, messageId: String, newText: String) {
        val clean = newText.trim()
        if (clean.isBlank()) return
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.editMessage(session, chatId, messageId, clean)
                    .onSuccess { syncFromNodeServer() }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        val now = System.currentTimeMillis()
        _uiState.update { cur ->
            val updated = cur.messagesByChat[chatId].orEmpty().map { m ->
                if (m.id == messageId) m.copy(text = clean, edited = true, updatedAtMs = now) else m
            }
            val last = updated.lastOrNull()
            cur.copy(
                messagesByChat = cur.messagesByChat + (chatId to updated),
                chats = cur.chats.map { c ->
                    if (c.id == chatId && last?.id == messageId) c.copy(lastMessageText = clean.take(90), updatedAtMs = now)
                    else c
                },
                snackbarMessage = "تم تعديل الرسالة"
            )
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.deleteMessage(session, chatId, messageId)
                    .onSuccess { syncFromNodeServer() }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        val now = System.currentTimeMillis()
        _uiState.update { cur ->
            val updated = cur.messagesByChat[chatId].orEmpty().map { m ->
                if (m.id == messageId) {
                    m.copy(deleted = true, text = "تم حذف هذه الرسالة", reaction = null, mediaPreview = null, updatedAtMs = now)
                } else m
            }
            val last = updated.lastOrNull()
            cur.copy(
                messagesByChat = cur.messagesByChat + (chatId to updated),
                chats = cur.chats.map { c ->
                    if (c.id == chatId && last?.id == messageId) c.copy(lastMessageText = "تم حذف هذه الرسالة", updatedAtMs = now)
                    else c
                },
                snackbarMessage = "تم حذف الرسالة"
            )
        }
    }

    fun votePoll(chatId: String, messageId: String, optionIndex: Int) {
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.votePoll(session, chatId, messageId, optionIndex)
                    .onSuccess { syncFromNodeServer() }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        _uiState.update { cur ->
            val updated = cur.messagesByChat[chatId].orEmpty().map { m ->
                if (m.id != messageId) return@map m
                val votes = m.pollVotes.toMutableMap()
                m.myVote?.let { prev ->
                    val prevCount = votes[prev] ?: 0
                    if (prevCount <= 1) votes.remove(prev) else votes[prev] = prevCount - 1
                }
                votes[optionIndex] = (votes[optionIndex] ?: 0) + 1
                m.copy(pollVotes = votes, myVote = optionIndex)
            }
            cur.copy(messagesByChat = cur.messagesByChat + (chatId to updated))
        }
    }

    fun reactToMessage(chatId: String, messageId: String, reaction: String) {
        _uiState.update { cur ->
            val updated = cur.messagesByChat[chatId].orEmpty().map { m ->
                if (m.id == messageId) m.copy(reaction = reaction) else m
            }
            cur.copy(messagesByChat = cur.messagesByChat + (chatId to updated))
        }
        serverSession?.let { session ->
            viewModelScope.launch {
                WasilNodeServerClient.reactToMessage(session, chatId, messageId, reaction)
            }
        }
    }

    fun toggleStarMessage(messageId: String) {
        _uiState.update { cur ->
            val next = if (messageId in cur.starredMessageIds) cur.starredMessageIds - messageId else cur.starredMessageIds + messageId
            cur.copy(
                starredMessageIds = next,
                snackbarMessage = if (messageId in next) "تم تمييز الرسالة بنجمة ⭐" else "تمت إزالة النجمة"
            )
        }
    }

    // ---------------- Statuses, Channels, Calls & Reports ----------------

    fun postStatus(caption: String, bgColorHex: String) {
        val clean = caption.trim()
        if (clean.isBlank()) return
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.postStatus(session, clean, bgColorHex)
                    .onSuccess {
                        syncFromNodeServer()
                        _uiState.update { it.copy(snackbarMessage = "تم نشر حالتك على الخادم") }
                    }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        val now = System.currentTimeMillis()
        val story = StatusStory(
            id = "st_${UUID.randomUUID().toString().take(8)}",
            userId = _uiState.value.currentUserId,
            authorName = _uiState.value.currentDisplayName,
            caption = clean,
            bgColorHex = bgColorHex,
            active = true,
            viewCount = 1L,
            createdAtMs = now,
            updatedAtMs = now
        )
        _uiState.update {
            it.copy(
                statuses = listOf(story) + it.statuses,
                snackbarMessage = "تم نشر الحالة الجديدة"
            )
        }
    }

    fun markStatusViewed(statusId: String) {
        val alreadyViewed = statusId in _uiState.value.viewedStatusIds
        _uiState.update { cur ->
            cur.copy(
                viewedStatusIds = cur.viewedStatusIds + statusId,
                statuses = cur.statuses.map { s ->
                    if (!alreadyViewed && s.id == statusId) s.copy(viewCount = s.viewCount + 1L) else s
                }
            )
        }
        if (!alreadyViewed) {
            serverSession?.let { session ->
                viewModelScope.launch { WasilNodeServerClient.viewStatus(session, statusId) }
            }
        }
    }

    fun replyToStatus(story: StatusStory, replyText: String) {
        val clean = replyText.trim()
        if (clean.isBlank()) return
        val existingChat = _uiState.value.chats.firstOrNull {
            it.title.contains(story.authorName) || it.createdBy == story.userId
        }
        val targetChatId = existingChat?.id ?: _uiState.value.chats.firstOrNull()?.id ?: return
        sendMessage(
            chatId = targetChatId,
            text = clean,
            replyToText = "حالة ${story.authorName}: ${story.caption.take(40)}"
        )
        _uiState.update { it.copy(snackbarMessage = "تم إرسال الرد على الحالة") }
    }

    fun toggleFollowChannel(broadcastId: String) {
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.toggleFollowBroadcast(session, broadcastId)
                    .onSuccess { (following, count) ->
                        _uiState.update { cur ->
                            cur.copy(
                                broadcasts = cur.broadcasts.map { b ->
                                    if (b.id == broadcastId) b.copy(isFollowing = following, followerCount = count) else b
                                }
                            )
                        }
                    }
            }
            return
        }
        _uiState.update { cur ->
            cur.copy(
                broadcasts = cur.broadcasts.map { b ->
                    if (b.id != broadcastId) b
                    else {
                        val next = !b.isFollowing
                        b.copy(isFollowing = next, followerCount = (b.followerCount + if (next) 1 else -1).coerceAtLeast(0))
                    }
                }
            )
        }
    }

    fun startCall(peerName: String, peerId: String, callType: CallType) {
        _uiState.update {
            it.copy(
                activeCall = ActiveCallSession(
                    peerName = peerName,
                    peerId = peerId,
                    callType = callType,
                    startedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun endActiveCall() {
        val call = _uiState.value.activeCall ?: return
        val durationSec = ((System.currentTimeMillis() - call.startedAtMs) / 1000L).coerceAtLeast(1L)
        _uiState.update { it.copy(activeCall = null) }
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.logCall(session, call.peerId, call.peerName, call.callType, CallDirection.OUTGOING, durationSec)
                syncFromNodeServer()
            }
            return
        }
        val rec = CallRecord(
            id = "call_${UUID.randomUUID().toString().take(8)}",
            userId = _uiState.value.currentUserId,
            peerId = call.peerId,
            peerName = call.peerName,
            callType = call.callType.name,
            direction = CallDirection.OUTGOING.name,
            durationSeconds = durationSec,
            createdAtMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(calls = listOf(rec) + it.calls) }
    }

    fun reportChat(chatId: String, reason: String) {
        val clean = reason.trim().ifBlank { "بلاغ محتوى غير مناسب" }
        val session = serverSession
        if (session != null) {
            viewModelScope.launch {
                WasilNodeServerClient.createReport(session, chatId, clean, ReportSeverity.MEDIUM)
                    .onSuccess {
                        syncFromNodeServer()
                        _uiState.update { it.copy(snackbarMessage = "تم إرسال البلاغ إلى لوحة تحكم الويب") }
                    }
                    .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            }
            return
        }
        val now = System.currentTimeMillis()
        _uiState.update { cur ->
            val rep = ModerationReport(
                id = "rep_${UUID.randomUUID().toString().take(8)}",
                reporterUid = cur.currentUserId,
                targetChatId = chatId,
                reason = clean,
                severity = ReportSeverity.MEDIUM.name,
                status = "OPEN",
                createdAtMs = now,
                updatedAtMs = now
            )
            cur.copy(
                reports = listOf(rep) + cur.reports,
                snackbarMessage = "تم تسجيل البلاغ محلياً"
            )
        }
    }

    fun exportStarredMessages(): List<Pair<String, ChatMessage>> {
        val starred = _uiState.value.starredMessageIds
        if (starred.isEmpty()) return emptyList()
        val titlesById = _uiState.value.chats.associate { it.id to it.title }
        return _uiState.value.messagesByChat.flatMap { (chatId, list) ->
            val title = titlesById[chatId] ?: "محادثة"
            list.filter { it.id in starred && !it.deleted }.map { title to it }
        }
    }

    override fun onCleared() {
        serverPollJob?.cancel()
        super.onCleared()
    }
}
