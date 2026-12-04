package ir.partshops.nativeapp.ui.screens.newrequest

import androidx.compose.foundation.layout.WindowInsets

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.CreateItemInput
import ir.partshops.nativeapp.data.remote.CreateRequestInput
import ir.partshops.nativeapp.ui.components.LoadingBox
import ir.partshops.nativeapp.ui.components.PartshopTextField
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.components.ScreenTitleBar
import ir.partshops.nativeapp.ui.theme.PartshopBorder
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopSurface
import ir.partshops.nativeapp.ui.theme.PartshopSurfaceHover
import ir.partshops.nativeapp.ui.toPersianDigits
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

private val phoneRegex = Regex("^09\\d{9}$")

@Composable
fun NewRequestScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    viewModel: NewRequestViewModel = viewModel(factory = NewRequestViewModel.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    val items = remember { mutableStateListOf(ItemFormState()) }
    var address by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var plateNumber by rememberSaveable { mutableStateOf("") }
    var carMake by rememberSaveable { mutableStateOf("") }
    var carModel by rememberSaveable { mutableStateOf("") }
    var carYear by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var pickerIndex by remember { mutableStateOf<Int?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            itemsIndexed(items) { index, item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = PartshopSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PartshopBorder),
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
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف قطعه",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PartshopSurfaceHover, MaterialTheme.shapes.small)
                                .clickable { pickerIndex = index }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.categoryName.ifBlank { "انتخاب دسته‌بندی" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.categoryName.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = item.title,
                            onValueChange = { items[index] = item.copy(title = it) },
                            label = "نام قطعه *",
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartshopTextField(
                                value = item.brand,
                                onValueChange = { items[index] = item.copy(brand = it) },
                                label = "برند",
                                modifier = Modifier.weight(1f),
                            )
                            PartshopTextField(
                                value = item.partNumber,
                                onValueChange = { items[index] = item.copy(partNumber = it) },
                                label = "شماره فنی",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = item.quantity,
                            onValueChange = {
                                items[index] = item.copy(quantity = it.filter { c -> c.isDigit() }.take(2))
                            },
                            label = "تعداد",
                            keyboardType = KeyboardType.Number,
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = item.description,
                            onValueChange = { items[index] = item.copy(description = it) },
                            label = "توضیح کوتاه",
                            singleLine = false,
                            minLines = 2,
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = item.notes,
                            onValueChange = { items[index] = item.copy(notes = it) },
                            label = "یادداشت",
                            singleLine = false,
                            minLines = 2,
                        )
                    }
                }
            }

            item {
                TextButton(
                    onClick = { items.add(ItemFormState()) },
                    enabled = items.size < 20,
                ) {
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
                    border = androidx.compose.foundation.BorderStroke(1.dp, PartshopBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "اطلاعات تحویل و خودرو",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = "آدرس تحویل *",
                            singleLine = false,
                            minLines = 2,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartshopTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = "شهر",
                                modifier = Modifier.weight(1f),
                            )
                            PartshopTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it.filter { c -> c.isDigit() }.take(11)
                                },
                                label = "شماره تماس",
                                keyboardType = KeyboardType.Phone,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = plateNumber,
                            onValueChange = { plateNumber = it },
                            label = "شماره پلاک",
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartshopTextField(
                                value = carMake,
                                onValueChange = { carMake = it },
                                label = "برند خودرو",
                                modifier = Modifier.weight(1f),
                            )
                            PartshopTextField(
                                value = carModel,
                                onValueChange = { carModel = it },
                                label = "مدل خودرو",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = carYear,
                            onValueChange = {
                                carYear = it.filter { c -> c.isDigit() }.take(4)
                            },
                            label = "سال ساخت",
                            keyboardType = KeyboardType.Number,
                        )
                        Spacer(Modifier.height(10.dp))
                        PartshopTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "یادداشت برای فروشندگان",
                            singleLine = false,
                            minLines = 2,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                val errorText = localError ?: ui.error
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                PrimaryButton(
                    text = "ثبت درخواست",
                    loading = ui.submitting,
                    onClick = {
                        localError = validate(items, address, phone, carYear)
                        if (localError == null) {
                            viewModel.clearError()
                            viewModel.submit(
                                CreateRequestInput(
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
                                    city = city.trim().ifBlank { null },
                                    address = address.trim(),
                                    phone = phone.trim().ifBlank { null },
                                    plateNumber = plateNumber.trim().ifBlank { null },
                                    carMake = carMake.trim().ifBlank { null },
                                    carModel = carModel.trim().ifBlank { null },
                                    carYear = carYear.toIntOrNull(),
                                    notes = notes.trim().ifBlank { null },
                                ),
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
                items[index] = items[index].copy(
                    categoryId = category.id,
                    categoryName = categoryLabel(category, ui.categories),
                )
                pickerIndex = null
            },
        )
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
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        },
        title = { Text("انتخاب دسته‌بندی") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(categories, key = { it.id }) { category ->
                    Column {
                        Text(
                            text = categoryLabel(category, categories),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(category) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(PartshopBorder),
                        )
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

private fun validate(
    items: List<ItemFormState>,
    address: String,
    phone: String,
    carYear: String,
): String? {
    if (items.isEmpty()) return "حداقل یک قطعه اضافه کنید"
    if (items.any { it.categoryId.isBlank() }) return "دسته‌بندی همه قطعات را انتخاب کنید"
    if (items.any { it.title.trim().length < 2 }) return "نام همه قطعات را وارد کنید"
    if (address.trim().length < 5) return "آدرس تحویل را کامل وارد کنید"
    if (phone.isNotBlank() && !phoneRegex.matches(phone)) return "شماره تماس معتبر نیست"
    if (carYear.isNotBlank()) {
        val year = carYear.toIntOrNull()
        val current = LocalDate.now().year
        if (year == null || year < 1300 || year > current + 1) return "سال ساخت معتبر نیست"
    }
    return null
}
