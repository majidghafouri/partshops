package ir.partshops.nativeapp.ui.screens.requests

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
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
fun RequestsScreen(
    onOpenRequest: (String) -> Unit,
    onCreateRequest: () -> Unit,
    viewModel: RequestsViewModel = viewModel(factory = RequestsViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    class FilterHolder(var filter: RequestFilter)
    val filterHolder = remember { FilterHolder(RequestFilter.ACTIVE) }

    LifecycleResumeEffect(Unit) {
        viewModel.load(refresh = true)
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenTitleBar(
                title = "درخواست‌های من",
                subtitle = "وضعیت و پیشنهادهای دریافتی",
                actions = {
                    IconButton(onClick = { viewModel.load(refresh = true) }) {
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
            // Filter tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filterChip(
                        label = "فعال",
                        filter = RequestFilter.ACTIVE,
                        selected = filterHolder.filter == RequestFilter.ACTIVE,
                        onClick = { filterHolder.filter = RequestFilter.ACTIVE; viewModel.setFilter(RequestFilter.ACTIVE) },
                    )
                    filterChip(
                        label = "منقضی شده",
                        filter = RequestFilter.EXPIRED,
                        selected = filterHolder.filter == RequestFilter.EXPIRED,
                        onClick = { filterHolder.filter = RequestFilter.EXPIRED; viewModel.setFilter(RequestFilter.EXPIRED) },
                    )
                    filterChip(
                        label = "انجام شده",
                        filter = RequestFilter.COMPLETED,
                        selected = filterHolder.filter == RequestFilter.COMPLETED,
                        onClick = { filterHolder.filter = RequestFilter.COMPLETED; viewModel.setFilter(RequestFilter.COMPLETED) },
                    )
                    filterChip(
                        label = "تمام",
                        filter = RequestFilter.ALL,
                        selected = filterHolder.filter == RequestFilter.ALL,
                        onClick = { filterHolder.filter = RequestFilter.ALL; viewModel.setFilter(RequestFilter.ALL) },
                    )
                }
            }
            item { Spacer(Modifier.height(12.dp)) }

            when {
                ui.loading -> item { LoadingBox() }
                ui.error != null -> item {
                    ErrorBox(message = ui.error.orEmpty(), onRetry = { viewModel.load() })
                }
                ui.requests.isEmpty() -> item {
                    EmptyBox(
                        title = when (filterHolder.filter) {
                            RequestFilter.ACTIVE -> "درخواست فعالی ندارید"
                            RequestFilter.EXPIRED -> "درخواست منقضی‌ای ندارید"
                            RequestFilter.COMPLETED -> "درخواست انجام‌شده‌ای ندارید"
                            RequestFilter.ALL -> "درخواستی ثبت نشده است"
                        },
                        subtitle = when (filterHolder.filter) {
                            RequestFilter.ACTIVE -> "درخواست‌های در انتظار پاسخ یا در حال پردازش اینجا نمایش داده می‌شوند."
                            RequestFilter.EXPIRED -> "درخواست‌های منقضی شده اینجا نمایش داده می‌شوند."
                            RequestFilter.COMPLETED -> "درخواست‌های تحویل شده یا لغو شده اینجا نمایش داده می‌شوند."
                            RequestFilter.ALL -> "اولین درخواست قطعه خود را ثبت کنید"
                        },
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = PartshopOrange,
                            )
                        },
                    )
                }
                else -> {
                    items(ui.requests, key = { it.id }) { request ->
                        RequestListCard(
                            request = request,
                            modifier = Modifier.padding(bottom = 10.dp),
                            onClick = { onOpenRequest(request.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun filterChip(
    label: String,
    filter: RequestFilter,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val text = when (filter) {
        RequestFilter.ACTIVE -> "فعال"
        RequestFilter.EXPIRED -> "منقضی شده"
        RequestFilter.COMPLETED -> "انجام شده"
        RequestFilter.ALL -> "تمام"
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
