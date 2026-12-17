package com.prakash.agentvisitapp.testing

import com.prakash.agentvisitapp.data.remote.ServerMode
import com.prakash.agentvisitapp.data.remote.ServerSimulator
import com.prakash.agentvisitapp.data.remote.VisitApi
import com.prakash.agentvisitapp.data.remote.VisitDto
import com.prakash.agentvisitapp.sync.SyncScheduler
import com.prakash.agentvisitapp.util.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException

class FakeSyncScheduler : SyncScheduler {
    var requestCount = 0
        private set

    override fun requestSync() {
        requestCount++
    }
}

class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    override val isOnline = MutableStateFlow(online)
}

class FakeServerSimulator : ServerSimulator {
    override val mode: StateFlow<ServerMode> get() = _mode
    private val _mode = MutableStateFlow(ServerMode.RELIABLE)
    override fun setMode(mode: ServerMode) {
        _mode.value = mode
    }
}

/**
 * An API whose answers the test decides. By default every upload succeeds; add ids to
 * [failingIds] to make those uploads throw, or set [onUpload] for custom behaviour.
 */
class ScriptedVisitApi : VisitApi {
    val failingIds = mutableSetOf<String>()
    val uploaded = mutableListOf<String>()
    var onUpload: (suspend (VisitDto) -> Unit)? = null

    override suspend fun uploadVisit(visit: VisitDto) {
        onUpload?.invoke(visit)
        if (visit.id in failingIds) throw IOException("HTTP 503 for ${visit.id}")
        uploaded += visit.id
    }
}
