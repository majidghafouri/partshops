package ir.partshops.nativeapp.ui.screens.requestdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.OfferInput
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RequestDetailUiState(
    val loading: Boolean = true,
    val request: RequestDto? = null,
    val error: String? = null,
    val actionBusy: Boolean = false,
    val actionError: String? = null,
    val message: String? = null,
)

class RequestDetailViewModel(
    private val repository: PartshopRepository,
    private val requestId: String,
) : ViewModel() {

    private val _ui = MutableStateFlow(RequestDetailUiState())
    val ui = _ui.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _ui.update { it.copy(loading = it.request == null, error = null) }
            try {
                val request = repository.request(requestId)
                _ui.update { it.copy(loading = false, request = request, error = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(
                        loading = false,
                        error = if (it.request == null) error.userMessage() else it.error,
                    )
                }
            }
        }
    }

    fun silentRefresh() {
        if (_ui.value.actionBusy) return
        load(silent = true)
    }

    fun acceptOffer(offerId: String) =
        runAction(successMessage = "پیشنهاد پذیرفته شد") { repository.acceptOffer(offerId) }

    fun cancelRequest() =
        runAction(successMessage = "درخواست لغو شد") { repository.cancelRequest(requestId) }

    fun deliverRequest() =
        runAction(successMessage = "تحویل سفارش تایید شد") { repository.deliverRequest(requestId) }

    fun shipRequest() =
        runAction(successMessage = "وضعیت به ارسال شده تغییر کرد") { repository.shipRequest(requestId) }

    fun submitOffer(
        totalPrice: Int,
        deliveryFee: Int,
        estimatedHours: Int?,
        note: String?,
    ) {
        runAction(successMessage = "پیشنهاد شما ثبت شد") {
            repository.createOffer(
                requestId,
                OfferInput(
                    totalPrice = totalPrice,
                    deliveryFee = deliveryFee,
                    estimatedDeliveryHours = estimatedHours,
                    note = note?.trim()?.ifBlank { null },
                ),
            )
        }
    }

    fun clearMessage() {
        _ui.update { it.copy(message = null, actionError = null) }
    }

    private fun runAction(successMessage: String, block: suspend () -> Any) {
        if (_ui.value.actionBusy) return
        viewModelScope.launch {
            _ui.update { it.copy(actionBusy = true, actionError = null, message = null) }
            try {
                block()
                _ui.update { it.copy(actionBusy = false, message = successMessage) }
                load(silent = true)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(actionBusy = false, actionError = error.userMessage()) }
            }
        }
    }

    companion object {
        fun factory(requestId: String) = viewModelFactory {
            initializer {
                RequestDetailViewModel(appContainer.repository, requestId)
            }
        }
    }
}
