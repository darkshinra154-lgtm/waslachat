package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.BroadcastPriority
import com.example.data.model.CallDirection
import com.example.data.model.CallRecord
import com.example.data.model.CallType
import com.example.data.model.PublicUser
import com.example.data.model.StatusStory
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.WasilDeepTeal
import com.example.ui.theme.WasilEmerald
import com.example.ui.viewmodel.ActiveCallSession
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun UpdatesTabScreen(
    statusesState: UiState<List<StatusStory>>,
    broadcastsState: UiState<List<BroadcastAnnouncement>>,
    onPostStatus: (caption: String, bgColorHex: String) -> Unit,
    onViewStatus: (StatusStory) -> Unit
) {
    var showCreateStatus by remember { mutableStateOf(false) }
    var viewingStory by remember { mutableStateOf<StatusStory?>(null) }
    var broadcastQuery by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf<BroadcastPriority?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateStatus = true },
                containerColor = WasilEmerald,
                contentColor = Color(0xFF002117),
                modifier = Modifier.testTag("add_status_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة حالة جديدة")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "الحالات (Status)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))

                when (statusesState) {
                    is UiState.Loading -> CircularProgressIndicator(color = WasilEmerald)
                    is UiState.Error -> Text(statusesState.message, color = MaterialTheme.colorScheme.error)
                    is UiState.Success -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(78.dp)
                                        .clickable { showCreateStatus = true }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(WasilEmerald.copy(alpha = 0.16f))
                                            .border(2.dp, WasilEmerald, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "أضف حالتك", tint = WasilEmerald)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("حالتي", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                            items(statusesState.data, key = { it.id }) { story ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(78.dp)
                                        .clickable {
                                            viewingStory = story
                                            onViewStatus(story)
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .border(2.5.dp, WasilEmerald, CircleShape)
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(story.bgColorHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = story.authorName.take(1).uppercase(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = story.authorName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "القنوات وبث الخادم الرسمي",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = broadcastQuery,
                        onValueChange = { broadcastQuery = it },
                        placeholder = { Text("ابحث في الإعلانات والقنوات...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (broadcastQuery.isNotBlank()) {
                                IconButton(onClick = { broadcastQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("broadcast_search_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedPriority == null,
                            onClick = { selectedPriority = null },
                            label = { Text("الكل") }
                        )
                        BroadcastPriority.entries.forEach { priority ->
                            val label = when (priority) {
                                BroadcastPriority.INFO -> "معلومات"
                                BroadcastPriority.UPDATE -> "تحديث"
                                BroadcastPriority.ALERT -> "تنبيه عاجل"
                            }
                            FilterChip(
                                selected = selectedPriority == priority,
                                onClick = { selectedPriority = if (selectedPriority == priority) null else priority },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            when (broadcastsState) {
                is UiState.Loading -> item { CircularProgressIndicator(color = WasilEmerald) }
                is UiState.Error -> item { Text(broadcastsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    val filteredBroadcasts = broadcastsState.data.filter { item ->
                        val matchesPriority = selectedPriority == null || item.parsedPriority == selectedPriority
                        val q = broadcastQuery.trim()
                        val matchesQuery = q.isEmpty() ||
                            item.title.contains(q, ignoreCase = true) ||
                            item.body.contains(q, ignoreCase = true) ||
                            item.channelName.contains(q, ignoreCase = true)
                        matchesPriority && matchesQuery
                    }
                    if (filteredBroadcasts.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (broadcastsState.data.isEmpty()) {
                                        "لا توجد إعلانات حالياً. يمكنك نشر بث مباشر من لوحة التحكم."
                                    } else {
                                        "لا توجد إعلانات تطابق خيارات البحث أو التصفية."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredBroadcasts, key = { it.id }) { broadcast ->
                            BroadcastChannelCard(broadcast)
                        }
                    }
                }
            }
        }
    }

    if (showCreateStatus) {
        CreateStatusDialog(
            onDismiss = { showCreateStatus = false },
            onPublish = { caption, hex ->
                showCreateStatus = false
                onPostStatus(caption, hex)
            }
        )
    }

    if (viewingStory != null) {
        StatusStoryViewer(
            story = viewingStory!!,
            onDismiss = { viewingStory = null }
        )
    }
}

@Composable
private fun BroadcastChannelCard(item: BroadcastAnnouncement) {
    val badgeColor = when (item.parsedPriority) {
        BroadcastPriority.ALERT -> AlertRed
        BroadcastPriority.UPDATE -> AmberWarn
        BroadcastPriority.INFO -> WasilEmerald
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = badgeColor)
                    Spacer(Modifier.width(8.dp))
                    Text(item.channelName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = item.priority,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(item.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(
                text = formatTimestampShort(item.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreateStatusDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("") }
    val palette = listOf("#0B3E2F", "#1E3A8A", "#6D28D9", "#991B1B", "#0F766E", "#B45309")
    var selectedHex by remember { mutableStateOf(palette.first()) }
    val moods = listOf("✨", "🚀", "☕", "💡", "🎉", "🔥")
    val templates = listOf(
        "متاح الآن للمحادثة السريعة",
        "إنجاز جديد اليوم الحمد لله",
        "أعمل على مشروع ذكي جديد",
        "وقت القهوة والتركيز"
    )

    val previewText = listOf(selectedMood, caption.trim()).filter { it.isNotBlank() }.joinToString(" ")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نشر حالة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Live gradient preview card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    parseHexColor(selectedHex),
                                    parseHexColor(selectedHex).copy(alpha = 0.72f)
                                )
                            )
                        )
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewText.ifBlank { "معاينة حالتك ستظهر هنا" },
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("اكتب نص الحالة") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("status_caption_input")
                )

                // Mood emoji tags
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moods.forEach { emoji ->
                        FilterChip(
                            selected = selectedMood == emoji,
                            onClick = { selectedMood = if (selectedMood == emoji) "" else emoji },
                            label = { Text(emoji) }
                        )
                    }
                }

                // Quick templates
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    templates.forEach { tpl ->
                        AssistChip(
                            onClick = { caption = tpl },
                            label = { Text(tpl, maxLines = 1) }
                        )
                    }
                }

                // Color presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (selectedHex == hex) 3.dp else 1.dp,
                                    color = if (selectedHex == hex) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { selectedHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalCaption = previewText.ifBlank { caption.trim() }
                    if (finalCaption.isNotBlank()) onPublish(finalCaption, selectedHex)
                },
                enabled = previewText.isNotBlank(),
                modifier = Modifier.testTag("publish_status_button")
            ) { Text("نشر") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun StatusStoryViewer(
    story: StatusStory,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    LaunchedEffect(story.id) {
        delay(6000L)
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(parseHexColor(story.bgColorHex))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(story.authorName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = formatTimestampShort(story.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق الحالة", tint = Color.White)
                }
            }
        }

        Text(
            text = story.caption,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
        )

        Row(
            modifier = Modifier.align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(6.dp))
            Text("${story.viewCount} مشاهدة", color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private enum class CallFilterOption(val label: String) {
    ALL("الكل"),
    VOICE("صوتية"),
    VIDEO("فيديو"),
    MISSED("فائتة")
}

@Composable
fun CallsTabScreen(
    callLogsState: UiState<List<CallRecord>>,
    publicUsersState: UiState<List<PublicUser>>,
    currentUserId: String,
    onStartCall: (peerId: String, peerName: String, callType: CallType) -> Unit
) {
    var showPickContactDialog by remember { mutableStateOf(false) }
    var showCallLinkDialog by remember { mutableStateOf(false) }
    var callQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(CallFilterOption.ALL) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPickContactDialog = true },
                containerColor = WasilEmerald,
                contentColor = Color(0xFF002117),
                modifier = Modifier.testTag("new_call_fab")
            ) {
                Icon(Icons.Default.Call, contentDescription = "مكالمة جديدة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("سجل المكالمات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = { showCallLinkDialog = true },
                    modifier = Modifier.testTag("create_call_link_button")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رابط مكالمة")
                }
            }

            OutlinedTextField(
                value = callQuery,
                onValueChange = { callQuery = it },
                placeholder = { Text("ابحث في سجل المكالمات...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (callQuery.isNotBlank()) {
                        IconButton(onClick = { callQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("calls_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CallFilterOption.entries.forEach { option ->
                    FilterChip(
                        selected = activeFilter == option,
                        onClick = { activeFilter = option },
                        label = { Text(option.label) }
                    )
                }
            }

            when (callLogsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = WasilEmerald)
                }
                is UiState.Error -> Text(callLogsState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val filtered = callLogsState.data.filter { call ->
                        val matchesType = when (activeFilter) {
                            CallFilterOption.ALL -> true
                            CallFilterOption.VOICE -> call.parsedCallType == CallType.VOICE
                            CallFilterOption.VIDEO -> call.parsedCallType == CallType.VIDEO
                            CallFilterOption.MISSED -> call.parsedDirection == CallDirection.MISSED
                        }
                        val q = callQuery.trim()
                        val matchesQuery = q.isEmpty() || call.peerName.contains(q, ignoreCase = true)
                        matchesType && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (callLogsState.data.isEmpty()) {
                                    "لا توجد مكالمات مسجلة بعد. ابدأ مكالمة صوتية أو مرئية من هنا أو من داخل أي دردشة."
                                } else {
                                    "لا توجد مكالمات مطابقة للبحث أو الفلتر المحدد."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id }) { call ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (call.parsedDirection == CallDirection.MISSED) AlertRed.copy(alpha = 0.85f)
                                                    else WasilEmerald
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(call.peerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = when (call.parsedDirection) {
                                                        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                                                        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                                                        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                                                    },
                                                    contentDescription = null,
                                                    tint = if (call.parsedDirection == CallDirection.MISSED) AlertRed else WasilEmerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                val dirLabel = when (call.parsedDirection) {
                                                    CallDirection.INCOMING -> "واردة"
                                                    CallDirection.OUTGOING -> "صادرة"
                                                    CallDirection.MISSED -> "فائتة"
                                                }
                                                Text(
                                                    text = "$dirLabel • ${formatTimestampShort(call.createdAt)} • ${call.durationSeconds}ث",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (call.parsedDirection == CallDirection.MISSED) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onStartCall(call.peerId, call.peerName, call.parsedCallType) }) {
                                            Icon(
                                                imageVector = if (call.parsedCallType == CallType.VIDEO) Icons.Default.Videocam else Icons.Default.Call,
                                                contentDescription = "إعادة الاتصال",
                                                tint = WasilEmerald
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPickContactDialog) {
        val contacts = (publicUsersState as? UiState.Success)?.data.orEmpty()
            .filter { it.userId != currentUserId && !it.banned }
        AlertDialog(
            onDismissRequest = { showPickContactDialog = false },
            title = { Text("اختر جهة اتصال للمكالمة") },
            text = {
                if (contacts.isEmpty()) {
                    Text("لا يوجد مستخدمون آخرون متاحون للمكالمة حالياً. يمكنك تجربة المكالمة مع الدعم الفني الافتراضي.")
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(contacts, key = { it.userId }) { user ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(user.displayName, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    showPickContactDialog = false
                                    onStartCall(user.userId, user.displayName, CallType.VOICE)
                                }) { Icon(Icons.Default.Call, contentDescription = "اتصال صوتي") }
                                IconButton(onClick = {
                                    showPickContactDialog = false
                                    onStartCall(user.userId, user.displayName, CallType.VIDEO)
                                }) { Icon(Icons.Default.Videocam, contentDescription = "اتصال فيديو") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (contacts.isEmpty()) {
                    TextButton(onClick = {
                        showPickContactDialog = false
                        onStartCall("support_desk", "مركز دعم WasilChat", CallType.VOICE)
                    }) { Text("اتصال تجريبي") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickContactDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showCallLinkDialog) {
        CallLinkGeneratorDialog(
            onDismiss = { showCallLinkDialog = false },
            onJoinNow = { linkCode, callType ->
                showCallLinkDialog = false
                onStartCall("room_$linkCode", "غرفة اجتماع $linkCode", callType)
            }
        )
    }
}

@Composable
private fun CallLinkGeneratorDialog(
    onDismiss: () -> Unit,
    onJoinNow: (code: String, callType: CallType) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedType by remember { mutableStateOf(CallType.VIDEO) }
    val roomCode = remember { UUID.randomUUID().toString().take(8).uppercase() }
    val callUrl = "https://wasilchat.cloud/call/$roomCode"
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء رابط مكالمة قابل للمشاركة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "شارك هذا الرابط لدعوة فريقك أو أصدقائك إلى مكالمة مباشرة داخل WasilChat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == CallType.VIDEO,
                        onClick = { selectedType = CallType.VIDEO },
                        label = { Text("فيديو") },
                        leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = selectedType == CallType.VOICE,
                        onClick = { selectedType = CallType.VOICE },
                        label = { Text("صوت") },
                        leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = callUrl,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(callUrl))
                            copied = true
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ رابط المكالمة")
                        }
                    }
                }
                if (copied) {
                    Text(
                        "تم نسخ الرابط بنجاح!",
                        style = MaterialTheme.typography.labelSmall,
                        color = WasilEmerald
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onJoinNow(roomCode, selectedType) }) {
                Text("بدء الغرفة الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun ActiveCallOverlay(
    session: ActiveCallSession,
    onEndCall: () -> Unit
) {
    BackHandler { onEndCall() }
    var elapsedSec by remember(session) { mutableLongStateOf(0L) }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }

    LaunchedEffect(session) {
        while (true) {
            delay(1000L)
            elapsedSec++
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF071A17), WasilDeepTeal, Color(0xFF0B141A))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(36.dp))
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(WasilEmerald.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(session.peerName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(Modifier.height(6.dp))
            val mins = elapsedSec / 60
            val secs = elapsedSec % 60
            Text(
                text = "${if (session.callType == CallType.VIDEO) "مكالمة فيديو" else "مكالمة صوتية"} • %02d:%02d".format(mins, secs),
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFA7F3D0)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { speaker = !speaker },
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (speaker) WasilEmerald else Color.White.copy(alpha = 0.16f))
            ) {
                Icon(Icons.Default.VolumeUp, contentDescription = "مكبر الصوت", tint = Color.White)
            }
            IconButton(
                onClick = { muted = !muted },
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (muted) Color.White else Color.White.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "كتم الميكروفون",
                    tint = if (muted) Color.Black else Color.White
                )
            }
            IconButton(
                onClick = onEndCall,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AlertRed)
                    .testTag("end_call_button")
            ) {
                Icon(Icons.Default.CallEnd, contentDescription = "إنهاء المكالمة", tint = Color.White)
            }
        }
    }
}

private fun parseHexColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { WasilDeepTeal }
}
