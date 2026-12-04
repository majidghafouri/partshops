package ir.partshops.nativeapp.ui.screens.notifications

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.data.remote.NotificationDto
import ir.partshops.nativeapp.ui.components.EmptyBox
import ir.partshops.nativeapp.ui.components.ErrorBox
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.formatDate
import ir.partshops.nativeapp.ui.theme.PartshopBorder
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurface
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpenRequest: (String) -> Unit,
    onUnreadChanged: (Int) -> Unit,
    viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.unreadCount) { onUnreadChanged(ui.unreadCount) }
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
                title = "اعلان‌ها",
                subtitle = if (ui.unreadCount > 0) {
                    "${ui.unreadCount} اعلان خوانده‌نشده"
                } else {
                    "همه اعلان‌ها خوانده شده‌اند"
                },
                onBack = onBack,
                actions = {
                    if (ui.unreadCount > 0) {
                        IconButton(onClick = viewModel::markAllRead, enabled = !ui.busy) {
                            Icon(
                                Icons.Filled.DoneAll,
                                contentDescription = "خواندن همه",
                                tint = PartshopOrange,
                            )
                        }
                    }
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
            ui.error != null && ui.notifications.isEmpty() -> Box(Modifier.padding(padding)) {
                ErrorBox(
                    message = ui.error.orEmpty(),
                    onRetry = { viewModel.load() },
                    modifier = Modifier.padding(16.dp),
                )
            }
            ui.notifications.isEmpty() -> Box(Modifier.padding(padding).fillMaxSize()) {
                EmptyBox(
                    title = "اعلانی وجود ندارد",
                    subtitle = "وقتی پیشنهاد یا تغییر وضعیتی ثبت شود اینجا خبردار می‌شوید",
                    icon = {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = PartshopOrange)
                    },
                )
            }
            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(ui.notifications, key = { it.id }) { notification ->
                    NotificationCard(
                        notification = notification,
                        onClick = {
                            viewModel.markRead(notification.id)
                            notification.requestId?.let(onOpenRequest)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(notification: NotificationDto, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) PartshopSurface else PartshopSurfaceHover,
        ),
        border = BorderStroke(
            1.dp,
            if (notification.isRead) PartshopBorder else PartshopOrange.copy(alpha = 0.4f),
        ),
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier.size(10.dp).padding(top = 2.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (!notification.isRead) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(PartshopOrange, CircleShape),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatDate(notification.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = PartshopMutedForeground,
                )
            }
        }
    }
}
