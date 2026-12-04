package ir.partshops.nativeapp.ui.screens.seller

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.ui.components.CardContainer
import ir.partshops.nativeapp.ui.components.ErrorBox
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.PartshopTextField
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.components.SectionHeader
import ir.partshops.nativeapp.ui.components.StatusPill
import ir.partshops.nativeapp.ui.sellerStatusColor
import ir.partshops.nativeapp.ui.sellerStatusLabel
import ir.partshops.nativeapp.ui.theme.PartshopBorder
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellerProfileScreen(
    onBack: () -> Unit,
    viewModel: SellerProfileViewModel = viewModel(factory = SellerProfileViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val profile = ui.profile

    var shopName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var selectedCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var localError by remember { mutableStateOf<String?>(null) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(profile?.id) {
        if (!initialized && profile != null) {
            shopName = profile.shopName
            description = profile.description ?: ""
            phone = profile.phone ?: ""
            city = profile.city ?: ""
            address = profile.address ?: ""
            selectedCategories = profile.categories.map { it.id }.toSet()
            initialized = true
        }
    }
    LaunchedEffect(ui.message) {
        val message = ui.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ScreenTitleBar(
                title = "پروفایل فروشگاه",
                subtitle = profile?.shopName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::load) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "به‌روزرسانی",
                            tint = PartshopMutedForeground,
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            ui.loading -> Box(Modifier.padding(padding)) { LoadingBox() }
            ui.error != null && profile == null -> Box(Modifier.padding(padding)) {
                ErrorBox(
                    message = ui.error.orEmpty(),
                    onRetry = viewModel::load,
                    modifier = Modifier.padding(16.dp),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (profile != null) {
                    item {
                        CardContainer {
                            Column {
                                androidx.compose.foundation.layout.Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = profile.shopName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatusPill(
                                        text = sellerStatusLabel(profile.status),
                                        color = sellerStatusColor(profile.status),
                                    )
                                }
                                if (profile.status == "REJECTED" &&
                                    !profile.rejectionReason.isNullOrBlank()
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "دلیل رد: ${profile.rejectionReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                } else {
                    item {
                        CardContainer {
                            Text(
                                text = "هنوز پروفایل فروشگاهی ندارید. با تکمیل این فرم، درخواست شما برای تایید ارسال می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PartshopOrange,
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }

                item { SectionHeader(title = "اطلاعات فروشگاه") }
                item { Spacer(Modifier.height(8.dp)) }
                item {
                    CardContainer {
                        Column {
                            PartshopTextField(
                                value = shopName,
                                onValueChange = { shopName = it },
                                label = "نام فروشگاه *",
                            )
                            Spacer(Modifier.height(10.dp))
                            PartshopTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = "توضیحات فروشگاه",
                                singleLine = false,
                                minLines = 3,
                            )
                            Spacer(Modifier.height(10.dp))
                            PartshopTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = "شماره تماس",
                                placeholder = "09123456789",
                            )
                            Spacer(Modifier.height(10.dp))
                            PartshopTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = "شهر",
                            )
                            Spacer(Modifier.height(10.dp))
                            PartshopTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = "آدرس",
                                singleLine = false,
                                minLines = 2,
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
                item {
                    SectionHeader(
                        title = "دسته‌بندی‌ها",
                        subtitle = "حداقل یک دسته‌بندی انتخاب کنید",
                    )
                }
                item { Spacer(Modifier.height(8.dp)) }
                item {
                    if (ui.categories.isEmpty()) {
                        Text(
                            text = "دسته‌بندی‌ای برای انتخاب موجود نیست.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ui.categories.forEach { category ->
                                val selected = category.id in selectedCategories
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategories = if (selected) {
                                            selectedCategories - category.id
                                        } else {
                                            selectedCategories + category.id
                                        }
                                    },
                                    label = {
                                        Text(category.icon?.let { "$it ${category.name}" } ?: category.name)
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PartshopOrange.copy(alpha = 0.16f),
                                        selectedLabelColor = PartshopOrange,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = PartshopBorder,
                                        selectedBorderColor = PartshopOrange,
                                    ),
                                )
                            }
                        }
                    }
                }

                localError?.let { error ->
                    item { Spacer(Modifier.height(10.dp)) }
                    item {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
                item {
                    PrimaryButton(
                        text = if (profile == null) "ثبت فروشگاه" else "ذخیره تغییرات",
                        loading = ui.busy,
                        onClick = {
                            localError = when {
                                shopName.trim().length < 2 -> "نام فروشگاه را وارد کنید"
                                selectedCategories.isEmpty() -> "حداقل یک دسته‌بندی انتخاب کنید"
                                else -> null
                            }
                            if (localError == null) {
                                viewModel.save(
                                    shopName = shopName,
                                    description = description,
                                    phone = phone,
                                    city = city,
                                    address = address,
                                    categoryIds = selectedCategories,
                                )
                            }
                        },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
