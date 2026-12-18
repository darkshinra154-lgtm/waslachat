package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CallType
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatWallpaperPreset
import com.example.data.model.ContactCodec
import com.example.data.model.DisappearingDuration
import com.example.data.model.LocationCodec
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType
import com.example.data.model.PollCodec
import com.example.data.model.formatClockTime
import com.example.ui.theme.DarkIncomingBubble
import com.example.ui.theme.DarkOutgoingBubble
import com.example.ui.theme.LightIncomingBubble
import com.example.ui.theme.LightOutgoingBubble
import com.example.ui.theme.ReadTickBlue
import com.example.ui.theme.WasilEmerald
import com.example.ui.theme.WasilEmeraldDark
import com.example.ui.viewmodel.WasilUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatRoomScreen(
    uiState: WasilUiState,
    chat: Chat,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (text: String, type: MessageType, mediaPreview: String?, voiceSec: Long, replyTo: String?) -> Unit,
    onSendPoll: (question: String, options: List<String>) -> Unit,
    onSendLocation: (title: String, address: String, coords: String) -> Unit,
    onSendContact: (name: String, phone: String, note: String) -> Unit,
    onForwardMessage: (ChatMessage, String) -> Unit,
    onEditMessage: (messageId: String, newText: String) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onVotePoll: (messageId: String, optionIndex: Int) -> Unit,
    onReactMessage: (messageId: String, emoji: String) -> Unit,
    onToggleStar: (messageId: String) -> Unit,
    onStartCall: (CallType) -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onClearChat: () -> Unit,
    onSetDisappearing: (Int) -> Unit,
    onSetWallpaper: (ChatWallpaperPreset) -> Unit,
    onReportChat: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var actionMenuMessage by remember { mutableStateOf<ChatMessage?>(null) }

    var showTopMenu by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }

    var showPollDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordSeconds = 0L
            while (isRecordingVoice) {
                delay(1000L)
                recordSeconds += 1L
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSendMessage("صورة مرفقة", MessageType.IMAGE, uri.toString(), 0L, replyTarget?.text)
            replyTarget = null
        }
    }

    val visibleMessages = remember(messages, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) messages else messages.filter { it.text.lowercase().contains(q) }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty() && searchQuery.isBlank()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    val disappearingHours = uiState.disappearingHoursByChat[chat.id] ?: 0
    val fontMult = uiState.fontScale.multiplier

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(WasilEmerald.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                chat.title.take(1).uppercase(),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                chat.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = buildString {
                                append(chat.peerName.ifBlank { if (uiState.isNodeServerMode) "متزامن مع الخادم" else "نشط الآن" })
                                if (disappearingHours > 0) append(" • ⏱")
                            }
                            Text(
                                sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = WasilEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onStartCall(CallType.VIDEO) },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = "مكالمة فيديو")
                    }
                    IconButton(
                        onClick = { onStartCall(CallType.VOICE) },
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "مكالمة صوتية")
                    }
                    Box {
                        IconButton(
                            onClick = { showTopMenu = true },
                            modifier = Modifier.testTag("chat_more_menu_button")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "خيارات المحادثة")
                        }
                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("بحث في المحادثة") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                onClick = { showTopMenu = false; showSearchBar = !showSearchBar }
                            )
                            DropdownMenuItem(
                                text = { Text("الرسائل ذاتية الاختفاء") },
                                leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
                                onClick = { showTopMenu = false; showTimerDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("تغيير خلفية الدردشة") },
                                leadingIcon = { Icon(Icons.Default.Wallpaper, contentDescription = null) },
                                onClick = { showTopMenu = false; showWallpaperDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (chat.pinned) "إلغاء التثبيت" else "تثبيت المحادثة") },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                onClick = { showTopMenu = false; onTogglePin() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (chat.muted) "تفعيل الصوت" else "كتم الإشعارات") },
                                leadingIcon = { Icon(Icons.Default.VolumeOff, contentDescription = null) },
                                onClick = { showTopMenu = false; onToggleMute() }
                            )
                            DropdownMenuItem(
                                text = { Text("مسح المحادثة") },
                                leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                                onClick = { showTopMenu = false; showClearConfirm = true }
                            )
                            DropdownMenuItem(
                                text = { Text("إبلاغ عن المحادثة", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.Report, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showTopMenu = false; showReportDialog = true }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث داخل هذه المحادثة...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { searchQuery = ""; showSearchBar = false }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق البحث")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Messages area with selected Wallpaper
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                WallpaperBackdrop(uiState.wallpaperPreset, uiState.isDarkTheme)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(visibleMessages, key = { it.id }) { msg ->
                        val isMine = msg.authorUid == uiState.currentUserId
                        val isStarred = msg.id in uiState.starredMessageIds
                        MessageBubbleItem(
                            msg = msg,
                            isMine = isMine,
                            isDark = uiState.isDarkTheme,
                            isStarred = isStarred,
                            showBlueTicks = uiState.privacySettings.readReceiptsEnabled,
                            fontScale = fontMult,
                            onLongClick = { if (!msg.deleted) actionMenuMessage = msg },
                            onVotePoll = { optIdx -> onVotePoll(msg.id, optIdx) },
                            onNotify = onNotify
                        )
                    }
                }
            }

            // Local smart reply chips
            if (uiState.smartSuggestions.isNotEmpty() && editingMessage == null && !isRecordingVoice) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    items(uiState.smartSuggestions) { suggestion ->
                        SuggestionChip(
                            onClick = { onSendMessage(suggestion, MessageType.TEXT, null, 0L, null) },
                            label = { Text(suggestion, fontSize = 12.sp) }
                        )
                    }
                }
            }

            // Reply / Edit preview bar
            if (replyTarget != null || editingMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (editingMessage != null) Icons.Default.Edit else Icons.AutoMirrored.Filled.Reply,
                            contentDescription = null,
                            tint = WasilEmerald
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (editingMessage != null) "تعديل الرسالة" else "رد على ${replyTarget?.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WasilEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                editingMessage?.text ?: replyTarget?.text.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            replyTarget = null
                            if (editingMessage != null) {
                                editingMessage = null
                                inputText = ""
                            }
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "إلغاء")
                        }
                    }
                }
            }

            // Quick Emoji bar
            if (showEmojiBar) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(listOf("😀", "😂", "❤️", "👍", "🔥", "🎉", "🙏", "😎", "👏", "🚀", "✨", "🤝")) { emoji ->
                        Text(
                            emoji,
                            fontSize = 24.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { inputText += emoji }
                                .padding(4.dp)
                        )
                    }
                }
            }

            // Rounded WhatsApp Composer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isRecordingVoice) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "جارٍ التسجيل... ${recordSeconds}ث",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { isRecordingVoice = false }) {
                                Text("إلغاء", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
                                Icon(Icons.Default.EmojiEmotions, contentDescription = "إيموجي", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = { Text("اكتب رسالة...") },
                                maxLines = 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input"),
                                shape = RoundedCornerShape(20.dp)
                            )
                            IconButton(
                                onClick = { showAttachSheet = true },
                                modifier = Modifier.testTag("chat_attach_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "إرفاق", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))

                // Dynamic Mic / Send / Stop FAB button
                Surface(
                    onClick = {
                        when {
                            isRecordingVoice -> {
                                val dur = recordSeconds.coerceAtLeast(1L)
                                isRecordingVoice = false
                                onSendMessage("رسالة صوتية (${dur}ث)", MessageType.VOICE, null, dur, replyTarget?.text)
                                replyTarget = null
                            }
                            inputText.isNotBlank() -> {
                                val editing = editingMessage
                                if (editing != null) {
                                    onEditMessage(editing.id, inputText)
                                    editingMessage = null
                                } else {
                                    onSendMessage(inputText, MessageType.TEXT, null, 0L, replyTarget?.text)
                                    replyTarget = null
                                }
                                inputText = ""
                                showEmojiBar = false
                            }
                            else -> isRecordingVoice = true
                        }
                    },
                    shape = CircleShape,
                    color = WasilEmerald,
                    modifier = Modifier.size(50.dp).testTag("chat_send_or_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                isRecordingVoice -> Icons.Default.Stop
                                inputText.isNotBlank() -> Icons.AutoMirrored.Filled.Send
                                else -> Icons.Default.Mic
                            },
                            contentDescription = "إرسال أو تسجيل",
                            tint = WasilEmeraldDark
                        )
                    }
                }
            }
        }
    }

    // Message Action Sheet (Reply, React, Copy, Forward, Star, Edit, Delete)
    actionMenuMessage?.let { target ->
        val isMine = target.authorUid == uiState.currentUserId
        ModalBottomSheet(onDismissRequest = { actionMenuMessage = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("👍", "❤️", "😂", "😮", "😢", "🔥").forEach { emoji ->
                        Text(
                            emoji,
                            fontSize = 28.sp,
                            modifier = Modifier.clickable {
                                onReactMessage(target.id, emoji)
                                actionMenuMessage = null
                            }
                        )
                    }
                }
                SheetActionRow(Icons.AutoMirrored.Filled.Reply, "رد على الرسالة") {
                    replyTarget = target
                    actionMenuMessage = null
                }
                SheetActionRow(Icons.Default.ContentCopy, "نسخ النص") {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("message", target.text))
                    onNotify("تم نسخ الرسالة")
                    actionMenuMessage = null
                }
                SheetActionRow(Icons.AutoMirrored.Filled.Forward, "إعادة توجيه") {
                    forwardTarget = target
                    actionMenuMessage = null
                }
                SheetActionRow(Icons.Default.Star, if (target.id in uiState.starredMessageIds) "إزالة النجمة" else "تمييز بنجمة") {
                    onToggleStar(target.id)
                    actionMenuMessage = null
                }
                if (isMine && target.parsedMessageType == MessageType.TEXT) {
                    SheetActionRow(Icons.Default.Edit, "تعديل الرسالة") {
                        editingMessage = target
                        inputText = target.text
                        actionMenuMessage = null
                    }
                }
                if (isMine || uiState.isAdminUser) {
                    SheetActionRow(Icons.Default.DeleteOutline, "حذف الرسالة", isDanger = true) {
                        onDeleteMessage(target.id)
                        actionMenuMessage = null
                    }
                }
            }
        }
    }

    // Attachments Sheet
    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text("إرفاق في المحادثة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    AttachGridItem(Icons.Default.PhotoLibrary, "صورة", Color(0xFF8B5CF6)) {
                        showAttachSheet = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachGridItem(Icons.Default.Poll, "استطلاع", Color(0xFFF59E0B)) {
                        showAttachSheet = false
                        showPollDialog = true
                    }
                    AttachGridItem(Icons.Default.LocationOn, "موقع", Color(0xFF10B981)) {
                        showAttachSheet = false
                        showLocationDialog = true
                    }
                    AttachGridItem(Icons.Default.Person, "جهة اتصال", Color(0xFF0EA5E9)) {
                        showAttachSheet = false
                        showContactDialog = true
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Forward Message Dialog
    forwardTarget?.let { msg ->
        AlertDialog(
            onDismissRequest = { forwardTarget = null },
            title = { Text("إعادة توجيه إلى...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.chats.filter { it.id != chat.id }.take(8).forEach { dest ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onForwardMessage(msg, dest.id)
                                forwardTarget = null
                            }
                        ) {
                            Text(dest.title, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardTarget = null }) { Text("إغلاق") }
            }
        )
    }

    if (showPollDialog) {
        var q by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text("إنشاء استطلاع رأي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("السؤال") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("الخيار 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("الخيار 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("الخيار 3 (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = listOf(opt1, opt2, opt3).filter { it.isNotBlank() }
                    if (q.isNotBlank() && opts.size >= 2) {
                        onSendPoll(q, opts)
                        showPollDialog = false
                    }
                }) { Text("إرسال") }
            },
            dismissButton = { TextButton(onClick = { showPollDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showLocationDialog) {
        var title by remember { mutableStateOf("موقعي الحالي") }
        var address by remember { mutableStateOf("القاهرة • وسط البلد") }
        var coords by remember { mutableStateOf("30.0444, 31.2357") }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text("إرسال موقع جغرافي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم المكان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = coords, onValueChange = { coords = it }, label = { Text("الإحداثيات") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSendLocation(title, address, coords)
                    showLocationDialog = false
                }) { Text("إرسال") }
            },
            dismissButton = { TextButton(onClick = { showLocationDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showContactDialog) {
        var fullName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("+20 100 ") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = { Text("مشاركة جهة اتصال") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("الاسم الكامل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (fullName.isNotBlank() && phone.isNotBlank()) {
                        onSendContact(fullName, phone, note)
                        showContactDialog = false
                    }
                }) { Text("مشاركة") }
            },
            dismissButton = { TextButton(onClick = { showContactDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showTimerDialog) {
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            title = { Text("الرسائل ذاتية الاختفاء") },
            text = {
                Column {
                    DisappearingDuration.ALL.forEach { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSetDisappearing(d.hours)
                                showTimerDialog = false
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = disappearingHours == d.hours, onClick = {
                                onSetDisappearing(d.hours)
                                showTimerDialog = false
                            })
                            Text(d.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTimerDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            title = { Text("خلفية الدردشة") },
            text = {
                Column {
                    ChatWallpaperPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSetWallpaper(preset)
                                showWallpaperDialog = false
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = uiState.wallpaperPreset == preset, onClick = {
                                onSetWallpaper(preset)
                                showWallpaperDialog = false
                            })
                            Text(preset.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWallpaperDialog = false }) { Text("تم") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("مسح جميع الرسائل؟") },
            text = { Text("سيتم حذف الرسائل داخل هذه المحادثة.") },
            confirmButton = {
                Button(onClick = { onClearChat(); showClearConfirm = false }) { Text("مسح") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("إلغاء") } }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("إرسال بلاغ للإدارة") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب البلاغ") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReportChat(reason)
                    showReportDialog = false
                }) { Text("إرسال البلاغ") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun WallpaperBackdrop(preset: ChatWallpaperPreset, isDark: Boolean) {
    when (preset) {
        ChatWallpaperPreset.DOODLE -> {
            Image(
                painter = painterResource(id = R.drawable.img_chat_wallpaper),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(if (isDark) 0.22f else 0.14f)
            )
        }
        ChatWallpaperPreset.EMERALD -> Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF06281F), Color(0xFF0A1614))
                    else listOf(Color(0xFFE6F7F1), Color(0xFFF3FBF8))
                )
            )
        )
        ChatWallpaperPreset.OCEAN -> Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF091B33), Color(0xFF060E1A))
                    else listOf(Color(0xFFE0F2FE), Color(0xFFF0F9FF))
                )
            )
        )
        ChatWallpaperPreset.OBSIDIAN -> Box(
            Modifier.fillMaxSize().background(if (isDark) Color(0xFF070C0E) else Color(0xFFECE5DD))
        )
        ChatWallpaperPreset.CLASSIC_LIGHT -> Box(
            Modifier.fillMaxSize().background(if (isDark) Color(0xFF10191C) else Color(0xFFEFEAE2))
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    msg: ChatMessage,
    isMine: Boolean,
    isDark: Boolean,
    isStarred: Boolean,
    showBlueTicks: Boolean,
    fontScale: Float,
    onLongClick: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onNotify: (String) -> Unit
) {
    if (msg.parsedMessageType == MessageType.SYSTEM) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    msg.text,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        return
    }

    val bubbleColor = when {
        isMine && isDark -> DarkOutgoingBubble
        isMine && !isDark -> LightOutgoingBubble
        !isMine && isDark -> DarkIncomingBubble
        else -> LightIncomingBubble
    }
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = bubbleShape,
            tonalElevation = 1.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .combinedClickable(onClick = {}, onLongClick = onLongClick)
        ) {
            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
                if (msg.forwarded) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Filled.Forward,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "رسالة محوّلة",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }

                if (!isMine && msg.senderName.isNotBlank()) {
                    Text(
                        msg.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = WasilEmerald
                    )
                }

                msg.replyToText?.let { quoted ->
                    Surface(
                        color = Color.Black.copy(alpha = if (isDark) 0.25f else 0.08f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            quoted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                when {
                    msg.deleted -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "تم حذف هذه الرسالة",
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = (14f * fontScale).sp
                            )
                        }
                    }
                    msg.parsedMessageType == MessageType.IMAGE && !msg.mediaPreview.isNullOrBlank() -> {
                        AsyncImage(
                            model = msg.mediaPreview,
                            contentDescription = "صورة مرفقة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(10.dp))
                        )
                        if (msg.text.isNotBlank() && msg.text != "صورة مرفقة") {
                            Spacer(Modifier.height(4.dp))
                            Text(msg.text, fontSize = (14.5f * fontScale).sp)
                        }
                    }
                    msg.parsedMessageType == MessageType.VOICE -> {
                        VoiceNoteBubble(durationSec = msg.voiceDurationSec)
                    }
                    msg.parsedMessageType == MessageType.POLL -> {
                        val poll = PollCodec.decode(msg.text)
                        if (poll != null) {
                            val totalVotes = msg.pollVotes.values.sum().coerceAtLeast(1)
                            Text(poll.question, fontWeight = FontWeight.Bold, fontSize = (14.5f * fontScale).sp)
                            Spacer(Modifier.height(6.dp))
                            poll.options.forEachIndexed { idx, opt ->
                                val count = msg.pollVotes[idx] ?: 0
                                val isSelected = msg.myVote == idx
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onVotePoll(idx) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            (if (isSelected) "✓ " else "") + opt,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = (13.5f * fontScale).sp
                                        )
                                        Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    LinearProgressIndicator(
                                        progress = { count.toFloat() / totalVotes.toFloat() },
                                        color = WasilEmerald,
                                        trackColor = Color.Black.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        } else {
                            Text(msg.text, fontSize = (14.5f * fontScale).sp)
                        }
                    }
                    msg.parsedMessageType == MessageType.LOCATION -> {
                        val loc = LocationCodec.decode(msg.text)
                        if (loc != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { onNotify("إحداثيات الموقع: ${loc.coordinates}") }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(CircleShape).background(WasilEmerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = WasilEmeraldDark)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(loc.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(loc.address, style = MaterialTheme.typography.bodySmall)
                                        Text(loc.coordinates, style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                                    }
                                }
                            }
                        }
                    }
                    msg.parsedMessageType == MessageType.CONTACT -> {
                        val contact = ContactCodec.decode(msg.text)
                        if (contact != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { onNotify("جهة اتصال: ${contact.phone}") }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF0EA5E9)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(contact.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(contact.phone, style = MaterialTheme.typography.bodySmall, color = WasilEmerald)
                                        if (contact.note.isNotBlank()) Text(contact.note, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Text(msg.text, fontSize = (14.5f * fontScale).sp, lineHeight = (20f * fontScale).sp)
                    }
                }

                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isStarred) {
                        Icon(Icons.Default.Star, contentDescription = "مميزة", tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                    }
                    if (msg.edited && !msg.deleted) {
                        Text("تم التعديل", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatClockTime(msg.createdAtMs), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isMine && !msg.deleted) {
                        val isRead = msg.parsedStatus == MessageStatus.READ && showBlueTicks
                        Icon(
                            Icons.Default.DoneAll,
                            contentDescription = "حالة الرسالة",
                            tint = if (isRead) ReadTickBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        msg.reaction?.let { emoji ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                tonalElevation = 2.dp,
                modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp)
            ) {
                Text(emoji, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
            }
        }
    }
}

@Composable
private fun VoiceNoteBubble(durationSec: Long) {
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (playing) {
            delay((durationSec.coerceAtLeast(1L) * 1000L).coerceAtMost(8000L))
            playing = false
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(min = 180.dp)) {
        IconButton(onClick = { playing = !playing }, modifier = Modifier.size(36.dp)) {
            Icon(
                if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = "تشغيل صوت",
                tint = WasilEmerald
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(8, 16, 22, 12, 26, 18, 10, 20, 14, 24, 11, 17).forEach { h ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(h.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (playing) WasilEmerald else WasilEmerald.copy(alpha = 0.55f))
                    )
                }
            }
            Text("${durationSec}ث • رسالة صوتية", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AttachGridItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
