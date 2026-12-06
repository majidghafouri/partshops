package ir.partshops.nativeapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.partshops.nativeapp.MainActivity
import ir.partshops.nativeapp.R

object PartshopNotifier {
    private const val SOUND_NEW_ORDER = "new_order"
    private const val SOUND_EXPIRE = "expire"
    private const val SOUND_UPDATE_ORDER = "update_order"

    private const val CHANNEL_NEW_ORDER = "partshop_new_order"
    private const val CHANNEL_EXPIRE = "partshop_expire"
    private const val CHANNEL_UPDATE_ORDER = "partshop_update_order"

    private const val CHANNEL_NEW_ORDER_NAME = " سفارش جدید"
    private const val CHANNEL_EXPIRE_NAME = "منقضی شدن درخواست"
    private const val CHANNEL_UPDATE_ORDER_NAME = "تغییر وضعیت سفارش"

    private const val CHANNEL_DESC = "اعلان‌های برنامه"

    enum class SoundType {
        NEW_ORDER, EXPIRE, UPDATE_ORDER
    }

    private fun channelFor(soundType: SoundType): String = when (soundType) {
        SoundType.NEW_ORDER -> CHANNEL_NEW_ORDER
        SoundType.EXPIRE -> CHANNEL_EXPIRE
        SoundType.UPDATE_ORDER -> CHANNEL_UPDATE_ORDER
    }

    private fun soundUriFor(context: Context, soundType: SoundType): Uri {
        val resName = when (soundType) {
            SoundType.NEW_ORDER -> "notification"
            SoundType.EXPIRE -> "expire"
            SoundType.UPDATE_ORDER -> "update_order"
        }
        return Uri.parse("android.resource://${context.packageName}/${context.resources.getIdentifier(resName, "raw", context.packageName)}")
    }

    private fun channelNameFor(soundType: SoundType): String = when (soundType) {
        SoundType.NEW_ORDER -> CHANNEL_NEW_ORDER_NAME
        SoundType.EXPIRE -> CHANNEL_EXPIRE_NAME
        SoundType.UPDATE_ORDER -> CHANNEL_UPDATE_ORDER_NAME
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        for (soundType in SoundType.values()) {
            val id = channelFor(soundType)
            // Always delete and recreate so the sound is guaranteed to match the channel.
            manager.deleteNotificationChannel(id)
            manager.createNotificationChannel(
                NotificationChannel(id, channelNameFor(soundType), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    setSound(soundUriFor(context, soundType), attrs)
                },
            )
        }
    }

    fun show(
        context: Context,
        title: String,
        message: String,
        requestId: String? = null,
        notificationId: Int? = null,
        soundType: SoundType = SoundType.NEW_ORDER,
    ) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("requestId", requestId)
            putExtra("soundType", soundType.name)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (requestId ?: title).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val soundUri = soundUriFor(context, soundType)

        val notification = NotificationCompat.Builder(context, channelFor(soundType))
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
