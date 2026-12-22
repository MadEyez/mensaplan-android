package org.mensaplan.app

import java.time.LocalDate

internal enum class StudentPermission(val label: String) {
    ORDER("Neu bestellen"), CHANGE("Umbuchen"), CANCEL("Stornieren"),
    PRICES("Essenspreise anzeigen"), BALANCE("Guthaben anzeigen"),
    RATE("Favoriten ändern"), ICON("Symbole ändern"), THEME("Erscheinungsbild ändern")
}

internal val defaultPermissions = setOf(StudentPermission.RATE, StudentPermission.ICON, StudentPermission.THEME)

internal enum class BookingAction(val label: String, val permission: StudentPermission) {
    ORDER("Bestellen", StudentPermission.ORDER),
    CHANGE("Umbuchen", StudentPermission.CHANGE),
    CANCEL("Stornieren", StudentPermission.CANCEL)
}

internal data class PlanAccess(val student: Boolean, val permissions: Set<StudentPermission> = defaultPermissions) {
    fun allows(permission: StudentPermission) = !student || permission in permissions

    fun showPrices(parentPrices: Boolean) = if (student) allows(StudentPermission.PRICES) else parentPrices

    fun allowsPreference(key: String) = when {
        key == "booked" || key == "weekdays" -> true
        key.startsWith("rating:") -> allows(StudentPermission.RATE)
        key.startsWith("icon:") -> allows(StudentPermission.ICON)
        key == "prices" || key == "configured" || key == "first" -> !student
        else -> false
    }

    fun action(week: Week, target: Meal, now: LocalDate = today()) =
        week.action(target, now)?.takeIf { allows(it.permission) }
}

internal fun widgetAccounts(last: String?, student: Boolean, known: Set<String>): Set<String> =
    if (student) setOfNotNull(last) else setOfNotNull(last) + known

// Portal messages and block reasons can include financial details.
internal fun Week.studentView(permissions: Set<StudentPermission> = defaultPermissions) = copy(
    balance = balance.takeIf { StudentPermission.BALANCE in permissions },
    meals = meals.map {
        it.copy(price = it.price.takeIf { StudentPermission.PRICES in permissions },
            open = false, message = "", reason = if (it.delivered) "Bestellung geliefert" else "")
    })

// Keep offers visible even when the status of an attempted order is unclear.
internal fun Week.showMeal(meal: Meal, bookedOnly: Boolean, sample: Boolean) =
    meal.booked || meal.delivered || (!bookedOnly && !meal.placeholder &&
        (if (sample) meal.reason.isBlank() else offer(meal, today()) != null))

internal fun Week.action(target: Meal, now: LocalDate = today()): BookingAction? =
    if (target.date in savedDays || target.date in uncertainDays) null else offer(target, now)

private fun Week.offer(target: Meal, now: LocalDate): BookingAction? {
    val rows = day(target.date)
    if (target !in rows || LocalDate.parse(target.date) < now ||
        !target.open || target.placeholder || rows.count { it.booked } > 1 ||
        // Only ignore unrelated unavailable lines when their quantity confirms no order.
        rows.any { it.delivered || ((!it.open || it.placeholder) && (it.booked || it.quantity != 0)) } ||
        rows.count { it.title == target.title } != 1) return null
    return when {
        target.booked -> BookingAction.CANCEL
        rows.any { it.booked } -> BookingAction.CHANGE
        else -> BookingAction.ORDER
    }
}
