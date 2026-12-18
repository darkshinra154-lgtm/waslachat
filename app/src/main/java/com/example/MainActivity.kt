package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsTabScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.CommunitiesTabScreen
import com.example.ui.screens.SettingsAndServerScreen
import com.example.ui.screens.UpdatesTabScreen
import com.example.ui.theme.WasilChatTheme
import com.example.ui.theme.WasilEmerald
import com.example.ui.theme.WasilEmeraldDark
import com.example.ui.viewmodel.WasilUiState
import com.example.ui.viewmodel.WasilViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WasilViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WasilChatTheme(darkTheme = uiState.isDarkTheme) {
                    WasilAppRoot(uiState = uiState, viewModel = viewModel)
                }
            }
        }
    }
}

private data class MainTabItem(val title: String, val icon: ImageVector, val testTag: String)

@Composable
private fun WasilAppRoot(uiState: WasilUiState, viewModel: WasilViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(uiState.errorBanner) {
        if (uiState.isSignedIn) {
            uiState.errorBanner?.let {
                snackbarHostState.showSnackbar(it)
                viewModel.clearError()
            }
        }
    }

    if (!uiState.isSignedIn) {
        AuthScreen(
            uiState = uiState,
            onCheckServer = { viewModel.checkNodeServerHealth(it) },
            onServerAuth = { url, name, id, pass, isReg ->
                viewModel.authenticateWithNodeServer(url, name, id, pass, isReg)
            },
            onEnterLocal = { name, handle -> viewModel.enterLocalWorkspace(name, handle) },
            onDismissError = { viewModel.clearError() },
            onNotify = { viewModel.showMessage(it) }
        )
        return
    }

    if (uiState.activeCall != null) {
        ActiveCallOverlay(
            call = uiState.activeCall,
            onEndCall = { viewModel.endActiveCall() }
        )
        return
    }

    if (uiState.showSettingsScreen) {
        SettingsAndServerScreen(
            uiState = uiState,
            starredMessages = viewModel.exportStarredMessages(),
            onBack = { viewModel.closeSettingsScreen() },
            onUpdateProfile = { name, about -> viewModel.updateProfile(name, about) },
            onUpdatePrivacy = { viewModel.updatePrivacySettings(it) },
            onToggleTheme = { viewModel.toggleTheme() },
            onSetWallpaper = { viewModel.setWallpaperPreset(it) },
            onSetFontScale = { viewModel.setFontScale(it) },
            onSyncNow = { viewModel.syncFromNodeServer(showSpinner = true) },
            onSignOut = { viewModel.signOut() },
            onNotify = { viewModel.showMessage(it) }
        )
        return
    }

    MainWhatsAppShell(
        uiState = uiState,
        viewModel = viewModel,
        snackbarHostState = snackbarHostState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWhatsAppShell(
    uiState: WasilUiState,
    viewModel: WasilViewModel,
    snackbarHostState: SnackbarHostState
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewChatDialog by remember { mutableStateOf(false) }

    val unreadChatsCount = remember(uiState.chats, uiState.archivedChatIds) {
        uiState.chats.count { it.unreadCount > 0L && it.id !in uiState.archivedChatIds }
    }

    val tabs = remember {
        listOf(
            MainTabItem("الدردشات", Icons.Default.Chat, "tab_chats"),
            MainTabItem("المستجدات", Icons.Default.Update, "tab_updates"),
            MainTabItem("المجتمعات", Icons.Default.Groups, "tab_communities"),
            MainTabItem("المكالمات", Icons.Default.Call, "tab_calls")
        )
    }

    val selectedChat = remember(uiState.selectedChatId, uiState.chats) {
        uiState.chats.firstOrNull { it.id == uiState.selectedChatId }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        if (!isWideScreen && selectedChat != null) {
            ChatRoomScreen(
                uiState = uiState,
                chat = selectedChat,
                messages = uiState.messagesByChat[selectedChat.id].orEmpty(),
                onBack = { viewModel.closeChat() },
                onSendMessage = { txt, type, media, sec, reply ->
                    viewModel.sendMessage(selectedChat.id, txt, type, media, sec, reply)
                },
                onSendPoll = { q, opts -> viewModel.sendPoll(selectedChat.id, q, opts) },
                onSendLocation = { t, a, c -> viewModel.sendLocation(selectedChat.id, t, a, c) },
                onSendContact = { n, p, nt -> viewModel.sendContact(selectedChat.id, n, p, nt) },
                onForwardMessage = { m, dest -> viewModel.forwardMessage(m, dest) },
                onEditMessage = { id, txt -> viewModel.editMessage(selectedChat.id, id, txt) },
                onDeleteMessage = { id -> viewModel.deleteMessage(selectedChat.id, id) },
                onVotePoll = { id, idx -> viewModel.votePoll(selectedChat.id, id, idx) },
                onReactMessage = { id, e -> viewModel.reactToMessage(selectedChat.id, id, e) },
                onToggleStar = { id -> viewModel.toggleStarMessage(id) },
                onStartCall = { type -> viewModel.startCall(selectedChat.title, selectedChat.id, type) },
                onTogglePin = { viewModel.toggleChatPin(selectedChat) },
                onToggleMute = { viewModel.toggleChatMute(selectedChat) },
                onClearChat = { viewModel.clearChatMessages(selectedChat.id) },
                onSetDisappearing = { h -> viewModel.setChatDisappearingTimer(selectedChat.id, h) },
                onSetWallpaper = { wp -> viewModel.setWallpaperPreset(wp) },
                onReportChat = { reason -> viewModel.reportChat(selectedChat.id, reason) },
                onNotify = { viewModel.showMessage(it) }
            )
            return@BoxWithConstraints
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Text(
                            text = when (selectedTab) {
                                0 -> "WasilChat"
                                1 -> "المستجدات"
                                2 -> "المجتمعات"
                                else -> "المكالمات"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    actions = {
                        if (uiState.isNodeServerMode) {
                            IconButton(
                                onClick = { viewModel.syncFromNodeServer(showSpinner = true) },
                                modifier = Modifier.testTag("topbar_sync_button")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = "مزامنة الخادم", tint = WasilEmerald)
                            }
                        }
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("topbar_theme_toggle")
                        ) {
                            Icon(
                                if (uiState.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "تبديل المظهر"
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openSettingsScreen() },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "الإعدادات والخادم")
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEachIndexed { idx, item ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 0 && unreadChatsCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadChatsCount.toString()) } }) {
                                            Icon(item.icon, contentDescription = item.title)
                                        }
                                    } else {
                                        Icon(item.icon, contentDescription = item.title)
                                    }
                                },
                                label = { Text(item.title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == 0) {
                    FloatingActionButton(
                        onClick = { showNewChatDialog = true },
                        containerColor = WasilEmerald,
                        contentColor = WasilEmeraldDark,
                        modifier = Modifier.testTag("new_chat_fab")
                    ) {
                        Icon(Icons.Default.AddComment, contentDescription = "محادثة جديدة")
                    }
                }
            }
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (isWideScreen) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(Modifier.size(12.dp))
                        tabs.forEachIndexed { idx, item ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(item.icon, contentDescription = item.title) },
                                label = { Text(item.title) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Surface(
                        color = if (uiState.isNodeServerMode)
                            WasilEmerald.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openSettingsScreen() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (uiState.isNodeServerMode) WasilEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (uiState.isNodeServerMode) "خادم Node.js متصل • ${uiState.nodeServerUrl}"
                                    else "الوضع المحلي الفوري • اضغط للإعدادات والربط بخادم Node.js",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    when (selectedTab) {
                        0 -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = if (isWideScreen) Modifier.weight(0.42f) else Modifier.fillMaxSize()) {
                                    ChatsTabScreen(
                                        uiState = uiState,
                                        searchQuery = searchQuery,
                                        onSearchChange = { searchQuery = it },
                                        onChatClick = { viewModel.openChat(it) },
                                        onTogglePin = { viewModel.toggleChatPin(it) },
                                        onToggleMute = { viewModel.toggleChatMute(it) },
                                        onToggleFavorite = { viewModel.toggleFavoriteChat(it) },
                                        onToggleArchive = { viewModel.toggleArchiveChat(it) },
                                        onMarkUnread = { viewModel.markChatUnread(it) },
                                        onDeleteChat = { viewModel.deleteChat(it) },
                                        showNewChatDialog = showNewChatDialog,
                                        onDismissNewChatDialog = { showNewChatDialog = false },
                                        onCreateChat = { title, type, peer -> viewModel.createChat(title, type, peer) }
                                    )
                                }
                                if (isWideScreen) {
                                    Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                                        if (selectedChat != null) {
                                            ChatRoomScreen(
                                                uiState = uiState,
                                                chat = selectedChat,
                                                messages = uiState.messagesByChat[selectedChat.id].orEmpty(),
                                                onBack = { viewModel.closeChat() },
                                                onSendMessage = { txt, type, media, sec, reply ->
                                                    viewModel.sendMessage(selectedChat.id, txt, type, media, sec, reply)
                                                },
                                                onSendPoll = { q, opts -> viewModel.sendPoll(selectedChat.id, q, opts) },
                                                onSendLocation = { t, a, c -> viewModel.sendLocation(selectedChat.id, t, a, c) },
                                                onSendContact = { n, p, nt -> viewModel.sendContact(selectedChat.id, n, p, nt) },
                                                onForwardMessage = { m, dest -> viewModel.forwardMessage(m, dest) },
                                                onEditMessage = { id, txt -> viewModel.editMessage(selectedChat.id, id, txt) },
                                                onDeleteMessage = { id -> viewModel.deleteMessage(selectedChat.id, id) },
                                                onVotePoll = { id, idx -> viewModel.votePoll(selectedChat.id, id, idx) },
                                                onReactMessage = { id, e -> viewModel.reactToMessage(selectedChat.id, id, e) },
                                                onToggleStar = { id -> viewModel.toggleStarMessage(id) },
                                                onStartCall = { type -> viewModel.startCall(selectedChat.title, selectedChat.id, type) },
                                                onTogglePin = { viewModel.toggleChatPin(selectedChat) },
                                                onToggleMute = { viewModel.toggleChatMute(selectedChat) },
                                                onClearChat = { viewModel.clearChatMessages(selectedChat.id) },
                                                onSetDisappearing = { h -> viewModel.setChatDisappearingTimer(selectedChat.id, h) },
                                                onSetWallpaper = { wp -> viewModel.setWallpaperPreset(wp) },
                                                onReportChat = { reason -> viewModel.reportChat(selectedChat.id, reason) },
                                                onNotify = { viewModel.showMessage(it) }
                                            )
                                        } else {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Text("اختر محادثة لعرضها", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> UpdatesTabScreen(
                            uiState = uiState,
                            onPostStatus = { cap, hex -> viewModel.postStatus(cap, hex) },
                            onViewStatus = { viewModel.markStatusViewed(it) },
                            onReplyStatus = { st, txt -> viewModel.replyToStatus(st, txt) },
                            onToggleFollowChannel = { viewModel.toggleFollowChannel(it) }
                        )
                        2 -> CommunitiesTabScreen(
                            uiState = uiState,
                            onOpenChat = { id ->
                                viewModel.openChat(id)
                                selectedTab = 0
                            },
                            onCreateCommunity = { name, desc -> viewModel.createCommunity(name, desc) }
                        )
                        3 -> CallsTabScreen(
                            uiState = uiState,
                            onStartCall = { name, id, type -> viewModel.startCall(name, id, type) },
                            onNotify = { viewModel.showMessage(it) }
                        )
                    }
                }
            }
        }
    }
}
