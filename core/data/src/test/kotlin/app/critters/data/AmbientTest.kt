package app.critters.data

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AmbientTest {
    private val loop = synthAmbient()

    @Test fun `loop has the expected length and stays quiet without clipping`() {
        assertEquals(SAMPLE_RATE * AMBIENT_SECONDS, loop.size)
        val peak = loop.maxOf { abs(it.toInt()) }
        assertTrue(peak in 1000..(Short.MAX_VALUE * 0.3).toInt(), "peak $peak")
    }

    @Test fun `loop is seamless`() {
        // The jump from the last sample back to the first is no bigger than a normal step inside the loop.
        val wrap = abs(loop.first() - loop.last())
        assertTrue(wrap <= loop.maxStep() * 2, "wrap $wrap vs step ${loop.maxStep()}")
    }
}
