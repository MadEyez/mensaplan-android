package org.mensaplan.app

import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class PlanChecksTest {
    @Test fun delaysEscalateWithoutCheckingOrExtendingDuringLockout() {
        var state = PinAttempts()
        var now = 100_000L
        for (delay in listOf(0L, 0L, 30L, 60L, 120L, 240L, 300L, 300L)) {
            val (next, error) = state.verify("00000", now) { "12345" }
            assertNotNull(error)
            assertEquals(delay, next.secondsLeft(now))
            state = next
            if (delay > 0) {
                now += delay * 1000
                assertEquals(1L, state.secondsLeft(now - 1))
                val blocked = state.verify("12345", now - 1) { error("PIN read while locked") }
                assertEquals(state, blocked.first)
                assertNotNull(blocked.second)
            }
        }
        val success = state.verify("12345", now) { "12345" }
        assertNull(success.second)
        assertEquals(PinAttempts(), success.first)
    }

    @Test fun clockCorrectionsCannotAlterDeadlineAcrossAppRestart() {
        val locked = PinAttempts(3, 40_000L)
        for (wall in listOf(1L, 10_000_000L)) {
            val restored = locked.restore(true, 20_000L, wall, 100_000L)
            assertEquals(20L, restored.secondsLeft(20_000L))
            assertEquals(0L, restored.secondsLeft(40_000L))
        }
    }

    @Test fun rebootAndLegacyDeadlinesAreRebasedOnceAndBounded() {
        val locked = PinAttempts(3, 999_999L)
        val restored = locked.restore(false, 5000L, 90_000L, 100_000L)
        assertEquals(10L, restored.secondsLeft(5000L))
        assertEquals(restored, restored.restore(true, 6000L, 0L, 100_000L))
        assertEquals(30L, locked.restore(false, 5000L, 0L, 100_000L).secondsLeft(5000L))
        assertEquals(0L, locked.restore(false, 5000L, 100_001L, 100_000L).secondsLeft(5000L))
    }

    @Test fun missingPinAndIncompleteInputDoNotCount() {
        val state = PinAttempts(2)
        assertEquals(state, state.verify("12345", 10) { null }.first)
        assertEquals(state, state.verify("123", 10) { "12345" }.first)
    }

    @Test fun hiddenDatesIncludeBookedAndDeliveredOnlyOnce() {
        val day = LocalDate.of(2026, 12, 14)
        val meal = Meal(day.toString(), "1", "Reis", true)
        val tuesday = meal.copy(date = day.plusDays(1).toString())
        val wed = meal.copy(date = day.plusDays(2).toString(), booked = false, reason = "Bestellung geliefert")
        val plan = Week(meal.date, listOf(wed, meal, tuesday, tuesday.copy(line = "2"),
            meal.copy(date = day.plusDays(3).toString(), booked = false)))
        assertEquals(listOf(day.plusDays(1), day.plusDays(2)),
            plan.studentView().hiddenOrderDates(setOf(DayOfWeek.MONDAY)))
        assertTrue(plan.hiddenOrderDates(DayOfWeek.entries.toSet()).isEmpty())
    }

    @Test fun warningStartsAtExactly48Hours() {
        val plan = Week("2026-12-14", emptyList(), stamp = 1000)
        val limit = 1000L + 48 * 3600000L
        assertFalse(plan.isStale(limit - 1))
        assertTrue(plan.isStale(limit))
        assertFalse(plan.copy(stamp = limit).isStale(limit))
    }

    @Test fun immediateSaveAndRepeatedOpeningKeepTheOriginalFetchTime() {
        val start = LocalDate.of(2026, 12, 14)
        val payload = Json.parseToJsonElement("""{"orderPlaceholder":[]}""").jsonObject
        repeat(20) {
            val fetched = parseWeek(payload, start)
            val json = Json.encodeToString(fetched)
            assertTrue(fetched.stamp > 0)
            assertTrue("stamp" in Json.parseToJsonElement(json).jsonObject)
            assertEquals(fetched.stamp, Json.decodeFromString<Week>(json).stamp)
        }
    }

    @Test fun legacyPlansHaveNoKnownFetchTime() {
        val legacy = """{"start":"2026-12-14","meals":[]}"""
        val week = Json.decodeFromString<Week>(legacy)
        assertEquals(0L, week.stamp)
        assertTrue("stamp" in Json.parseToJsonElement(Json.encodeToString(week)).jsonObject)
        assertEquals(week, Json.decodeFromString<Week>(Json.encodeToString(week)))
        assertFalse(week.isStale(System.currentTimeMillis()))
    }

    @Test fun changeOnlyAllowsSwitchingAnExistingOrder() {
        val date = LocalDate.of(2026, 12, 14)
        val first = Meal(date.toString(), "1", "Reis", true, open = true, quantity = 1)
        val other = first.copy(line = "2", title = "Suppe", booked = false, quantity = 0)
        val week = Week(first.date, listOf(first, other))
        val access = PlanAccess(true, setOf(StudentPermission.CHANGE))
        assertEquals("Umbuchen", access.action(week, other, date)?.label)
        assertNull(access.action(week, first, date))
        assertNull(access.action(week.copy(meals = listOf(other)), other, date))
        assertNull(access.action(week, other, date.plusDays(1)))
    }
}
