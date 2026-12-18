package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import android.content.Context
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.R
import com.example.core.SignatureDiagnostics
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.data.repository.ServerAuthSession
import com.example.data.repository.WasilNodeServerClient
import com.example.ui.theme.AiAccent
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.WasilEmerald
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterLocalMode: (displayName: String, handle: String) -> Unit,
    onEnterServerMode: (ServerAuthSession) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var checkingAuto by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showLocalDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showProvidersGuide by remember { mutableStateOf(false) }
    var showShaDiagnostics by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                checkingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                checkingAuto = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF07161B),
                        Color(0xFF0B2520),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(26.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_auth_hero),
                        contentDescription = "WasilChat Smart Hub",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xD907161B))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_wasil_logo),
                            contentDescription = "WasilChat Logo",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "WasilChat Pro • واصل شات",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الإصدار المطور • ذكاء اصطناعي ولوحة خادم كاملة",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB7E4D4)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = "اختر طريقة الدخول المناسبة لك",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "المزامنة السحابية عبر Google، أو الدخول الفوري بالوضع المحلي لتجربة كل الميزات فوراً حتى بدون إعداد SHA-1.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = AmberWarn.copy(alpha = 0.14f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = { showShaDiagnostics = true }) {
                                Text("عرض تفاصيل الإصلاح (SHA-1 / Firebase)")
                            }
                        }
                    }
                }

                // Method 1: Interactive Google Sign-In
                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                                errorMessage = "تم إلغاء نافذة Google أو لم تُعتمد بصمة SHA-1 لتوقيع هذا التطبيق. يمكنك المحاولة مرة أخرى أو الدخول بالوضع المحلي."
                            }
                        )
                    },
                    enabled = !isLoading && !checkingAuto,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WasilEmerald,
                        contentColor = Color(0xFF002117)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading || checkingAuto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color(0xFF002117),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (checkingAuto) "جاري التحقق من الجلسة..." else "جاري فتح Google...",
                            style = MaterialTheme.typography.titleSmall
                        )
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تسجيل الدخول عبر Google (سحابي)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Method 2: Quick One-Tap Retry
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        attemptAutoSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onUnauthenticated = {
                                isLoading = false
                            },
                            scope = scope,
                            onError = { msg -> errorMessage = msg }
                        )
                    },
                    enabled = !isLoading && !checkingAuto,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("one_tap_sign_in_button")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("دخول سريع بحساب Google المحفوظ (One-Tap)")
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = "  أو  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))

                // Method 3: Connect to Self-Hosted Node.js JSON Server + Web Dashboard
                Button(
                    onClick = { showServerDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0EA5E9),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("node_server_button")
                ) {
                    Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "الاتصال بخادم Node.js الخاص (بريد/هاتف)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Method 4: Instant Local Workspace (zero Firestore/prohibited auth calls)
                Button(
                    onClick = { showLocalDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AiAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("local_workspace_button")
                ) {
                    Icon(Icons.Default.OfflineBolt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "الدخول بالوضع المحلي الفوري (بدون سحابة)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Method 4: Phone / Email Setup Guide
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showProvidersGuide = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("هاتف / بريد", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showShaDiagnostics = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تشخيص Google", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(Modifier.height(20.dp))

                FeaturePillRow(
                    icon = Icons.Default.AutoAwesome,
                    tint = AiAccent,
                    title = "ذكاء اصطناعي واستطلاعات وبحث ذكي",
                    subtitle = "ردود فورية، تلخيص، ترجمة، استطلاعات رأي، ورسائل ذاتية الاختفاء"
                )
                Spacer(Modifier.height(8.dp))
                FeaturePillRow(
                    icon = Icons.Default.AdminPanelSettings,
                    tint = WasilEmerald,
                    title = "لوحة تحكم خادم وإحصائيات بيانية",
                    subtitle = "رسوم بيانية مباشرة، سجل أحداث، إدارة قنوات، وقواعد رقابة متقدمة"
                )
            }
        }
    }

    if (showLocalDialog) {
        var name by remember { mutableStateOf("") }
        var handle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLocalDialog = false },
            title = { Text("الدخول بالوضع المحلي الفوري") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "يتيح لك هذا الوضع تجربة جميع ميزات WasilChat فوراً داخل الجهاز بدون اتصال بقاعدة بيانات السحابة (لن يتم استدعاء Firestore حتى تسجل بـ Google).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسمك الظاهر") },
                        placeholder = { Text("مثال: أحمد علي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("local_name_input")
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("رقم هاتف أو معرّف للعرض (اختياري)") },
                        placeholder = { Text("+20 100 000 0000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocalDialog = false
                        onEnterLocalMode(
                            name.trim().ifBlank { "مستخدم محلي" },
                            handle.trim().ifBlank { "local_operator" }
                        )
                    },
                    modifier = Modifier.testTag("confirm_local_enter_button")
                ) {
                    Text("دخول الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocalDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showProvidersGuide) {
        AlertDialog(
            onDismissRequest = { showProvidersGuide = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Email, contentDescription = null, tint = WasilEmerald)
                    Spacer(Modifier.width(8.dp))
                    Text("تفعيل الهاتف والبريد في Firebase")
                }
            },
            text = {
                Text(
                    text = "في هذه البيئة السحابية يتم تهيئة تسجيل الدخول عبر Google تلقائياً فقط. لتفعيل التسجيل برقم الهاتف (SMS) أو البريد الإلكتروني وكلمة المرور بشكل فعلي وآمن:\n\n1. افتح لوحة Firebase Console لمشروعك.\n2. انتقل إلى Authentication → Sign-in method.\n3. فعّل Email/Password أو Phone.\n4. أعد بناء التطبيق.\n\nوحتى ذلك الحين يمكنك الدخول فوراً عبر Google أو الوضع المحلي التجريبي.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showProvidersGuide = false }) { Text("حسناً") }
            }
        )
    }

    if (showServerDialog) {
        NodeServerAuthDialog(
            onDismiss = { showServerDialog = false },
            onConnected = { session ->
                showServerDialog = false
                onEnterServerMode(session)
            }
        )
    }

    if (showShaDiagnostics) {
        val clipboard = LocalClipboardManager.current
        val sig = remember(context) { SignatureDiagnostics.readCurrentApkSignature(context) }
        var copiedLabel by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showShaDiagnostics = false },
            title = { Text("بصمة توقيع التطبيق الفعلية (APK)") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "هذه هي البصمة الحقيقية التي وُقِّع بها هذا التطبيق المثبّت حالياً على هاتفك. قارنها بالمسجلة داخل Firebase Console:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Package Name:", style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                            Text(sig.packageName, style = MaterialTheme.typography.bodySmall)
                            Text("SHA-1 الفعلي لهذا الـ APK:", style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                            Text(sig.sha1, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("SHA-256 الفعلي:", style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                            Text(sig.sha256, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(sig.sha1))
                                copiedLabel = "تم نسخ SHA-1 الفعلي!"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("نسخ SHA-1", style = MaterialTheme.typography.labelMedium) }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(sig.sha256))
                                copiedLabel = "تم نسخ SHA-256!"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("نسخ SHA-256", style = MaterialTheme.typography.labelMedium) }
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(sig.packageName))
                            copiedLabel = "تم نسخ اسم الحزمة!"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نسخ اسم الحزمة (Package Name)")
                    }
                    if (copiedLabel != null) {
                        Text(copiedLabel!!, style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                    }
                    Text(
                        text = "تنبيه مهم لـ CodeAssist: يجب أن يكون default_web_client_id هو العميل من نوع Web (client_type: 3) وليس Android (client_type: 1)، وأن تتطابق بصمة SHA-1 أعلاه مع Firebase.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showShaDiagnostics = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun NodeServerAuthDialog(
    onDismiss: () -> Unit,
    onConnected: (ServerAuthSession) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("wasil_prefs", Context.MODE_PRIVATE) }
    var serverUrl by remember { mutableStateOf(prefs.getString("node_server_url", "http://192.168.1.10:3000") ?: "") }
    var isRegister by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الاتصال بخادم WasilChat الخاص") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "اتصل بخادم Node.js وقاعدة بيانات JSON (موجود داخل مجلد wasilchat-server) وتحكم بالكامل من متصفح الويب.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("رابط الخادم (مثال: http://192.168.1.10:3000)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("node_server_url_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            busy = true
                            errorText = null
                            statusText = null
                            scope.launch {
                                WasilNodeServerClient.checkHealth(serverUrl)
                                    .onSuccess { info ->
                                        prefs.edit().putString("node_server_url", serverUrl.trim().trimEnd('/')).apply()
                                        statusText = "متصل: ${info.serverName} (${info.usersCount} مستخدم • ${info.chatsCount} محادثة)"
                                    }
                                    .onFailure { err ->
                                        errorText = err.localizedMessage ?: "تعذر الاتصال بالخادم"
                                    }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("فحص الاتصال", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = { isRegister = !isRegister }) {
                        Text(if (isRegister) "لدي حساب" else "إنشاء حساب")
                    }
                }
                if (isRegister) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("البريد الإلكتروني أو رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("node_server_identifier_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور") },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "إظهار/إخفاء كلمة المرور"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("node_server_password_input")
                )
                if (!statusText.isNullOrBlank()) {
                    Text(statusText!!, style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                }
                if (!errorText.isNullOrBlank()) {
                    Text(errorText!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    busy = true
                    errorText = null
                    scope.launch {
                        WasilNodeServerClient.authenticate(
                            rawBaseUrl = serverUrl,
                            isRegister = isRegister,
                            displayName = displayName,
                            identifier = identifier,
                            password = password
                        ).onSuccess { session ->
                            prefs.edit().putString("node_server_url", session.baseUrl).apply()
                            onConnected(session)
                        }.onFailure { err ->
                            errorText = err.localizedMessage ?: "فشل تسجيل الدخول"
                        }
                        busy = false
                    }
                },
                enabled = !busy && identifier.isNotBlank() && password.isNotBlank()
            ) {
                Text(if (busy) "جاري الاتصال..." else if (isRegister) "تسجيل ودخول" else "دخول للخادم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun FeaturePillRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
