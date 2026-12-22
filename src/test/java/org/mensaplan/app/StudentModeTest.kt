package org.mensaplan.app

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class StudentModeTest {
    @Test fun studentCanCustomizeDishesAndFilters() {
        assertTrue(StudentPermission.THEME in defaultPermissions)
        for (key in listOf("rating:Suppe", "icon:Suppe", "booked", "weekdays"))
            assertTrue(PlanAccess(true).allowsPreference(key))
        for (key in listOf("alias", "configured", "week:2026-12-14", "first"))
            assertFalse(PlanAccess(true).allowsPreference(key))
    }

    @Test fun orderPermissionsAreIndependent() {
        val date = LocalDate.of(2026, 12, 14)
        val first = Meal(date.toString(), "1", "Suppe", false, open = true, quantity = 0)
        val booked = first.copy(booked = true, quantity = 1)
        val other = first.copy(line = "2", title = "Reis")
        val plan = Week(first.date, listOf(booked, other))
        val empty = plan.copy(meals = listOf(first))
        for (right in StudentPermission.entries) {
            val access = PlanAccess(true, setOf(right))
            assertEquals(right == StudentPermission.ORDER, access.action(empty, first, date) == BookingAction.ORDER)
            assertEquals(right == StudentPermission.CHANGE, access.action(plan, other, date) == BookingAction.CHANGE)
            assertEquals(right == StudentPermission.CANCEL, access.action(plan, booked, date) == BookingAction.CANCEL)
            assertNull(access.action(plan, first, date))
        }
        assertFalse(PlanAccess(true, setOf(StudentPermission.RATE)).allowsPreference("icon:Suppe"))
        assertFalse(PlanAccess(true, setOf(StudentPermission.ICON)).allowsPreference("rating:Suppe"))
    }

    @Test fun setupRequiresFiveMatchingDigits() {
        for (invalid in listOf("", "1234", "123456", "1234a", "1234 ", "１２３４５"))
            assertNotNull(checkPin(invalid, invalid, false, null))
        assertNotNull(checkPin("01234", "12345", false, null))
        assertNull(checkPin("01234", "01234", false, null))
    }

    @Test fun pinChangeRequiresCurrentPinAndMatchingNewDigits() {
        fun checkPinChange(current: String, replacement: String, confirmation: String, stored: String?) =
            PinAttempts().verify(current, 0) { stored }.second ?: checkReplacement(current, replacement, confirmation)
        assertNull(checkPinChange("12345", "01234", "01234", "12345"))
        assertNotNull(checkPinChange("12345", "01234", "01234", null))
        assertNotNull(checkPinChange("12345", "01234", "01234", "54321"))
        assertNotNull(checkPinChange("12345", "01234", "01235", "12345"))
        assertNotNull(checkPinChange("12345", "12345", "12345", "12345"))
        assertNotNull(checkPinChange("12345", "1234", "1234", "12345"))
    }

    @Test fun existingPinCannotBeReplacedByConfirmation() {
        assertNotNull(checkPin("12345", "12345", true, "01234"))
        assertNotNull(checkPin("12345", "12345", true, null))
        assertNull(checkPin("01234", "", true, "01234"))
    }

    @Test fun pricesAreIndependentOfParentPreferenceAndNeverRevealBalance() {
        val allowed = defaultPermissions + StudentPermission.PRICES
        for (parent in listOf(false, true)) {
            assertEquals(parent, PlanAccess(false, allowed).showPrices(parent))
            assertFalse(PlanAccess(true).showPrices(parent))
            assertTrue(PlanAccess(true, allowed).showPrices(parent))
        }
        assertFalse(PlanAccess(true, allowed).allowsPreference("prices"))
        val meal = Meal("2026-04-27", "1", "Reis", false, price = "3,50 €",
            reason = "Guthaben 9 €", message = "Restbudget 9 €", open = true)
        val week = Week(meal.date, listOf(meal, meal.copy(line = "2", price = null)), "9 €")
        val view = week.studentView(allowed)
        assertEquals("3,50 €", view.meals.first().price)
        assertNull(view.meals.last().price)
        assertNull(view.balance)
        assertFalse(view.toString().contains("9 €"))
        assertFalse(view.meals.first().open)
        assertNull(week.studentView().meals.first().price)
        val balanceOnly = week.studentView(setOf(StudentPermission.BALANCE))
        assertEquals("9 €", balanceOnly.balance)
        assertNull(balanceOnly.meals.first().price)
        val both = week.studentView(allowed + StudentPermission.BALANCE)
        assertEquals("9 €", both.balance)
        assertEquals("3,50 €", both.meals.first().price)
        assertTrue(both.meals.first().message.isEmpty())
        assertTrue(both.meals.first().reason.isEmpty())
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
