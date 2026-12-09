package com.steamcards.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val HOUR_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

/** Écrit un instant (millisecondes depuis 1970) à l'heure du téléphone, ex. "10:20". */
fun formatHour(timeMillis: Long): String {
    return Instant.ofEpochMilli(timeMillis).atZone(ZoneId.systemDefault()).format(HOUR_FORMAT)
}
