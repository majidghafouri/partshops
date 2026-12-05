package ir.partshops.nativeapp.ui.screens.newrequest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.AttachmentInput
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.CreateItemInput
import ir.partshops.nativeapp.data.remote.CreateRequestInput
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import ir.partshops.nativeapp.data.remote.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

data class PendingAttachment(
    val kind: String,
    val file: File,
    val mimeType: String,
    val durationSeconds: Int? = null,
)

data class DeliveryDefaults(
    val name: String = "",
    val phone: String = "",
    val city: String = "",
    val address: String = "",
    val carMake: String = "",
    val carModel: String = "",
    val carYear: String = "",
    val plateNumber: String = "",
)

data class NewRequestUiState(
    val loading: Boolean = true,
    val categories: List<CategoryDto> = emptyList(),
    val defaults: DeliveryDefaults? = null,
    val submitting: Boolean = false,
    val uploading: Boolean = false,
    val error: String? = null,
)

class NewRequestViewModel(private val repository: PartshopRepository) : ViewModel() {

    private val _ui = MutableStateFlow(NewRequestUiState())
    val ui: StateFlow<NewRequestUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val categories = repository.categories(flat = true)
                val defaults = runCatching { repository.deliveryDefaults() }.getOrNull()
                _ui.update { it.copy(loading = false, categories = categories, defaults = defaults) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(loading = false, error = error.userMessage()) }
            }
        }
    }

    fun clearError() {
        _ui.update { it.copy(error = null) }
    }

    fun submit(
        items: List<CreateItemInput>,
        itemImages: List<List<PendingAttachment>>,
        requestAttachments: List<PendingAttachment>,
        city: String?,
        address: String,
        phone: String?,
        plateNumber: String?,
        carMake: String?,
        carModel: String?,
        carYear: Int?,
        notes: String?,
        onSuccess: (String) -> Unit,
    ) {
        if (_ui.value.submitting || _ui.value.uploading) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, uploading = true, error = null) }
            try {
                val uploadedItemAttachments = itemImages.map { list -> list.map { upload(it) } }
                val uploadedRequestAttachments = requestAttachments.map { upload(it) }
                _ui.update { it.copy(uploading = false) }

                val input = CreateRequestInput(
                    items = items.mapIndexed { index, item ->
                        item.copy(attachments = uploadedItemAttachments[index])
                    },
                    attachments = uploadedRequestAttachments,
                    city = city,
                    address = address,
                    phone = phone,
                    plateNumber = plateNumber,
                    carMake = carMake,
                    carModel = carModel,
                    carYear = carYear,
                    notes = notes,
                )
                val response = repository.createRequest(input)
                val id = response.request?.id ?: error("شناسه درخواست دریافت نشد")
                _ui.update { it.copy(submitting = false, uploading = false) }
                onSuccess(id)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(submitting = false, uploading = false, error = error.userMessage())
                }
            }
        }
    }

    private suspend fun upload(pending: PendingAttachment): AttachmentInput {
        val response = repository.uploadAttachment(
            kind = pending.kind,
            file = pending.file,
            mimeType = pending.mimeType,
        )
        return AttachmentInput(
            pathname = response.pathname,
            kind = pending.kind,
            durationSeconds = pending.durationSeconds,
        )
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { NewRequestViewModel(appContainer.repository) }
        }
    }
}
