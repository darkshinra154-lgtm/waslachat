package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.Chat
import com.example.data.model.ChatType
import com.example.data.model.PublicUser
import com.example.ui.theme.AiAccent
import com.example.ui.theme.ReadTickBlue
import com.example.ui.theme.WasilEmerald
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

enum class ChatFilter(val label: String) {
    ALL("الكل"),
    UNREAD("غير مقروءة"),
    AI("الذكاء الاصطناعي"),
    GROUPS("المجموعات"),
    PINNED("المثبتة"),
    ARCHIVED("الأرشيف")
}

@Composable
fun ChatsTabScreen(
    chatsState: UiState<List<Chat>>,
    publicUsersState: UiState<List<PublicUser>>,
    broadcastsState: UiState<List<BroadcastAnnouncement>>,
    currentUserId: String,
    selectedChatId: String?,
    archivedChatIds: Set<String>,
    onToggleArchive: (String) -> Unit,
    onSelectChat: (Chat) -> Unit,
    onCreateChat: (title: String, type: ChatType, members: List<String>, peerName: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var showNewChatDialog by remember { mutableStateOf(false) }

    val latestBroadcast = (broadcastsState as? UiState.Success)?.data?.firstOrNull()
    val allChats = (chatsState as? UiState.Success)?.data.orEmpty()
    val unreadTotal = allChats.count { it.unreadCount > 0L && it.id !in archivedChatIds }
    val aiCount = allChats.count { it.parsedChatType == ChatType.AI }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewChatDialog = true },
                containerColor = WasilEmerald,
                contentColor = Color(0xFF002117),
                modifier = Modifier.testTag("new_chat_fab")
            ) {
                Icon(Icons.Default.AddComment, contentDescription = "محادثة جديدة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Compact summary strip
            if (chatsState is UiState.Success && allChats.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStatPill("المحادثات: ${allChats.size - archivedChatIds.size}", WasilEmerald)
                    QuickStatPill("غير مقروء: $unreadTotal", Color(0xFF0EA5E9))
                    QuickStatPill("AI: $aiCount", AiAccent)
                }
            }

            // Search toggle row + filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث في المحادثات...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = {
                                searchQuery = ""
                                showSearchBar = false
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "إغلاق البحث")
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chats_search_input")
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChatFilter.entries.forEach { filter ->
                            val label = if (filter == ChatFilter.ARCHIVED && archivedChatIds.isNotEmpty()) {
                                "${filter.label} (${archivedChatIds.size})"
                            } else filter.label
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSearchBar = true },
                        modifier = Modifier.testTag("chats_search_toggle")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "بحث")
                    }
                }
            }

            // Live Broadcast Banner
            if (latestBroadcast != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "إعلان الخادم",
                            tint = WasilEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${latestBroadcast.channelName}: ${latestBroadcast.title}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = latestBroadcast.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (chatsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = WasilEmerald)
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chatsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    val filteredChats = remember(chatsState.data, searchQuery, activeFilter, archivedChatIds) {
                        chatsState.data.filter { chat ->
                            val isArchived = chat.id in archivedChatIds
                            val matchesSearch = searchQuery.isBlank() ||
                                chat.title.contains(searchQuery, ignoreCase = true) ||
                                chat.lastMessageText.contains(searchQuery, ignoreCase = true)
                            val matchesFilter = when (activeFilter) {
                                ChatFilter.ALL -> !isArchived
                                ChatFilter.UNREAD -> !isArchived && chat.unreadCount > 0L
                                ChatFilter.AI -> !isArchived && chat.parsedChatType == ChatType.AI
                                ChatFilter.GROUPS -> !isArchived && chat.parsedChatType == ChatType.GROUP
                                ChatFilter.PINNED -> !isArchived && chat.pinned
                                ChatFilter.ARCHIVED -> isArchived
                            }
                            matchesSearch && matchesFilter
                        }
                    }

                    if (filteredChats.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (activeFilter == ChatFilter.ARCHIVED) Icons.Default.Archive else Icons.Default.AddComment,
                                    contentDescription = null,
                                    tint = WasilEmerald.copy(alpha = 0.6f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (activeFilter == ChatFilter.ARCHIVED) "الأرشيف فارغ" else "لا توجد محادثات مطابقة",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "اضغط على زر المحادثة الجديدة لبدء دردشة أو مجموعة أو غرفة AI.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(filteredChats, key = { it.id }) { chat ->
                                val isArchived = chat.id in archivedChatIds
                                ChatListRow(
                                    chat = chat,
                                    isSelected = chat.id == selectedChatId,
                                    isArchived = isArchived,
                                    currentUserId = currentUserId,
                                    onToggleArchive = { onToggleArchive(chat.id) },
                                    onClick = { onSelectChat(chat) }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        NewChatDialog(
            publicUsers = (publicUsersState as? UiState.Success)?.data.orEmpty()
                .filter { it.userId != currentUserId && !it.banned },
            onDismiss = { showNewChatDialog = false },
            onCreateDirect = { user ->
                showNewChatDialog = false
                onCreateChat(
                    user.displayName,
                    ChatType.DIRECT,
                    listOf(currentUserId, user.userId),
                    user.displayName
                )
            },
            onCreateGroup = { groupName, selectedUsers ->
                showNewChatDialog = false
                val members = (selectedUsers.map { it.userId } + currentUserId).distinct()
                onCreateChat(
                    groupName,
                    ChatType.GROUP,
                    members,
                    "$groupName (${members.size})"
                )
            },
            onCreateAiTopic = { topicTitle ->
                showNewChatDialog = false
                onCreateChat(
                    topicTitle,
                    ChatType.AI,
                    listOf(currentUserId),
                    "Wasil AI • $topicTitle"
                )
            }
        )
    }
}

@Composable
private fun QuickStatPill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ChatListRow(
    chat: Chat,
    isSelected: Boolean,
    isArchived: Boolean,
    currentUserId: String,
    onToggleArchive: () -> Unit,
    onClick: () -> Unit
) {
    val isAi = chat.parsedChatType == ChatType.AI
    val isGroup = chat.parsedChatType == ChatType.GROUP
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            .testTag("chat_item_${chat.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    if (isAi) Brush.linearGradient(listOf(AiAccent, WasilEmerald))
                    else Brush.linearGradient(listOf(WasilEmerald, Color(0xFF0B3E2F)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    isAi -> Icons.Default.AutoAwesome
                    isGroup -> Icons.Default.Group
                    else -> Icons.Default.Person
                },
                contentDescription = chat.title,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = chat.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAi) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "ذكاء اصطناعي",
                            tint = AiAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = formatTimestampShort(chat.updatedAt ?: chat.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (chat.lastMessageSenderId == currentUserId) {
                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = "تمت القراءة",
                        tint = ReadTickBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = chat.lastMessageText.ifBlank { "ابدأ المراسلة الآن..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (chat.unreadCount > 0L) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(WasilEmerald)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chat.unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF002117),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (chat.muted) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.NotificationsOff,
                        contentDescription = "مكتوم",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
                if (chat.pinned) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "مثبت",
                        tint = WasilEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        IconButton(onClick = onToggleArchive) {
            Icon(
                imageVector = if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                contentDescription = if (isArchived) "استعادة" else "أرشفة",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun NewChatDialog(
    publicUsers: List<PublicUser>,
    onDismiss: () -> Unit,
    onCreateDirect: (PublicUser) -> Unit,
    onCreateGroup: (String, List<PublicUser>) -> Unit,
    onCreateAiTopic: (String) -> Unit
) {
    var mode by remember { mutableStateOf(0) }
    var titleInput by remember { mutableStateOf("") }
    val selectedMembers = remember { mutableStateListOf<PublicUser>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء محادثة جديدة", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("فردي") })
                    FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("مجموعة") })
                    FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("غرفة AI") })
                }

                Spacer(Modifier.height(10.dp))

                when (mode) {
                    2 -> {
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("اسم غرفة المساعد الذكي") },
                            placeholder = { Text("مثال: مساعد البرمجة / العمل") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    1 -> {
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("اسم المجموعة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("اختر الأعضاء (${selectedMembers.size}):", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        if (publicUsers.isEmpty()) {
                            Text(
                                text = "لا يوجد مستخدمون آخرون حالياً. يمكنك إنشاء المجموعة والبدء فوراً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(modifier = Modifier.height(160.dp)) {
                                items(publicUsers, key = { it.userId }) { user ->
                                    val checked = selectedMembers.any { it.userId == user.userId }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (checked) selectedMembers.removeAll { it.userId == user.userId }
                                                else selectedMembers.add(user)
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                if (isChecked) {
                                                    if (!checked) selectedMembers.add(user)
                                                } else {
                                                    selectedMembers.removeAll { it.userId == user.userId }
                                                }
                                            }
                                        )
                                        Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (publicUsers.isEmpty()) {
                            Text(
                                text = "لم ينضم مستخدمون آخرون بعد. يمكنك إنشاء غرفة ملاحظات أو غرفة AI الآن.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text("اسم مساحة الملاحظات") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LazyColumn(modifier = Modifier.height(200.dp)) {
                                items(publicUsers, key = { it.userId }) { user ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onCreateDirect(user) }
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(WasilEmerald),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                user.about,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (mode == 2 || mode == 1 || (mode == 0 && publicUsers.isEmpty())) {
                TextButton(
                    onClick = {
                        when (mode) {
                            2 -> onCreateAiTopic(titleInput.ifBlank { "غرفة ذكاء اصطناعي" })
                            1 -> onCreateGroup(titleInput.ifBlank { "مجموعة واصل" }, selectedMembers.toList())
                            else -> onCreateAiTopic(titleInput.ifBlank { "مساحة ملاحظاتي" })
                        }
                    }
                ) {
                    Text("إنشاء")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

fun formatTimestampShort(ts: Timestamp?): String {
    if (ts == null) return ""
    val fmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
    return fmt.format(ts.toDate())
}
