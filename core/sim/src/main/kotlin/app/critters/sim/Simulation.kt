package app.critters.sim

import java.time.Duration
import java.time.Instant

/** Longest absence replayed; anything beyond is ignored so a long break costs nothing. */
const val MAX_REPLAY_MINUTES = 14L * 24 * 60

internal fun Float.clamp100(floor: Float = 0f) = coerceIn(floor, 100f)

fun PetState.adjust(
    rules: RuleSet,
    hunger: Float = 0f,
    happiness: Float = 0f,
    energy: Float = 0f,
    hygiene: Float = 0f,
    health: Float = 0f,
): PetState {
    val floor = rules.statFloor
    return copy(
        hunger = (this.hunger + hunger).clamp100(floor),
        happiness = (this.happiness + happiness).clamp100(floor),
        energy = (this.energy + energy).clamp100(floor),
        hygiene = (this.hygiene + hygiene).clamp100(floor),
        health = (this.health + health).clamp100(),
    )
}

/**
 * Replays [elapsed] time in one-minute steps on top of [state], applying [pendingEvents] at their
 * timestamps. Pure and deterministic: all time comes from the arguments.
 */
fun simulate(
    state: PetState,
    elapsed: Duration,
    rules: RuleSet,
    pendingEvents: List<PetEvent> = emptyList(),
    schedule: StageSchedule = StageSchedule(),
): PetState {
    if (state.gone != null || elapsed.isNegative) return state.copy(lastUpdated = state.lastUpdated + elapsed.coerceAtLeast(Duration.ZERO))
    val start = state.lastUpdated
    val end = start + elapsed
    val events = pendingEvents.filter { it.at <= end }.sortedBy { it.at }
    var next = 0
    var s = state

    fun drain(upTo: Instant) {
        while (next < events.size && events[next].at <= upTo) {
            s = rules.apply(s, events[next])
            next++
        }
    }

    val whole = elapsed.toMinutes()
    val minutes = whole.coerceAtMost(MAX_REPLAY_MINUTES)
    // If the gap is capped, jump the clock so events and "now" still line up.
    var cursor = if (whole > minutes) end - Duration.ofMinutes(minutes) else start
    drain(cursor)
    repeat(minutes.toInt()) {
        cursor += Duration.ofMinutes(1)
        s = step(s, rules, schedule)
        drain(cursor)
        if (s.gone != null) return s.copy(lastUpdated = cursor)
    }
    drain(end)
    // Keep the sub-minute remainder for the next resume so frequent opens never lose decay.
    return s.copy(lastUpdated = if (whole > minutes) end else cursor)
}

private fun step(input: PetState, rules: RuleSet, schedule: StageSchedule): PetState {
    var s = input.copy(ageMinutes = input.ageMinutes + 1)
    // Stage progression.
    val stage = schedule.stageFor(s.ageMinutes)
    if (stage != s.stage) {
        s = s.copy(stage = stage)
        if (stage == Stage.Adult) rules.evolve(s)?.let { s = s.copy(species = it) }
    }
    if (s.stage == Stage.Egg) return s
    val d = rules.decayPerMinute(s.stage, s.asleep)
    s = s.adjust(rules, d.hunger, d.happiness, d.energy, d.hygiene)
    if (s.asleep) {
        s = s.copy(restMinutes = s.restMinutes + 1)
        if (s.energy >= 100f) s = s.copy(asleep = false)
    }
    // Pet day boundary: close the "today" counters.
    if (s.ageMinutes % StageSchedule.DAY == 0L) s = closeDay(s)
    return rules.onMinute(s)
}

private fun closeDay(s: PetState): PetState {
    val balanced = s.todayWater >= 4 && s.todayFocus >= 10 && s.todayMood >= 1
    return s.copy(
        balancedDays = s.balancedDays + if (balanced) 1 else 0,
        todayWater = 0,
        todayFocus = 0,
        todayMood = 0,
    )
}

/**
 * Minutes until the pet first needs attention (a stat below [threshold]) if nothing happens,
 * or null when that doesn't occur within [horizon]. Used to schedule notifications ahead of time.
 */
fun minutesUntilAttention(
    state: PetState,
    rules: RuleSet,
    threshold: Float = 30f,
    horizon: Duration = Duration.ofHours(24),
    schedule: StageSchedule = StageSchedule(),
): Long? {
    if (rules.paused || state.gone != null || state.stage == Stage.Egg) return null
    if (state.asleep) return null
    var s = state
    for (m in 1..horizon.toMinutes()) {
        s = step(s, rules, schedule)
        if (s.asleep) return null
        if (s.lowestStat < threshold) return m
    }
    return null
}
