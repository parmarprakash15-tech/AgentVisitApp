package com.prakash.agentvisitapp.util

import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject

/** Abstracts the clock so "today" and timestamps are deterministic in tests. */
interface TimeProvider {
    fun nowMillis(): Long

    /** Epoch millis of local midnight for the day containing [nowMillis]. */
    fun startOfToday(): Long
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun startOfToday(): Long = startOfDay(nowMillis(), TimeZone.getDefault())
}

fun startOfDay(millis: Long, zone: TimeZone): Long =
    Calendar.getInstance(zone).apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
