package ir.partshops.nativeapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.partshops.nativeapp.MainActivity
import ir.partshops.nativeapp.R

object PartshopNotifier {
    const val CHANNEL_ID = "partshop_order_updates"
    private const val CHANNEL_NAME = "به‌روزرسانی سفارش"
    private const val CHANNEL_DESC = "اعلان تغییر وضعیت درخواست و پیشنهاد"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        val soundUri = android.net.Uri.parse("android.resource://${context.packageName}/${R.raw.notification}")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        if (existing != null) {
            // Recreate if sound was missing/default; channel sound is immutable otherwise.
            if (existing.sound == null) {
                manager.deleteNotificationChannel(CHANNEL_ID)
            } else {
                return
            }
        }
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
            description = CHANNEL_DESC
            enableVibration(true)
            setSound(soundUri, attrs)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, title: String, message: String, requestId: String? = null, notificationId: Int? = null) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("requestId", requestId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (requestId ?: title).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val soundUri = android.net.Uri.parse("android.resource://${context.packageName}/${R.raw.notification}")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setSound(soundUri)
            .setContentIntent(pendingIntent)
            .build()

        val id = notificationId ?: ((System.currentTimeMillis() % Int.MAX_VALUE).toInt())
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
