package org.mensaplan.app

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate

internal fun Week.hiddenOrderDates(visible: Set<DayOfWeek>) = meals.asSequence()
    .filter { it.booked || it.delivered }
    .map { LocalDate.parse(it.date) }
    .filter { it.dayOfWeek !in visible }
    .distinct().sorted().toList()

internal fun Week.isStale(now: Long) = now - stamp >= Duration.ofHours(48).toMillis()

// One counter for activation, account access and PIN changes across all accounts.
internal data class PinAttempts(val failures: Int = 0, val until: Long = 0) {
    fun secondsLeft(now: Long) = ((until - now).coerceIn(0L, 300_000L) + 999) / 1000

    fun verify(pin: String, now: Long, read: () -> String?): Pair<PinAttempts, String?> {
        if (secondsLeft(now) > 0) return this to "Bitte die Wartezeit abwarten."
        val stored = read()
        val error = checkPin(pin, "", true, stored)
        if (error == null) return PinAttempts() to null
        if (!validPin(pin) || stored == null) return this to error
        val count = (failures + 1).coerceAtMost(7)
        val seconds = listOf(0, 0, 30, 60, 120, 240, 300)[count - 1]
        return PinAttempts(count, now + seconds * 1000L) to error
    }
}
