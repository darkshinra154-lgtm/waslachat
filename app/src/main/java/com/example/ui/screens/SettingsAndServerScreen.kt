package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SignatureDiagnostics
import com.example.data.model.AppFontScale
import com.example.data.model.ChatMessage
import com.example.data.model.ChatWallpaperPreset
import com.example.data.model.UserPrivacySettings
import com.example.data.repository.WasilNodeServerClient
import com.example.ui.theme.WasilEmerald
import com.example.ui.theme.WasilEmeraldDark
import com.example.ui.viewmodel.WasilUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndServerScreen(
    uiState: WasilUiState,
    starredMessages: List<Pair<String, ChatMessage>>,
    onBack: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onUpdatePrivacy: (UserPrivacySettings) -> Unit,
    onToggleTheme: () -> Unit,
    onSetWallpaper: (ChatWallpaperPreset) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val apkSig = remember(context) { SignatureDiagnostics.readCurrentApkSignature(context) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showStarredDialog by remember { mutableStateOf(false) }
    var showSigDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات والخادم", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp, 8.dp, 14.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showProfileDialog = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(WasilEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                uiState.currentDisplayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = WasilEmeraldDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                uiState.currentDisplayName.ifBlank { "مستخدم Wasil" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                uiState.privacySettings.aboutText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                uiState.currentEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showProfileDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل الملف")
                        }
                    }
                }
            }

            // Node.js Server Status Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.isNodeServerMode)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (uiState.isNodeServerMode) "متصل بخادم Node.js JSON" else "الوضع المحلي (بدون خادم)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (uiState.isNodeServerMode)
                                "العنوان: ${uiState.nodeServerUrl}\nجميع المحادثات والحالات تتزامن مع لوحة تحكم الويب."
                            else
                                "يمكنك تسجيل الخروج والاتصال بخادم Node.js الخاص بك في أي وقت لإدارة التطبيق من موقع لوحة التحكم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (uiState.isNodeServerMode) {
                                Button(
                                    onClick = onSyncNow,
                                    modifier = Modifier.weight(1f).testTag("settings_sync_button")
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("مزامنة الآن")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val url = WasilNodeServerClient.normalizeBaseUrl(uiState.nodeServerUrl)
                                    if (url == null) {
                                        onNotify("رابط الخادم غير صالح")
                                    } else {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }.onFailure { onNotify("تعذر فتح المتصفح") }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("settings_open_dashboard_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("لوحة التحكم")
                            }
                        }
                    }
                }
            }

            // Privacy Settings
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("الخصوصية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إظهار آخر ظهور", fontWeight = FontWeight.Medium)
                                Text("السماح للآخرين برؤية وقت اتصالك", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = uiState.privacySettings.lastSeenVisible,
                                onCheckedChange = {
                                    onUpdatePrivacy(uiState.privacySettings.copy(lastSeenVisible = it))
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("مؤشرات قراءة الرسائل (الصحّين الزرقاء)", fontWeight = FontWeight.Medium)
                                Text("إظهار علامة القراءة الزرقاء في المحادثات", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = uiState.privacySettings.readReceiptsEnabled,
                                onCheckedChange = {
                                    onUpdatePrivacy(uiState.privacySettings.copy(readReceiptsEnabled = it))
                                }
                            )
                        }
                    }
                }
            }

            // Appearance & Wallpaper
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggleTheme() },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Brightness4, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text("الوضع الداكن", fontWeight = FontWeight.Medium)
                            }
                            Switch(checked = uiState.isDarkTheme, onCheckedChange = { onToggleTheme() })
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showWallpaperDialog = true }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("خلفية الدردشات", fontWeight = FontWeight.Medium)
                                Text(uiState.wallpaperPreset.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("حجم خط الرسائل", fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppFontScale.entries.forEach { scale ->
                                FilterChip(
                                    selected = uiState.fontScale == scale,
                                    onClick = { onSetFontScale(scale) },
                                    label = { Text(scale.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Starred & App Info
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showStarredDialog = true }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = WasilEmerald)
                            Spacer(Modifier.width(12.dp))
                            Text("الرسائل المميزة بنجمة", fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                                Text(
                                    starredMessages.size.toString(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSigDialog = true }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("معلومات التطبيق وبصمة SHA-1", fontWeight = FontWeight.Medium)
                                Text(apkSig.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Sign Out / Switch Server
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_signout_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (uiState.isNodeServerMode) "قطع الاتصال بالخادم / تبديل الحساب" else "العودة لشاشة الاتصال بخادم Node.js",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(uiState.currentDisplayName) }
        var about by remember { mutableStateOf(uiState.privacySettings.aboutText) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الظاهر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("الحالة / نبذة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, about)
                    showProfileDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            title = { Text("اختيار خلفية الدردشات") },
            text = {
                Column {
                    ChatWallpaperPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetWallpaper(preset)
                                    showWallpaperDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.wallpaperPreset == preset,
                                onClick = {
                                    onSetWallpaper(preset)
                                    showWallpaperDialog = false
                                }
                            )
                            Text(preset.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallpaperDialog = false }) { Text("تم") }
            }
        )
    }

    if (showStarredDialog) {
        AlertDialog(
            onDismissRequest = { showStarredDialog = false },
            title = { Text("الرسائل المميزة بنجمة (${starredMessages.size})") },
            text = {
                if (starredMessages.isEmpty()) {
                    Text("لا توجد رسائل مميزة بنجمة حتى الآن.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        starredMessages.take(8).forEach { (chatTitle, msg) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(chatTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(msg.text, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStarredDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showSigDialog) {
        AlertDialog(
            onDismissRequest = { showSigDialog = false },
            title = { Text("معلومات التطبيق (لربط Google مستقبلاً)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Package: ${apkSig.packageName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("SHA-1:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(apkSig.sha1, style = MaterialTheme.typography.bodySmall)
                    Text("SHA-256:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(apkSig.sha256, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("SHA-1", apkSig.sha1))
                    onNotify("تم نسخ SHA-1")
                }) { Text("نسخ SHA-1") }
            },
            dismissButton = {
                TextButton(onClick = { showSigDialog = false }) { Text("إغلاق") }
            }
        )
    }
}
