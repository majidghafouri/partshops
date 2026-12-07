package ir.partshops.nativeapp.ui.screens.seller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SellerRequestFilter {
    ACTIVE, EXPIRED, COMPLETED, ALL
}

data class SellerRequestsUiState(
    val loading: Boolean = true,
    val requests: List<RequestDto> = emptyList(),
    val filter: SellerRequestFilter = SellerRequestFilter.ACTIVE,
    val error: String? = null,
)

class SellerRequestsViewModel(
    private val repository: PartshopRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(SellerRequestsUiState())
    val ui = _ui.asStateFlow()

    private var allRequests: List<RequestDto> = emptyList()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _ui.update { it.copy(loading = it.requests.isEmpty(), error = null) }
            try {
                val requests = repository.sellerRequests(all = true)
                allRequests = requests
                val currentFilter = _ui.value.filter
                _ui.update {
                    it.copy(
                        loading = false,
                        requests = filterRequests(requests, currentFilter),
                        filter = currentFilter,
                        error = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(
                        loading = false,
                        error = if (it.requests.isEmpty()) error.userMessage() else it.error,
                    )
                }
            }
        }
    }

    fun setFilter(filter: SellerRequestFilter) {
        _ui.update { it.copy(filter = filter, requests = filterRequests(allRequests, filter)) }
    }

    private fun filterRequests(
        requests: List<RequestDto>,
        filter: SellerRequestFilter,
    ): List<RequestDto> = when (filter) {
        SellerRequestFilter.ACTIVE -> requests.filter {
            it.status == "OPEN" || it.status == "ACCEPTED" || it.status == "SHIPPED"
        }
        SellerRequestFilter.EXPIRED -> requests.filter { it.status == "EXPIRED" }
        SellerRequestFilter.COMPLETED -> requests.filter {
            it.status == "DELIVERED" || it.status == "CANCELLED"
        }
        SellerRequestFilter.ALL -> requests
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SellerRequestsViewModel(appContainer.repository)
            }
        }
    }
}
