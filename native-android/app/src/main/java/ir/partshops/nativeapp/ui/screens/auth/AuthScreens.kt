package ir.partshops.nativeapp.ui.screens.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.partshops.nativeapp.ui.AppViewModel
import ir.partshops.nativeapp.ui.components.PartshopTextField
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.SecondaryButton
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurface
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

@Composable
fun AuthFlow(appViewModel: AppViewModel) {
    var showRegister by rememberSaveable { mutableStateOf(false) }

    if (showRegister) {
        RegisterScreen(appViewModel = appViewModel, onBack = { showRegister = false })
    } else {
        LoginScreen(appViewModel = appViewModel, onRegister = { showRegister = true })
    }
}

@Composable
private fun AuthHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(PartshopOrange, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.DirectionsCar,
                contentDescription = null,
                modifier = Modifier.size(38.dp),
                tint = androidx.compose.ui.graphics.Color.White,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "پارت شاپ",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "بازار درخواست قطعات یدکی خودرو",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorBanner(message: String?) {
    if (message.isNullOrBlank()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                MaterialTheme.shapes.medium,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun LoginScreen(appViewModel: AppViewModel, onRegister: () -> Unit) {
    val busy by appViewModel.authBusy.collectAsStateWithLifecycle()
    val error by appViewModel.authError.collectAsStateWithLifecycle()
    val otpRequested by appViewModel.otpRequested.collectAsStateWithLifecycle()
    val otpDevCode by appViewModel.otpDevCode.collectAsStateWithLifecycle()
    val cooldown by appViewModel.otpCooldown.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf("password") }
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var googleError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(mode) {
        localError = null
        googleError = null
        appViewModel.clearAuthError()
        appViewModel.resetOtp()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            AuthHeader()
            Spacer(Modifier.height(30.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PartshopSurface, MaterialTheme.shapes.medium)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeTab(
                    text = "ورود با رمز",
                    selected = mode == "password",
                    modifier = Modifier.weight(1f),
                ) { mode = "password" }
                ModeTab(
                    text = "کد یکبار مصرف",
                    selected = mode == "otp",
                    modifier = Modifier.weight(1f),
                ) { mode = "otp" }
            }

            Spacer(Modifier.height(18.dp))

            if (mode == "password") {
                PartshopTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = "آدرس ایمیل",
                    placeholder = "you@example.com",
                    keyboardType = KeyboardType.Email,
                )
                Spacer(Modifier.height(12.dp))
                PartshopTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "رمز عبور",
                    keyboardType = KeyboardType.Password,
                )
                Spacer(Modifier.height(18.dp))
                ErrorBanner(localError ?: error)
                PrimaryButton(
                    text = "ورود",
                    loading = busy,
                    onClick = {
                        localError = when {
                            !emailRegex.matches(identifier.trim()) -> "آدرس ایمیل معتبر نیست"
                            password.isBlank() -> "رمز عبور را وارد کنید"
                            else -> null
                        }
                        if (localError == null) appViewModel.login(identifier, password)
                    },
                )
            } else {
                PartshopTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = "آدرس ایمیل",
                    placeholder = "you@example.com",
                    keyboardType = KeyboardType.Email,
                    enabled = !otpRequested,
                )
                Spacer(Modifier.height(12.dp))

                if (!otpRequested) {
                    PrimaryButton(
                        text = if (cooldown > 0) "ارسال دوباره تا ${fa(cooldown)} ثانیه" else "ارسال کد",
                        loading = busy,
                        enabled = cooldown == 0,
                        onClick = {
                            localError = if (!emailRegex.matches(email.trim())) {
                                "آدرس ایمیل معتبر نیست"
                            } else null
                            if (localError == null) appViewModel.requestOtp(email)
                        },
                    )
                } else {
                    PartshopTextField(
                        value = code,
                        onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) },
                        label = "کد تایید ۶ رقمی",
                        keyboardType = KeyboardType.Number,
                    )
                    if (!otpDevCode.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "کد تست محیط توسعه: ${otpDevCode ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PartshopOrange,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    ErrorBanner(localError ?: error)
                    PrimaryButton(
                        text = "تایید و ورود",
                        loading = busy,
                        onClick = {
                            localError = if (code.length != 6) "کد ۶ رقمی را وارد کنید" else null
                            if (localError == null) appViewModel.verifyOtp(email, code)
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { appViewModel.resetOtp() },
                        enabled = !busy,
                    ) {
                        Text("تغییر ایمیل یا درخواست کد جدید")
                    }
                }
            }

            if (GoogleSignIn.isConfigured) {
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = "ورود با گوگل",
                    onClick = {
                        scope.launch {
                            googleError = null
                            try {
                                val token = GoogleSignIn.idToken(context)
                                appViewModel.googleSignIn(token)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                googleError = "ورود با گوگل انجام نشد"
                            }
                        }
                    },
                    leadingIcon = { GoogleLogo(modifier = Modifier.size(20.dp)) },
                )
                ErrorBanner(googleError)
            }

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "حساب ندارید؟",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onRegister) {
                    Text("ثبت‌نام", color = PartshopOrange)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun RegisterScreen(appViewModel: AppViewModel, onBack: () -> Unit) {
    val busy by appViewModel.authBusy.collectAsStateWithLifecycle()
    val error by appViewModel.authError.collectAsStateWithLifecycle()

    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("CUSTOMER") }
    var localError by remember { mutableStateOf<String?>(null) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(36.dp))
            AuthHeader()
            Spacer(Modifier.height(26.dp))

            Text(
                text = "نوع حساب",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = role == "CUSTOMER",
                    onClick = { role = "CUSTOMER" },
                    label = { Text("مشتری") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PartshopOrange.copy(alpha = 0.16f),
                        selectedLabelColor = PartshopOrange,
                    ),
                )
                FilterChip(
                    selected = role == "SELLER",
                    onClick = { role = "SELLER" },
                    label = { Text("فروشنده") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PartshopOrange.copy(alpha = 0.16f),
                        selectedLabelColor = PartshopOrange,
                    ),
                )
            }

            Spacer(Modifier.height(16.dp))
            PartshopTextField(
                value = name,
                onValueChange = { name = it },
                label = "نام و نام خانوادگی",
            )
            Spacer(Modifier.height(12.dp))
            PartshopTextField(
                value = email,
                onValueChange = { email = it.trim() },
                label = "آدرس ایمیل",
                placeholder = "you@example.com",
                keyboardType = KeyboardType.Email,
            )
            Spacer(Modifier.height(12.dp))
            PartshopTextField(
                value = city,
                onValueChange = { city = it },
                label = "شهر (اختیاری)",
            )
            Spacer(Modifier.height(12.dp))
            PartshopTextField(
                value = password,
                onValueChange = { password = it },
                label = "رمز عبور (حداقل ۸ کاراکتر)",
                keyboardType = KeyboardType.Password,
            )

            Spacer(Modifier.height(16.dp))
            ErrorBanner(localError ?: error)
            PrimaryButton(
                text = "ثبت‌نام",
                loading = busy,
                onClick = {
                    localError = when {
                        name.trim().length < 2 -> "نام را کامل وارد کنید"
                        !emailRegex.matches(email.trim()) -> "آدرس ایمیل معتبر نیست"
                        password.length < 8 -> "رمز عبور باید حداقل ۸ کاراکتر باشد"
                        else -> null
                    }
                    if (localError == null) {
                        appViewModel.register(
                            name = name,
                            email = email,
                            password = password,
                            role = role,
                            city = city.ifBlank { null },
                        )
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onBack, enabled = !busy) {
                Text("بازگشت به ورود")
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ModeTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .background(
                if (selected) PartshopSurfaceHover else PartshopSurface,
                MaterialTheme.shapes.small,
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(onClick = onClick) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun GoogleLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.22f
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -45f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(w - stroke, h - stroke),
            style = Stroke(width = stroke),
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(w - stroke, h - stroke),
            style = Stroke(width = stroke),
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 180f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(w - stroke, h - stroke),
            style = Stroke(width = stroke),
        )
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 250f,
            sweepAngle = 65f,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(w - stroke, h - stroke),
            style = Stroke(width = stroke),
        )
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(w * 0.5f, h * 0.42f),
            size = Size(w * 0.42f, stroke),
        )
    }
}

private fun fa(value: Int): String =
    ir.partshops.nativeapp.ui.toPersianDigits(value.toString())
