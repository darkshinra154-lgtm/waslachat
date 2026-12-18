package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.UiState
import com.example.core.authStateFlow
import android.content.Intent
import android.net.Uri
import com.example.core.configureAppCheck
import com.example.core.signOut
import com.example.data.model.Chat
import com.example.data.model.DisappearingDuration
import com.example.data.repository.ServerAuthSession
import com.example.data.repository.WasilAiRepository
import com.example.data.repository.WasilFirestoreRepository
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsTabScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.ControlPanelScreen
import com.example.ui.screens.UpdatesTabScreen
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.WasilChatTheme
import com.example.ui.theme.WasilEmerald
import com.example.ui.viewmodel.WasilViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHATS("الدردشات", Icons.Filled.Chat, Icons.Outlined.Chat, "tab_chats"),
    UPDATES("المستجدات", Icons.Filled.Update, Icons.Outlined.Update, "tab_updates"),
    CALLS("المكالمات", Icons.Filled.Call, Icons.Outlined.Call, "tab_calls"),
    CONTROL("لوحة التحكم", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "tab_control")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkThemeOverride by remember { mutableStateOf<Boolean?>(null) }
            val useDark = darkThemeOverride ?: systemDark

            WasilChatTheme(darkTheme = useDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent(
                        isDarkTheme = useDark,
                        onToggleTheme = { darkThemeOverride = !useDark }
                    )
                }
            }
        }
    }
}

@Composable
fun AppContent(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var localSession by remember { mutableStateOf<Pair<String, String>?>(null) }
    var serverSession by remember { mutableStateOf<ServerAuthSession?>(null) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            localSession = null
            serverSession = null
        }
    }

    when {
        serverSession != null -> {
            val session = serverSession!!
            val sessionKey = "srv_${session.userId}_${session.baseUrl}"
            key(sessionKey) {
                val viewModel: WasilViewModel = viewModel(
                    key = sessionKey,
                    factory = viewModelFactory {
                        initializer {
                            WasilViewModel(
                                firestoreRepo = null,
                                aiRepo = WasilAiRepository(),
                                currentUserId = session.userId,
                                auth = null,
                                isLocalMode = false,
                                serverSession = session
                            )
                        }
                    }
                )
                WasilMainShell(
                    currentUserId = session.userId,
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onExitLocalMode = { serverSession = null }
                )
            }
        }
        currentUser != null -> {
            val uid = currentUser!!.uid
            key(uid) {
                val viewModel: WasilViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            WasilViewModel(
                                firestoreRepo = WasilFirestoreRepository(db, auth),
                                aiRepo = WasilAiRepository(),
                                currentUserId = uid,
                                auth = auth,
                                isLocalMode = false
                            )
                        }
                    }
                )
                WasilMainShell(
                    currentUserId = uid,
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onExitLocalMode = {}
                )
            }
        }
        localSession != null -> {
            val (displayName, handle) = localSession!!
            val sessionKey = "local_${displayName}_$handle"
            key(sessionKey) {
                val viewModel: WasilViewModel = viewModel(
                    key = sessionKey,
                    factory = viewModelFactory {
                        initializer {
                            WasilViewModel(
                                firestoreRepo = null,
                                aiRepo = WasilAiRepository(),
                                currentUserId = "local_user",
                                auth = null,
                                isLocalMode = true,
                                localDisplayName = displayName,
                                localHandle = handle
                            )
                        }
                    }
                )
                WasilMainShell(
                    currentUserId = "local_user",
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onExitLocalMode = { localSession = null }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { },
                onEnterLocalMode = { name, handle ->
                    localSession = name to handle
                },
                onEnterServerMode = { session ->
                    serverSession = session
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WasilMainShell(
    currentUserId: String,
    viewModel: WasilViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onExitLocalMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val publicUsersState by viewModel.publicUsersState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val broadcastsState by viewModel.broadcastsState.collectAsStateWithLifecycle()
    val callLogsState by viewModel.callLogsState.collectAsStateWithLifecycle()
    val serverConfigState by viewModel.serverConfigState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val selectedMessagesState by viewModel.selectedMessagesState.collectAsStateWithLifecycle()
    val smartReplies by viewModel.smartReplies.collectAsStateWithLifecycle()
    val aiStreamingText by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val chatSummaryState by viewModel.chatSummaryState.collectAsStateWithLifecycle()
    val translatedMessages by viewModel.translatedMessages.collectAsStateWithLifecycle()
    val starredMessageIds by viewModel.starredMessageIds.collectAsStateWithLifecycle()
    val archivedChatIds by viewModel.archivedChatIds.collectAsStateWithLifecycle()
    val disappearingByChat by viewModel.disappearingByChat.collectAsStateWithLifecycle()
    val pollVotesByMessageId by viewModel.pollVotesByMessageId.collectAsStateWithLifecycle()
    val userPollChoice by viewModel.userPollChoice.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val moderationTestState by viewModel.moderationTestState.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionBanner) {
        if (!actionBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionBanner!!)
            viewModel.clearActionBanner()
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val activeTab = MainTab.entries[selectedTabIndex]

    val chatsList = (chatsState as? UiState.Success)?.data.orEmpty()
    val selectedChat: Chat? = chatsList.firstOrNull { it.id == selectedChatId }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp

        // Compact phone full-screen ChatRoom mode
        if (!isExpandedWidth && selectedChat != null) {
            ChatRoomScreen(
                chat = selectedChat,
                messagesState = selectedMessagesState,
                currentUserId = currentUserId,
                smartReplies = smartReplies,
                aiStreamingText = aiStreamingText,
                aiLoading = aiLoading,
                chatSummaryState = chatSummaryState,
                translatedMessages = translatedMessages,
                starredMessageIds = starredMessageIds,
                disappearingDuration = disappearingByChat[selectedChat.id] ?: DisappearingDuration.OFF,
                pollVotesByMessageId = pollVotesByMessageId,
                userPollChoice = userPollChoice,
                showBackButton = true,
                onBack = { viewModel.selectChat(null) },
                onSendMessage = { text, type, media, voiceSec, replyTo, bmp, history ->
                    viewModel.sendMessage(selectedChat, text, type, media, voiceSec, replyTo, bmp, history)
                },
                onSendPoll = { q, opts -> viewModel.sendPoll(selectedChat, q, opts) },
                onVotePoll = { msgId, idx -> viewModel.votePoll(msgId, idx) },
                onToggleStar = { msgId -> viewModel.toggleStarMessage(msgId) },
                onSetDisappearing = { dur -> viewModel.setDisappearingDuration(selectedChat.id, dur) },
                onReact = { msgId, emoji -> viewModel.reactToMessage(selectedChat.id, msgId, emoji) },
                onTranslate = { msg -> viewModel.translateMessage(msg) },
                onSummarize = { msgs -> viewModel.summarizeChat(msgs) },
                onDismissSummary = { viewModel.dismissSummary() },
                onTogglePin = { viewModel.togglePin(selectedChat) },
                onToggleMute = { viewModel.toggleMute(selectedChat) },
                onStartCall = { callType -> viewModel.startCall(selectedChat.id, selectedChat.title, callType) },
                onReportChat = { reason, severity -> viewModel.createReport(selectedChat.id, reason, severity) }
            )
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "WasilChat",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = WasilEmerald
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = activeTab.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "تبديل المظهر"
                                )
                            }
                            IconButton(
                                onClick = { selectedTabIndex = MainTab.CONTROL.ordinal },
                                modifier = Modifier.testTag("quick_control_panel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "لوحة التحكم والخادم",
                                    tint = if (activeTab == MainTab.CONTROL) WasilEmerald else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        windowInsets = WindowInsets.statusBars
                    )
                },
                bottomBar = {
                    if (!isExpandedWidth) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            MainTab.entries.forEachIndexed { index, tab ->
                                val selected = selectedTabIndex == index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTabIndex = index },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (viewModel.isServerMode) {
                        val baseUrl = viewModel.serverSession?.baseUrl.orEmpty()
                        Surface(
                            color = WasilEmerald.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "متصل بخادم Node.js + قاعدة JSON",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
                                    TextButton(onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(baseUrl)))
                                        }
                                    }) {
                                        Text("فتح الموقع", color = WasilEmerald)
                                    }
                                }
                                TextButton(onClick = onExitLocalMode) {
                                    Text("خروج")
                                }
                            }
                        }
                    } else if (viewModel.isLocalMode) {
                        Surface(
                            color = AmberWarn.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.OfflineBolt,
                                    contentDescription = null,
                                    tint = AmberWarn
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "الوضع المحلي نشط (معزول عن السحابة)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onExitLocalMode,
                                    modifier = Modifier.testTag("banner_connect_cloud_button")
                                ) {
                                    Text("تسجيل بـ Google", color = WasilEmerald)
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (isExpandedWidth) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MainTab.entries.forEachIndexed { index, tab ->
                                    val selected = selectedTabIndex == index
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTabIndex = index },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (activeTab) {
                                MainTab.CHATS -> {
                                    if (isExpandedWidth) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                                                ChatsTabScreen(
                                                    chatsState = chatsState,
                                                    publicUsersState = publicUsersState,
                                                    broadcastsState = broadcastsState,
                                                    currentUserId = currentUserId,
                                                    selectedChatId = selectedChatId,
                                                    archivedChatIds = archivedChatIds,
                                                    onToggleArchive = { viewModel.toggleArchiveChat(it) },
                                                    onSelectChat = { viewModel.selectChat(it.id) },
                                                    onCreateChat = { title, type, members, peer ->
                                                        viewModel.createNewChat(title, type, members, peer) { newId ->
                                                            viewModel.selectChat(newId)
                                                        }
                                                    }
                                                )
                                            }
                                            Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                                                if (selectedChat != null) {
                                                    ChatRoomScreen(
                                                        chat = selectedChat,
                                                        messagesState = selectedMessagesState,
                                                        currentUserId = currentUserId,
                                                        smartReplies = smartReplies,
                                                        aiStreamingText = aiStreamingText,
                                                        aiLoading = aiLoading,
                                                        chatSummaryState = chatSummaryState,
                                                        translatedMessages = translatedMessages,
                                                        starredMessageIds = starredMessageIds,
                                                        disappearingDuration = disappearingByChat[selectedChat.id] ?: DisappearingDuration.OFF,
                                                        pollVotesByMessageId = pollVotesByMessageId,
                                                        userPollChoice = userPollChoice,
                                                        showBackButton = false,
                                                        onBack = { viewModel.selectChat(null) },
                                                        onSendMessage = { text, type, media, voiceSec, replyTo, bmp, history ->
                                                            viewModel.sendMessage(selectedChat, text, type, media, voiceSec, replyTo, bmp, history)
                                                        },
                                                        onSendPoll = { q, opts -> viewModel.sendPoll(selectedChat, q, opts) },
                                                        onVotePoll = { msgId, idx -> viewModel.votePoll(msgId, idx) },
                                                        onToggleStar = { msgId -> viewModel.toggleStarMessage(msgId) },
                                                        onSetDisappearing = { dur -> viewModel.setDisappearingDuration(selectedChat.id, dur) },
                                                        onReact = { msgId, emoji -> viewModel.reactToMessage(selectedChat.id, msgId, emoji) },
                                                        onTranslate = { msg -> viewModel.translateMessage(msg) },
                                                        onSummarize = { msgs -> viewModel.summarizeChat(msgs) },
                                                        onDismissSummary = { viewModel.dismissSummary() },
                                                        onTogglePin = { viewModel.togglePin(selectedChat) },
                                                        onToggleMute = { viewModel.toggleMute(selectedChat) },
                                                        onStartCall = { callType -> viewModel.startCall(selectedChat.id, selectedChat.title, callType) },
                                                        onReportChat = { reason, severity -> viewModel.createReport(selectedChat.id, reason, severity) }
                                                    )
                                                } else {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "اختر محادثة لبدء التواصل الذكي",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        ChatsTabScreen(
                                            chatsState = chatsState,
                                            publicUsersState = publicUsersState,
                                            broadcastsState = broadcastsState,
                                            currentUserId = currentUserId,
                                            selectedChatId = selectedChatId,
                                            archivedChatIds = archivedChatIds,
                                            onToggleArchive = { viewModel.toggleArchiveChat(it) },
                                            onSelectChat = { viewModel.selectChat(it.id) },
                                            onCreateChat = { title, type, members, peer ->
                                                viewModel.createNewChat(title, type, members, peer) { newId ->
                                                    viewModel.selectChat(newId)
                                                }
                                            }
                                        )
                                    }
                                }
                                MainTab.UPDATES -> UpdatesTabScreen(
                                    statusesState = statusesState,
                                    broadcastsState = broadcastsState,
                                    onPostStatus = { caption, hex -> viewModel.postStatus(caption, hex) },
                                    onViewStatus = { viewModel.markStatusViewed(it.id) }
                                )
                                MainTab.CALLS -> CallsTabScreen(
                                    callLogsState = callLogsState,
                                    publicUsersState = publicUsersState,
                                    currentUserId = currentUserId,
                                    onStartCall = { id, name, type -> viewModel.startCall(id, name, type) }
                                )
                                MainTab.CONTROL -> ControlPanelScreen(
                                    isAdminOperator = viewModel.isAdminOperator,
                                    isLocalMode = viewModel.isLocalMode,
                                    serverBaseUrl = viewModel.serverSession?.baseUrl,
                                    currentUserId = currentUserId,
                                    chatsState = chatsState,
                                    publicUsersState = publicUsersState,
                                    statusesState = statusesState,
                                    broadcastsState = broadcastsState,
                                    reportsState = reportsState,
                                    auditLogs = auditLogs,
                                    serverConfigState = serverConfigState,
                                    moderationTestState = moderationTestState,
                                    onSaveServerConfig = { viewModel.saveServerConfig(it) },
                                    onPublishBroadcast = { ch, t, b, p -> viewModel.publishBroadcast(ch, t, b, p) },
                                    onTestAiModeration = { s, k -> viewModel.testAiModeration(s, k) },
                                    onUpdateReportStatus = { id, st -> viewModel.updateReportStatus(id, st) },
                                    onToggleUserVerified = { viewModel.toggleUserVerified(it) },
                                    onToggleUserBanned = { viewModel.toggleUserBanned(it) },
                                    onUpdateOwnProfile = { n, a -> viewModel.updateProfile(n, a) },
                                    onExitLocalToSignIn = onExitLocalMode,
                                    onSignOut = {
                                        if (viewModel.isLocalMode || viewModel.isServerMode) {
                                            onExitLocalMode()
                                        } else {
                                            signOut(credentialManager, scope)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeCall != null) {
            ActiveCallOverlay(
                session = activeCall!!,
                onEndCall = { viewModel.endCall() }
            )
        }
    }
}
