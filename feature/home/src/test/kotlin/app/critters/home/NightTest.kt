package app.critters.home

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NightTest {
    @Test fun `night hours`() {
        assertTrue(isNightHour(23))
        assertTrue(isNightHour(3))
        assertFalse(isNightHour(6))
        assertFalse(isNightHour(14))
    }
}
