package org.mensaplan.app

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PlanWidgetTest {
    private val date = LocalDate.of(2026, 12, 21)
    private val meal = Meal(date.toString(), "1", "Lasagne «V»", false, price = "4,20 €",
        message = "Private Meldung", open = true)
    private val booked = meal.copy(line = "2", title = "Reis", booked = true)
    private val week = Week(date.toString(), listOf(meal, booked), "15 €", 100)

    @Test fun noCrossAccountSelectionInStudentMode() {
        val known = setOf("a", "b")
        assertEquals(known, widgetAccounts("a", false, known))
        assertEquals(setOf("a"), widgetAccounts("a", true, known))
        assertEquals(setOf("b"), widgetAccounts("b", true, known))
        assertTrue(widgetAccounts(null, true, known).isEmpty())
    }

    @Test fun bookedMealWinsAndIconsBelongToTheSelectedAccount() {
        val first = widgetDay(week, date, 200) { if (it == booked.key) "🍚" else "" }
        val second = widgetDay(week, date, 200) { "🥣" }
        assertEquals("🍚", first.icon)
        assertEquals("🥣", second.icon)
        assertEquals("Reis", first.title)
        assertTrue(first.booked)
        assertFalse(first.toString().contains("€"))
        assertFalse(first.toString().contains("Private"))
        assertFalse(first.stale)
    }

    @Test fun distinguishMissingEmptyOldAndUnbooked() {
        val missing = widgetDay(null, date, 200) { "" }
        val empty = widgetDay(week, date.plusDays(1), 200) { "" }
        assertNotEquals(missing.title, empty.title)
        val day = widgetDay(week.copy(meals = listOf(meal)), date, 200_000_000L) { "" }
        assertTrue(day.stale)
        assertFalse(day.booked)
        assertEquals("Lasagne", day.title)
        assertEquals("Nicht gebucht", day.status)
        assertFalse(day.toString().contains("€"))
    }

    @Test fun multipleOrdersAndDeliveredMealsKeepTheirStatus() {
        val delivered = meal.copy(reason = "Bestellung geliefert", open = false)
        val day = widgetDay(week.copy(meals = listOf(delivered, booked)), date, 200) { "" }
        assertTrue(day.booked)
        assertEquals("✓ Geliefert +1", day.status)
    }
}
