package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BroadcastPriority
import com.example.data.model.CallDirection
import com.example.data.model.CallType
import com.example.data.model.StatusStory
import com.example.data.model.formatChatTimestamp
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.WasilEmerald
import com.example.ui.theme.WasilEmeraldDark
import com.example.ui.viewmodel.ActiveCallSession
import com.example.ui.viewmodel.WasilUiState
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun UpdatesTabScreen(
    uiState: WasilUiState,
    onPostStatus: (caption: String, bgColorHex: String) -> Unit,
    onViewStatus: (String) -> Unit,
    onReplyStatus: (StatusStory, String) -> Unit,
    onToggleFollowChannel: (String) -> Unit
) {
    var showCreateStatus by remember { mutableStateOf(false) }
    var viewingStatus by remember { mutableStateOf<StatusStory?>(null) }
    var channelSearch by remember { mutableStateOf("") }
    var priorityFilter by remember { mutableStateOf<BroadcastPriority?>(null) }

    val filteredBroadcasts = remember(uiState.broadcasts, channelSearch, priorityFilter) {
        val q = channelSearch.trim().lowercase()
        uiState.broadcasts.filter { b ->
            val matchQ = q.isEmpty() || b.channelName.lowercase().contains(q) || b.title.lowercase().contains(q)
            val matchP = priorityFilter == null || b.parsedPriority == priorityFilter
            matchQ && matchP
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("الحالة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        // Horizontal Status Rings (WhatsApp style)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { showCreateStatus = true }.testTag("add_status_button")
                    ) {
                        Box(modifier = Modifier.size(64.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    uiState.currentDisplayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(WasilEmerald)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "إضافة حالة", tint = WasilEmeraldDark, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("حالتي", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                    }
                }

                items(uiState.statuses, key = { it.id }) { story ->
                    val viewed = story.id in uiState.viewedStatusIds
                    val ringColor = if (viewed) Color.Gray.copy(alpha = 0.5f) else WasilEmerald
                    val bgColor = runCatching { Color(android.graphics.Color.parseColor(story.bgColorHex)) }
                        .getOrDefault(WasilEmeraldDark)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onViewStatus(story.id)
                            viewingStatus = story
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .border(2.5.dp, ringColor, CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                story.authorName.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            story.authorName.take(10),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }

        // Channels Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("القنوات والبث الرسمي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = channelSearch,
                    onValueChange = { channelSearch = it },
                    placeholder = { Text("ابحث في القنوات...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = priorityFilter == null,
                            onClick = { priorityFilter = null },
                            label = { Text("الكل") }
                        )
                    }
                    items(BroadcastPriority.entries) { p ->
                        val lbl = when (p) {
                            BroadcastPriority.INFO -> "معلومات"
                            BroadcastPriority.UPDATE -> "تحديثات"
                            BroadcastPriority.ALERT -> "تنبيهات"
                        }
                        FilterChip(
                            selected = priorityFilter == p,
                            onClick = { priorityFilter = p },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        }

        items(filteredBroadcasts, key = { it.id }) { bc ->
            val badgeColor = when (bc.parsedPriority) {
                BroadcastPriority.ALERT -> AlertRed
                BroadcastPriority.UPDATE -> AmberWarn
                BroadcastPriority.INFO -> WasilEmerald
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(badgeColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = badgeColor)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(bc.channelName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${bc.followerCount} متابع • ${formatChatTimestamp(bc.createdAtMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (bc.isFollowing) {
                            OutlinedButton(
                                onClick = { onToggleFollowChannel(bc.id) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("متابع ✓", fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = { onToggleFollowChannel(bc.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Text("متابعة", fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(bc.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(bc.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // Create Status Dialog
    if (showCreateStatus) {
        var caption by remember { mutableStateOf("") }
        var selectedHex by remember { mutableStateOf("#0B3E2F") }
        val colors = listOf("#0B3E2F", "#1E3A8A", "#6D28D9", "#9A3412", "#881337", "#0F766E")
        AlertDialog(
            onDismissRequest = { showCreateStatus = false },
            title = { Text("نشر حالة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("اكتب حالتك...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("status_caption_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            val c = Color(android.graphics.Color.parseColor(hex))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selectedHex == hex) 3.dp else 1.dp,
                                        color = if (selectedHex == hex) WasilEmerald else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (caption.isNotBlank()) {
                            onPostStatus(caption, selectedHex)
                            showCreateStatus = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_post_status_button")
                ) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showCreateStatus = false }) { Text("إلغاء") } }
        )
    }

    // Full-screen Status Viewer with Quick Reply
    viewingStatus?.let { story ->
        BackHandler { viewingStatus = null }
        var replyText by remember { mutableStateOf("") }
        val bg = runCatching { Color(android.graphics.Color.parseColor(story.bgColorHex)) }
            .getOrDefault(WasilEmeraldDark)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(bg, Color.Black)))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp).align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(story.authorName, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${story.viewCount} مشاهدة", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                }
                IconButton(onClick = { viewingStatus = null }) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                }
            }

            Text(
                story.caption,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 28.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = { Text("رد على الحالة...", color = Color.White.copy(alpha = 0.7f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReplyStatus(story, replyText)
                            viewingStatus = null
                        }
                    },
                    modifier = Modifier.clip(CircleShape).background(WasilEmerald)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال رد", tint = WasilEmeraldDark)
                }
            }
        }
    }
}

@Composable
fun CallsTabScreen(
    uiState: WasilUiState,
    onStartCall: (peerName: String, peerId: String, type: CallType) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showMissedOnly by remember { mutableStateOf(false) }
    var showCallLinkDialog by remember { mutableStateOf(false) }

    val filteredCalls = remember(uiState.calls, showMissedOnly) {
        if (showMissedOnly) uiState.calls.filter { it.parsedDirection == CallDirection.MISSED } else uiState.calls
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Create Call Link (official WhatsApp card)
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable { showCallLinkDialog = true }.testTag("create_call_link_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(WasilEmerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, tint = WasilEmeraldDark)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("إنشاء رابط مكالمة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("شارك رابطاً للانضمام لمكالمتك الصوتية أو المرئية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showMissedOnly, onClick = { showMissedOnly = false }, label = { Text("الكل") })
                FilterChip(selected = showMissedOnly, onClick = { showMissedOnly = true }, label = { Text("فائتة") })
            }
        }

        items(filteredCalls, key = { it.id }) { rec ->
            val isMissed = rec.parsedDirection == CallDirection.MISSED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onStartCall(rec.peerName, rec.peerId, rec.parsedCallType) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(WasilEmerald.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(rec.peerName.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        rec.peerName,
                        fontWeight = FontWeight.Bold,
                        color = if (isMissed) AlertRed else MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when (rec.parsedDirection) {
                                CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                                CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                                CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                            },
                            contentDescription = null,
                            tint = if (isMissed) AlertRed else WasilEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        val durLabel = if (rec.durationSeconds > 0L) " • ${rec.durationSeconds}ث" else ""
                        Text(
                            "${formatChatTimestamp(rec.createdAtMs)}$durLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { onStartCall(rec.peerName, rec.peerId, rec.parsedCallType) }) {
                    Icon(
                        if (rec.parsedCallType == CallType.VIDEO) Icons.Default.Videocam else Icons.Default.Call,
                        contentDescription = "إعادة الاتصال",
                        tint = WasilEmerald
                    )
                }
            }
        }
    }

    if (showCallLinkDialog) {
        val generatedLink = remember { "${uiState.nodeServerUrl.trimEnd('/')}/call/${UUID.randomUUID().toString().take(8)}" }
        AlertDialog(
            onDismissRequest = { showCallLinkDialog = false },
            title = { Text("رابط المكالمة جاهز") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("انسخ الرابط التالي وشاركه مع من تريد الانضمام:", style = MaterialTheme.typography.bodySmall)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(generatedLink, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Call Link", generatedLink))
                    onNotify("تم نسخ رابط المكالمة")
                    showCallLinkDialog = false
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نسخ")
                }
            },
            dismissButton = { TextButton(onClick = { showCallLinkDialog = false }) { Text("إغلاق") } }
        )
    }
}

@Composable
fun ActiveCallOverlay(
    call: ActiveCallSession,
    onEndCall: () -> Unit
) {
    BackHandler { onEndCall() }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    var camOff by remember { mutableStateOf(call.callType != CallType.VIDEO) }
    var keypad by remember { mutableStateOf(false) }

    LaunchedEffect(call.startedAtMs) {
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - call.startedAtMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }
    val mm = (elapsedSec / 60L).toString().padStart(2, '0')
    val ss = (elapsedSec % 60L).toString().padStart(2, '0')

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A2E25), Color(0xFF071316))))
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(104.dp).clip(CircleShape).background(WasilEmerald.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(call.peerName.take(1).uppercase(), color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(16.dp))
            Text(call.peerName, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                if (call.callType == CallType.VIDEO) "مكالمة فيديو • $mm:$ss" else "مكالمة صوتية • $mm:$ss",
                color = WasilEmerald,
                style = MaterialTheme.typography.titleMedium
            )
        }

        Column(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                CallControlCircle(if (speaker) Icons.Default.VolumeUp else Icons.Default.VolumeUp, "سماعة", speaker) { speaker = !speaker }
                CallControlCircle(if (camOff) Icons.Default.VideocamOff else Icons.Default.Videocam, "كاميرا", !camOff) { camOff = !camOff }
                CallControlCircle(if (muted) Icons.Default.MicOff else Icons.Default.Mic, "كتم", muted) { muted = !muted }
                CallControlCircle(Icons.Default.Dialpad, "أرقام", keypad) { keypad = !keypad }
            }
            Spacer(Modifier.height(28.dp))
            Surface(
                onClick = onEndCall,
                shape = CircleShape,
                color = AlertRed,
                modifier = Modifier.size(68.dp).testTag("end_call_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CallEnd, contentDescription = "إنهاء المكالمة", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@Composable
private fun CallControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) Color.White else Color.White.copy(alpha = 0.16f),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = if (active) Color.Black else Color.White)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
    }
}
