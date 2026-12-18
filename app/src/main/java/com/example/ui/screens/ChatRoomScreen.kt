package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.UiState
import com.example.data.model.CallType
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatType
import com.example.data.model.MessageType
import com.example.data.model.ReportSeverity
import com.example.data.model.SenderRole
import com.example.ui.theme.AiAccent
import com.example.ui.theme.DarkIncomingBubble
import com.example.ui.theme.DarkOutgoingBubble
import com.example.ui.theme.LightIncomingBubble
import com.example.ui.theme.LightOutgoingBubble
import com.example.ui.theme.ReadTickBlue
import com.example.ui.theme.WasilEmerald
import kotlinx.coroutines.delay

@Composable
fun ChatRoomScreen(
    chat: Chat,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    smartReplies: List<String>,
    aiStreamingText: String?,
    aiLoading: Boolean,
    chatSummaryState: UiState<String>?,
    translatedMessages: Map<String, String>,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onSendMessage: (
        text: String,
        type: MessageType,
        mediaPreview: String?,
        voiceSec: Long,
        replyTo: String?,
        imageBitmap: Bitmap?,
        history: List<ChatMessage>
    ) -> Unit,
    onReact: (messageId: String, emoji: String) -> Unit,
    onTranslate: (ChatMessage) -> Unit,
    onSummarize: (List<ChatMessage>) -> Unit,
    onDismissSummary: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onStartCall: (CallType) -> Unit,
    onReportChat: (reason: String, severity: ReportSeverity) -> Unit
) {
    BackHandler(enabled = showBackButton) {
        onBack()
    }

    val context = LocalContext.current
    var inputText by remember(chat.id) { mutableStateOf("") }
    var replyToMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedImageUri by remember(chat.id) { mutableStateOf<Uri?>(null) }
    var selectedBitmap by remember(chat.id) { mutableStateOf<Bitmap?>(null) }

    // Voice recording simulation timer (captures real duration for voice note bubble)
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            voiceSeconds = 0L
            while (isRecordingVoice) {
                delay(1000L)
                voiceSeconds++
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            selectedBitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, aiStreamingText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val isDark = isSystemInDarkTheme()

    Box(modifier = Modifier.fillMaxSize()) {
        // Wallpaper background
        Image(
            painter = painterResource(id = R.drawable.img_chat_wallpaper),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isDark) 0.45f else 0.12f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // WhatsApp-style Top Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (chat.parsedChatType == ChatType.AI) AiAccent else WasilEmerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chat.title.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chat.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                aiLoading -> "يكتب الآن..."
                                chat.parsedChatType == ChatType.AI -> "متصل • Gemini AI"
                                else -> "متصل الآن"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = WasilEmerald
                        )
                    }
                    IconButton(
                        onClick = { onSummarize(messages) },
                        modifier = Modifier.testTag("ai_summarize_button")
                    ) {
                        Icon(Icons.Default.Summarize, contentDescription = "تلخيص بالذكاء الاصطناعي", tint = AiAccent)
                    }
                    if (chat.parsedChatType != ChatType.AI) {
                        IconButton(onClick = { onStartCall(CallType.VIDEO) }) {
                            Icon(Icons.Default.Videocam, contentDescription = "مكالمة فيديو")
                        }
                        IconButton(onClick = { onStartCall(CallType.VOICE) }) {
                            Icon(Icons.Default.Call, contentDescription = "مكالمة صوتية")
                        }
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "المزيد")
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (chat.pinned) "إلغاء التثبيت" else "تثبيت المحادثة") },
                                onClick = {
                                    showMoreMenu = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (chat.muted) "إلغاء الكتم" else "كتم الإشعارات") },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleMute()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("إبلاغ إلى لوحة التحكم") },
                                onClick = {
                                    showMoreMenu = false
                                    showReportDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // Messages Feed
            Box(modifier = Modifier.weight(1f)) {
                when (messagesState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = WasilEmerald)
                        }
                    }
                    is UiState.Error -> {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    is UiState.Success -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                MessageBubble(
                                    message = msg,
                                    isOutgoing = msg.parsedSenderRole == SenderRole.USER && msg.authorUid == currentUserId,
                                    translatedText = translatedMessages[msg.id],
                                    onReply = { replyToMessage = msg },
                                    onReact = { emoji -> onReact(msg.id, emoji) },
                                    onTranslate = { onTranslate(msg) }
                                )
                            }

                            if (!aiStreamingText.isNullOrEmpty()) {
                                item(key = "streaming_ai") {
                                    MessageBubble(
                                        message = ChatMessage(
                                            id = "streaming",
                                            senderName = "Wasil AI",
                                            senderRole = SenderRole.AI.name,
                                            text = aiStreamingText
                                        ),
                                        isOutgoing = false,
                                        translatedText = null,
                                        onReply = {},
                                        onReact = {},
                                        onTranslate = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Smart Replies Row
            AnimatedVisibility(visible = smartReplies.isNotEmpty() && !aiLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    smartReplies.forEach { suggestion ->
                        AssistChip(
                            onClick = {
                                onSendMessage(suggestion, MessageType.TEXT, null, 0L, null, null, messages)
                            },
                            label = { Text(suggestion, style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = AiAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Reply Quote Preview
            if (replyToMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "رد على ${replyToMessage!!.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WasilEmerald
                            )
                            Text(
                                text = replyToMessage!!.text,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyToMessage = null }) {
                            Icon(Icons.Default.Close, contentDescription = "إلغاء الرد")
                        }
                    }
                }
            }

            // Attached Photo Preview
            if (selectedImageUri != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "الصورة المرفقة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (chat.parsedChatType == ChatType.AI) "سيتم تحليل الصورة عبر Gemini AI" else "صورة جاهزة للإرسال",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            selectedImageUri = null
                            selectedBitmap = null
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "إزالة الصورة")
                        }
                    }
                }
            }

            // Quick Emoji Bar
            AnimatedVisibility(visible = showEmojiBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("👍", "❤️", "😂", "🔥", "🎉", "🙏", "👏", "✅", "💡", "🚀").forEach { emoji ->
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { inputText += emoji }
                                .padding(6.dp)
                        )
                    }
                }
            }

            // Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRecordingVoice) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "جاري التسجيل الصوتي... ${voiceSeconds}ث",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val recorded = voiceSeconds.coerceAtLeast(1L)
                                isRecordingVoice = false
                                onSendMessage(
                                    "رسالة صوتية (${recorded}ث)",
                                    MessageType.VOICE,
                                    null,
                                    recorded,
                                    replyToMessage?.text,
                                    null,
                                    messages
                                )
                                replyToMessage = null
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(WasilEmerald)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "إرسال الرسالة الصوتية", tint = Color(0xFF002117))
                        }
                    } else {
                        IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
                            Icon(Icons.Default.EmojiEmotions, contentDescription = "رموز تعبيرية")
                        }
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("اكتب رسالة...") },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = "إرفاق صورة")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("message_input")
                        )
                        Spacer(Modifier.width(6.dp))
                        val canSend = inputText.isNotBlank() || selectedImageUri != null
                        if (canSend) {
                            IconButton(
                                onClick = {
                                    val textToSend = inputText.trim()
                                    val type = if (selectedImageUri != null) MessageType.IMAGE else MessageType.TEXT
                                    val mediaStr = selectedImageUri?.toString()
                                    val bmp = selectedBitmap
                                    val replyStr = replyToMessage?.text
                                    inputText = ""
                                    selectedImageUri = null
                                    selectedBitmap = null
                                    replyToMessage = null
                                    onSendMessage(textToSend, type, mediaStr, 0L, replyStr, bmp, messages)
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(WasilEmerald)
                                    .testTag("send_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال",
                                    tint = Color(0xFF002117)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { isRecordingVoice = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(WasilEmerald)
                                    .testTag("voice_record_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "تسجيل صوتي",
                                    tint = Color(0xFF002117)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // AI Conversation Summary Dialog
    if (chatSummaryState != null) {
        AlertDialog(
            onDismissRequest = onDismissSummary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AiAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("ملخص المحادثة الذكي")
                }
            },
            text = {
                when (chatSummaryState) {
                    is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AiAccent)
                    }
                    is UiState.Error -> Text(chatSummaryState.message, color = MaterialTheme.colorScheme.error)
                    is UiState.Success -> Text(chatSummaryState.data, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissSummary) { Text("إغلاق") }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        var severity by remember { mutableStateOf(ReportSeverity.MEDIUM) }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("إرسال بلاغ إلى مركز التحكم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("سبب البلاغ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReportSeverity.entries.forEach { sev ->
                            AssistChip(
                                onClick = { severity = sev },
                                label = { Text(sev.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showReportDialog = false
                    onReportChat(reason.ifBlank { "مراجعة محتوى المحادثة" }, severity)
                }) { Text("إرسال") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isOutgoing: Boolean,
    translatedText: String?,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onTranslate: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val bubbleColor = when {
        message.parsedSenderRole == SenderRole.AI -> if (isDark) Color(0xFF1D243B) else Color(0xFFEDE9FE)
        isOutgoing -> if (isDark) DarkOutgoingBubble else LightOutgoingBubble
        else -> if (isDark) DarkIncomingBubble else LightIncomingBubble
    }
    var showActions by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isOutgoing) 16.dp else 4.dp,
                bottomEnd = if (isOutgoing) 4.dp else 16.dp
            ),
            tonalElevation = 1.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clickable { showActions = !showActions }
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (!isOutgoing) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (message.parsedSenderRole == SenderRole.AI) AiAccent else WasilEmerald
                    )
                    Spacer(Modifier.height(2.dp))
                }

                if (!message.replyToText.isNullOrBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = message.replyToText,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }

                if (message.parsedMessageType == MessageType.IMAGE && !message.mediaPreview.isNullOrBlank()) {
                    AsyncImage(
                        model = message.mediaPreview,
                        contentDescription = "صورة مرسلة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                }

                if (message.parsedMessageType == MessageType.VOICE) {
                    var playing by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.06f))
                            .clickable { playing = !playing }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "تشغيل الصوت",
                            tint = WasilEmerald
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = WasilEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${message.voiceDurationSec}s",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                if (!translatedText.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = AiAccent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "ترجمة: $translatedText",
                            style = MaterialTheme.typography.bodySmall,
                            color = AiAccent,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!message.reaction.isNullOrBlank()) {
                        Text(message.reaction, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = formatTimestampShort(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isOutgoing) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = "تم التسليم",
                            tint = ReadTickBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = showActions) {
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("👍", "❤️", "😂", "🔥").forEach { emoji ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            showActions = false
                            onReact(emoji)
                        }
                    ) {
                        Text(emoji, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
                AssistChip(
                    onClick = {
                        showActions = false
                        onTranslate()
                    },
                    label = { Text("ترجمة", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
                AssistChip(
                    onClick = {
                        showActions = false
                        onReply()
                    },
                    label = { Text("رد", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
