package ir.partshops.nativeapp.ui.screens.seller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.SellerOfferDto
import ir.partshops.nativeapp.data.remote.SellerProfileDto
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

data class SellerDashboardUiState(
    val loading: Boolean = true,
    val profile: SellerProfileDto? = null,
    val offers: List<SellerOfferDto> = emptyList(),
    val acceptedRequests: List<RequestDto> = emptyList(),
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

class SellerDashboardViewModel(
    private val repository: PartshopRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(SellerDashboardUiState())
    val ui = _ui.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _ui.update { it.copy(loading = it.profile == null) }
            try {
                coroutineScope {
                    val profileDeferred = async { repository.sellerProfile() }
                    val offersDeferred = async {
                        runCatching { repository.sellerOffers() }.getOrNull()
                    }
                    val profileResponse = profileDeferred.await()
                    val offersResponse = offersDeferred.await()
                    _ui.update {
                        it.copy(
                            loading = false,
                            profile = profileResponse.profile,
                            offers = offersResponse?.offers.orEmpty(),
                            acceptedRequests = offersResponse?.acceptedRequests.orEmpty(),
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

    fun shipRequest(requestId: String) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null) }
            try {
                repository.shipRequest(requestId)
                _ui.update { it.copy(busy = false, message = "وضعیت به ارسال شده تغییر کرد") }
                load(silent = true)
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
                SellerDashboardViewModel(appContainer.repository)
            }
        }
    }
}
