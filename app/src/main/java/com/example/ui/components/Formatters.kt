package com.example.ui.components

import com.example.R
import com.example.data.model.OrderStatus
import com.example.data.model.TripStatus
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun formatUzs(amount: Long): String {
    val formatted = amount.toString().reversed().chunked(3).joinToString(" ").reversed()
    return "$formatted so'm"
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Hozirgina"
    val sdf = SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.getDefault())
    return sdf.format(ts.toDate())
}

fun formatShortTime(ts: Timestamp?): String {
    if (ts == null) return "Hozir"
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(ts.toDate())
}

fun drawableForImageKey(imageKey: String): Int = when (imageKey) {
    "img_hero_banner" -> R.drawable.img_hero_banner
    "img_accessories_category" -> R.drawable.img_accessories_category
    "img_delivery_logistics" -> R.drawable.img_delivery_logistics
    else -> R.drawable.img_profiles_category
}

fun orderStatusEmojiLabel(status: OrderStatus): String = when (status) {
    OrderStatus.PENDING -> "Kutilmoqda"
    OrderStatus.CONFIRMED -> "Tasdiqlandi"
    OrderStatus.DISPATCHED -> "Reysda"
    OrderStatus.DELIVERED -> "Yetkazildi"
    OrderStatus.CANCELLED -> "Bekor qilindi"
}

fun tripStatusLabel(status: TripStatus): String = status.labelUz
