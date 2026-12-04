package ir.partshops.nativeapp.ui.screens.newrequest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.CreateRequestInput
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewRequestUiState(
    val loading: Boolean = true,
    val categories: List<CategoryDto> = emptyList(),
    val submitting: Boolean = false,
    val error: String? = null,
    val categoryError: Boolean = false,
)

class NewRequestViewModel(private val repository: PartshopRepository) : ViewModel() {

    private val _ui = MutableStateFlow(NewRequestUiState())
    val ui = _ui.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            try {
                val categories = repository.categories(flat = true)
                _ui.update { it.copy(loading = false, categories = categories) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(loading = false, error = error.userMessage(), categoryError = true)
                }
            }
        }
    }

    fun submit(input: CreateRequestInput, onSuccess: (String) -> Unit) {
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            try {
                val response = repository.createRequest(input)
                val id = response.request?.id
                _ui.update { it.copy(submitting = false) }
                if (id != null) onSuccess(id)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(submitting = false, error = error.userMessage()) }
            }
        }
    }

    fun clearError() {
        _ui.update { it.copy(error = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { NewRequestViewModel(appContainer.repository) }
        }
    }
}
