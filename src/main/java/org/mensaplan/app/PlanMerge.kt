package org.mensaplan.app

import java.time.LocalDate

// An empty refresh cannot replace a stored week or renew its timestamp.
internal fun Week.refreshed(saved: Week?): Week =
    if (meals.isEmpty() && saved != null) saved else preserve(saved)

// An omitted order is not a cancellation. Keep the whole day together with
// its original timestamp, including across repeated partial responses.
internal fun Week.preserve(old: Week?, keepMissing: Boolean = false): Week {
    if (old == null) return this
    require(old.start == start)
    val days = meals.groupBy { it.date }
    val retained = old.meals.filter { previous ->
        val rows = days[previous.date].orEmpty()
        val current = rows.find { it.line == previous.line }
        when {
            previous.date in uncertainDays -> true
            previous.date in old.uncertainDays -> current == null ||
                (!current.delivered && current.quantity != (if (current.booked) 1 else 0))
            previous.delivered -> rows.none(Meal::delivered)
            previous.booked -> current == null
            else -> keepMissing && rows.isEmpty()
        }
    }.map { it.date }.toSet()
    if (retained.isEmpty()) return this
    return copy(
        meals = (meals.filterNot { it.date in retained } + old.meals.filter { it.date in retained })
            .sortedBy { it.date },
        savedDays = savedDays + retained.associateWith(old::dayStamp),
        uncertainDays = uncertainDays + old.uncertainDays.intersect(retained)
    )
}

internal fun verifyChange(before: Week, target: Meal, after: Week?): Outcome {
    val date = target.date
    if (after == null || after.meals.isEmpty()) {
        return Outcome(before.copy(uncertainDays = before.uncertainDays + date), ChangeStatus.UNKNOWN)
    }
    val rows = after.day(date)
    val byLine = rows.associateBy { it.line }
    val previous = before.day(date)
    val verified = previous.size == rows.size && byLine.size == rows.size && previous.all { old ->
        val new = byLine[old.line] ?: return@all false
        val selected = !target.booked && old.line == target.line
        if (old.line != target.line && !old.booked) old.copy(price = new.price) == new
        else old.copy(booked = selected, quantity = if (selected) 1 else 0, price = new.price) == new
    }
    if (verified) return Outcome(after.preserve(before), ChangeStatus.VERIFIED)
    val unresolved = after.copy(uncertainDays = setOf(date))
    return Outcome(unresolved.preserve(before), ChangeStatus.UNKNOWN)
}

fun defaultArchiveStart(day: LocalDate) = monday(day).minusWeeks(12)

fun archiveWeeks(first: LocalDate, current: LocalDate): List<LocalDate> =
    generateSequence(current.minusWeeks(1)) { it.minusWeeks(1) }
        .takeWhile { it >= monday(first) }.toList()

fun Week.archive(first: LocalDate) = copy(balance = null, meals = meals.mapNotNull {
    val meal = it.copy(title = it.title.removeSuffix("Monat geschlossen").trim())
    meal.takeIf {
        LocalDate.parse(it.date) >= first && (it.booked || it.delivered || !it.placeholder)
    }
})

suspend fun importArchive(
    first: LocalDate, current: LocalDate, stopped: () -> Boolean,
    completed: (LocalDate) -> Boolean, read: suspend (LocalDate) -> Week,
    progress: (Int, Int) -> Unit, persist: suspend (LocalDate, Week) -> Unit
): Int {
    val starts = archiveWeeks(first, current)
    var added = 0
    for ((index, start) in starts.withIndex()) {
        if (stopped()) break
        if (completed(start)) continue
        progress(index + 1, starts.size)
        val data = read(start).archive(first)
        persist(start, data)
        if (data.meals.isNotEmpty()) added++
    }
    return added
}
