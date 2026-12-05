package ir.partshops.nativeapp.notifications

import android.content.Context
import android.app.NotificationManager
import android.os.Build
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ir.partshops.nativeapp.PartshopApplication
import ir.partshops.nativeapp.data.remote.FcmTokenRequest

class PartshopFcmMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val notification = remoteMessage.notification
        val data = remoteMessage.data
        if (notification == null && data.isEmpty()) return

        val title = notification?.title ?: data["title"] ?: "اعلان"
        val body = notification?.body ?: data["body"] ?: ""
        val requestId = data["requestId"]?.takeIf { it.isNotEmpty() }
        val soundType = soundTypeFor(data["type"])

        PartshopNotifier.show(
            context = this,
            title = title,
            message = body,
            requestId = requestId,
            soundType = soundType,
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        PartshopFcmTokenManager.saveToken(this, token)
        registerTokenWithBackend(token)
    }

    private fun registerTokenWithBackend(token: String) {
        scope.launch {
            try {
                val app = applicationContext as? PartshopApplication
                    ?: return@launch
                app.container.api.registerFcmToken(FcmTokenRequest(token))
            } catch (_: Exception) {
                // Will be retried on next login via AppViewModel.ensureFcmTokenRegistered
            }
        }
    }

    private fun soundTypeFor(type: String?): PartshopNotifier.SoundType {
        return when (type) {
            "REQUEST_EXPIRED" -> PartshopNotifier.SoundType.EXPIRE
            "OFFER_ACCEPTED", "OFFER_REJECTED", "REQUEST_SHIPPED", "REQUEST_DELIVERED", "REQUEST_CLOSED" ->
                PartshopNotifier.SoundType.UPDATE_ORDER
            else -> PartshopNotifier.SoundType.NEW_ORDER
        }
    }

    companion object {
        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            PartshopNotifier.ensureChannels(context)
        }
    }
}
