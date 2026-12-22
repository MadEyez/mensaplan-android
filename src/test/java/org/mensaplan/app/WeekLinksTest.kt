package org.mensaplan.app

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WeekLinksTest {
    private val start = LocalDate.of(2026, 12, 28)

    @Test fun onlineSkipsNoWeeks() {
        val links = weekLinks(start, true, emptyList())
        assertEquals(LocalDate.of(2027, 1, 4), links.next)
        assertEquals(start.minusWeeks(1), links.previous)
    }

    @Test fun offlineUsesOnlyAdjacentSavedWeeks() {
        val saved = listOf(start.minusWeeks(2), start, start.plusWeeks(3))
        assertEquals(WeekLinks(saved.first(), saved.last()), weekLinks(start, false, saved))
        assertNull(weekLinks(saved.first(), false, saved).previous)
        assertNull(weekLinks(saved.last(), false, saved).next)
    }

    @Test fun offlineNavigationAlsoWorksBetweenSavedWeeks() {
        val dates = listOf(start.minusWeeks(2), start.plusWeeks(3))
        assertEquals(WeekLinks(dates.first(), dates.last()), weekLinks(start, false, dates))
        assertEquals(WeekLinks(null, null), weekLinks(start, false, emptyList()))
    }
}
