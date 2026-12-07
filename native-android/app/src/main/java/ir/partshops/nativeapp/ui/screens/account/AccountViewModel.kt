package ir.partshops.nativeapp.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class AccountViewModel(
    private val repository: PartshopRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(AccountUiState())
    val ui = _ui.asStateFlow()

    fun updateProfile(name: String, city: String?, phone: String?, onUpdated: () -> Unit) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null, error = null) }
            try {
                repository.updateProfile(
                    name.trim().ifBlank { null },
                    city?.trim()?.ifBlank { null },
                    phone?.trim()?.ifBlank { null },
                )
                _ui.update { it.copy(busy = false, message = "اطلاعات حساب ذخیره شد") }
                onUpdated()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(busy = false, error = error.userMessage()) }
            }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (_ui.value.busy) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, message = null, error = null) }
            try {
                repository.changePassword(currentPassword, newPassword)
                _ui.update {
                    it.copy(busy = false, message = "رمز عبور با موفقیت تغییر کرد")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update { it.copy(busy = false, error = error.userMessage()) }
            }
        }
    }

    fun clearFeedback() {
        _ui.update { it.copy(message = null, error = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                AccountViewModel(appContainer.repository)
            }
        }
    }
}
