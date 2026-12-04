package ir.partshops.nativeapp.ui

import androidx.compose.ui.graphics.Color
import ir.partshops.nativeapp.ui.theme.PartshopBlue
import ir.partshops.nativeapp.ui.theme.PartshopDanger
import ir.partshops.nativeapp.ui.theme.PartshopGreen
import ir.partshops.nativeapp.ui.theme.PartshopMuted
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.theme.PartshopWarning
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val persianLocale = Locale("fa", "IR")
private val dateFormatter =
    DateTimeFormatter.ofPattern("yyyy/MM/dd - HH:mm", persianLocale)
        .withZone(ZoneId.systemDefault())

fun toPersianDigits(value: String): String {
    val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return buildString(value.length) {
        for (char in value) {
            if (char in '0'..'9') append(digits[char - '0']) else append(char)
        }
    }
}

fun formatNumber(value: Int): String =
    toPersianDigits(NumberFormat.getIntegerInstance(Locale.US).format(value))

fun formatToman(value: Int): String = "${formatNumber(value)} تومان"

fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        toPersianDigits(dateFormatter.format(Instant.parse(iso)))
    }.getOrDefault("—")
}

fun remainingSeconds(expiresAt: String?): Long {
    if (expiresAt.isNullOrBlank()) return 0
    return runCatching {
        val end = Instant.parse(expiresAt).toEpochMilli()
        ((end - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
    }.getOrDefault(0)
}

fun formatCountdown(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return toPersianDigits("%02d:%02d".format(minutes, seconds))
}

fun requestStatusLabel(status: String): String = when (status) {
    "OPEN" -> "در انتظار پیشنهاد"
    "ACCEPTED" -> "پیشنهاد پذیرفته شد"
    "SHIPPED" -> "ارسال شده"
    "DELIVERED" -> "تحویل شده"
    "EXPIRED" -> "منقضی شده"
    "CANCELLED" -> "لغو شده"
    else -> status
}

fun requestStatusColor(status: String): Color = when (status) {
    "OPEN" -> PartshopOrange
    "ACCEPTED", "DELIVERED" -> PartshopGreen
    "SHIPPED" -> PartshopBlue
    "EXPIRED" -> PartshopWarning
    "CANCELLED" -> PartshopDanger
    else -> PartshopMutedForeground
}

fun offerStatusLabel(status: String): String = when (status) {
    "PENDING" -> "در انتظار پاسخ"
    "ACCEPTED" -> "پذیرفته شده"
    "REJECTED" -> "رد شده"
    "WITHDRAWN" -> "پس گرفته شده"
    else -> status
}

fun offerStatusColor(status: String): Color = when (status) {
    "PENDING" -> PartshopOrange
    "ACCEPTED" -> PartshopGreen
    "REJECTED" -> PartshopDanger
    "WITHDRAWN" -> PartshopMuted
    else -> PartshopMutedForeground
}

fun sellerStatusLabel(status: String?): String = when (status) {
    "PENDING" -> "در انتظار تایید"
    "APPROVED" -> "تایید شده"
    "REJECTED" -> "رد شده"
    "SUSPENDED" -> "تعلیق شده"
    else -> "بدون پروفایل فروشگاه"
}

fun sellerStatusColor(status: String?): Color = when (status) {
    "APPROVED" -> PartshopGreen
    "PENDING" -> PartshopWarning
    "REJECTED" -> PartshopDanger
    "SUSPENDED" -> PartshopDanger
    else -> PartshopMutedForeground
}

fun roleLabel(role: String): String = when (role) {
    "CUSTOMER" -> "مشتری"
    "SELLER" -> "فروشنده"
    "ADMIN" -> "مدیر"
    else -> role
}
