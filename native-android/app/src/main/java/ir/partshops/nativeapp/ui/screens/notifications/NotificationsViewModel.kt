package ir.partshops.nativeapp.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.data.remote.NotificationDto
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.ui.appContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val loading: Boolean = true,
    val notifications: List<NotificationDto> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

class NotificationsViewModel(
    private val repository: PartshopRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(NotificationsUiState())
    val ui = _ui.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _ui.update { it.copy(loading = it.notifications.isEmpty()) }
            try {
                val response = repository.notifications()
                _ui.update {
                    it.copy(
                        loading = false,
                        notifications = response.notifications,
                        unreadCount = response.unreadCount,
                        error = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _ui.update {
                    it.copy(
                        loading = false,
                        error = if (it.notifications.isEmpty()) error.userMessage() else it.error,
                    )
                }
            }
        }
    }

    fun markRead(id: String) {
        val current = _ui.value.notifications.firstOrNull { it.id == id } ?: return
        if (current.isRead) return
        viewModelScope.launch {
            try {
                val unread = repository.markNotificationRead(id)
                _ui.update { state ->
                    state.copy(
                        unreadCount = unread,
                        notifications = state.notifications.map {
                            if (it.id == id) it.copy(isRead = true) else it
                        },
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
            }
        }
    }

    fun markAllRead() {
        if (_ui.value.busy || _ui.value.unreadCount == 0) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            try {
                val unread = repository.markAllNotificationsRead()
                _ui.update { state ->
                    state.copy(
                        busy = false,
                        unreadCount = unread,
                        notifications = state.notifications.map { it.copy(isRead = true) },
                        message = "همه اعلان‌ها خوانده شد",
                    )
                }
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
                NotificationsViewModel(appContainer.repository)
            }
        }
    }
}
