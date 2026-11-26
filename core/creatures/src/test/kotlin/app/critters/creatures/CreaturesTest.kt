package app.critters.creatures

import app.critters.sim.PetState
import app.critters.sim.Species
import kotlin.test.Test
import kotlin.test.assertEquals

class CreaturesTest {
    @Test fun `every species has a spec`() {
        Species.entries.forEach { assertEquals(it, Creatures.of(it).species) }
    }

    @Test fun `expression follows state`() {
        assertEquals(Expression.Happy, expressionFor(PetState()))
        assertEquals(Expression.Sleepy, expressionFor(PetState(asleep = true)))
        assertEquals(Expression.Sad, expressionFor(PetState(hunger = 10f)))
        assertEquals(Expression.Sick, expressionFor(PetState(sick = true, asleep = true)))
        assertEquals(Expression.Eating, expressionFor(PetState(), eating = true))
    }
}
