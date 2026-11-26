package app.critters.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.critters.creatures.Expression
import app.critters.sim.Species
import app.critters.sim.Stage

/** String resource of the species' display name, for code that is not composable (widgets). */
fun Species.nameRes(): Int = when (this) {
    Species.Mochi -> R.string.species_mochi
    Species.Puffi -> R.string.species_puffi
    Species.Bunbun -> R.string.species_bunbun
    Species.Kero -> R.string.species_kero
    Species.Kumo -> R.string.species_kumo
    Species.Pip -> R.string.species_pip
    Species.Drako -> R.string.species_drako
    Species.Nyu -> R.string.species_nyu
}

@Composable
fun Species.displayName(): String = stringResource(nameRes())

@Composable
fun Stage.displayName(): String = stringResource(
    when (this) {
        Stage.Egg -> R.string.stage_egg
        Stage.Baby -> R.string.stage_baby
        Stage.Child -> R.string.stage_child
        Stage.Adult -> R.string.stage_adult
    },
)

@Composable
fun Expression.displayName(): String = stringResource(
    when (this) {
        Expression.Happy -> R.string.expression_happy
        Expression.Sleepy -> R.string.expression_sleepy
        Expression.Sad -> R.string.expression_sad
        Expression.Eating -> R.string.expression_eating
        Expression.Sick -> R.string.expression_sick
    },
)

/** Spoken description of a creature, so the canvas is not a silent image for screen readers. */
@Composable
fun creatureDescription(species: Species, expression: Expression): String =
    stringResource(R.string.creature_description, species.displayName(), expression.displayName())
