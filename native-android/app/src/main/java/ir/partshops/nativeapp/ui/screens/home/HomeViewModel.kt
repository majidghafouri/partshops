package ir.partshops.nativeapp.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val categories: List<CategoryDto> = emptyList(),
    val recentRequests: List<RequestDto> = emptyList(),
    val error: String? = null,
)

class HomeViewModel(private val repository: PartshopRepository) : ViewModel() {

    private val _ui = MutableStateFlow(HomeUiState())
    val ui = _ui.asStateFlow()

    init {
        load()
    }

    fun load(refresh: Boolean = false) {
        viewModelScope.launch {
            _ui.update {
                if (refresh) it.copy(refreshing = true, error = null)
                else it.copy(loading = true, error = null)
            }
            try {
                val categories = repository.categories(flat = false)
                val requests = runCatching { repository.customerRequests() }.getOrDefault(emptyList())
                _ui.value = HomeUiState(
                    loading = false,
                    refreshing = false,
                    categories = categories,
                    recentRequests = requests.take(3),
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

    companion object {
        val Factory = viewModelFactory {
            initializer { HomeViewModel(appContainer.repository) }
        }
    }
}
