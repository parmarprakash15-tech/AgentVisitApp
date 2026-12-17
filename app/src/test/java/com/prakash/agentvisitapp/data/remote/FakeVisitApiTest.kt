package com.prakash.agentvisitapp.data.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.random.Random

class FakeVisitApiTest {

    private val dto = VisitDto("id-1", "Sharma Stores", "ORDER_PLACED", "", 0L)

    private fun api(mode: ServerMode) = FakeVisitApi(Random(42), 0L..0L, mode)

    @Test
    fun reliableServer_storesVisit() = runTest {
        val api = api(ServerMode.RELIABLE)
        api.uploadVisit(dto)
        assertEquals(dto, api.storedVisits["id-1"])
    }

    @Test
    fun duplicateUpload_isStoredOnce() = runTest {
        val api = api(ServerMode.RELIABLE)

        api.uploadVisit(dto)
        api.uploadVisit(dto.copy(note = "retry after lost response"))

        assertEquals(2, api.requestCount)
        assertEquals(1, api.storedVisits.size)
        assertEquals("", api.storedVisits.getValue("id-1").note)
    }

    @Test
    fun downServer_alwaysThrows_andStoresNothing() = runTest {
        val api = api(ServerMode.DOWN)
        repeat(5) {
            val error = runCatching { api.uploadVisit(dto) }.exceptionOrNull()
            assertTrue("expected IOException, got $error", error is IOException)
        }
        assertTrue(api.storedVisits.isEmpty())
    }

    @Test
    fun flakyServer_failsSomeRequestsButNotAll() = runTest {
        val api = api(ServerMode.FLAKY)
        var failures = 0
        repeat(200) { i ->
            try {
                api.uploadVisit(dto.copy(id = "id-$i"))
            } catch (e: IOException) {
                failures++
            }
        }
        // 40% failure rate with a fixed seed: comfortably between the extremes.
        assertTrue("failures=$failures", failures in 40..120)
    }

    @Test
    fun modeCanBeChangedAtRuntime() = runTest {
        val api = api(ServerMode.DOWN)
        api.setMode(ServerMode.RELIABLE)
        api.uploadVisit(dto)
        assertEquals(1, api.storedVisits.size)
    }
}
