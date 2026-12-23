package org.mensaplan.app

import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PlanMergeTest {
    private val start = LocalDate.of(2026, 12, 14)
    private val monday = Meal(start.toString(), "1", "Suppe", true, quantity = 1, open = true)
    private val friday = monday.copy(date = start.plusDays(4).toString(), booked = false, quantity = 0)
    private val old = Week(monday.date, listOf(monday), stamp = 10)

    @Test fun onlyFreshDaysAreActionable() {
        val fresh = Week(monday.date, listOf(friday), stamp = 20)
        val merged = fresh.preserve(old)
        assertNull(merged.action(monday, start))
        assertNotNull(merged.action(friday, start))
        val unresolved = merged.copy(uncertainDays = setOf(friday.date))
        assertNull(unresolved.action(friday, start))
        assertEquals(10, fresh.preserve(merged).dayStamp(monday.date))
    }

    @Test fun resumedArchiveRetainsOrderedAndDeliveredPlaceholdersOnly() = runBlocking {
        val done = mutableMapOf<LocalDate, Week>()
        val first = start.minusWeeks(2)
        suspend fun run(limit: Int) = importArchive(first, start, { done.size >= limit }, done::containsKey,
            read = { date ->
                val row = monday.copy(date = date.toString(), title = "Menü 1 Monat geschlossen", open = false)
                val other = row.copy(line = "2", title = "Gemüse", booked = false, quantity = 0)
                val delivered = other.copy(date = date.plusDays(1).toString(), title = "Menü 2",
                    reason = "Bestellung geliefert")
                Week(row.date, listOf(row, other, delivered, other.copy(line = "3", title = "Menü 3")), "5 €")
            }, progress = { _, _ -> }, persist = { date, week -> check(done.put(date, week) == null) })
        assertEquals(1, run(1))
        assertEquals(1, run(2))
        for (week in done.values) {
            assertNull(week.balance)
            assertEquals(listOf("Menü 1", "Gemüse", "Menü 2"), week.meals.map { it.title })
            assertTrue(week.meals.first().booked)
            assertTrue(week.meals.last().delivered)
        }
    }

    @Test fun emptyResponseCannotRenewStoredTimeOrUnlockUncertainDay() {
        val saved = old.copy(uncertainDays = setOf(monday.date))
        val empty = Week(monday.date, emptyList(), stamp = 50)
        assertSame(saved, empty.refreshed(saved))
        assertEquals(empty, empty.refreshed(null))
        val partial = old.copy(meals = listOf(monday.copy(quantity = null)), stamp = 60).refreshed(saved)
        assertEquals(10, partial.dayStamp(monday.date))
        assertNull(partial.action(monday, start))
        assertTrue(old.refreshed(partial).complete)
    }

    @Test fun unchangedInventoryReusesSortedListAndNewDatesAreInsertedInOrder() {
        val dates = listOf(start, start.plusWeeks(2))
        assertSame(dates, dates.including(start))
        assertEquals(listOf(start, start.plusWeeks(1), start.plusWeeks(2)), dates.including(start.plusWeeks(1)))
        assertEquals(start.minusWeeks(1), dates.including(start.minusWeeks(1)).first())
    }

    @Test fun verifyChangeMatchesLinesRegardlessOfOrder() {
        val second = monday.copy(line = "2", title = "Salat", booked = false, quantity = 0)
        val before = Week(monday.date, listOf(monday, second), stamp = 10)
        val rebooked = Week(monday.date, listOf(
            second.copy(booked = true, quantity = 1),
            monday.copy(booked = false, quantity = 0)
        ), stamp = 20)
        val outcome = verifyChange(before, second, rebooked)
        assertEquals(ChangeStatus.VERIFIED, outcome.status)
        assertTrue(outcome.week.complete)

        val duplicateLine = Week(monday.date, listOf(
            second.copy(booked = true, quantity = 1),
            second.copy(booked = true, quantity = 1)
        ), stamp = 20)
        assertEquals(ChangeStatus.UNKNOWN, verifyChange(before, second, duplicateLine).status)
    }

    @Test fun weekStampRoundtripPreservesDefaultAndExplicitValues() {
        val undated = Week(monday.date, listOf(monday))
        val encoded = Json.encodeToString(undated)
        assertTrue(encoded.contains("\"stamp\":0"))
        val decoded = Json.decodeFromString<Week>(encoded)
        assertEquals(0L, decoded.stamp)
        assertEquals(0L, decoded.dayStamp(monday.date))

        val legacy = Json.decodeFromString<Week>("""{"start":"${monday.date}","meals":[]}""")
        assertEquals(0L, legacy.stamp)
        assertEquals(0L, legacy.dayStamp(monday.date))

        val dated = Week(monday.date, listOf(monday), stamp = 123456L)
        assertEquals(123456L, Json.decodeFromString<Week>(Json.encodeToString(dated)).stamp)
    }
}
