package app.critters.signals

/** Largest number of steps counted in one go, so a sensor glitch cannot flood the pet. */
const val MAX_STEPS_PER_READ = 50_000

/**
 * Steps walked since [base], where both are readings of the sensor's since-boot counter.
 * The counter resets to zero on reboot, so a lower reading means "start over from zero".
 * Returns 0 when there is no earlier reading.
 */
fun stepsDelta(base: Long?, reading: Long): Int {
    if (base == null || base < 0) return 0
    val raw = if (reading >= base) reading - base else reading
    return raw.coerceIn(0, MAX_STEPS_PER_READ.toLong()).toInt()
}
