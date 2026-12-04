package ir.partshops.nativeapp.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.ui.components.CardContainer
import ir.partshops.nativeapp.ui.components.EmptyBox
import ir.partshops.nativeapp.ui.components.ErrorBox
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.SectionHeader
import ir.partshops.nativeapp.ui.components.StatusPill
import ir.partshops.nativeapp.ui.formatDate
import ir.partshops.nativeapp.ui.formatNumber
import ir.partshops.nativeapp.ui.requestStatusColor
import ir.partshops.nativeapp.ui.requestStatusLabel
import ir.partshops.nativeapp.ui.theme.PartshopBlue
import ir.partshops.nativeapp.ui.theme.PartshopBorder
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurface
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover
import ir.partshops.nativeapp.ui.theme.PartshopBackground

@Composable
fun HomeScreen(
    user: UserDto,
    onCreateRequest: () -> Unit,
    onOpenRequests: () -> Unit,
    onOpenRequest: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سلام ${user.name}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "امروز دنبال چه قطعه‌ای هستید؟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { viewModel.load(refresh = true) }) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "به‌روزرسانی",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                PartshopOrange.copy(alpha = 0.30f),
                                PartshopBlue.copy(alpha = 0.14f),
                                PartshopSurface,
                            )
                        )
                    )
                    .padding(20.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = PartshopOrange,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "بازار درخواست قطعات یدکی",
                            style = MaterialTheme.typography.labelSmall,
                            color = PartshopOrange,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "قطعه مورد نیازت رو بگو، فروشنده‌ها قیمت می‌دن",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "درخواستت را ثبت کن و تا ۳۰ دقیقه از فروشندگان تاییدشده پیشنهاد قیمت بگیر.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HeroButton(
                            text = "ثبت درخواست",
                            icon = { Icon(Icons.Filled.AddCircle, null, Modifier.size(18.dp)) },
                            filled = true,
                            modifier = Modifier.weight(1f),
                            onClick = onCreateRequest,
                        )
                        HeroButton(
                            text = "درخواست‌های من",
                            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, Modifier.size(18.dp)) },
                            filled = false,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenRequests,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(22.dp)) }

        if (ui.loading) {
            item { LoadingBox() }
        } else if (ui.error != null) {
            item {
                ErrorBox(
                    message = ui.error.orEmpty(),
                    onRetry = { viewModel.load() },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            if (ui.categories.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "دسته‌بندی قطعات",
                        subtitle = "دسته مورد نظر را انتخاب کنید",
                        actionLabel = "همه",
                        onAction = onCreateRequest,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                item { Spacer(Modifier.height(10.dp)) }
                ui.categories.chunked(2).forEach { rowItems ->
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { category ->
                                CategoryCard(
                                    category = category,
                                    modifier = Modifier.weight(1f),
                                    onClick = onCreateRequest,
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }

            item {
                SectionHeader(
                    title = "آخرین درخواست‌های شما",
                    subtitle = if (ui.recentRequests.isEmpty()) {
                        "هنوز درخواستی ثبت نکرده‌اید"
                    } else {
                        "وضعیت و پیشنهادهای دریافتی را ببینید"
                    },
                    actionLabel = if (ui.recentRequests.isNotEmpty()) "مشاهده همه" else null,
                    onAction = if (ui.recentRequests.isNotEmpty()) onOpenRequests else null,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item { Spacer(Modifier.height(8.dp)) }

            if (ui.recentRequests.isEmpty()) {
                item {
                    EmptyBox(
                        title = "هنوز درخواستی ندارید",
                        subtitle = "اولین درخواست قطعه خود را ثبت کنید",
                    )
                }
            } else {
                items(ui.recentRequests, key = { it.id }) { request ->
                    RequestRow(
                        request = request,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        onClick = { onOpenRequest(request.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroButton(
    text: String,
    icon: @Composable () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(if (filled) PartshopOrange else PartshopSurfaceHover)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (filled) Color.White else MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun CategoryCard(category: CategoryDto, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(PartshopSurface)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(PartshopOrange.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = category.icon?.takeIf { it.isNotBlank() } ?: "🔧",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = if (category.children.isNotEmpty()) {
                    "${formatNumber(category.children.size)} زیردسته"
                } else {
                    "${formatNumber(category.sellerCount ?: 0)} فروشنده"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RequestRow(
    request: RequestDto,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CardContainer(modifier = modifier.clickable(onClick = onClick)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = request.items.joinToString("، ") { it.title }.ifBlank { "درخواست قطعه" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = requestStatusLabel(request.status),
                    color = requestStatusColor(request.status),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = formatDate(request.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${formatNumber(request.offerCount)} پیشنهاد",
                    style = MaterialTheme.typography.bodySmall,
                    color = PartshopOrange,
                )
            }
        }
    }
}
