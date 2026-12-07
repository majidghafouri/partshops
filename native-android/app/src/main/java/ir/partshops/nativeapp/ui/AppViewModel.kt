package ir.partshops.nativeapp.ui

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.partshops.nativeapp.PartshopApplication
import ir.partshops.nativeapp.data.remote.NotificationDto
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.data.remote.isUnauthorized
import ir.partshops.nativeapp.data.remote.userMessage
import ir.partshops.nativeapp.data.repository.AuthRepository
import ir.partshops.nativeapp.data.repository.PartshopRepository
import ir.partshops.nativeapp.notifications.PartshopFcmTokenManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AuthState {
    data object Loading : AuthState
    data object LoggedOut : AuthState
    data class LoggedIn(val user: UserDto) : AuthState
    data class Failed(val message: String) : AuthState
}

class AppViewModel(
    application: android.app.Application,
    private val authRepository: AuthRepository,
    private val repository: PartshopRepository,
) : AndroidViewModel(application) {

    private val applicationContext: android.content.Context = application.applicationContext

    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state = _state.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _otpRequested = MutableStateFlow(false)
    val otpRequested = _otpRequested.asStateFlow()

    private val _otpDevCode = MutableStateFlow<String?>(null)
    val otpDevCode = _otpDevCode.asStateFlow()

    private val _otpCooldown = MutableStateFlow(0)
    val otpCooldown = _otpCooldown.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount = _unreadCount.asStateFlow()

    private val _notificationEvents = MutableSharedFlow<NotificationDto>(extraBufferCapacity = 8)
    val notificationEvents = _notificationEvents.asSharedFlow()

    private var monitorJob: Job? = null
    private var seenNotificationIds: Set<String> = emptySet()
    private var monitorInitialized = false

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _state.value = AuthState.Loading
            try {
                val user = authRepository.currentUser()
                _state.value = AuthState.LoggedIn(user)
                startNotificationMonitor(reset = true)
                ensureFcmTokenRegistered()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = if (error.isUnauthorized()) {
                    AuthState.LoggedOut
                } else {
                    AuthState.Failed(error.userMessage())
                }
            }
        }
    }

    fun login(identifier: String, password: String) =
        runAuth { authRepository.login(identifier, password) }

    fun register(
        name: String,
        email: String,
        password: String,
        role: String,
        city: String?,
    ) = runAuth {
        authRepository.register(name, email, password, role, city)
    }

    fun verifyOtp(email: String, code: String) =
        runAuth { authRepository.verifyOtp(email, code) }

    fun googleSignIn(idToken: String) =
        runAuth { authRepository.googleSignIn(idToken) }

    fun requestOtp(email: String) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            try {
                val response = authRepository.requestOtp(email)
                _otpRequested.value = true
                _otpDevCode.value = response.devCode
                _otpCooldown.value = 60
                while (_otpCooldown.value > 0) {
                    kotlinx.coroutines.delay(1000)
                    _otpCooldown.value = (_otpCooldown.value - 1).coerceAtLeast(0)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _authError.value = error.userMessage()
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun resetOtp() {
        _otpRequested.value = false
        _otpDevCode.value = null
        _authError.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun refreshMe() {
        viewModelScope.launch {
            runCatching { authRepository.currentUser() }
                .onSuccess { _state.value = AuthState.LoggedIn(it) }
        }
    }

    fun refreshUnread() {
        viewModelScope.launch {
            runCatching { repository.notifications() }
                .onSuccess { response ->
                    _unreadCount.value = response.unreadCount
                    if (!monitorInitialized) {
                        seenNotificationIds = response.notifications.map { it.id }.toSet()
                        monitorInitialized = true
                    }
                }
        }
    }

    private fun startNotificationMonitor(reset: Boolean = false) {
        if (reset) {
            monitorInitialized = false
            seenNotificationIds = emptySet()
        }
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (true) {
                runCatching { repository.notifications() }
                    .onSuccess { response ->
                        _unreadCount.value = response.unreadCount
                        val ids = response.notifications.map { it.id }.toSet()
                        if (!monitorInitialized) {
                            seenNotificationIds = ids
                            monitorInitialized = true
                        } else {
                            val fresh = response.notifications.filter { it.id !in seenNotificationIds && !it.isRead }
                            if (fresh.isNotEmpty()) {
                                fresh.sortedBy { it.createdAt }.forEach { _notificationEvents.tryEmit(it) }
                            }
                            seenNotificationIds = ids
                        }
                    }
                delay(15000)
            }
        }
    }

    private fun stopNotificationMonitor() {
        monitorJob?.cancel()
        monitorJob = null
        monitorInitialized = false
        seenNotificationIds = emptySet()
    }

    fun setUnreadCount(count: Int) {
        _unreadCount.value = count.coerceAtLeast(0)
    }

    fun ensureFcmTokenRegistered() {
        viewModelScope.launch {
            // Prefer the cached token, but fall back to asking Firebase directly
            // so a fresh login always (re)attaches this device token to the user
            // who is currently signed in.
            val token = PartshopFcmTokenManager.getSavedToken(applicationContext)
                ?: fetchCurrentFcmToken()
            if (token.isNullOrBlank()) return@launch
            PartshopFcmTokenManager.saveToken(applicationContext, token)
            try {
                repository.registerFcmToken(token)
            } catch (_: Exception) {
                // Retry on next app start.
            }
        }
    }

    private suspend fun fetchCurrentFcmToken(): String? = withContext(Dispatchers.IO) {
        runCatching {
            com.google.android.gms.tasks.Tasks.await(
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token,
            )
        }.getOrNull()
    }

    fun logout() {
        viewModelScope.launch {
            // Detach this device's token from the current account before ending
            // the session. The token stays cached locally (it belongs to the
            // device) and will be re-attached to whoever logs in next.
            runCatching { repository.deleteFcmToken() }
            authRepository.logout()
            stopNotificationMonitor()
            _unreadCount.value = 0
            _state.value = AuthState.LoggedOut
        }
    }

    private fun runAuth(block: suspend () -> UserDto) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            try {
                val user = block()
                val fullUser = runCatching { authRepository.currentUser() }.getOrDefault(user)
                _otpRequested.value = false
                _otpDevCode.value = null
                _state.value = AuthState.LoggedIn(fullUser)
                startNotificationMonitor(reset = true)
                ensureFcmTokenRegistered()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _authError.value = error.userMessage()
            } finally {
                _authBusy.value = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as PartshopApplication
                AppViewModel(app, app.container.authRepository, app.container.repository)
            }
        }
    }
}
