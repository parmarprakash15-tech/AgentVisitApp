package com.prakash.agentvisitapp.data.remote

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** How the fake server behaves. Switchable at runtime from the list screen for demos. */
enum class ServerMode(val failureRate: Double) {
    RELIABLE(0.0),
    FLAKY(0.4),
    DOWN(1.0),
}

/** Lets the UI change how the fake server behaves. Not part of [VisitApi]. */
interface ServerSimulator {
    val mode: StateFlow<ServerMode>
    fun setMode(mode: ServerMode)
}

/**
 * In-memory stand-in for the backend. It adds realistic latency, fails a share of requests
 * according to [ServerMode], and stores visits by id, so retries never create duplicates.
 */
@Singleton
class FakeVisitApi(
    private val random: Random,
    private val latencyMillis: LongRange,
    initialMode: ServerMode,
) : VisitApi, ServerSimulator {

    @Inject
    constructor() : this(Random.Default, 400L..1_200L, ServerMode.FLAKY)

    private val _mode = MutableStateFlow(initialMode)
    override val mode: StateFlow<ServerMode> = _mode.asStateFlow()

    private val stored = ConcurrentHashMap<String, VisitDto>()

    /** Visits the "server" has accepted. Exposed for tests. */
    val storedVisits: Map<String, VisitDto> get() = stored.toMap()

    /** Number of upload requests received, including failed and duplicate ones. */
    val requestCount: Int get() = requests.get()
    private val requests = AtomicInteger(0)

    override fun setMode(mode: ServerMode) {
        _mode.value = mode
    }

    override suspend fun uploadVisit(visit: VisitDto) {
        requests.incrementAndGet()
        if (latencyMillis.last > 0) {
            delay(random.nextLong(latencyMillis.first, latencyMillis.last + 1))
        }
        if (random.nextDouble() < _mode.value.failureRate) {
            throw IOException("Server unavailable (simulated)")
        }
        // putIfAbsent makes the upload idempotent: a retry after a lost response is a no-op.
        stored.putIfAbsent(visit.id, visit)
    }
}
