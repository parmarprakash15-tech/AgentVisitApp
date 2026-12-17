package com.prakash.agentvisitapp.util

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject

/** Abstracts the clock so "today" and timestamps are deterministic in tests. */
interface TimeProvider {
    fun nowMillis(): Long

    /** Epoch millis of local midnight for the day containing [nowMillis]. */
    fun startOfToday(): Long

    /** Epoch millis of the next local midnight. Calendar-based, so DST days are handled. */
    fun startOfTomorrow(): Long
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun startOfToday(): Long = startOfDay(nowMillis(), TimeZone.getDefault())

    override fun startOfTomorrow(): Long = startOfDay(nowMillis(), TimeZone.getDefault(), plusDays = 1)
}

fun startOfDay(millis: Long, zone: TimeZone, plusDays: Int = 0): Long =
    Calendar.getInstance(zone).apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, plusDays)
    }.timeInMillis

/**
 * Emits the start of today, then again at each midnight, so screens left open overnight move on
 * to the new day without a restart.
 */
fun TimeProvider.startOfDayTicks(): Flow<Long> = flow {
    while (true) {
        emit(startOfToday())
        // +1 ms so we wake just after midnight, not a hair before it.
        delay((startOfTomorrow() - nowMillis()).coerceAtLeast(0) + 1)
    }
}.distinctUntilChanged()
