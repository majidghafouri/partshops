package ir.partshops.nativeapp.ui.screens.account

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.BuildConfig
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.ui.components.CardContainer
import ir.partshops.nativeapp.ui.components.InfoRow
import ir.partshops.nativeapp.ui.components.PartshopTextField
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.SecondaryButton
import ir.partshops.nativeapp.ui.components.SectionHeader
import ir.partshops.nativeapp.ui.components.StatusPill
import ir.partshops.nativeapp.ui.roleLabel
import ir.partshops.nativeapp.ui.sellerStatusColor
import ir.partshops.nativeapp.ui.sellerStatusLabel
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover

private val phoneRegex = Regex("^09\\d{9}$")

@Composable
fun AccountScreen(
    user: UserDto,
    onLogout: () -> Unit,
    onOpenSellerDashboard: () -> Unit,
    onOpenSellerProfile: () -> Unit,
    onOpenAdmin: () -> Unit,
    onProfileUpdated: () -> Unit,
    viewModel: AccountViewModel = viewModel(factory = AccountViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var name by remember(user.id) { mutableStateOf(user.name) }
    var city by remember(user.id) { mutableStateOf(user.city ?: "") }
    var phone by remember(user.id) { mutableStateOf(user.phone ?: "") }
    val phoneValid = phone.isBlank() || phoneRegex.matches(phone)

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }

    LaunchedEffect(user.name, user.city, user.phone) {
        name = user.name
        city = user.city ?: ""
        phone = user.phone ?: ""
    }
    LaunchedEffect(ui.message) {
        val message = ui.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedback()
        }
    }
    LaunchedEffect(ui.error) {
        val message = ui.error
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ir.partshops.nativeapp.ui.components.ScreenTitleBar(
                title = "حساب کاربری",
                subtitle = roleLabel(user.role),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            item {
                CardContainer {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(PartshopSurfaceHover, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = user.name.firstOrNull()?.toString() ?: "؟",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PartshopOrange,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (!user.phone.isNullOrBlank()) {
                                Text(
                                    text = user.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!user.email.isNullOrBlank()) {
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (user.role == "SELLER") {
                            StatusPill(
                                text = sellerStatusLabel(user.sellerStatus),
                                color = sellerStatusColor(user.sellerStatus),
                            )
                        }
                    }
                }
            }

            if (user.role == "SELLER") {
                item { Spacer(Modifier.height(14.dp)) }
                item {
                    CardContainer {
                        Column {
                            Text(
                                text = user.shopName ?: "فروشگاه من",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "مدیریت پیشنهادها و درخواست‌های فروش",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryButton(
                                    text = "پیشخوان فروش",
                                    onClick = onOpenSellerDashboard,
                                    modifier = Modifier.weight(1f),
                                )
                                SecondaryButton(
                                    text = "پروفایل فروشگاه",
                                    onClick = onOpenSellerProfile,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            if (user.role == "ADMIN") {
                item { Spacer(Modifier.height(14.dp)) }
                item {
                    SecondaryButton(
                        text = "پنل مدیریت",
                        onClick = onOpenAdmin,
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
            item { SectionHeader(title = "ویرایش اطلاعات", subtitle = "نام و شهر خود را به‌روز کنید") }
            item { Spacer(Modifier.height(8.dp)) }
            item {
                CardContainer {
                    Column {
                        PartshopTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "نام و نام خانوادگی",
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = "شهر",
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11) },
                            label = "شماره موبایل",
                            keyboardType = KeyboardType.Phone,
                            isError = !phoneValid,
                            supportingText = if (!phoneValid) {
                                "شماره موبایل باید با ۰۹ شروع شده و ۱۱ رقم باشد"
                            } else {
                                null
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            text = "ذخیره اطلاعات",
                            loading = ui.busy,
                            enabled = name.trim().length >= 2 && phoneValid,
                            onClick = { viewModel.updateProfile(name, city, phone, onProfileUpdated) },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
            item { SectionHeader(title = "تغییر رمز عبور") }
            item { Spacer(Modifier.height(8.dp)) }
            item {
                CardContainer {
                    Column {
                        PartshopTextField(
                            value = currentPassword,
                            onValueChange = { currentPassword = it },
                            label = "رمز عبور فعلی",
                            keyboardType = KeyboardType.Password,
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = "رمز عبور جدید",
                            keyboardType = KeyboardType.Password,
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = "تکرار رمز عبور جدید",
                            keyboardType = KeyboardType.Password,
                            isError = passwordError != null,
                            supportingText = passwordError,
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            text = "تغییر رمز عبور",
                            loading = ui.busy,
                            onClick = {
                                passwordError = when {
                                    currentPassword.isBlank() -> "رمز عبور فعلی را وارد کنید"
                                    newPassword.length < 6 -> "رمز جدید باید حداقل ۶ کاراکتر باشد"
                                    newPassword != confirmPassword -> "تکرار رمز عبور مطابقت ندارد"
                                    else -> null
                                }
                                if (passwordError == null) {
                                    viewModel.changePassword(currentPassword, newPassword)
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                }
                            },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
            item {
                OutlinedButton(
                    onClick = { confirmLogout = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                ) {
                    Icon(
                        Icons.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("خروج از حساب", color = MaterialTheme.colorScheme.error)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
            item {
                CardContainer {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "نسخه برنامه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("خروج از حساب") },
            text = { Text("آیا از حساب کاربری خود خارج می‌شوید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    },
                ) { Text("خروج", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("انصراف") }
            },
        )
    }
}
