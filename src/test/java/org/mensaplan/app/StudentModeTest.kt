package org.mensaplan.app

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class StudentModeTest {
    @Test fun studentCanCustomizeDishesAndFilters() {
        for (key in listOf("rating:Suppe", "icon:Suppe", "booked", "weekdays"))
            assertTrue(studentPreferenceAllowed(key))
        for (key in listOf("alias", "configured", "week:2026-12-14", "first"))
            assertFalse(studentPreferenceAllowed(key))
    }

    @Test fun setupRequiresFiveMatchingDigits() {
        for (invalid in listOf("", "1234", "123456", "1234a", "1234 ", "１２３４５"))
            assertNotNull(checkPin(invalid, invalid, false, null))
        assertNotNull(checkPin("01234", "12345", false, null))
        assertNull(checkPin("01234", "01234", false, null))
    }

    @Test fun existingPinCannotBeReplacedByConfirmation() {
        assertNotNull(checkPin("12345", "12345", true, "01234"))
        assertNotNull(checkPin("12345", "12345", true, null))
        assertNull(checkPin("01234", "", true, "01234"))
    }

    @Test fun studentViewPreservesOrdersWithoutMoneyOrActions() {
        val date = LocalDate.of(2026, 12, 14)
        val meal = Meal(date.toString(), "1", "Suppe", false, price = "3 €",
            message = "Restbudget 10 €", open = true)
        val booked = meal.copy(booked = true, quantity = 2)
        val other = meal.copy(line = "2", title = "Reis")
        val delivered = booked.copy(reason = "Bestellung geliefert, 3 €")
        for (rows in listOf(listOf(meal), listOf(booked, other), listOf(delivered))) {
            val plan = Week(date.toString(), rows, "10 €")
            val view = plan.studentView()
            assertNull(view.balance)
            assertFalse(view.toString().contains("€"))
            rows.zip(view.meals).forEach { (before, after) ->
                assertEquals(before.title, after.title)
                assertEquals(before.booked, after.booked)
                assertEquals(before.quantity, after.quantity)
                assertEquals(before.delivered, after.delivered)
                assertNull(view.action(after, date))
            }
        }
    }
}
