package ir.partshops.nativeapp.ui.screens.requests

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

enum class RequestFilter {
    ACTIVE, EXPIRED, COMPLETED, ALL
}

data class RequestsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val requests: List<RequestDto> = emptyList(),
    val filter: RequestFilter = RequestFilter.ACTIVE,
    val error: String? = null,
)

class RequestsViewModel(private val repository: PartshopRepository) : ViewModel() {

    private val _ui = MutableStateFlow(RequestsUiState())
    val ui = _ui.asStateFlow()

    private var allRequests: List<RequestDto> = emptyList()

    fun load(refresh: Boolean = false) {
        viewModelScope.launch {
            _ui.update {
                if (refresh) it.copy(refreshing = true, error = null)
                else it.copy(loading = true, error = null)
            }
            try {
                val requests = repository.customerRequests()
                allRequests = requests
                val currentFilter = _ui.value.filter
                _ui.value = RequestsUiState(
                    loading = false,
                    refreshing = false,
                    requests = filterRequests(requests, currentFilter),
                    filter = currentFilter,
                    error = null,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(loading = false, refreshing = false, error = error.userMessage())
                }
            }
        }
    }

    fun setFilter(filter: RequestFilter) {
        _ui.update { it.copy(filter = filter, requests = filterRequests(allRequests, filter)) }
    }

    fun refresh() {
        load(refresh = true)
    }

    private fun filterRequests(requests: List<RequestDto>, filter: RequestFilter): List<RequestDto> {
        return when (filter) {
            RequestFilter.ACTIVE -> requests.filter { it.status == "OPEN" || it.status == "ACCEPTED" || it.status == "SHIPPED" }
            RequestFilter.EXPIRED -> requests.filter { it.status == "EXPIRED" }
            RequestFilter.COMPLETED -> requests.filter { it.status == "DELIVERED" || it.status == "CANCELLED" }
            RequestFilter.ALL -> requests
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RequestsViewModel(appContainer.repository) }
        }
    }
}
