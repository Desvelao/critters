package app.critters.minigames

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MemoryEngineTest {
    private fun engine() = MemoryEngine(Random(5))

    private fun pairOf(e: MemoryEngine, i: Int) = e.cards.indices.first { it != i && e.cards[it] == e.cards[i] }

    @Test fun `deck has each symbol twice`() {
        val e = engine()
        assertEquals(12, e.cards.size)
        assertTrue(e.cards.groupBy { it }.values.all { it.size == 2 })
    }

    @Test fun `a perfect game scores ten`() {
        val e = engine()
        for (i in e.cards.indices) {
            if (e.isMatched(i)) continue
            e.flip(i)
            e.flip(pairOf(e, i))
        }
        assertTrue(e.finished)
        assertEquals(6, e.moves)
        assertEquals(10, e.score)
    }

    @Test fun `a mismatch blocks flipping until resolved`() {
        val e = engine()
        val other = e.cards.indices.first { e.cards[it] != e.cards[0] }
        e.flip(0)
        e.flip(other)
        assertTrue(e.mismatch)
        val third = e.cards.indices.first { it != 0 && it != other }
        e.flip(third)
        assertTrue(!e.isUp(third))
        e.resolveMismatch()
        assertTrue(!e.isUp(0) && !e.isUp(other))
        e.flip(third)
        assertTrue(e.isUp(third))
    }

    @Test fun `score never drops below one`() {
        val e = engine()
        repeat(40) {
            val a = e.cards.indices.first { !e.isUp(it) }
            val b = e.cards.indices.first { !e.isUp(it) && it != a && e.cards[it] != e.cards[a] }
            e.flip(a); e.flip(b); e.resolveMismatch()
        }
        assertEquals(1, e.score)
    }
}
