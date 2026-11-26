package app.critters.minigames

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimonEngineTest {
    @Test fun `repeating the sequence adds a step`() {
        val e = SimonEngine(Random(1))
        assertEquals(1, e.sequence.size)
        assertTrue(e.tap(e.sequence[0]))
        assertEquals(1, e.score)
        assertEquals(2, e.sequence.size)
        assertFalse(e.finished)
    }

    @Test fun `a wrong tap ends the game and keeps the score`() {
        val e = SimonEngine(Random(2))
        e.tap(e.sequence[0])
        val wrong = (e.sequence[0] + 1) % e.pads
        assertFalse(e.tap(wrong))
        assertTrue(e.finished)
        assertEquals(1, e.score)
        assertFalse(e.tap(e.sequence[0]))
    }

    @Test fun `a first-step mistake pays nothing`() {
        val e = SimonEngine(Random(3))
        e.tap((e.sequence[0] + 1) % e.pads)
        assertEquals(0, e.score)
    }

    @Test fun `finishing every level ends the game`() {
        val e = SimonEngine(Random(4), maxLevel = 3)
        while (!e.finished) {
            for (pad in e.sequence.toList()) e.tap(pad)
        }
        assertEquals(3, e.score)
    }
}

class BubblePopEngineTest {
    @Test fun `popping a plain bubble scores and removes it`() {
        val e = BubblePopEngine(Random(1))
        e.spawn(0.5f, spiky = false)
        val b = e.bubbles.single()
        e.tick(100)
        val moved = e.bubbles.single()
        assertTrue(moved.y < b.y)
        assertEquals(moved, e.tap(moved.x, moved.y))
        assertEquals(1, e.score)
        assertTrue(e.bubbles.isEmpty())
    }

    @Test fun `a spiky bubble costs a point but never goes below zero`() {
        val e = BubblePopEngine(Random(1))
        e.spawn(0.5f, spiky = true)
        val b = e.bubbles.single()
        e.tap(b.x, b.y)
        assertEquals(0, e.score)
    }

    @Test fun `a miss changes nothing`() {
        val e = BubblePopEngine(Random(1))
        e.spawn(0.2f, spiky = false)
        assertEquals(null, e.tap(0.9f, 0.1f))
        assertEquals(0, e.score)
        assertEquals(1, e.bubbles.size)
    }

    @Test fun `round ends after the duration`() {
        val e = BubblePopEngine(Random(1), durationMs = 1_000)
        repeat(20) { e.tick(100) }
        assertTrue(e.finished)
        assertEquals(0, e.secondsLeft)
    }
}

class FeedSortEngineTest {
    @Test fun `right bowl scores and shrinks the timer`() {
        val e = FeedSortEngine(Random(1))
        val start = e.limitMs
        e.sort(e.current.taste)
        assertEquals(1, e.score)
        assertTrue(e.limitMs < start)
        assertEquals(true, e.lastWasCorrect)
    }

    @Test fun `three mistakes end the game`() {
        val e = FeedSortEngine(Random(2))
        repeat(3) { e.sort(Taste.entries.first { it != e.current.taste }) }
        assertTrue(e.finished)
        assertEquals(0, e.score)
        assertEquals(0, e.livesLeft)
    }

    @Test fun `running out of time is a mistake`() {
        val e = FeedSortEngine(Random(3))
        repeat(40) { e.tick(100) }
        assertEquals(1, e.mistakes)
        assertEquals(false, e.lastWasCorrect)
    }

    @Test fun `timer never drops below the minimum`() {
        val e = FeedSortEngine(Random(4), totalItems = 50)
        repeat(30) { e.sort(e.current.taste) }
        assertEquals(FeedSortEngine.MIN_LIMIT_MS, e.limitMs)
    }

    @Test fun `serving every snack ends the game`() {
        val e = FeedSortEngine(Random(5), totalItems = 4)
        repeat(4) { e.sort(e.current.taste) }
        assertTrue(e.finished)
        assertEquals(4, e.score)
    }
}
