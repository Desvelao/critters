package app.critters.data

import app.critters.sim.EventSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

/** Feeds every flavor-provided [EventSource] into the pet. Started once from the Application. */
@Singleton
class EventPump @Inject constructor(
    private val sources: Set<@JvmSuppressWildcards EventSource>,
    private val repository: PetRepository,
    private val scope: CoroutineScope,
) {
    private var started = false

    fun start() {
        if (started) return
        started = true
        sources.map { it.events }.merge().onEach { repository.dispatch(it) }.launchIn(scope)
    }
}
