package com.example.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "À l'instant"
        diffSec < 3600 -> "Il y a ${diffSec / 60} min"
        diffSec < 86_400 -> "Il y a ${diffSec / 3600} h"
        else -> {
            val fmt = SimpleDateFormat("dd MMM", Locale.FRENCH)
            fmt.format(Date(timestampMs))
        }
    }
}

fun formatTimeOnly(timestampMs: Long): String {
    val fmt = SimpleDateFormat("HH:mm", Locale.FRENCH)
    return fmt.format(Date(timestampMs))
}

fun formatAriary(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.FRANCE)
    return "${formatter.format(amount)} Ar"
}
