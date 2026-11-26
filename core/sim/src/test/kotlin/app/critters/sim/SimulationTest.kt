package app.critters.sim

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val T0 = Instant.parse("2026-01-01T08:00:00Z")

private fun child(species: Species = Species.Mochi) = PetState(
    species = species, stage = Stage.Child, ageMinutes = 4 * StageSchedule.DAY, lastUpdated = T0,
)

class SimulationTest {
    @Test fun `egg does not decay and hatches after a day`() {
        val egg = PetState(lastUpdated = T0)
        val after = simulate(egg, Duration.ofHours(12), ClassicRules())
        assertEquals(Stage.Egg, after.stage)
        assertEquals(egg.hunger, after.hunger)
        val hatched = simulate(egg, Duration.ofHours(25), ClassicRules())
        assertEquals(Stage.Baby, hatched.stage)
    }

    @Test fun `replay in one go equals stepwise`() {
        val rules = ClassicRules()
        val once = simulate(child(), Duration.ofHours(5), rules)
        var stepped = child()
        repeat(5) { stepped = simulate(stepped, Duration.ofHours(1), rules) }
        assertEquals(once, stepped)
    }

    @Test fun `sub minute remainder is kept for the next resume`() {
        val rules = ClassicRules()
        var s = child()
        var now = T0
        repeat(120) {
            now += Duration.ofSeconds(30)
            s = simulate(s, Duration.between(s.lastUpdated, now), rules)
        }
        val once = simulate(child(), Duration.ofMinutes(60), rules)
        assertEquals(once.hunger, s.hunger)
    }

    @Test fun `classic decays faster than life`() {
        val c = simulate(child(), Duration.ofHours(4), ClassicRules())
        val l = simulate(child(), Duration.ofHours(4), LifeRules())
        assertTrue(c.hunger < l.hunger)
    }

    @Test fun `events apply at their timestamps`() {
        val rules = ClassicRules()
        val feed = PetEvent.Fed(FoodId("rice"), T0 + Duration.ofMinutes(60))
        val withFeed = simulate(child(), Duration.ofHours(2), rules, listOf(feed))
        val without = simulate(child(), Duration.ofHours(2), rules)
        assertTrue(withFeed.hunger > without.hunger)
        // Fed at minute 60 then 60 more minutes of decay.
        assertEquals(80f - 0.2f * 60 + 30f - 0.2f * 60, withFeed.hunger, 0.01f)
    }

    @Test fun `life never dies and never drops below the floor`() {
        val s = simulate(child(), Duration.ofDays(10), LifeRules())
        assertNull(s.gone)
        assertTrue(s.hunger >= 10f && s.happiness >= 10f && s.energy >= 10f)
        assertTrue(!s.sick)
    }

    @Test fun `classic neglect counts mistakes and can end the pet when death is on`() {
        val gentle = simulate(child(), Duration.ofDays(5), ClassicRules(DeathMode.Off))
        assertNull(gentle.gone)
        assertTrue(gentle.careMistakes >= 1)
        assertTrue(gentle.health >= 1f)
        val dies = simulate(child(), Duration.ofDays(5), ClassicRules(DeathMode.Dies))
        assertEquals(Gone.Died, dies.gone)
        val runs = simulate(child(), Duration.ofDays(5), ClassicRules(DeathMode.RunsAway))
        assertEquals(Gone.RanAway, runs.gone)
    }

    @Test fun `cleaning clears poop and heal cures sickness`() {
        val rules = ClassicRules()
        val s = child().copy(poop = 2, sick = true, hygiene = 10f)
        val cleaned = rules.apply(s, PetEvent.Cleaned(T0))
        assertEquals(0, cleaned.poop)
        assertEquals(100f, cleaned.hygiene)
        assertTrue(!rules.apply(s, PetEvent.Healed(T0)).sick)
    }

    @Test fun `sleep restores energy and wakes up when full`() {
        val rules = LifeRules()
        val tired = child().copy(energy = 20f, asleep = true)
        val rested = simulate(tired, Duration.ofHours(8), rules)
        // Wakes once full, then ordinary awake decay applies for the rest of the time.
        assertTrue(rested.energy >= 85f)
        assertTrue(!rested.asleep)
    }

    @Test fun `classic mochi branches by care`() {
        val rules = ClassicRules()
        assertEquals(Species.Drako, rules.evolve(child().copy(careMistakes = 0)))
        assertEquals(Species.Kero, rules.evolve(child().copy(careMistakes = 2, playCount = 30, restMinutes = 60)))
        assertEquals(Species.Kumo, rules.evolve(child().copy(careMistakes = 2, playCount = 1, restMinutes = 600)))
        assertEquals(Species.Kero, rules.evolve(child(Species.Kero)))
    }

    @Test fun `life mochi branches by habits`() {
        val rules = LifeRules()
        assertEquals(Species.Drako, rules.evolve(child().copy(balancedDays = LifeRules.PERFECT_BALANCED_DAYS)))
        assertEquals(Species.Kero, rules.evolve(child().copy(balancedDays = LifeRules.PERFECT_BALANCED_DAYS - 1)))
        assertEquals(Species.Kumo, rules.evolve(child().copy(steadyNights = 5)))
        assertEquals(Species.Kero, rules.evolve(child()))
    }

    @Test fun `growing up evolves the species`() {
        val almost = child().copy(ageMinutes = 7 * StageSchedule.DAY - 1, careMistakes = 0)
        val adult = simulate(almost, Duration.ofMinutes(2), ClassicRules())
        assertEquals(Stage.Adult, adult.stage)
        assertEquals(Species.Drako, adult.species)
    }

    @Test fun `balanced day is counted at the day boundary`() {
        val rules = LifeRules()
        val s = child().copy(
            ageMinutes = 4 * StageSchedule.DAY - 1, todayWater = 5, todayFocus = 30, todayMood = 1,
        )
        val next = simulate(s, Duration.ofMinutes(1), rules)
        assertEquals(1, next.balancedDays)
        assertEquals(0, next.todayWater)
    }

    @Test fun `life events feed counters and bedtime only helps`() {
        val rules = LifeRules()
        var s = child()
        s = rules.apply(s, PetEvent.WaterLogged(T0))
        s = rules.apply(s, PetEvent.FocusCompleted(30, T0))
        s = rules.apply(s, PetEvent.BedtimeKept(0, T0))
        assertEquals(1, s.waterCount)
        assertEquals(30, s.focusMinutes)
        assertEquals(1, s.steadyNights)
        val late = rules.apply(s, PetEvent.BedtimeKept(90, T0))
        assertEquals(1, late.steadyNights)
        assertTrue(late.energy >= s.energy - 0.001f)
    }

    @Test fun `quick water taps earn only one reward until the cooldown passes`() {
        val rules = LifeRules()
        var s = child()
        repeat(4) { s = rules.apply(s, PetEvent.WaterLogged(T0.plusSeconds(it * 10L))) }
        assertEquals(1, s.todayWater)
        assertEquals(1, s.waterCount)
        s = rules.apply(s, PetEvent.WaterLogged(T0.plus(LifeRules.WATER_COOLDOWN)))
        assertEquals(2, s.todayWater)
    }

    @Test fun `a repeated mood check-in inside the cooldown does not cheer the pet again`() {
        val rules = LifeRules()
        val first = rules.apply(child(), PetEvent.MoodLogged(Mood.Good, T0))
        val again = rules.apply(first, PetEvent.MoodLogged(Mood.Good, T0.plusSeconds(60)))
        assertEquals(first, again)
        val later = rules.apply(again, PetEvent.MoodLogged(Mood.Good, T0.plus(LifeRules.MOOD_COOLDOWN)))
        assertEquals(2, later.todayMood)
    }

    @Test fun `a clock set backwards does not lock the water cooldown`() {
        val rules = LifeRules()
        val s = rules.apply(child(), PetEvent.WaterLogged(T0))
        assertEquals(2, rules.apply(s, PetEvent.WaterLogged(T0.minusSeconds(3600))).todayWater)
    }

    @Test fun `mini game pays coins`() {
        val s = ClassicRules().apply(child(), PetEvent.MiniGameWon(7, T0))
        assertEquals(7, s.coins)
    }

    @Test fun `attention prediction finds the first low stat`() {
        val minutes = minutesUntilAttention(child().copy(hunger = 40f, happiness = 100f, energy = 100f, hygiene = 100f), ClassicRules())
        assertNotNull(minutes)
        assertEquals(50L, minutes) // 40 -> below 30 after 51 steps at 0.2/min... first step below is 51
    }

    @Test fun `attention prediction is null while paused`() {
        val hungry = child().copy(hunger = 40f, happiness = 100f, energy = 100f, hygiene = 100f)
        assertNull(minutesUntilAttention(hungry, ClassicRules(paused = true)))
    }

    @Test fun `gone pets stay gone`() {
        val gone = child().copy(gone = Gone.Died)
        val s = simulate(gone, Duration.ofDays(1), ClassicRules())
        assertEquals(Gone.Died, s.gone)
        assertEquals(gone.hunger, s.hunger)
    }
}

class SpeciesTest {
    @Test fun `every starter branches into three different known adults`() {
        SpeciesInfo.starters.forEach { starter ->
            val b = assertNotNull(SpeciesInfo.branchesOf(starter))
            assertEquals(3, setOf(b.active, b.restful, b.perfect).size)
        }
    }

    @Test fun `all eight species are reachable`() {
        val reachable = SpeciesInfo.starters.toMutableSet()
        SpeciesInfo.starters.forEach { s -> SpeciesInfo.branchesOf(s)?.let { reachable += listOf(it.active, it.restful, it.perfect) } }
        assertEquals(Species.entries.toSet(), reachable)
    }

    @Test fun `favorite food is loved and the disliked one is not`() {
        Species.entries.forEach { sp ->
            assertEquals(FoodReaction.Loved, SpeciesInfo.reactionTo(sp, SpeciesInfo.favoriteFood(sp)))
            assertEquals(FoodReaction.Disliked, SpeciesInfo.reactionTo(sp, SpeciesInfo.dislikedFood(sp)))
            assertTrue(SpeciesInfo.favoriteFood(sp) != SpeciesInfo.dislikedFood(sp))
        }
    }

    @Test fun `loved food cheers more than a disliked one in both flavors`() {
        for (rules in listOf<RuleSet>(ClassicRules(), LifeRules())) {
            val base = child().copy(hunger = 40f, happiness = 50f)
            val loved = rules.apply(base, PetEvent.Fed(SpeciesInfo.favoriteFood(base.species), T0))
            val disliked = rules.apply(base, PetEvent.Fed(SpeciesInfo.dislikedFood(base.species), T0))
            assertTrue(loved.happiness > disliked.happiness)
        }
    }

    @Test fun `other starters evolve through their own branches`() {
        val rules = ClassicRules()
        assertEquals(Species.Drako, rules.evolve(child(Species.Puffi).copy(careMistakes = 0)))
        assertEquals(Species.Nyu, rules.evolve(child(Species.Bunbun).copy(careMistakes = 3, playCount = 0, restMinutes = 600)))
        assertEquals(Species.Bunbun, LifeRules().evolve(child(Species.Pip)))
    }
}

class Phase4SimTest {
    @Test fun `hard decays faster than easy but sleep still restores`() {
        val easy = simulate(child(), Duration.ofHours(4), ClassicRules(difficulty = Difficulty.Easy))
        val hard = simulate(child(), Duration.ofHours(4), ClassicRules(difficulty = Difficulty.Hard))
        assertTrue(easy.hunger > hard.hunger)
        val rest = ClassicRules(difficulty = Difficulty.Hard).decayPerMinute(Stage.Child, asleep = true)
        assertEquals(0.35f, rest.energy)
    }

    @Test fun `spending removes coins but never below zero`() {
        val rules = ClassicRules()
        val s = rules.apply(child().copy(coins = 10), PetEvent.Spent(4, T0))
        assertEquals(6, s.coins)
        assertEquals(0, rules.apply(s, PetEvent.Spent(50, T0)).coins)
    }

    @Test fun `routine tags help the life pet`() {
        val rules = LifeRules()
        val base = child().copy(hunger = 40f, hygiene = 40f)
        assertTrue(rules.apply(base, PetEvent.TagTapped(Routines.breakfast, T0)).hunger > 40f)
        assertTrue(rules.apply(base, PetEvent.TagTapped(Routines.brushTeeth, T0)).hygiene > 40f)
        assertEquals(base, rules.apply(base, PetEvent.TagTapped(RoutineId("unknown"), T0)))
    }

    @Test fun `every suggested routine and every custom routine does the pet some good`() {
        val rules = LifeRules()
        val base = child().copy(hunger = 40f, hygiene = 40f, happiness = 40f, energy = 40f, health = 40f)
        Routines.all.forEach { id ->
            assertTrue(rules.apply(base, PetEvent.TagTapped(id, T0)) != base, "no effect for ${id.id}")
        }
        val custom = rules.apply(base, PetEvent.TagTapped(RoutineId("custom_abc"), T0))
        assertTrue(custom.happiness > base.happiness)
    }

    @Test fun `the original four routines start enabled and the rest are suggestions`() {
        assertEquals(
            listOf("breakfast", "brush", "walk", "plants"),
            Routines.presets.filter { it.enabledByDefault }.map { it.id.id },
        )
        assertTrue(Routines.presets.size > 4)
    }
}

class ShopTest {
    private fun item(id: String) = Shop.byId(id)!!

    @Test fun `ids are unique`() = assertEquals(Shop.items.size, Shop.items.map { it.id }.toSet().size)

    @Test fun `only one wallpaper at a time`() {
        val placed = placeItem(placeItem(emptySet(), item("wall_sky")), item("wall_meadow"))
        assertEquals(setOf("wall_meadow"), placed)
    }

    @Test fun `decor is capped and the oldest makes room`() {
        var placed = emptySet<String>()
        listOf("decor_plant", "decor_balloon", "decor_books", "decor_lamp").forEach { placed = placeItem(placed, item(it)) }
        assertEquals(Shop.MAX_DECOR, placed.size)
        assertTrue("decor_lamp" in placed)
        assertTrue("decor_plant" !in placed)
    }
}

class PolishTest {
    @Test fun `seasons follow the calendar`() {
        assertEquals(Season.Winter, seasonOf(java.time.LocalDate.of(2026, 12, 21)))
        assertEquals(Season.Winter, seasonOf(java.time.LocalDate.of(2026, 1, 5)))
        assertEquals(Season.Spring, seasonOf(java.time.LocalDate.of(2026, 3, 1)))
        assertEquals(Season.Summer, seasonOf(java.time.LocalDate.of(2026, 8, 31)))
        assertEquals(Season.Autumn, seasonOf(java.time.LocalDate.of(2026, 11, 19)))
        assertEquals(Season.Summer, seasonOf(java.time.LocalDate.of(2026, 12, 21), southern = true))
        assertEquals(Season.Winter, seasonOf(java.time.LocalDate.of(2026, 7, 1), southern = true))
        assertEquals(Season.Spring, seasonOf(java.time.LocalDate.of(2026, 9, 1), southern = true))
        assertEquals(Season.Autumn, seasonOf(java.time.LocalDate.of(2026, 3, 1), southern = true))
    }

    @Test fun `visit cards round trip for every hatched critter`() {
        for (sp in Species.entries) for (st in listOf(Stage.Baby, Stage.Child, Stage.Adult)) {
            val card = VisitCard(sp, st)
            assertEquals(card, VisitCard.decode(card.encode()))
        }
    }

    @Test fun `visit cards tolerate spacing and case`() {
        val code = VisitCard(Species.Kero, Stage.Adult).encode()
        assertEquals(VisitCard(Species.Kero, Stage.Adult), VisitCard.decode("  " + code.lowercase() + "\n"))
    }

    @Test fun `bad visit cards are rejected`() {
        val good = VisitCard(Species.Kero, Stage.Adult).encode()
        assertNull(VisitCard.decode(""))
        assertNull(VisitCard.decode("hello"))
        assertNull(VisitCard.decode(good.replace("KERO", "NYU")))     // checksum no longer matches
        assertNull(VisitCard.decode(good.dropLast(1) + "X"))
        assertNull(VisitCard.decode(VisitCard(Species.Kero, Stage.Egg).encode())) // eggs cannot visit
        assertNull(VisitCard.decode("CRT2-KERO-ADULT-000"))
    }
}

class LifeRareBranchTest {
    @Test fun `a life pet cared for on balanced days really grows into the rare branch`() {
        val rules = LifeRules()
        // Hatched at day 1; walk it through to adulthood with a balanced routine each day.
        val baby = PetState(stage = Stage.Baby, ageMinutes = StageSchedule.DAY, lastUpdated = T0)
        val events = (0 until 6).flatMap { d ->
            val day = T0 + Duration.ofDays(d.toLong())
            List(4) { PetEvent.WaterLogged(day + Duration.ofMinutes(60L) + LifeRules.WATER_COOLDOWN.multipliedBy(it.toLong())) } +
                PetEvent.FocusCompleted(15, day + Duration.ofMinutes(300)) +
                PetEvent.MoodLogged(Mood.Good, day + Duration.ofMinutes(310))
        }
        val adult = simulate(baby, Duration.ofDays(6), rules, events)
        assertEquals(Stage.Adult, adult.stage)
        assertTrue(adult.balancedDays >= LifeRules.PERFECT_BALANCED_DAYS, "balanced days: ${adult.balancedDays}")
        assertEquals(Species.Drako, adult.species)
    }

    @Test fun `a life pet with no routine still grows up into an ordinary branch`() {
        val baby = PetState(stage = Stage.Baby, ageMinutes = StageSchedule.DAY, lastUpdated = T0)
        val adult = simulate(baby, Duration.ofDays(6), LifeRules())
        assertEquals(Species.Kero, adult.species)
    }
}
