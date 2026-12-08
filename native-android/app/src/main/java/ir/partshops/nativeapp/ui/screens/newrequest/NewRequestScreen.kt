package ir.partshops.nativeapp.ui.screens.newrequest

import android.app.Activity
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.CreateItemInput
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.PartshopTextField
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.screens.requestdetail.MediaPlayerActivity
import ir.partshops.nativeapp.ui.theme.PartshopBorder
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurface
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover
import ir.partshops.nativeapp.ui.toPersianDigits
import java.io.File
import java.time.LocalDate

private data class ItemFormState(
    val categoryId: String = "",
    val categoryName: String = "",
    val title: String = "",
    val brand: String = "",
    val partNumber: String = "",
    val quantity: String = "1",
    val description: String = "",
    val notes: String = "",
)

private data class PickedFile(
    val file: File,
    val mimeType: String,
    val label: String,
    val durationSeconds: Int? = null,
)

private val phoneRegex = Regex("^09\\d{9}$")

@Composable
fun NewRequestScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    onUnreadChanged: (Int) -> Unit = {},
    viewModel: NewRequestViewModel = viewModel(factory = NewRequestViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val items = remember { mutableStateListOf(ItemFormState()) }
    val photos = remember { mutableStateListOf<PickedFile>() }
    var audio by remember { mutableStateOf<PickedFile?>(null) }
    var video by remember { mutableStateOf<PickedFile?>(null) }

    var address by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var plateNumber by rememberSaveable { mutableStateOf("") }
    var carMake by rememberSaveable { mutableStateOf("") }
    var carModel by rememberSaveable { mutableStateOf("") }
    var carYear by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var defaultsApplied by rememberSaveable { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(ui.defaults) {
        val d = ui.defaults
        if (!defaultsApplied && d != null) {
            if (address.isBlank()) address = d.address
            if (city.isBlank()) city = d.city
            if (phone.isBlank()) phone = d.phone
            if (plateNumber.isBlank()) plateNumber = d.plateNumber
            if (carMake.isBlank()) carMake = d.carMake
            if (carModel.isBlank()) carModel = d.carModel
            if (carYear.isBlank()) carYear = d.carYear
            defaultsApplied = true
        }
    }
    var pickerIndex by remember { mutableStateOf<Int?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordFile by remember { mutableStateOf<File?>(null) }
    var recordStartedAt by remember { mutableStateOf(0L) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris ->
        val remaining = (5 - photos.size).coerceAtLeast(0)
        uris.take(remaining).forEach { uri ->
            copyUriToCache(context, uri, "image")?.let { photos.add(it) }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
    ) { ok ->
        val file = recordFile
        if (ok && file != null && file.exists()) {
            val duration = readVideoDurationSeconds(file)
            if (duration != null && duration > 30) {
                localError = "مدت ویدیو باید حداکثر ۳۰ ثانیه باشد"
                runCatching { file.delete() }
            } else {
                video = PickedFile(file, "video/mp4", "ویدیو", durationSeconds = (duration ?: 1).coerceIn(1, 30))
            }
        }
    }

    val audioPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val file = File(context.cacheDir, "voice-${System.currentTimeMillis()}.m4a")
            runCatching {
                val r = MediaRecorder().apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setMaxDuration(60_000)
                    setOutputFile(file.absolutePath)
                    prepare()
                    start()
                }
                recorder = r
                recordFile = file
                recordStartedAt = System.currentTimeMillis()
                isRecording = true
            }.onFailure {
                localError = "ضبط صدا ممکن نشد"
            }
        } else {
            localError = "برای ضبط صدا، دسترسی میکروفون لازم است"
        }
    }

    val localMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val deletedUrl = result.data?.getStringExtra(MediaPlayerActivity.EXTRA_DELETED_URL)
            if (deletedUrl != null) {
                val photoIndex = photos.indexOfFirst { Uri.fromFile(it.file).toString() == deletedUrl }
                when {
                    photoIndex >= 0 -> {
                        runCatching { photos[photoIndex].file.delete() }
                        photos.removeAt(photoIndex)
                    }
                    audio?.let { Uri.fromFile(it.file).toString() == deletedUrl } == true -> {
                        audio?.let { runCatching { it.file.delete() } }
                        audio = null
                    }
                    video?.let { Uri.fromFile(it.file).toString() == deletedUrl } == true -> {
                        video?.let { runCatching { it.file.delete() } }
                        video = null
                    }
                }
            }
        }
    }

    val launchLocalPreview: (File, String) -> Unit = { file, kind ->
        localMediaLauncher.launch(
            MediaPlayerActivity.intent(
                context = context,
                url = Uri.fromFile(file).toString(),
                kind = kind,
                allowDelete = true,
                newTask = false,
            ),
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenTitleBar(
                title = "ثبت درخواست قطعه",
                subtitle = "مشخصات قطعه و خودرو را وارد کنید",
                onBack = onBack,
            )
        },
    ) { padding ->
        if (ui.loading) {
            Box(modifier = Modifier.padding(padding)) { LoadingBox() }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            itemsIndexed(items) { index, item ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = PartshopSurface),
                    border = BorderStroke(1.dp, PartshopBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "قطعه ${toPersianDigits((index + 1).toString())}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            if (items.size > 1) {
                                IconButton(onClick = { items.removeAt(index) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف قطعه", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().background(PartshopSurfaceHover, MaterialTheme.shapes.small)
                                .clickable { pickerIndex = index }.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.categoryName.ifBlank { "انتخاب دسته‌بندی" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.categoryName.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = item.title, onValueChange = { items[index] = item.copy(title = it) }, label = "نام قطعه *")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartshopTextField(value = item.brand, onValueChange = { items[index] = item.copy(brand = it) }, label = "برند", modifier = Modifier.weight(1f))
                            PartshopTextField(value = item.partNumber, onValueChange = { items[index] = item.copy(partNumber = it) }, label = "شماره فنی", modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = item.quantity, onValueChange = { items[index] = item.copy(quantity = it.filter { c -> c.isDigit() }.take(2)) }, label = "تعداد", keyboardType = KeyboardType.Number)
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = item.description, onValueChange = { items[index] = item.copy(description = it) }, label = "توضیح کوتاه", singleLine = false, minLines = 2)
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = item.notes, onValueChange = { items[index] = item.copy(notes = it) }, label = "یادداشت", singleLine = false, minLines = 2)
                    }
                }
            }

            item {
                TextButton(onClick = { items.add(ItemFormState()) }, enabled = items.size < 20) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = PartshopOrange)
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن قطعه دیگر", color = PartshopOrange)
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = PartshopSurface),
                    border = BorderStroke(1.dp, PartshopBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("فایل‌های پیوست", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(6.dp))
                        Text("تا ۵ عکس، یک پیام صوتی (حداکثر ۶۰ ثانیه) و یک ویدیو (حداکثر ۳۰ ثانیه).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = photos.size < 5) {
                                Icon(Icons.Filled.Photo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("عکس (${photos.size}/5)")
                            }
                            OutlinedButton(onClick = {
                                val f = File(context.cacheDir, "video-${System.currentTimeMillis()}.mp4")
                                recordFile = f
                                val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                videoPicker.launch(uri)
                            }, enabled = video == null) {
                                Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ویدیو")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = {
                                if (isRecording) {
                                    runCatching { recorder?.stop() }
                                    runCatching { recorder?.release() }
                                    recorder = null
                                    isRecording = false
                                    val f = recordFile
                                    if (f != null && f.exists() && f.length() > 0) {
                                        val dur = ((System.currentTimeMillis() - recordStartedAt) / 1000).toInt().coerceIn(1, 60)
                                        audio = PickedFile(f, "audio/mp4", "پیام صوتی", durationSeconds = dur)
                                    }
                                } else {
                                    audioPermission.launch(android.Manifest.permission.RECORD_AUDIO)
                                }
                            }, enabled = audio == null || isRecording) {
                                Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRecording) "پایان ضبط" else "ضبط صدا")
                            }
                            if (audio != null && !isRecording) {
                                Text("پیام صوتی آماده", style = MaterialTheme.typography.bodySmall, color = PartshopOrange)
                                TextButton(onClick = {
                                    audio?.let { launchLocalPreview(it.file, "AUDIO") }
                                }) { Text("پخش") }
                                TextButton(onClick = { audio = null }) { Text("حذف") }
                            }
                        }

                        if (photos.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                photos.forEachIndexed { i, p ->
                                    Box(modifier = Modifier.size(72.dp)) {
                                        AsyncImage(
                                            model = android.net.Uri.fromFile(p.file),
                                            contentDescription = "پیش‌نمایش عکس",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(PartshopSurfaceHover)
                                                .clickable { launchLocalPreview(p.file, "IMAGE") },
                                        )
                                        TextButton(
                                            onClick = { photos.removeAt(i) },
                                            modifier = Modifier.align(Alignment.TopStart),
                                            contentPadding = PaddingValues(0.dp),
                                        ) {
                                            Text("×", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        if (video != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 96.dp, height = 64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PartshopSurfaceHover)
                                        .clickable {
                                            video?.let { launchLocalPreview(it.file, "VIDEO") }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "پخش ویدیو", tint = PartshopOrange)
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ویدیو آماده پیوست", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                                    Text("برای پیش‌نمایش لمس کنید", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    video?.let { launchLocalPreview(it.file, "VIDEO") }
                                }) { Text("پخش") }
                                TextButton(onClick = { video = null }) { Text("حذف") }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = PartshopSurface),
                    border = BorderStroke(1.dp, PartshopBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("اطلاعات تحویل و خودرو", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = address, onValueChange = { address = it }, label = "آدرس تحویل *", singleLine = false, minLines = 2)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartshopTextField(value = city, onValueChange = { city = it }, label = "شهر", modifier = Modifier.weight(1f))
                            PartshopTextField(value = phone, onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11) }, label = "شماره تماس", keyboardType = KeyboardType.Phone, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = plateNumber, onValueChange = { plateNumber = it }, label = "شماره پلاک")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartshopTextField(value = carMake, onValueChange = { carMake = it }, label = "برند خودرو", modifier = Modifier.weight(1f))
                            PartshopTextField(value = carModel, onValueChange = { carModel = it }, label = "مدل خودرو", modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = carYear, onValueChange = { carYear = it.filter { c -> c.isDigit() }.take(4) }, label = "سال ساخت", keyboardType = KeyboardType.Number)
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(value = notes, onValueChange = { notes = it }, label = "یادداشت برای فروشندگان", singleLine = false, minLines = 2)
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                val errorText = localError ?: ui.error
                if (!errorText.isNullOrBlank()) {
                    Text(errorText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 10.dp))
                }
                val busy = ui.submitting || ui.uploading
                PrimaryButton(
                    text = if (ui.uploading) "در حال بارگذاری فایل‌ها..." else "ثبت درخواست",
                    loading = busy,
                    onClick = {
                        localError = validate(items, address, phone, carYear, photos.size)
                        if (localError == null) {
                            viewModel.clearError()
                            val requestAttachments = buildList {
                                audio?.let { add(it.toPending("AUDIO")) }
                                video?.let { add(it.toPending("VIDEO")) }
                            }
                            val itemImages = listOf(photos.map { it.toPending("IMAGE") }) + List((items.size - 1).coerceAtLeast(0)) { emptyList() }
                            viewModel.submit(
                                items = items.map { item ->
                                    CreateItemInput(
                                        categoryId = item.categoryId,
                                        title = item.title.trim(),
                                        description = item.description.trim().ifBlank { null },
                                        brand = item.brand.trim().ifBlank { null },
                                        partNumber = item.partNumber.trim().ifBlank { null },
                                        quantity = item.quantity.toIntOrNull()?.coerceIn(1, 99) ?: 1,
                                        notes = item.notes.trim().ifBlank { null },
                                    )
                                },
                                itemImages = itemImages,
                                requestAttachments = requestAttachments,
                                city = city.trim().ifBlank { null },
                                address = address.trim(),
                                phone = phone.trim().ifBlank { null },
                                plateNumber = plateNumber.trim().ifBlank { null },
                                carMake = carMake.trim().ifBlank { null },
                                carModel = carModel.trim().ifBlank { null },
                                carYear = carYear.toIntOrNull(),
                                notes = notes.trim().ifBlank { null },
                                onSuccess = onCreated,
                            )
                        }
                    },
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    val index = pickerIndex
    if (index != null) {
        CategoryPickerDialog(
            categories = ui.categories,
            onDismiss = { pickerIndex = null },
            onSelect = { category ->
                items[index] = items[index].copy(categoryId = category.id, categoryName = categoryLabel(category, ui.categories))
                pickerIndex = null
            },
        )
    }
}

@Composable
private fun AttachmentChip(label: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.padding(bottom = 4.dp).background(PartshopSurfaceHover, MaterialTheme.shapes.small).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        TextButton(onClick = onRemove) { Text("حذف", color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun CategoryPickerDialog(
    categories: List<CategoryDto>,
    onDismiss: () -> Unit,
    onSelect: (CategoryDto) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
        title = { Text("انتخاب دسته‌بندی") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(categories, key = { it.id }) { category ->
                    Column {
                        Text(
                            text = categoryLabel(category, categories),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(category) }.padding(vertical = 12.dp, horizontal = 4.dp),
                        )
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PartshopBorder))
                    }
                }
            }
        },
    )
}

private fun categoryLabel(category: CategoryDto, all: List<CategoryDto>): String {
    val parent = category.parentId?.let { id -> all.firstOrNull { it.id == id }?.name }
    return if (parent != null) "$parent / ${category.name}" else category.name
}

private fun validate(items: List<ItemFormState>, address: String, phone: String, carYear: String, photoCount: Int): String? {
    if (items.isEmpty()) return "حداقل یک قطعه اضافه کنید"
    if (items.any { it.categoryId.isBlank() }) return "دسته‌بندی همه قطعات را انتخاب کنید"
    if (items.any { it.title.trim().length < 2 }) return "نام همه قطعات را وارد کنید"
    if (photoCount > 5) return "حداکثر ۵ عکس مجاز است"
    if (address.trim().length < 5) return "آدرس تحویل را کامل وارد کنید"
    if (phone.isNotBlank() && !phoneRegex.matches(phone)) return "شماره تماس معتبر نیست"
    if (carYear.isNotBlank()) {
        val year = carYear.toIntOrNull()
        val current = LocalDate.now().year
        if (year == null || year < 1300 || year > current + 1) return "سال ساخت معتبر نیست"
    }
    return null
}

private fun PickedFile.toPending(kind: String): PendingAttachment =
    PendingAttachment(kind = kind, file = file, mimeType = mimeType, durationSeconds = durationSeconds)

private fun copyUriToCache(context: Context, uri: Uri, prefix: String): PickedFile? {
    return runCatching {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        val name = queryName(context, uri) ?: "$prefix-${System.currentTimeMillis()}.$ext"
        val out = File(context.cacheDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        PickedFile(file = out, mimeType = mime, label = name)
    }.getOrNull()
}

private fun queryName(context: Context, uri: Uri): String? {
    val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null) ?: return null
    cursor.use {
        return if (it.moveToFirst()) it.getString(0) else null
    }
}

private fun readVideoDurationSeconds(file: File): Int? {
    val retriever = MediaMetadataRetriever()
    return runCatching {
        retriever.setDataSource(file.absolutePath)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
        ((ms + 500) / 1000).toInt()
    }.getOrNull().also { runCatching { retriever.release() } }
}
