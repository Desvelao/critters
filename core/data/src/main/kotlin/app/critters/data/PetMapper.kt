package app.critters.data

import app.critters.sim.Gone
import app.critters.sim.PetState
import app.critters.sim.Stage
import app.critters.sim.Species
import java.time.Instant

fun PetState.toEntity() = PetEntity(
    species = species.name, stage = stage.name, hunger = hunger, happiness = happiness, energy = energy,
    hygiene = hygiene, health = health, ageMinutes = ageMinutes, weight = weight, asleep = asleep, sick = sick,
    poop = poop, careMistakes = careMistakes, neglecting = neglecting, gone = gone?.name, coins = coins,
    playCount = playCount, restMinutes = restMinutes, focusMinutes = focusMinutes, waterCount = waterCount,
    steadyNights = steadyNights, balancedDays = balancedDays, todayWater = todayWater, todayFocus = todayFocus,
    todayMood = todayMood, lastUpdatedMillis = lastUpdated.toEpochMilli(),
    lastWaterMillis = lastWater.toEpochMilli(), lastMoodMillis = lastMood.toEpochMilli(),
)

fun PetEntity.toState() = PetState(
    species = Species.valueOf(species), stage = Stage.valueOf(stage), hunger = hunger, happiness = happiness,
    energy = energy, hygiene = hygiene, health = health, ageMinutes = ageMinutes, weight = weight, asleep = asleep,
    sick = sick, poop = poop, careMistakes = careMistakes, neglecting = neglecting, gone = gone?.let(Gone::valueOf),
    coins = coins, playCount = playCount, restMinutes = restMinutes, focusMinutes = focusMinutes,
    waterCount = waterCount, steadyNights = steadyNights, balancedDays = balancedDays, todayWater = todayWater,
    todayFocus = todayFocus, todayMood = todayMood, lastUpdated = Instant.ofEpochMilli(lastUpdatedMillis),
    lastWater = Instant.ofEpochMilli(lastWaterMillis), lastMood = Instant.ofEpochMilli(lastMoodMillis),
)
