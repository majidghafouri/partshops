package ir.partshops.nativeapp.ui.screens.seller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.SellerProfileDto
import ir.partshops.nativeapp.data.remote.SellerProfileInput
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellerProfileUiState(
    val loading: Boolean = true,
    val profile: SellerProfileDto? = null,
    val categories: List<CategoryDto> = emptyList(),
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

class SellerProfileViewModel(
    private val repository: PartshopRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(SellerProfileUiState())
    val ui = _ui.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = it.profile == null, error = null) }
            try {
                coroutineScope {
                    val profileDeferred = async { repository.sellerProfile() }
                    val categoriesDeferred = async { repository.categories(flat = true) }
                    val profile = profileDeferred.await().profile
                    val categories = categoriesDeferred.await()
                    _ui.update {
                        it.copy(
                            loading = false,
                            profile = profile,
                            categories = categories,
                            error = null,
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(
                        loading = false,
                        error = if (it.profile == null) error.userMessage() else it.error,
                    )
                }
            }
        }
    }

    fun save(
        shopName: String,
        description: String,
        phone: String,
        city: String,
        address: String,
        categoryIds: Set<String>,
    ) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null) }
            try {
                val response = repository.updateSellerProfile(
                    SellerProfileInput(
                        shopName = shopName.trim(),
                        description = description.trim().ifBlank { null },
                        phone = phone.trim().ifBlank { null },
                        city = city.trim().ifBlank { null },
                        address = address.trim().ifBlank { null },
                        categoryIds = categoryIds.toList(),
                    ),
                )
                _ui.update { it.copy(busy = false, message = response.message) }
                load()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(busy = false, message = error.userMessage()) }
            }
        }
    }

    fun clearMessage() {
        _ui.update { it.copy(message = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SellerProfileViewModel(appContainer.repository)
            }
        }
    }
}
