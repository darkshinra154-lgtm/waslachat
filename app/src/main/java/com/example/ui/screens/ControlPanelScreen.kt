package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.AuditLogEntry
import com.example.data.model.BroadcastAnnouncement
import com.example.data.model.BroadcastPriority
import com.example.data.model.Chat
import com.example.data.model.ChatType
import com.example.data.model.ModerationReport
import com.example.data.model.PublicUser
import com.example.data.model.ReportStatus
import com.example.data.model.ServerNodeConfig
import com.example.data.model.StatusStory
import com.example.ui.theme.AiAccent
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.WasilEmerald

@Composable
fun ControlPanelScreen(
    isAdminOperator: Boolean,
    isLocalMode: Boolean,
    serverBaseUrl: String? = null,
    currentUserId: String,
    chatsState: UiState<List<Chat>>,
    publicUsersState: UiState<List<PublicUser>>,
    statusesState: UiState<List<StatusStory>>,
    broadcastsState: UiState<List<BroadcastAnnouncement>>,
    reportsState: UiState<List<ModerationReport>>,
    auditLogs: List<AuditLogEntry>,
    serverConfigState: UiState<ServerNodeConfig>,
    moderationTestState: UiState<String>?,
    onSaveServerConfig: (ServerNodeConfig) -> Unit,
    onPublishBroadcast: (channel: String, title: String, body: String, priority: BroadcastPriority) -> Unit,
    onTestAiModeration: (sample: String, keywords: String) -> Unit,
    onUpdateReportStatus: (reportId: String, status: ReportStatus) -> Unit,
    onToggleUserVerified: (PublicUser) -> Unit,
    onToggleUserBanned: (PublicUser) -> Unit,
    onUpdateOwnProfile: (name: String, about: String) -> Unit,
    onExitLocalToSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("الخادم والمراقبة", "المستخدمون", "البث والقنوات", "الذكاء والرقابة", "سجل العمليات")
    val chatsList = (chatsState as? UiState.Success)?.data.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        // Role & Server Status Banner
        Surface(
            color = if (isLocalMode) AmberWarn.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (isLocalMode) Icons.Default.OfflineBolt else Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = if (isLocalMode) AmberWarn else WasilEmerald
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when {
                                isLocalMode -> "بيئة العمل المحلية (معزولة عن السحابة)"
                                isAdminOperator -> "وضع المسؤول العام (Root Admin)"
                                else -> "وضع مشغّل العقدة السحابية"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isLocalMode) "جميع المزايا تعمل محلياً • جاهز للربط بـ Google" else "متصل بـ Firestore Enterprise + Gemini AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (isLocalMode) {
                    Button(
                        onClick = onExitLocalToSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = WasilEmerald, contentColor = Color(0xFF002117)),
                        modifier = Modifier.testTag("switch_to_cloud_button")
                    ) {
                        Text("ربط سحابي")
                    }
                } else {
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                        Text("خروج")
                    }
                }
            }
        }

        // Control Panel Sub-Navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedSection == idx,
                    onClick = { selectedSection = idx },
                    label = { Text(title) }
                )
            }
        }

        when (selectedSection) {
            0 -> ServerTelemetrySection(
                isLocalMode = isLocalMode,
                serverBaseUrl = serverBaseUrl,
                chatsCount = chatsList.size,
                aiChatsCount = chatsList.count { it.parsedChatType == ChatType.AI },
                groupsCount = chatsList.count { it.parsedChatType == ChatType.GROUP },
                usersCount = (publicUsersState as? UiState.Success)?.data?.size ?: 0,
                statusesCount = (statusesState as? UiState.Success)?.data?.size ?: 0,
                broadcastsCount = (broadcastsState as? UiState.Success)?.data?.size ?: 0,
                openReportsCount = (reportsState as? UiState.Success)?.data?.count { it.parsedStatus == ReportStatus.OPEN } ?: 0,
                serverConfigState = serverConfigState,
                onSaveServerConfig = onSaveServerConfig,
                onExitLocalToSignIn = onExitLocalToSignIn
            )
            1 -> UsersManagementSection(
                currentUserId = currentUserId,
                isAdminOperator = isAdminOperator,
                publicUsersState = publicUsersState,
                onToggleVerified = onToggleUserVerified,
                onToggleBanned = onToggleUserBanned,
                onUpdateOwnProfile = onUpdateOwnProfile
            )
            2 -> BroadcastControlSection(
                broadcastsState = broadcastsState,
                onPublishBroadcast = onPublishBroadcast
            )
            3 -> AiAndModerationSection(
                serverConfigState = serverConfigState,
                reportsState = reportsState,
                moderationTestState = moderationTestState,
                isAdminOperator = isAdminOperator,
                onSaveServerConfig = onSaveServerConfig,
                onTestAiModeration = onTestAiModeration,
                onUpdateReportStatus = onUpdateReportStatus
            )
            4 -> AuditLogSection(auditLogs = auditLogs)
        }
    }
}

@Composable
private fun ServerTelemetrySection(
    isLocalMode: Boolean,
    serverBaseUrl: String?,
    chatsCount: Int,
    aiChatsCount: Int,
    groupsCount: Int,
    usersCount: Int,
    statusesCount: Int,
    broadcastsCount: Int,
    openReportsCount: Int,
    serverConfigState: UiState<ServerNodeConfig>,
    onSaveServerConfig: (ServerNodeConfig) -> Unit,
    onExitLocalToSignIn: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val dbId = remember(context) { context.getString(R.string.firestore_database_id) }
    val config = (serverConfigState as? UiState.Success)?.data

    var nodeName by remember(config) { mutableStateOf(config?.nodeName ?: "WasilCloud Node-01") }
    var webhookUrl by remember(config) { mutableStateOf(config?.webhookEndpoint ?: "https://wasilchat.cloud/api/v1/webhook") }
    var maintenanceMode by remember(config) { mutableStateOf(config?.maintenanceMode ?: false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!serverBaseUrl.isNullOrBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0EA5E9).copy(alpha = 0.14f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "موقع لوحة التحكم الخارجي (خادم Node.js + JSON)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = serverBaseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (serverBaseUrl.startsWith("http://") || serverBaseUrl.startsWith("https://")) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(serverBaseUrl)))
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9), contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("فتح موقع التحكم")
                            }
                            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(serverBaseUrl)) }) {
                                Text("نسخ الرابط")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    title = "المستخدمون",
                    value = usersCount.toString(),
                    icon = Icons.Default.Group,
                    tint = WasilEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    title = "المحادثات النشطة",
                    value = chatsCount.toString(),
                    icon = Icons.Default.CloudDone,
                    tint = AiAccent,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    title = "الحالات والبث",
                    value = "${statusesCount + broadcastsCount}",
                    icon = Icons.Default.Campaign,
                    tint = WasilEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    title = "بلاغات مفتوحة",
                    value = openReportsCount.toString(),
                    icon = Icons.Default.Report,
                    tint = if (openReportsCount > 0) AlertRed else WasilEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Visual Analytics Bar Chart
        item {
            AnalyticsBarChartCard(
                bars = listOf(
                    AnalyticsBar("محادثات", chatsCount, WasilEmerald),
                    AnalyticsBar("ذكاء AI", aiChatsCount, AiAccent),
                    AnalyticsBar("مجموعات", groupsCount, Color(0xFF0EA5E9)),
                    AnalyticsBar("حالات", statusesCount, Color(0xFF14B8A6)),
                    AnalyticsBar("بث", broadcastsCount, AmberWarn),
                    AnalyticsBar("بلاغات", openReportsCount, AlertRed)
                )
            )
        }

        // Connection Diagnostics Card
        item {
            Surface(
                color = if (isLocalMode) AmberWarn.copy(alpha = 0.12f) else WasilEmerald.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isLocalMode) Icons.Default.OfflineBolt else Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = if (isLocalMode) AmberWarn else WasilEmerald
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isLocalMode) "تشخيص الاتصال: وضع محلي معزول" else "تشخيص الاتصال: مزامنة سحابية نشطة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "معرف قاعدة البيانات: $dbId",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isLocalMode) {
                        OutlinedButton(onClick = onExitLocalToSignIn) {
                            Text("تسجيل الدخول بـ Google لتفعيل المزامنة السحابية")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = WasilEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("إعدادات الخادم السحابي وبوابة API", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Database ID: $dbId",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nodeName,
                        onValueChange = { nodeName = it },
                        label = { Text("اسم عقدة الخادم (Server Node)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = webhookUrl,
                        onValueChange = { webhookUrl = it },
                        label = { Text("رابط Webhook / Gateway") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("وضع الصيانة (Maintenance Mode)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "يعرض تنبيه صيانة في لوحة المراقبة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val base = config ?: ServerNodeConfig()
                                onSaveServerConfig(
                                    base.copy(
                                        nodeName = nodeName,
                                        webhookEndpoint = webhookUrl,
                                        maintenanceMode = maintenanceMode
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WasilEmerald, contentColor = Color(0xFF002117)),
                            modifier = Modifier.weight(1f).testTag("save_server_config_button")
                        ) {
                            Text("حفظ إعدادات الخادم")
                        }
                        OutlinedButton(
                            onClick = {
                                val spec = """{"node":"$nodeName","databaseId":"$dbId","webhook":"$webhookUrl","maintenance":$maintenanceMode}"""
                                clipboard.setText(AnnotatedString(spec))
                            }
                        ) {
                            Text("نسخ JSON")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = tint)
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UsersManagementSection(
    currentUserId: String,
    isAdminOperator: Boolean,
    publicUsersState: UiState<List<PublicUser>>,
    onToggleVerified: (PublicUser) -> Unit,
    onToggleBanned: (PublicUser) -> Unit,
    onUpdateOwnProfile: (String, String) -> Unit
) {
    val users = (publicUsersState as? UiState.Success)?.data.orEmpty()
    val me = users.firstOrNull { it.userId == currentUserId }
    var myName by remember(me) { mutableStateOf(me?.displayName ?: "") }
    var myAbout by remember(me) { mutableStateOf(me?.about ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ملفي الشخصي وحالتي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = myName,
                        onValueChange = { myName = it },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = myAbout,
                        onValueChange = { myAbout = it },
                        label = { Text("النبذة (About)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateOwnProfile(myName, myAbout) },
                        colors = ButtonDefaults.buttonColors(containerColor = WasilEmerald, contentColor = Color(0xFF002117))
                    ) {
                        Text("تحديث الملف الشخصي")
                    }
                }
            }
        }

        item {
            Text(
                text = "دليل المستخدمين (${users.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(users, key = { it.userId }) { user ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (user.banned) AlertRed else WasilEmerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(user.displayName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (user.verified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, contentDescription = "موثق", tint = WasilEmerald, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = if (user.banned) "محظور" else user.about,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (user.banned) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isAdminOperator && user.userId != currentUserId) {
                        OutlinedButton(onClick = { onToggleVerified(user) }) {
                            Text(if (user.verified) "إلغاء توثيق" else "توثيق")
                        }
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { onToggleBanned(user) }) {
                            Icon(Icons.Default.Block, contentDescription = "حظر/فك حظر", tint = AlertRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BroadcastControlSection(
    broadcastsState: UiState<List<BroadcastAnnouncement>>,
    onPublishBroadcast: (String, String, String, BroadcastPriority) -> Unit
) {
    var channelName by remember { mutableStateOf("قناة Wasil الرسمية") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(BroadcastPriority.INFO) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("إرسال بث مباشر من الخادم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = channelName,
                        onValueChange = { channelName = it },
                        label = { Text("اسم القناة / المصدر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الإعلان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("broadcast_title_input")
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("نص البث") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("broadcast_body_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BroadcastPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.name) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank() && body.isNotBlank()) {
                                onPublishBroadcast(channelName, title, body, priority)
                                title = ""
                                body = ""
                            }
                        },
                        enabled = title.isNotBlank() && body.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = WasilEmerald, contentColor = Color(0xFF002117)),
                        modifier = Modifier.fillMaxWidth().testTag("publish_broadcast_button")
                    ) {
                        Text("نشر البث الآن")
                    }
                }
            }
        }

        val broadcasts = (broadcastsState as? UiState.Success)?.data.orEmpty()
        items(broadcasts, key = { it.id }) { item ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${item.channelName} • ${item.priority}", style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(item.body, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AiAndModerationSection(
    serverConfigState: UiState<ServerNodeConfig>,
    reportsState: UiState<List<ModerationReport>>,
    moderationTestState: UiState<String>?,
    isAdminOperator: Boolean,
    onSaveServerConfig: (ServerNodeConfig) -> Unit,
    onTestAiModeration: (String, String) -> Unit,
    onUpdateReportStatus: (String, ReportStatus) -> Unit
) {
    val config = (serverConfigState as? UiState.Success)?.data ?: ServerNodeConfig()
    var aiPersona by remember(config) { mutableStateOf(config.aiPersona) }
    var smartReplies by remember(config) { mutableStateOf(config.smartRepliesEnabled) }
    var autoTranslate by remember(config) { mutableStateOf(config.autoTranslateEnabled) }
    var targetLanguage by remember(config) { mutableStateOf(config.targetLanguage) }
    var blockedKeywords by remember(config) { mutableStateOf(config.moderationKeywords) }
    var sampleMessage by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AiAccent)
                        Spacer(Modifier.width(8.dp))
                        Text("توجيه محرك الذكاء الاصطناعي (Gemini AI)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = aiPersona,
                        onValueChange = { aiPersona = it },
                        label = { Text("شخصية وتوجيه المساعد الذكي") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetLanguage,
                        onValueChange = { targetLanguage = it },
                        label = { Text("لغة الترجمة والتلخيص الافتراضية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = blockedKeywords,
                        onValueChange = { blockedKeywords = it },
                        label = { Text("كلمات الحظر التلقائي (مفصولة بفاصلة)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل الردود الذكية المقترحة", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = smartReplies, onCheckedChange = { smartReplies = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل وضع الترجمة السريعة", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = autoTranslate, onCheckedChange = { autoTranslate = it })
                    }
                    Button(
                        onClick = {
                            onSaveServerConfig(
                                config.copy(
                                    aiPersona = aiPersona,
                                    smartRepliesEnabled = smartReplies,
                                    autoTranslateEnabled = autoTranslate,
                                    targetLanguage = targetLanguage,
                                    moderationKeywords = blockedKeywords
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccent, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تطبيق قواعد الذكاء والرقابة")
                    }
                }
            }
        }

        // Live AI Moderation Tester
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = WasilEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("اختبار فاحص الأمان الذكي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = sampleMessage,
                        onValueChange = { sampleMessage = it },
                        label = { Text("أدخل رسالة لاختبار فحص الأمان") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (sampleMessage.isNotBlank()) onTestAiModeration(sampleMessage, blockedKeywords)
                        },
                        enabled = sampleMessage.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = WasilEmerald, contentColor = Color(0xFF002117))
                    ) {
                        Text("فحص بالذكاء الاصطناعي")
                    }
                    when (moderationTestState) {
                        is UiState.Loading -> CircularProgressIndicator(color = AiAccent)
                        is UiState.Error -> Text(moderationTestState.message, color = AlertRed)
                        is UiState.Success -> Text(moderationTestState.data, style = MaterialTheme.typography.bodyMedium)
                        null -> Unit
                    }
                }
            }
        }

        // Reports Queue
        item {
            Text("تذاكر الرقابة والبلاغات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        val reports = (reportsState as? UiState.Success)?.data.orEmpty()
        if (reports.isEmpty()) {
            item {
                Text(
                    "لا توجد بلاغات مفتوحة حالياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(reports, key = { it.id }) { report ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("بلاغ (${report.severity})", style = MaterialTheme.typography.labelMedium, color = AmberWarn)
                            Text(report.status, style = MaterialTheme.typography.labelMedium, color = WasilEmerald)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(report.reason, style = MaterialTheme.typography.bodyMedium)
                        if (isAdminOperator && report.parsedStatus == ReportStatus.OPEN) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onUpdateReportStatus(report.id, ReportStatus.RESOLVED) }) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("اعتماد الحل")
                                }
                                OutlinedButton(onClick = { onUpdateReportStatus(report.id, ReportStatus.DISMISSED) }) {
                                    Text("رفض")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class AnalyticsBar(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
private fun AnalyticsBarChartCard(bars: List<AnalyticsBar>) {
    val maxVal = (bars.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.BarChart, contentDescription = null, tint = WasilEmerald)
                Spacer(Modifier.width(8.dp))
                Text(
                    "مؤشرات نشاط المنصة المباشرة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = bars.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.52f).coerceAtLeast(12f)
                val maxHeight = size.height - 12f
                bars.forEachIndexed { idx, bar ->
                    val ratio = (bar.count.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val barHeight = maxHeight * ratio
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val y = size.height - barHeight
                    // Track background
                    drawRoundRect(
                        color = Color.Gray.copy(alpha = 0.16f),
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    // Value bar
                    drawRoundRect(
                        color = bar.color,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEach { bar ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = bar.count.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = bar.color
                        )
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogSection(auditLogs: List<AuditLogEntry>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = WasilEmerald)
                Spacer(Modifier.width(8.dp))
                Text(
                    "سجل العمليات والأحداث (${auditLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (auditLogs.isEmpty()) {
            item {
                Text(
                    "لا توجد عمليات مسجلة حتى الآن.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(auditLogs, key = { it.id }) { entry ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(entry.timeLabel, style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                    }
                }
            }
        }
    }
}
