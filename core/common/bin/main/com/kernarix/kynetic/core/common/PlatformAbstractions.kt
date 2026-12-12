package com.kernarix.kynetic.core.common

import kotlinx.coroutines.CoroutineDispatcher
import java.time.Instant
import java.time.ZoneId

interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

interface TimeProvider {
    fun nowEpochMillis(): Long
    fun zoneId(): String
    fun localDateIso(epochMillis: Long, zoneId: String = zoneId()): String
}

object SystemTimeProvider : TimeProvider {
    override fun nowEpochMillis(): Long = System.currentTimeMillis()

    override fun zoneId(): String = ZoneId.systemDefault().id

    override fun localDateIso(epochMillis: Long, zoneId: String): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.of(zoneId))
            .toLocalDate()
            .toString()
}
