package app.critters.notify

import app.critters.sim.Gone
import app.critters.sim.PetState
import app.critters.sim.Stage
import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetFaceTest {
    private val child = PetState(stage = Stage.Child)

    @Test fun `face follows state`() {
        assertEquals("🥚", widgetFace(PetState()))
        assertEquals("😊", widgetFace(child))
        assertEquals("😴", widgetFace(child.copy(asleep = true)))
        assertEquals("🤒", widgetFace(child.copy(sick = true, asleep = true)))
        assertEquals("🥺", widgetFace(child.copy(hunger = 10f)))
        assertEquals("👋", widgetFace(child.copy(gone = Gone.RanAway)))
    }
}
