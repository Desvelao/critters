package app.critters.sim

enum class Personality { Playful, Calm, Greedy, Curious }

/** Foods a pet can be given. Ids are stable strings because events and backups store them. */
object Foods {
    val rice = FoodId("rice")
    val berry = FoodId("berry")
    val cake = FoodId("cake")
    val veggie = FoodId("veggie")
    val all = listOf(rice, berry, cake, veggie)
}

/** Which adult branch a starter grows into for each way of caring for it. */
data class Branches(val active: Species, val restful: Species, val perfect: Species)

object SpeciesInfo {
    /** Hatchlings. Drako is rare and only reachable through careful care. */
    val starters = listOf(Species.Mochi, Species.Puffi, Species.Bunbun, Species.Pip)

    private val branches = mapOf(
        Species.Mochi to Branches(Species.Kero, Species.Kumo, Species.Drako),
        Species.Puffi to Branches(Species.Pip, Species.Kumo, Species.Drako),
        Species.Bunbun to Branches(Species.Kero, Species.Nyu, Species.Drako),
        Species.Pip to Branches(Species.Bunbun, Species.Nyu, Species.Drako),
    )

    fun branchesOf(species: Species): Branches? = branches[species]

    fun personality(species: Species): Personality = when (species) {
        Species.Mochi, Species.Bunbun -> Personality.Calm
        Species.Puffi -> Personality.Greedy
        Species.Kero, Species.Pip -> Personality.Playful
        Species.Kumo, Species.Nyu -> Personality.Calm
        Species.Drako -> Personality.Curious
    }

    fun favoriteFood(species: Species): FoodId = when (species) {
        Species.Mochi -> Foods.rice
        Species.Puffi -> Foods.cake
        Species.Bunbun -> Foods.veggie
        Species.Kero -> Foods.berry
        Species.Kumo -> Foods.rice
        Species.Pip -> Foods.berry
        Species.Drako -> Foods.cake
        Species.Nyu -> Foods.veggie
    }

    /** Every pet dislikes the food it does not get on with, which is never a punishment, just less fun. */
    fun dislikedFood(species: Species): FoodId = when (favoriteFood(species)) {
        Foods.cake -> Foods.veggie
        Foods.veggie -> Foods.cake
        Foods.rice -> Foods.berry
        else -> Foods.rice
    }

    fun reactionTo(species: Species, food: FoodId): FoodReaction = when (food) {
        favoriteFood(species) -> FoodReaction.Loved
        dislikedFood(species) -> FoodReaction.Disliked
        else -> FoodReaction.Fine
    }
}

enum class FoodReaction { Loved, Fine, Disliked }

/** A suggested routine. [emoji] is shown next to its (translated) name. */
data class RoutinePreset(val id: RoutineId, val emoji: String, val enabledByDefault: Boolean)

/**
 * Home routines (Life). Ids are stable because tags store them. The first four are the original routines and
 * start enabled; the rest are suggestions the user can turn on. Users can also add their own, whose ids start
 * with [CUSTOM_PREFIX].
 */
object Routines {
    const val CUSTOM_PREFIX = "custom_"

    val breakfast = RoutineId("breakfast")
    val brushTeeth = RoutineId("brush")
    val walk = RoutineId("walk")
    val plants = RoutineId("plants")
    val stretch = RoutineId("stretch")
    val read = RoutineId("read")
    val tidy = RoutineId("tidy")

    val presets = listOf(
        RoutinePreset(breakfast, "🥣", true),
        RoutinePreset(brushTeeth, "🪥", true),
        RoutinePreset(walk, "🚪", true),
        RoutinePreset(plants, "🪴", true),
        RoutinePreset(stretch, "🧘", false),
        RoutinePreset(read, "📖", false),
        RoutinePreset(tidy, "🧹", false),
    )
    val all = presets.map { it.id }

    fun isCustom(id: RoutineId) = id.id.startsWith(CUSTOM_PREFIX)
}
