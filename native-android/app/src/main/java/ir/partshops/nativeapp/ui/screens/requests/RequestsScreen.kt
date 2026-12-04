package ir.partshops.nativeapp.ui.screens.requests

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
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
fun RequestsScreen(
    onOpenRequest: (String) -> Unit,
    onCreateRequest: () -> Unit,
    viewModel: RequestsViewModel = viewModel(factory = RequestsViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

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
            when {
                ui.loading -> item { LoadingBox() }
                ui.error != null -> item {
                    ErrorBox(message = ui.error.orEmpty(), onRetry = { viewModel.load() })
                }
                ui.requests.isEmpty() -> item {
                    EmptyBox(
                        title = "درخواستی ثبت نشده است",
                        subtitle = "اولین درخواست قطعه خود را ثبت کنید",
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
