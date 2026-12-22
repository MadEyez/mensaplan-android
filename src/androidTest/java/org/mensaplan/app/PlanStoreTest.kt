package org.mensaplan.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class PlanStoreTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val ids = listOf("synthetic-store-a", "synthetic-store-b")
    private val prefs = ids.map { app.getSharedPreferences("plan-$it", 0) }
    private val a = PlanStore(app, ids.first())
    private val b = PlanStore(app, ids.last())
    private val start = LocalDate.of(2026, 12, 14)
    private var prepared = false

    @Before fun prepare() {
        check(prefs.all { it.all.isEmpty() })
        prepared = true
    }

    @After fun cleanUp() {
        if (prepared) prefs.forEach { it.edit().clear().commit() }
    }

    @Test fun widgetAndArchiveUseTheSameAccountAcrossSundayAndMonday() {
        val sunday = start.plusDays(6)
        val next = start.plusWeeks(1)
        val row = Meal(sunday.toString(), "1", "Reis", true)
        val monday = row.copy(date = next.toString(), title = "Menü 1")
        a.save(Week(start.toString(), listOf(row), stamp = 10))
        a.put("icon:${row.key}", "A")
        b.put("icon:${row.key}", "B")
        b.save(Week(start.toString(), listOf(row.copy(booked = false, open = true)), stamp = 20))
        a.importWeek(next, Week(next.toString(), listOf(monday), stamp = 30), start)
        val reopened = PlanStore(app, ids.first())
        val index = reopened.index()
        assertEquals(listOf(start, next), index.dates)
        assertEquals(start.toString(), index.preferences["done:$next"])
        assertEquals(monday, reopened.week(next)!!.meals.single())
        val days = reopened.widgetDays(sunday, true, 10 + planMaxAge)
        assertEquals("A", days.getValue(sunday).icon)
        assertTrue(days.getValue(sunday).stale)
        assertEquals("Mittagessen", days.getValue(next).title)
        assertTrue(days.getValue(next).booked)
        assertFalse(days.getValue(next).stale)
        a.clear()
        assertTrue(reopened.index().dates.isEmpty())
        val other = b.widgetDays(sunday, false, 10 + planMaxAge).values.single()
        assertEquals("B", other.icon)
        assertFalse(other.booked)
        assertFalse(other.stale)
    }

    @Test fun badKeysBrokenJsonAndMismatchedWeeksCannotSupplyWidgetData() {
        val store = prefs.first()
        store.edit().putString("week:invalid", "invalid").putString("week:$start", "{").commit()
        assertEquals(listOf(start), a.index().dates)
        assertNull(a.week(start))
        store.edit().putString("week:$start", """{"start":"${start.plusWeeks(1)}","meals":[]}""").commit()
        assertNull(a.week(start))
        assertEquals("Kein Plan", a.widgetDays(start, false, 0).values.single().title)
    }
}
