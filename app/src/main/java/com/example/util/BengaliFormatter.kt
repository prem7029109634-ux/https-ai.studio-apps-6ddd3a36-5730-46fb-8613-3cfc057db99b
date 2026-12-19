package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun String.toBengaliDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(bengaliDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun Int.toBengaliString(): String = toString().toBengaliDigits()

fun formatTaka(amount: Int): String = "₹${amount.toBengaliString()}"

fun formatBengaliDiscount(percent: Int): String = "${percent.toBengaliString()}% ছাড়"

fun formatBengaliRating(rating: Float): String {
    val clamped = rating.coerceIn(4.0f, 5.0f)
    return String.format(Locale.ENGLISH, "%.1f", clamped).toBengaliDigits()
}

fun formatBengaliTimeAgo(timestampMillis: Long): String {
    val now = System.currentTimeMillis()
    val diffMinutes = ((now - timestampMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMinutes < 1 -> "এইমাত্র"
        diffMinutes < 60 -> "${diffMinutes.toInt().toBengaliString()} মিনিট আগে"
        diffMinutes < 24 * 60 -> "${(diffMinutes / 60).toInt().toBengaliString()} ঘণ্টা আগে"
        diffMinutes < 48 * 60 -> "গতকাল"
        else -> {
            val formatted = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(timestampMillis))
            formatted.toBengaliDigits()
        }
    }
}

fun formatBengaliDateTime(timestampMillis: Long): String {
    val date = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(timestampMillis)).toBengaliDigits()
    val hourMin = SimpleDateFormat("hh:mm", Locale.ENGLISH).format(Date(timestampMillis)).toBengaliDigits()
    val amPm = SimpleDateFormat("a", Locale.ENGLISH).format(Date(timestampMillis))
    val period = if (amPm.equals("AM", ignoreCase = true)) "সকাল" else "বিকাল/রাত"
    return "$date • $period $hourMin"
}
