package ir.partshops.nativeapp.ui.screens.seller

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.ui.components.EmptyBox
import ir.partshops.nativeapp.ui.components.ErrorBox
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.RequestListCard
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange

@Composable
fun SellerRequestsScreen(
    onOpenRequest: (String) -> Unit,
    viewModel: SellerRequestsViewModel = viewModel(factory = SellerRequestsViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.load(silent = true)
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenTitleBar(
                title = "درخواست‌ها",
                subtitle = "همه درخواست‌های مرتبط با فروشگاه شما",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sellerFilterChip(
                        filter = SellerRequestFilter.ACTIVE,
                        selected = ui.filter == SellerRequestFilter.ACTIVE,
                        onClick = { viewModel.setFilter(SellerRequestFilter.ACTIVE) },
                    )
                    sellerFilterChip(
                        filter = SellerRequestFilter.EXPIRED,
                        selected = ui.filter == SellerRequestFilter.EXPIRED,
                        onClick = { viewModel.setFilter(SellerRequestFilter.EXPIRED) },
                    )
                    sellerFilterChip(
                        filter = SellerRequestFilter.COMPLETED,
                        selected = ui.filter == SellerRequestFilter.COMPLETED,
                        onClick = { viewModel.setFilter(SellerRequestFilter.COMPLETED) },
                    )
                    sellerFilterChip(
                        filter = SellerRequestFilter.ALL,
                        selected = ui.filter == SellerRequestFilter.ALL,
                        onClick = { viewModel.setFilter(SellerRequestFilter.ALL) },
                    )
                }
            }
            item { Spacer(Modifier.height(12.dp)) }

            when {
                ui.loading -> item { LoadingBox() }
                ui.error != null && ui.requests.isEmpty() -> item {
                    ErrorBox(
                        message = ui.error.orEmpty(),
                        onRetry = { viewModel.load() },
                    )
                }
                ui.requests.isEmpty() -> item {
                    EmptyBox(
                        title = when (ui.filter) {
                            SellerRequestFilter.ACTIVE -> "درخواست فعالی موجود نیست"
                            SellerRequestFilter.EXPIRED -> "درخواست منقضی‌ای موجود نیست"
                            SellerRequestFilter.COMPLETED -> "درخواست انجام‌شده‌ای موجود نیست"
                            SellerRequestFilter.ALL -> "درخواستی موجود نیست"
                        },
                        subtitle = "درخواست‌های مرتبط با دسته‌بندی فروشگاه شما اینجا نمایش داده می‌شود",
                        icon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = PartshopOrange)
                        },
                    )
                }
                else -> items(ui.requests, key = { it.id }) { request ->
                    RequestListCard(
                        request = request,
                        showCustomer = true,
                        modifier = Modifier.padding(bottom = 10.dp),
                        onClick = { onOpenRequest(request.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun sellerFilterChip(
    filter: SellerRequestFilter,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val text = when (filter) {
        SellerRequestFilter.ACTIVE -> "فعال"
        SellerRequestFilter.EXPIRED -> "منقضی شده"
        SellerRequestFilter.COMPLETED -> "انجام شده"
        SellerRequestFilter.ALL -> "همه"
    }
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .background(
                if (selected) PartshopOrange else MaterialTheme.colorScheme.surfaceVariant,
            )
            .padding(vertical = 8.dp, horizontal = 12.dp)
            .clip(RoundedCornerShape(9999.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
