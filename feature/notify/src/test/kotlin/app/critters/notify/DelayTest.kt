package app.critters.notify

import java.time.Duration
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DelayTest {
    private val now = ZonedDateTime.of(2026, 1, 1, 21, 0, 0, 0, ZoneOffset.UTC)

    @Test fun `later today`() = assertEquals(Duration.ofMinutes(90), delayUntilMinute(now, 22 * 60 + 30))

    @Test fun `already passed means tomorrow`() = assertEquals(Duration.ofHours(23), delayUntilMinute(now, 20 * 60))

    @Test fun `exactly now means tomorrow`() = assertEquals(Duration.ofHours(24), delayUntilMinute(now, 21 * 60))
}
