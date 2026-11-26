package app.critters.notify

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import app.critters.data.PetRepository
import app.critters.data.RuleSetProvider
import app.critters.data.SettingsRepository
import app.critters.sim.minutesUntilAttention
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Time until the next occurrence of [minuteOfDay] strictly after [now]. */
fun delayUntilMinute(now: ZonedDateTime, minuteOfDay: Int): Duration {
    var target = now.toLocalDate().atStartOfDay(now.zone).plusMinutes(minuteOfDay.toLong())
    if (!target.isAfter(now)) target = target.plusDays(1)
    return Duration.between(now, target)
}

/**
 * Schedules notifications ahead of time from predicted thresholds; nothing runs in the background
 * between them. Called when the app goes to the background.
 */
@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pets: PetRepository,
    private val settings: SettingsRepository,
    private val rules: RuleSetProvider,
    private val clock: Clock,
) {
    private val work get() = WorkManager.getInstance(context)

    suspend fun rescheduleFromState() {
        runCatching { refreshPetWidgets(context) }
        if (!settings.current().notificationsEnabled) {
            cancelAttention()
            return
        }
        val state = pets.refresh()
        val minutes = minutesUntilAttention(state, rules.current())
        if (minutes == null) cancelAttention() else scheduleAttentionIn(Duration.ofMinutes(minutes))
    }

    fun scheduleAttentionIn(delay: Duration) {
        val request = OneTimeWorkRequestBuilder<AttentionWorker>()
            .setInitialDelay(delay.toMinutes().coerceAtLeast(1), TimeUnit.MINUTES)
            .build()
        work.enqueueUniqueWork(ATTENTION, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelAttention() {
        work.cancelUniqueWork(ATTENTION)
    }

    fun scheduleBedtime(minuteOfDay: Int) {
        val delay = delayUntilMinute(ZonedDateTime.now(clock), minuteOfDay)
        val request = OneTimeWorkRequestBuilder<BedtimeWorker>()
            .setInitialDelay(delay.toMinutes().coerceAtLeast(1), TimeUnit.MINUTES)
            .setInputData(Data.Builder().putInt(BedtimeWorker.KEY_MINUTE, minuteOfDay).build())
            .build()
        work.enqueueUniqueWork(BEDTIME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelBedtime() {
        work.cancelUniqueWork(BEDTIME)
    }

    /** Notifies when the next phase of the pomodoro session started at [start] begins; the worker chains the following one. */
    fun schedulePomodoro(start: Instant, plan: PomodoroPlan) {
        val position = pomodoroAt(start, clock.instant(), plan)
        if (position.finished) {
            cancelPomodoro()
            return
        }
        val request = OneTimeWorkRequestBuilder<PomodoroWorker>()
            // One extra second so the worker never wakes just before the boundary.
            .setInitialDelay(position.remaining.seconds + 1, TimeUnit.SECONDS)
            .setInputData(PomodoroWorker.input(start, plan))
            .build()
        work.enqueueUniqueWork(POMODORO, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelPomodoro() {
        work.cancelUniqueWork(POMODORO)
    }

    private companion object {
        const val POMODORO = "pomodoro"
        const val ATTENTION = "attention"
        const val BEDTIME = "bedtime"
    }
}
