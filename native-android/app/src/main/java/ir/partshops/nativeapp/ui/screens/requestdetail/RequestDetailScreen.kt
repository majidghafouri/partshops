package ir.partshops.nativeapp.ui.screens.requestdetail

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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.data.remote.AttachmentDto
import ir.partshops.nativeapp.data.remote.OfferDto
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.RequestItemDto
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.BuildConfig
import ir.partshops.nativeapp.ui.components.CardContainer
import ir.partshops.nativeapp.ui.components.EmptyBox
import ir.partshops.nativeapp.ui.components.ErrorBox
import ir.partshops.nativeapp.ui.components.InfoRow
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.PartshopTextField
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.components.SectionHeader
import ir.partshops.nativeapp.ui.components.StatusPill
import ir.partshops.nativeapp.ui.formatCountdown
import ir.partshops.nativeapp.ui.formatDate
import ir.partshops.nativeapp.ui.formatNumber
import ir.partshops.nativeapp.ui.formatToman
import ir.partshops.nativeapp.ui.offerStatusColor
import ir.partshops.nativeapp.ui.offerStatusLabel
import ir.partshops.nativeapp.ui.remainingSeconds
import ir.partshops.nativeapp.ui.requestStatusColor
import ir.partshops.nativeapp.ui.requestStatusLabel
import ir.partshops.nativeapp.ui.theme.PartshopBorder
import ir.partshops.nativeapp.ui.theme.PartshopGreen
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurface
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover
import kotlinx.coroutines.delay

@Composable
fun RequestDetailScreen(
    user: UserDto,
    requestId: String,
    onBack: () -> Unit,
    viewModel: RequestDetailViewModel = viewModel(
        factory = RequestDetailViewModel.factory(requestId)
    ),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val request = ui.request
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        val message = ui.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(ui.actionError) {
        val message = ui.actionError
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(request?.id, request?.status) {
        if (request?.status == "OPEN") {
            while (true) {
                delay(15_000)
                viewModel.silentRefresh()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ScreenTitleBar(
                title = "جزئیات درخواست",
                subtitle = request?.let { "ثبت شده در ${formatDate(it.createdAt)}" },
                onBack = onBack,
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
            ui.error != null && request == null -> Box(Modifier.padding(padding)) {
                ErrorBox(
                    message = ui.error.orEmpty(),
                    onRetry = { viewModel.load() },
                    modifier = Modifier.padding(16.dp),
                )
            }
            request != null -> RequestDetailContent(
                user = user,
                request = request,
                actionBusy = ui.actionBusy,
                modifier = Modifier.padding(padding),
                onAcceptOffer = viewModel::acceptOffer,
                onCancel = viewModel::cancelRequest,
                onDeliver = viewModel::deliverRequest,
                onShip = viewModel::shipRequest,
                onSubmitOffer = viewModel::submitOffer,
            )
        }
    }
}

@Composable
private fun RequestDetailContent(
    user: UserDto,
    request: RequestDto,
    actionBusy: Boolean,
    modifier: Modifier = Modifier,
    onAcceptOffer: (String) -> Unit,
    onCancel: () -> Unit,
    onDeliver: () -> Unit,
    onShip: () -> Unit,
    onSubmitOffer: (Int, Int, Int?, String?) -> Unit,
) {
    val isCustomer = user.role == "CUSTOMER"
    val isSeller = user.role == "SELLER"
    val isAcceptedSeller =
        isSeller && request.acceptedSeller?.id != null &&
            request.acceptedSeller.id == user.sellerProfileId

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        item {
            CardContainer {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = request.items.joinToString("، ") { it.title }
                                .ifBlank { "درخواست قطعه" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = requestStatusLabel(request.status),
                            color = requestStatusColor(request.status),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (request.status == "OPEN") {
                        val remaining by produceState(
                            initialValue = remainingSeconds(request.expiresAt),
                            key1 = request.expiresAt,
                        ) {
                            while (value > 0) {
                                delay(1000)
                                value = remainingSeconds(request.expiresAt)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "زمان باقی‌مانده برای دریافت پیشنهاد",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = formatCountdown(remaining),
                                style = MaterialTheme.typography.titleMedium,
                                color = PartshopOrange,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    InfoRow("تعداد پیشنهادها", formatNumber(request.offerCount))
                    if (request.acceptedSeller != null) {
                        InfoRow("فروشنده نهایی", request.acceptedSeller.shopName)
                    }
                    if (!request.city.isNullOrBlank()) {
                        InfoRow("شهر", request.city)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
        item { SectionHeader(title = "قطعات") }
        item { Spacer(Modifier.height(8.dp)) }

        items(request.items, key = { it.id }) { item ->
            ItemCard(item = item, modifier = Modifier.padding(bottom = 10.dp))
        }

        item { Spacer(Modifier.height(6.dp)) }
        item { SectionHeader(title = "تحویل و خودرو") }
        item { Spacer(Modifier.height(8.dp)) }
        item {
            CardContainer {
                Column {
                    if (!request.city.isNullOrBlank()) InfoRow("شهر", request.city)
                    InfoRow("آدرس", request.address)
                    if (!request.phone.isNullOrBlank()) InfoRow("شماره تماس", request.phone)
                    if (!request.plateNumber.isNullOrBlank()) InfoRow("پلاک", request.plateNumber)
                    if (!request.carMake.isNullOrBlank()) InfoRow("برند خودرو", request.carMake)
                    if (!request.carModel.isNullOrBlank()) InfoRow("مدل خودرو", request.carModel)
                    if (request.carYear != null) {
                        InfoRow("سال ساخت", formatNumber(request.carYear))
                    }
                    if (!request.notes.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "یادداشت: ${request.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (request.attachments.isNotEmpty()) {
            item { Spacer(Modifier.height(12.dp)) }
            item { AttachmentRow(request.attachments) }
        }

        if (isCustomer) {
            item { Spacer(Modifier.height(16.dp)) }
            if (request.status == "OPEN") {
                item {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !actionBusy,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    ) {
                        Text("لغو درخواست", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (request.status == "SHIPPED") {
                item {
                    PrimaryButton(
                        text = "تایید تحویل سفارش",
                        loading = actionBusy,
                        onClick = onDeliver,
                    )
                }
            }
            item { Spacer(Modifier.height(18.dp)) }
            item {
                SectionHeader(
                    title = "پیشنهادهای دریافتی",
                    subtitle = if (request.offers.isEmpty()) {
                        "هنوز پیشنهادی ثبت نشده است"
                    } else {
                        "بهترین پیشنهاد را انتخاب کنید"
                    },
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
            if (request.offers.isEmpty()) {
                item {
                    EmptyBox(
                        title = "در انتظار پیشنهاد فروشندگان",
                        subtitle = "درخواست شما برای فروشندگان مرتبط ارسال شده است",
                        icon = {
                            Icon(Icons.Filled.Inbox, contentDescription = null, tint = PartshopOrange)
                        },
                    )
                }
            } else {
                items(request.offers, key = { it.id }) { offer ->
                    OfferCard(
                        offer = offer,
                        canAccept = request.status == "OPEN" && offer.status == "PENDING",
                        actionBusy = actionBusy,
                        onAccept = { onAcceptOffer(offer.id) },
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }

        if (isSeller) {
            item { Spacer(Modifier.height(18.dp)) }
            item {
                SectionHeader(
                    title = if (request.myOffer == null) "ارسال پیشنهاد" else "پیشنهاد شما",
                    subtitle = if (request.status == "OPEN") {
                        "قیمت و شرایط خود را ثبت کنید"
                    } else {
                        "این درخواست دیگر برای پیشنهاد باز نیست"
                    },
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
            if (request.status == "OPEN") {
                item {
                    OfferForm(
                        myOffer = request.myOffer,
                        actionBusy = actionBusy,
                        onSubmit = onSubmitOffer,
                    )
                }
            } else {
                item {
                    CardContainer {
                        Column {
                            val offer = request.myOffer
                            if (offer != null) {
                                InfoRow("قیمت پیشنهادی", formatToman(offer.totalPrice))
                                InfoRow("هزینه ارسال", formatToman(offer.deliveryFee))
                                offer.estimatedDeliveryHours?.let {
                                    InfoRow("زمان آماده‌سازی", "${formatNumber(it)} ساعت")
                                }
                                Spacer(Modifier.height(8.dp))
                                StatusPill(
                                    text = offerStatusLabel(offer.status),
                                    color = offerStatusColor(offer.status),
                                )
                            } else {
                                Text(
                                    text = "شما برای این درخواست پیشنهادی ثبت نکرده‌اید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isAcceptedSeller && request.status == "ACCEPTED") {
                                Spacer(Modifier.height(14.dp))
                                PrimaryButton(
                                    text = "اعلام ارسال سفارش",
                                    loading = actionBusy,
                                    onClick = onShip,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun ItemCard(item: RequestItemDto, modifier: Modifier = Modifier) {
    CardContainer(modifier = modifier) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(PartshopOrange.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.category.icon?.takeIf { it.isNotBlank() } ?: "🔧",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "×${formatNumber(item.quantity)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = PartshopOrange,
                )
            }
            if (!item.brand.isNullOrBlank() || !item.partNumber.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                if (!item.brand.isNullOrBlank()) InfoRow("برند", item.brand)
                if (!item.partNumber.isNullOrBlank()) InfoRow("شماره فنی", item.partNumber)
            }
            if (!item.description.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!item.notes.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "یادداشت: ${item.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.attachments.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                AttachmentRow(item.attachments)
            }
        }
    }
}

@Composable
private fun AttachmentRow(attachments: List<AttachmentDto>) {
    val context = LocalContext.current
    val baseUrl = BuildConfig.API_BASE_URL.removeSuffix("/")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        attachments.forEach { attachment ->
            val fullUrl = "$baseUrl${attachment.url}"
            Column(
                modifier = Modifier
                    .background(PartshopSurfaceHover, MaterialTheme.shapes.small)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (attachment.kind) {
                    "IMAGE" -> {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .background(PartshopOrange, MaterialTheme.shapes.large)
                                .padding(4.dp),
                            tint = androidx.compose.ui.graphics.Color.White,
                        )
                        Text(
                            text = "تصویر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Box(modifier = Modifier.clickable {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = Uri.parse(fullUrl)
                                    type = attachment.mimeType
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        })
                    }
                    "AUDIO", "VIDEO" -> {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .background(PartshopOrange, MaterialTheme.shapes.large)
                                .padding(4.dp),
                            tint = androidx.compose.ui.graphics.Color.White,
                        )
                        Text(
                            text = when (attachment.kind) {
                                "AUDIO" -> "پخش صدا"
                                "VIDEO" -> "پخش ویدیو"
                                else -> "پخش فایل"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Box(modifier = Modifier.clickable {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = Uri.parse(fullUrl)
                                    type = attachment.mimeType
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        })
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = PartshopOrange,
                        )
                        Text(
                            text = "فایل پیوست",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferCard(
    offer: OfferDto,
    canAccept: Boolean,
    actionBusy: Boolean,
    onAccept: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CardContainer(modifier = modifier) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = offer.seller.shopName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = formatDate(offer.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = offerStatusLabel(offer.status),
                    color = offerStatusColor(offer.status),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = formatToman(offer.totalPrice),
                style = MaterialTheme.typography.headlineSmall,
                color = PartshopGreen,
            )
            Spacer(Modifier.height(4.dp))
            InfoRow("هزینه ارسال", formatToman(offer.deliveryFee))
            offer.estimatedDeliveryHours?.let {
                InfoRow("زمان آماده‌سازی", "${formatNumber(it)} ساعت")
            }
            if (!offer.note.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = offer.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (canAccept) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = "پذیرش این پیشنهاد",
                    loading = actionBusy,
                    onClick = onAccept,
                )
            }
        }
    }
}

@Composable
private fun OfferForm(
    myOffer: OfferDto?,
    actionBusy: Boolean,
    onSubmit: (Int, Int, Int?, String?) -> Unit,
) {
    var totalPrice by remember { mutableStateOf(myOffer?.totalPrice?.toString() ?: "") }
    var deliveryFee by remember { mutableStateOf(myOffer?.deliveryFee?.toString() ?: "0") }
    var estimatedHours by remember {
        mutableStateOf(myOffer?.estimatedDeliveryHours?.toString() ?: "")
    }
    var note by remember { mutableStateOf(myOffer?.note ?: "") }
    var localError by remember { mutableStateOf<String?>(null) }
    var prefilled by remember { mutableStateOf(myOffer != null) }

    LaunchedEffect(myOffer?.id) {
        if (!prefilled && myOffer != null) {
            totalPrice = myOffer.totalPrice.toString()
            deliveryFee = myOffer.deliveryFee.toString()
            estimatedHours = myOffer.estimatedDeliveryHours?.toString() ?: ""
            note = myOffer.note ?: ""
            prefilled = true
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = PartshopSurface),
        border = BorderStroke(1.dp, PartshopBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            PartshopTextField(
                value = totalPrice,
                onValueChange = { totalPrice = it.filter { c -> c.isDigit() }.take(12) },
                label = "قیمت پیشنهادی (تومان) *",
                keyboardType = KeyboardType.Number,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PartshopTextField(
                    value = deliveryFee,
                    onValueChange = { deliveryFee = it.filter { c -> c.isDigit() }.take(10) },
                    label = "هزینه ارسال",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                PartshopTextField(
                    value = estimatedHours,
                    onValueChange = { estimatedHours = it.filter { c -> c.isDigit() }.take(3) },
                    label = "آماده‌سازی (ساعت)",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            PartshopTextField(
                value = note,
                onValueChange = { note = it },
                label = "توضیحات پیشنهاد",
                singleLine = false,
                minLines = 2,
            )
            localError?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = if (myOffer == null) "ثبت پیشنهاد" else "به‌روزرسانی پیشنهاد",
                loading = actionBusy,
                onClick = {
                    val price = totalPrice.toIntOrNull()
                    localError = when {
                        price == null || price <= 0 -> "قیمت پیشنهادی را وارد کنید"
                        else -> null
                    }
                    if (localError == null) {
                        onSubmit(
                            price ?: 0,
                            deliveryFee.toIntOrNull() ?: 0,
                            estimatedHours.toIntOrNull()?.takeIf { it > 0 },
                            note.ifBlank { null },
                        )
                    }
                },
            )
        }
    }
}
