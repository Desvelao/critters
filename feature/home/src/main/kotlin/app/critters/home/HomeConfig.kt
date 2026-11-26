package app.critters.home

import androidx.annotation.StringRes
import app.critters.sim.PetEvent
import app.critters.sim.PetState
import java.time.Instant

/** A button on the home screen: either sends a care event or opens another screen. */
sealed interface HomeAction {
    val id: String
    val label: Int
    val emoji: String

    data class Dispatch(
        override val id: String,
        @StringRes override val label: Int,
        override val emoji: String,
        val event: (Instant) -> PetEvent,
    ) : HomeAction

    data class Navigate(
        override val id: String,
        @StringRes override val label: Int,
        override val emoji: String,
        val route: String,
    ) : HomeAction
}

data class HomeTab(val route: String, @StringRes val label: Int, val emoji: String)

/** A small "today" summary card (Life). */
data class TodayCard(@StringRes val label: Int, val emoji: String, val value: (PetState) -> String)

/**
 * Everything the shared home screen needs to know about a flavor. Shared screens depend only on
 * this, never on which flavor is running.
 */
data class HomeConfig(
    val actions: List<HomeAction>,
    val tabs: List<HomeTab>,
    val todayCards: List<TodayCard> = emptyList(),
    /** Classic shows the mess left by the pet; Life has none. */
    val showPoop: Boolean = false,
)
