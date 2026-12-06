package ir.partshops.nativeapp.ui.screens.seller

import androidx.compose.foundation.layout.WindowInsets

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.SellerOfferDto
import ir.partshops.nativeapp.data.remote.SellerProfileDto
import ir.partshops.nativeapp.ui.components.CardContainer
import ir.partshops.nativeapp.ui.components.EmptyBox
import ir.partshops.nativeapp.ui.components.ErrorBox
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.RequestListCard
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.components.SectionHeader
import ir.partshops.nativeapp.ui.components.StatusPill
import ir.partshops.nativeapp.ui.formatDate
import ir.partshops.nativeapp.ui.formatNumber
import ir.partshops.nativeapp.ui.formatToman
import ir.partshops.nativeapp.ui.offerStatusColor
import ir.partshops.nativeapp.ui.offerStatusLabel
import ir.partshops.nativeapp.ui.sellerStatusColor
import ir.partshops.nativeapp.ui.sellerStatusLabel
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover
import java.util.Locale

@Composable
fun SellerDashboardScreen(
    onOpenAvailableRequests: () -> Unit,
    onOpenRequest: (String) -> Unit,
    viewModel: SellerDashboardViewModel = viewModel(factory = SellerDashboardViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleResumeEffect(Unit) {
        viewModel.load(silent = true)
        onPauseOrDispose { }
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
                title = "پیشخوان فروش",
                subtitle = ui.profile?.shopName,
                actions = {
                    IconButton(onClick = { viewModel.load() }) {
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
            ui.error != null && ui.profile == null -> Box(Modifier.padding(padding)) {
                ErrorBox(
                    message = ui.error.orEmpty(),
                    onRetry = { viewModel.load() },
                    modifier = Modifier.padding(16.dp),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                item {
                    ui.profile?.let { ProfileCard(it) } ?: NoProfileCard()
                }
                item { Spacer(Modifier.height(14.dp)) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(
                            label = "امتیاز",
                            value = ui.profile?.rating?.let {
                                ir.partshops.nativeapp.ui.toPersianDigits(
                                    String.format(Locale.US, "%.1f", it),
                                )
                            } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            label = "فروش موفق",
                            value = formatNumber(ui.profile?.totalSales ?: 0),
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            label = "پیشنهاد فعال",
                            value = formatNumber(
                                ui.offers.count { it.status == "PENDING" && it.request.status == "OPEN" },
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
                item {
                    PrimaryButton(
                        text = "مشاهده درخواست‌های جدید",
                        onClick = onOpenAvailableRequests,
                    )
                }

                item { Spacer(Modifier.height(20.dp)) }
                item {
                    SectionHeader(
                        title = "سفارش‌های در جریان",
                        subtitle = "سفارش‌هایی که پیشنهاد شما پذیرفته شده است",
                    )
                }
                item { Spacer(Modifier.height(8.dp)) }
                val activeRequests = ui.acceptedRequests.filter { it.status == "ACCEPTED" || it.status == "SHIPPED" }
                if (activeRequests.isEmpty()) {
                    item {
                        EmptyBox(
                            title = "سفارش در جریانی ندارید",
                            icon = {
                                Icon(
                                    Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = PartshopOrange,
                                )
                            },
                        )
                    }
                } else {
                    items(activeRequests, key = { it.id }) { request ->
                        AcceptedRequestItem(
                            request = request,
                            busy = ui.busy,
                            onOpen = { onOpenRequest(request.id) },
                            onShip = { viewModel.shipRequest(request.id) },
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }

                item { Spacer(Modifier.height(18.dp)) }
                item { SectionHeader(title = "پیشنهادهای در انتظار پاسخ") }
                item { Spacer(Modifier.height(8.dp)) }
                val pendingOffers = ui.offers.filter { it.status == "PENDING" && it.request.status == "OPEN" }
                if (pendingOffers.isEmpty()) {
                    item {
                        EmptyBox(
                            title = "هنوز پیشنهادی در انتظار پاسخ ندارید",
                            subtitle = "از بخش درخواست‌های جدید یک درخواست انتخاب کنید",
                        )
                    }
                } else {
                    items(pendingOffers, key = { it.id }) { offer ->
                        SellerOfferItem(
                            offer = offer,
                            onOpen = { onOpenRequest(offer.request.id) },
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun ProfileCard(profile: SellerProfileDto) {
    CardContainer {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = profile.shopName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = sellerStatusLabel(profile.status),
                    color = sellerStatusColor(profile.status),
                )
            }
            if (!profile.description.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = profile.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (profile.status == "REJECTED" && !profile.rejectionReason.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "دلیل رد: ${profile.rejectionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (profile.categories.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "دسته‌بندی‌ها: ${profile.categories.joinToString("، ") { it.name }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PartshopMutedForeground,
                )
            }
            if (profile.status != "APPROVED") {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "برای ارسال پیشنهاد، پروفایل فروشگاه شما باید توسط مدیر تایید شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun NoProfileCard() {
    CardContainer {
        Text(
            text = "پروفایل فروشگاهی شما یافت نشد.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    CardContainer(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = PartshopOrange,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AcceptedRequestItem(
    request: RequestDto,
    busy: Boolean,
    onOpen: () -> Unit,
    onShip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        RequestListCard(request = request, showCustomer = true, onClick = onOpen)
        if (request.status == "ACCEPTED") {
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = "اعلام ارسال سفارش",
                loading = busy,
                onClick = onShip,
            )
        }
    }
}

@Composable
private fun SellerOfferItem(
    offer: SellerOfferDto,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CardContainer(modifier = modifier) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = offer.request.items.joinToString("، ") { it.title }
                        .ifBlank { "درخواست قطعه" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = offerStatusLabel(offer.status),
                    color = offerStatusColor(offer.status),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatToman(offer.totalPrice),
                    style = MaterialTheme.typography.titleMedium,
                    color = PartshopOrange,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatDate(offer.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(text = "باز کردن درخواست", onClick = onOpen)
        }
    }
}
