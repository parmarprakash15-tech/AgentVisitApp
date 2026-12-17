package com.prakash.agentvisitapp.util

import com.prakash.agentvisitapp.testing.FakeTimeProvider
import com.prakash.agentvisitapp.testing.HOUR
import com.prakash.agentvisitapp.testing.TEST_NOW
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class StartOfDayTicksTest {

    private val todayStart = TEST_NOW - 10 * HOUR // TEST_NOW is 10:00 UTC
    private val day = 24 * HOUR

    @Test
    fun emitsTodayThenEachMidnight() = runTest {
        // The fake clock follows the test scheduler's virtual time.
        val time = FakeTimeProvider { TEST_NOW + testScheduler.currentTime }
        val ticks = mutableListOf<Long>()
        backgroundScope.launch { time.startOfDayTicks().collect { ticks += it } }

        runCurrent()
        assertEquals(listOf(todayStart), ticks)

        advanceTimeBy(13 * HOUR) // 23:00, still the same day
        assertEquals(listOf(todayStart), ticks)

        advanceTimeBy(1 * HOUR + 1) // just past midnight
        runCurrent()
        assertEquals(listOf(todayStart, todayStart + day), ticks)

        advanceTimeBy(day)
        runCurrent()
        assertEquals(listOf(todayStart, todayStart + day, todayStart + 2 * day), ticks)
    }

    @Test
    fun startOfDay_handlesDstChange() {
        // 2026-03-29 is the EU clock change: that day is 23 hours long in Europe/London.
        val london = TimeZone.getTimeZone("Europe/London")
        val dayStart = startOfDay(1_774_771_200_000L, london) // 2026-03-29T08:00Z
        val nextDayStart = startOfDay(1_774_771_200_000L, london, plusDays = 1)

        assertEquals(23 * HOUR, nextDayStart - dayStart)
    }
}
