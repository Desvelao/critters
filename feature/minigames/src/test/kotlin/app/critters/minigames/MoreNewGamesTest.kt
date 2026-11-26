package app.critters.minigames

import app.critters.creatures.Expression
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HopAlongEngineTest {
    @Test fun `never jumping ends the run at the first obstacle`() {
        val e = HopAlongEngine(Random(1))
        repeat(400) { e.tick(16) }
        assertTrue(e.hit)
        assertTrue(e.finished)
        assertEquals(0, e.score)
    }

    @Test fun `jumping in time clears obstacles`() {
        val e = HopAlongEngine(Random(2))
        repeat(600) {
            val next = e.obstacles.firstOrNull { it.x > HopAlongEngine.CRITTER_X }
            if (next != null && next.x - HopAlongEngine.CRITTER_X < 0.22f && e.onGround) e.jump()
            e.tick(16)
        }
        assertFalse(e.hit)
        assertTrue(e.score >= 3)
    }

    @Test fun `cannot jump in mid air`() {
        val e = HopAlongEngine(Random(3))
        e.jump()
        e.tick(50)
        assertFalse(e.onGround)
        val h = e.height
        e.jump()
        e.tick(1)
        assertTrue(e.height <= h + 0.01f)
    }
}

class PeekabooEngineTest {
    @Test fun `friend scores and grumpy costs but never below zero`() {
        val e = PeekabooEngine(Random(1))
        e.spawn(0, grumpy = true)
        e.tap(0)
        assertEquals(0, e.score)
        e.spawn(1, grumpy = false)
        assertEquals(false, e.tap(1)?.grumpy)
        assertEquals(1, e.score)
        e.spawn(2, grumpy = true)
        e.tap(2)
        assertEquals(0, e.score)
    }

    @Test fun `empty hole tap does nothing and poppers expire`() {
        val e = PeekabooEngine(Random(1))
        assertEquals(null, e.tap(4))
        e.spawn(4, grumpy = false, forMs = 200)
        repeat(3) { e.tick(100) }
        assertEquals(null, e.popperAt(4))
    }

    @Test fun `round ends after the duration`() {
        val e = PeekabooEngine(Random(1), durationMs = 1_000)
        repeat(12) { e.tick(100) }
        assertTrue(e.finished)
    }
}

class StackEngineTest {
    private fun alignAndDrop(e: StackEngine) {
        var guard = 0
        while (abs(e.swingX - e.top.left) > 0.004f && guard++ < 5_000) e.tick(10)
        e.drop()
    }

    @Test fun `a perfect drop keeps the width`() {
        val e = StackEngine()
        alignAndDrop(e)
        assertEquals(1, e.score)
        assertTrue(e.lastWasPerfect)
        assertEquals(0.4f, e.top.width)
    }

    @Test fun `a sloppy drop trims the tower`() {
        val e = StackEngine()
        e.drop() // swing starts at 0, tower at 0.3: overlap is 0.1
        assertEquals(1, e.score)
        assertEquals(0.1f, e.top.width, 0.001f)
    }

    @Test fun `no overlap ends the game`() {
        val e = StackEngine(baseLeft = 0.8f, baseWidth = 0.2f)
        e.drop()
        assertTrue(e.finished)
        assertEquals(0, e.score)
    }

    @Test fun `reaching the max level ends the game`() {
        val e = StackEngine(maxLevel = 3)
        repeat(3) { alignAndDrop(e) }
        assertTrue(e.finished)
        assertEquals(3, e.score)
    }
}

class BalloonEngineTest {
    @Test fun `banking adds the pumps and moves on`() {
        val e = BalloonEngine(Random(1))
        e.pump()
        e.pump()
        e.bank()
        assertEquals(2, e.score)
        assertEquals(1, e.balloon)
        assertEquals(0, e.pumps)
        assertEquals(BalloonEngine.Outcome.Banked, e.lastOutcome)
    }

    @Test fun `pumping until it pops loses the unbanked pumps`() {
        val e = BalloonEngine(Random(2))
        var guard = 0
        while (e.balloon == 0 && guard++ < 50) e.pump()
        assertEquals(1, e.balloon)
        assertEquals(0, e.score)
        assertEquals(BalloonEngine.Outcome.Popped, e.lastOutcome)
    }

    @Test fun `banking with no pumps does nothing`() {
        val e = BalloonEngine(Random(3))
        e.bank()
        assertEquals(0, e.balloon)
    }

    @Test fun `game ends after the last balloon`() {
        val e = BalloonEngine(Random(4), balloons = 2)
        repeat(100) { e.pump() }
        assertTrue(e.finished)
    }
}

class NumberNibbleEngineTest {
    @Test fun `every question has three distinct options including the answer`() {
        val e = NumberNibbleEngine(Random(7))
        repeat(e.rounds) {
            val q = e.question
            assertEquals(3, q.options.toSet().size)
            assertTrue(q.answer in q.options)
            assertTrue(q.options.all { it >= 0 })
            e.answer(q.answer)
        }
        assertTrue(e.finished)
        assertEquals(10, e.score)
    }

    @Test fun `wrong answers score nothing`() {
        val e = NumberNibbleEngine(Random(8))
        repeat(e.rounds) { e.answer(-1) }
        assertEquals(0, e.score)
        assertEquals(false, e.lastWasCorrect)
    }
}

class MoodMatchEngineTest {
    @Test fun `options hold the true mood and no duplicates`() {
        val e = MoodMatchEngine(Random(9))
        repeat(e.rounds) {
            val r = e.current
            assertEquals(3, r.options.toSet().size)
            assertTrue(r.mood in r.options)
            e.answer(r.mood)
        }
        assertTrue(e.finished)
        assertEquals(8, e.score)
    }

    @Test fun `a wrong mood scores nothing`() {
        val e = MoodMatchEngine(Random(10))
        val wrong = Expression.entries.first { it != e.current.mood }
        e.answer(wrong)
        assertEquals(0, e.score)
        assertEquals(false, e.lastWasCorrect)
    }
}
