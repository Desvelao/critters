package app.critters.notify

import java.time.Duration
import java.time.Instant

enum class PomodoroPhase { Focus, Break, LongBreak }

/** Classic pomodoro lengths in minutes: [rounds] focus rounds, a short break after each but the last, then a long one. */
data class PomodoroPlan(
    val focus: Int = 25,
    val shortBreak: Int = 5,
    val longBreak: Int = 15,
    val rounds: Int = 4,
) {
    /** Keeps every value inside its allowed range, so stored or typed values can never break the timer. */
    fun sanitized() = PomodoroPlan(
        focus.coerceIn(FOCUS_RANGE),
        shortBreak.coerceIn(SHORT_RANGE),
        longBreak.coerceIn(LONG_RANGE),
        rounds.coerceIn(ROUNDS_RANGE),
    )

    /** A forgotten session stops here (4 hours, or a bit over one full cycle for very long plans). */
    val maxMinutes: Int get() = maxOf(240, (cycleSeconds / 60).toInt() + 10)

    internal val segments: List<Pair<PomodoroPhase, Long>> = buildList {
        for (i in 1..rounds) {
            add(PomodoroPhase.Focus to focus * 60L)
            add(if (i == rounds) PomodoroPhase.LongBreak to longBreak * 60L else PomodoroPhase.Break to shortBreak * 60L)
        }
    }
    internal val cycleSeconds: Long = segments.sumOf { it.second }

    companion object {
        val FOCUS_RANGE = 5..90
        val SHORT_RANGE = 1..30
        val LONG_RANGE = 5..60
        val ROUNDS_RANGE = 2..8
    }
}

/**
 * Where a session is in the plan.
 * [round] is 1-based within the current cycle, [completedRounds] counts finished focus rounds overall,
 * [remaining] is the time left in the current phase, and [finished] is true once [PomodoroPlan.maxMinutes] has passed.
 */
data class PomodoroPosition(
    val phase: PomodoroPhase,
    val round: Int,
    val completedRounds: Int,
    val remaining: Duration,
    val finished: Boolean,
)

/** Derived purely from elapsed time, so it survives process death and needs no ticking state. */
fun pomodoroAt(start: Instant, now: Instant, plan: PomodoroPlan = PomodoroPlan()): PomodoroPosition {
    val cap = plan.maxMinutes * 60L
    val raw = Duration.between(start, now).seconds.coerceAtLeast(0)
    val elapsed = raw.coerceAtMost(cap)
    val cycles = elapsed / plan.cycleSeconds
    var left = elapsed % plan.cycleSeconds
    var completed = (cycles * plan.rounds).toInt()
    var round = 1
    var phase = plan.segments.first().first
    var remaining = plan.segments.first().second
    for ((index, segment) in plan.segments.withIndex()) {
        phase = segment.first
        round = index / 2 + 1
        remaining = segment.second - left
        if (left < segment.second) break
        left -= segment.second
        if (segment.first == PomodoroPhase.Focus) completed++
    }
    return PomodoroPosition(phase, round, completed, Duration.ofSeconds(remaining), raw >= cap)
}
