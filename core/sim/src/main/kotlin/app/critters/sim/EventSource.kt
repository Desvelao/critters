package app.critters.sim

import kotlinx.coroutines.flow.Flow

/** Anything that produces care events: buttons, mini-games, sensors, NFC tags. */
interface EventSource {
    val events: Flow<PetEvent>
}
