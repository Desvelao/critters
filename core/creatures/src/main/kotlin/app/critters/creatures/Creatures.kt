package app.critters.creatures

import app.critters.sim.PetState
import app.critters.sim.Species

enum class Expression { Happy, Sleepy, Sad, Eating, Sick }

enum class EarStyle { None, Round, Pointy, Long, Cloud, Horns, Frog }

/** Pure description of a creature; the renderer in :core.ui draws it. Colors are 0xAARRGGBB. */
data class CreatureSpec(
    val species: Species,
    val body: Long,
    val belly: Long,
    val blush: Long = 0xFFFF9EB5,
    val ears: EarStyle,
    val earColor: Long = body,
    val tail: Boolean = false,
    val wide: Float = 1f,
)

object Creatures {
    private val all: Map<Species, CreatureSpec> = listOf(
        CreatureSpec(Species.Mochi, 0xFFFFF1F4, 0xFFFFFFFF, ears = EarStyle.Round),
        CreatureSpec(Species.Puffi, 0xFFFFD9A0, 0xFFFFF0D6, ears = EarStyle.Cloud, wide = 1.15f),
        CreatureSpec(Species.Bunbun, 0xFFE9D8FF, 0xFFF8F0FF, ears = EarStyle.Long),
        CreatureSpec(Species.Kero, 0xFFA8E6A1, 0xFFE6F9E3, ears = EarStyle.Frog, wide = 1.1f),
        CreatureSpec(Species.Kumo, 0xFFBFE3FF, 0xFFEAF6FF, ears = EarStyle.Cloud, wide = 1.2f),
        CreatureSpec(Species.Pip, 0xFFFFE27A, 0xFFFFF6CC, ears = EarStyle.Pointy, tail = true),
        CreatureSpec(Species.Drako, 0xFFFF9AA8, 0xFFFFE0E4, ears = EarStyle.Horns, earColor = 0xFFFFD166, tail = true),
        CreatureSpec(Species.Nyu, 0xFFC9F0E1, 0xFFEFFBF6, ears = EarStyle.Pointy, tail = true),
    ).associateBy { it.species }

    fun of(species: Species): CreatureSpec = all.getValue(species)

    val species: List<Species> get() = Species.entries
}

/** Picks the face for the current state. [eating] is a short UI-only override. */
fun expressionFor(state: PetState, eating: Boolean = false): Expression = when {
    state.sick -> Expression.Sick
    eating -> Expression.Eating
    state.asleep -> Expression.Sleepy
    state.lowestStat < 30f -> Expression.Sad
    else -> Expression.Happy
}
