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
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.theme.AiAccent
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.WasilEmerald

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterLocalMode: (displayName: String, handle: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var checkingAuto by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showLocalDialog by remember { mutableStateOf(false) }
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

                // Method 3: Instant Local Workspace (zero Firestore/prohibited auth calls)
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

    if (showShaDiagnostics) {
        val clipboard = LocalClipboardManager.current
        val pkgName = context.packageName
        AlertDialog(
            onDismissRequest = { showShaDiagnostics = false },
            title = { Text("تشخيص مشكلة تسجيل Google") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "إذا كان تسجيل Google يفشل أو يُلغى في APK مبني عبر CodeAssist، فالسبب غالباً اختلاف بصمة توقيع SHA-1 عن المسجلة في Firebase:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Package Name:", style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                            Text(pkgName, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            Text("Firebase Project:", style = MaterialTheme.typography.labelSmall, color = WasilEmerald)
                            Text("project-8f566857-33aa-420e-8e7", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(pkgName))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نسخ اسم الحزمة (Package Name)")
                    }
                    Text(
                        text = "أضف بصمة SHA-1 الخاصة بتوقيع CodeAssist داخل Firebase Console ← Project Settings ← Android app.",
                        style = MaterialTheme.typography.bodySmall,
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
