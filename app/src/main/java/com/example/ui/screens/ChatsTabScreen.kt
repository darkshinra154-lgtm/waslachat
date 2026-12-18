package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Chat
import com.example.data.model.ChatType
import com.example.data.model.formatChatTimestamp
import com.example.ui.theme.ReadTickBlue
import com.example.ui.theme.WasilEmerald
import com.example.ui.theme.WasilEmeraldDark
import com.example.ui.viewmodel.WasilUiState

private enum class ChatFilter(val label: String) {
    ALL("الكل"),
    UNREAD("غير مقروءة"),
    FAVORITES("المفضلة"),
    GROUPS("المجموعات"),
    ARCHIVED("الأرشيف")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsTabScreen(
    uiState: WasilUiState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onChatClick: (String) -> Unit,
    onTogglePin: (Chat) -> Unit,
    onToggleMute: (Chat) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onMarkUnread: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    showNewChatDialog: Boolean,
    onDismissNewChatDialog: () -> Unit,
    onCreateChat: (title: String, type: ChatType, peerName: String) -> Unit
) {
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var menuChatId by remember { mutableStateOf<String?>(null) }

    val archivedCount by remember(uiState.chats, uiState.archivedChatIds) {
        derivedStateOf { uiState.chats.count { it.id in uiState.archivedChatIds } }
    }

    val filteredChats by remember(
        uiState.chats,
        searchQuery,
        activeFilter,
        uiState.favoriteChatIds,
        uiState.archivedChatIds
    ) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            uiState.chats
                .filter { chat ->
                    val inArchive = chat.id in uiState.archivedChatIds
                    val matchesFilter = when (activeFilter) {
                        ChatFilter.ALL -> !inArchive
                        ChatFilter.UNREAD -> !inArchive && chat.unreadCount > 0L
                        ChatFilter.FAVORITES -> !inArchive && chat.id in uiState.favoriteChatIds
                        ChatFilter.GROUPS -> !inArchive && (
                            chat.parsedChatType == ChatType.GROUP ||
                                chat.parsedChatType == ChatType.COMMUNITY
                            )
                        ChatFilter.ARCHIVED -> inArchive
                    }
                    val matchesSearch = q.isEmpty() ||
                        chat.title.lowercase().contains(q) ||
                        chat.lastMessageText.lowercase().contains(q) ||
                        chat.peerName.lowercase().contains(q)
                    matchesFilter && matchesSearch
                }
                .sortedWith(compareByDescending<Chat> { it.pinned }.thenByDescending { it.updatedAtMs })
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // WhatsApp-style pill search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("ابحث في الدردشات والرسائل...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("chats_search_input")
        )

        // WhatsApp Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            items(ChatFilter.entries) { filter ->
                val count = when (filter) {
                    ChatFilter.UNREAD -> uiState.chats.count { it.unreadCount > 0L && it.id !in uiState.archivedChatIds }
                    ChatFilter.ARCHIVED -> archivedCount
                    else -> 0
                }
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = {
                        Text(
                            if (count > 0) "${filter.label} ($count)" else filter.label,
                            fontWeight = if (activeFilter == filter) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }
        }

        // Archived row shortcut when on ALL filter
        if (activeFilter == ChatFilter.ALL && archivedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { activeFilter = ChatFilter.ARCHIVED })
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(18.dp))
                Text(
                    "الدردشات المؤرشفة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    archivedCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        }

        if (filteredChats.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (activeFilter == ChatFilter.ARCHIVED) "لا توجد محادثات مؤرشفة" else "لا توجد محادثات مطابقة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(filteredChats, key = { it.id }) { chat ->
                    val isSelected = uiState.selectedChatId == chat.id
                    val isFavorite = chat.id in uiState.favoriteChatIds
                    val isArchived = chat.id in uiState.archivedChatIds
                    val isMineLast = chat.lastMessageSenderId == uiState.currentUserId && uiState.currentUserId.isNotBlank()

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else Color.Transparent
                                )
                                .combinedClickable(
                                    onClick = { onChatClick(chat.id) },
                                    onLongClick = { menuChatId = chat.id }
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("chat_item_${chat.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChatAvatarCircle(chat = chat)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = chat.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = formatChatTimestamp(chat.updatedAtMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (chat.unreadCount > 0L) WasilEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (chat.unreadCount > 0L) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isMineLast && uiState.privacySettings.readReceiptsEnabled) {
                                        Icon(
                                            Icons.Default.DoneAll,
                                            contentDescription = "مقروءة",
                                            tint = ReadTickBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = chat.lastMessageText.ifBlank { "اضغط لبدء المحادثة" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isFavorite) {
                                        Icon(
                                            Icons.Default.Favorite,
                                            contentDescription = "مفضلة",
                                            tint = Color(0xFFF43F5E),
                                            modifier = Modifier.size(15.dp).padding(end = 2.dp)
                                        )
                                    }
                                    if (chat.muted) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.VolumeOff,
                                            contentDescription = "مكتومة",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (chat.pinned) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = "مثبتة",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    if (chat.unreadCount > 0L) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = WasilEmerald,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = chat.unreadCount.toString(),
                                                color = WasilEmeraldDark,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = menuChatId == chat.id,
                            onDismissRequest = { menuChatId = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (chat.pinned) "إلغاء التثبيت" else "تثبيت المحادثة") },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                onClick = {
                                    menuChatId = null
                                    onTogglePin(chat)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (chat.muted) "تفعيل الإشعارات" else "كتم الإشعارات") },
                                leadingIcon = { Icon(Icons.Default.VolumeOff, contentDescription = null) },
                                onClick = {
                                    menuChatId = null
                                    onToggleMute(chat)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة") },
                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                                onClick = {
                                    menuChatId = null
                                    onToggleFavorite(chat.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (chat.unreadCount > 0L) "تمييز كمقروءة" else "تمييز كغير مقروءة") },
                                leadingIcon = { Icon(Icons.Default.MarkChatUnread, contentDescription = null) },
                                onClick = {
                                    menuChatId = null
                                    onMarkUnread(chat.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArchived) "إلغاء الأرشفة" else "أرشفة المحادثة") },
                                leadingIcon = {
                                    Icon(
                                        if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuChatId = null
                                    onToggleArchive(chat.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حذف المحادثة", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuChatId = null
                                    onDeleteChat(chat.id)
                                }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(start = 78.dp, end = 14.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }

    if (showNewChatDialog) {
        var title by remember { mutableStateOf("") }
        var peer by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(ChatType.DIRECT) }
        AlertDialog(
            onDismissRequest = onDismissNewChatDialog,
            title = { Text("بدء محادثة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم المحادثة أو المجموعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_chat_title_input")
                    )
                    OutlinedTextField(
                        value = peer,
                        onValueChange = { peer = it },
                        label = { Text("وصف مختصر / رقم الهاتف (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("نوع المحادثة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    listOf(
                        ChatType.DIRECT to "محادثة فردية",
                        ChatType.GROUP to "مجموعة جديدة",
                        ChatType.CHANNEL to "قناة / قائمة بث",
                        ChatType.NOTES to "ملاحظات محفوظة"
                    ).forEach { (type, lbl) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(onClick = { selectedType = type })
                        ) {
                            RadioButton(selected = selectedType == type, onClick = { selectedType = type })
                            Text(lbl)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateChat(title, selectedType, peer.ifBlank { title })
                            onDismissNewChatDialog()
                        }
                    },
                    modifier = Modifier.testTag("confirm_new_chat_button")
                ) {
                    Text("إنشاء")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissNewChatDialog) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ChatAvatarCircle(chat: Chat) {
    val bgColor = when (chat.parsedChatType) {
        ChatType.NOTES -> Color(0xFF0F766E)
        ChatType.GROUP -> Color(0xFF4F46E5)
        ChatType.COMMUNITY -> Color(0xFF047857)
        ChatType.CHANNEL -> Color(0xFFD97706)
        ChatType.DIRECT -> WasilEmerald.copy(alpha = 0.22f)
    }
    Box(modifier = Modifier.size(52.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            when (chat.parsedChatType) {
                ChatType.NOTES -> Icon(Icons.Default.Bookmark, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                ChatType.GROUP -> Icon(Icons.Default.Group, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                ChatType.COMMUNITY -> Icon(Icons.Default.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                ChatType.CHANNEL -> Icon(Icons.Default.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                ChatType.DIRECT -> Text(
                    text = chat.title.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (chat.parsedChatType == ChatType.DIRECT && (chat.peerName.contains("متصل") || chat.pinned)) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(WasilEmerald)
            )
        }
    }
}
