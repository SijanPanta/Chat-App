package com.chatapp.android.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.getDefault())
        .withZone(ZoneId.systemDefault())

fun formatDate(raw: String?): String? = raw?.let { value ->
    runCatching { dateFormatter.format(Instant.parse(value)) }.getOrDefault(value)
}
