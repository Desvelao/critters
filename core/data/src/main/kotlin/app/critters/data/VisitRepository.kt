package app.critters.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.critters.sim.Stage
import app.critters.sim.VisitCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

sealed interface InviteResult {
    data class Invited(val card: VisitCard, val newInDex: Boolean) : InviteResult
    data object Invalid : InviteResult
}

/**
 * Pet visits: a friend shares a short code, you paste it, and their critter stays in your room for
 * a day. The visitor is also added to your Dex. Nothing is sent anywhere; it is only text.
 */
@Singleton
class VisitRepository @Inject constructor(
    private val store: DataStore<Preferences>,
    private val pets: PetDao,
    private val dex: DexDao,
    private val clock: Clock,
) {
    val visitor: Flow<VisitCard?> = store.data.map { p -> p[CARD]?.let(VisitCard::decode) }

    /** The code to share for the current critter, or null while it is an egg or gone. */
    suspend fun myCode(): String? {
        val pet = pets.get()?.toState() ?: return null
        if (pet.stage == Stage.Egg || pet.gone != null) return null
        return VisitCard(pet.species, pet.stage).encode()
    }

    suspend fun invite(code: String): InviteResult {
        val card = VisitCard.decode(code) ?: return InviteResult.Invalid
        val known = dex.getAll().any { it.species == card.species.name }
        dex.insert(DexEntryEntity(card.species.name, clock.millis()))
        store.edit {
            it[CARD] = card.encode()
            it[SINCE] = clock.millis()
        }
        return InviteResult.Invited(card, newInDex = !known)
    }

    /** Sends a visitor home after a day. Called whenever the home screen refreshes. */
    suspend fun expire() {
        val since = store.data.first()[SINCE] ?: return
        if (Duration.ofMillis(clock.millis() - since) >= STAY || clock.millis() < since) {
            store.edit { it.remove(CARD); it.remove(SINCE) }
        }
    }

    companion object {
        val STAY: Duration = Duration.ofHours(24)
        private val CARD = stringPreferencesKey("visitor_card")
        private val SINCE = longPreferencesKey("visitor_since")
    }
}
