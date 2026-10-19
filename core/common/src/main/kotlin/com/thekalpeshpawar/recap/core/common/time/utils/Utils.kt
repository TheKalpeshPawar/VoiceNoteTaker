package com.thekalpeshpawar.recap.core.common.time.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Clock


fun Clock.System.getCurrTimeStamp(): String {
    val currTime = this.now().toEpochMilliseconds()
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH:mm:ss")
        .withZone(ZoneId.systemDefault())
    val timestamp = formatter.format(Instant.ofEpochMilli(currTime))
    return timestamp
}

fun Long.getTimeStamp(): String {
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH:mm:ss")
        .withZone(ZoneId.systemDefault())
    val timestamp = formatter.format(Instant.ofEpochMilli(this))
    return timestamp
}