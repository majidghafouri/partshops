package ir.partshops.nativeapp.ui.screens.seller

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
                title = "درخواست‌های جدید",
                subtitle = "درخواست‌های باز در دسته‌بندی فروشگاه شما",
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
            ui.error != null && ui.requests.isEmpty() -> Box(Modifier.padding(padding)) {
                ErrorBox(
                    message = ui.error.orEmpty(),
                    onRetry = viewModel::load,
                    modifier = Modifier.padding(16.dp),
                )
            }
            ui.requests.isEmpty() -> Box(Modifier.padding(padding).fillMaxSize()) {
                EmptyBox(
                    title = "درخواست جدیدی موجود نیست",
                    subtitle = "درخواست‌های باز مرتبط با دسته‌بندی فروشگاه شما اینجا نمایش داده می‌شود",
                    icon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = PartshopOrange)
                    },
                )
            }
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(ui.requests, key = { it.id }) { request ->
                    RequestListCard(
                        request = request,
                        showCustomer = true,
                        onClick = { onOpenRequest(request.id) },
                    )
                }
            }
        }
    }
}
