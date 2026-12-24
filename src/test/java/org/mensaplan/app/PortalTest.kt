package org.mensaplan.app

import java.time.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.mockwebserver.*
import org.junit.Assert.*
import org.junit.Test

class PortalTest {
    private val start = monday(today()).plusWeeks(1)
    @Test fun menuVisibility() {
        val meal = Meal(start.toString(), "1", "Suppe", false, open = true)
        val closed = meal.copy(line = "2", title = "Salat", open = false, quantity = 0)
        val placeholder = meal.copy(line = "3", title = "Essen für Menülinie 3", quantity = 0)
        val week = Week(start.toString(), listOf(meal, closed, placeholder))
        assertEquals(listOf(meal), week.meals.filter { week.showMeal(it, false, false) })
        assertFalse(week.showMeal(meal, true, false))
        assertTrue(week.showMeal(placeholder.copy(booked = true), true, false))
        assertTrue(week.showMeal(closed.copy(reason = "Bestellung geliefert"), true, false))
    }

    private fun body(selected: Int) = """{"prepaidSaldo":12.5,"orderPlaceholder":[""" +
        (1..2).joinToString(",") { n ->
            """{"serviceDay":"${start}T00:00:00+02:00","menuLine":"MENU_$n","menuName":"Essen $n",
            "mealType":"LUNCH","orderPlaced":${n == selected},"quantity":${if (n == selected) 1 else 0},
            "disableRemoval":false,"disableOrdering":false}"""
        } + "]}"
    @Test fun priceBelongsOnlyToTheSuppliedMenuLineRegardlessOfBooking() {
        for (selected in listOf(1, 2)) {
            val data = body(selected).replace("\"menuLine\":\"MENU_2\"", "\"menuLine\":\"MENU_2\",\"menuPrice\":3.5")
            val week = parseWeek(Json.parseToJsonElement(data).jsonObject, start)
            assertNull(week.meals.first().price)
            assertEquals("3,50 €", week.meals.last().price)
            assertEquals(selected == 2, week.meals.last().booked)
        }
    }

    private fun plan(n: Int) = parseWeek(Json.parseToJsonElement(body(n)).jsonObject, start)
    private fun server(test: (MockWebServer, Portal) -> Unit) {
        MockWebServer().use { mock ->
            mock.enqueue(MockResponse().setBody("""{"token":"test"}"""))
            val portal = Portal(mock.url("/").toString())
            portal.login("a+b", "x&y")
            val login = mock.takeRequest()
            assertEquals("/auth", login.path)
            assertEquals("login=a%2Bb&pwd=x%26y", login.body.readUtf8())
            test(mock, portal)
        }
    }

    private fun change(before: Int, after: Int, response: MockResponse = MockResponse()) = server { mock, client ->
        mock.enqueue(MockResponse().setBody(body(before)))
        mock.enqueue(response)
        mock.enqueue(MockResponse().setBody(body(after)))
        val shown = plan(before)
        val result = client.change(shown, shown.meals.first())
        assertEquals(ChangeStatus.VERIFIED, result.status)
        assertEquals(4, mock.requestCount)
        val read = mock.takeRequest()
        assertEquals("Bearer test", read.getHeader("Authorization"))
        assertEquals("/" + weekPath(start), read.path)
        val endpoint = if (after == 0) "cancel_order" else "place_order"
        assertEquals("/$endpoint/$start/MENU_1", mock.takeRequest().path)
        assertEquals(read.path, mock.takeRequest().path)
    }

    @Test fun portalErrorDoesNotTriggerPasswordReplay() = server { mock, client ->
        val sessions = Sessions()
        sessions.register("example", client)
        mock.enqueue(MockResponse().setBody("""{"error":true}"""))
        assertThrows(PortalError::class.java) {
            sessions.read("example", start) { error("Unexpected password access") }
        }
        assertEquals(2, mock.requestCount)
    }

    @Test fun permissionDeniedIsNotAnExpiredLogin() = server { mock, client ->
        mock.enqueue(MockResponse().setResponseCode(403))
        assertThrows(PortalError::class.java) { client.read(start) }
    }

    @Test fun order() = change(0, 1)
    @Test fun cancel() = change(1, 0)

    @Test fun confirmedCancellationDoesNotEraseTuesdayOrRefreshItsAge() = server { mock, client ->
        val tuesday = start.plusDays(1)
        val other = plan(1).meals.first().copy(date = tuesday.toString(), title = "Reis")
        val shown = plan(1).copy(meals = plan(1).meals + other, stamp = 100L)
        mock.enqueue(MockResponse().setBody(body(1)))
        mock.enqueue(MockResponse())
        mock.enqueue(MockResponse().setBody(body(0)))
        val result = client.change(shown, shown.meals.first())
        assertEquals(ChangeStatus.VERIFIED, result.status)
        assertFalse(result.week.day(start.toString()).any { it.booked })
        assertEquals(listOf(other), result.week.day(other.date))
        val day = widgetDay(result.week, tuesday, 100L + 48 * 3600000L) { "" }
        assertTrue(day.booked)
        assertTrue(day.stale)
        assertEquals(4, mock.requestCount)
    }

    @Test fun partialReadKeepsAnOmittedBookedLineUntilThePortalReportsIt() {
        val previous = plan(1)
        val partial = plan(0).copy(meals = listOf(plan(0).meals.last()))
        val saved = partial.preserve(previous)
        assertEquals(previous.meals, saved.meals)
        assertFalse(plan(0).preserve(saved).meals.any { it.booked })
    }

    @Test fun emptyRecheckLeavesTheChangeUnresolvedEvenAfterReopening() = server { mock, client ->
        mock.enqueue(MockResponse().setBody(body(1)))
        mock.enqueue(MockResponse())
        mock.enqueue(MockResponse().setBody("""{"orderPlaceholder":[]}"""))
        val shown = plan(1)
        val result = client.change(shown, shown.meals.first())
        assertEquals(ChangeStatus.UNKNOWN, result.status)
        val saved = Json.decodeFromString<Week>(Json.encodeToString(result.week))
        assertEquals(shown.meals, saved.meals)
        assertEquals("Status unklar", widgetDay(saved, start, saved.stamp) { "" }.status)
        val partial = plan(0).copy(meals = plan(0).meals.take(1)).preserve(saved)
        assertFalse(partial.complete)
        assertTrue(start.toString() in partial.uncertainDays)
        val complete = plan(0).preserve(partial)
        assertTrue(complete.complete)
        assertFalse(complete.meals.any { it.booked })
        assertEquals(4, mock.requestCount)
    }

    @Test fun unresolvedOrderStillRecordsOtherReportedBookings() = server { mock, client ->
        val tuesday = start.plusDays(1)
        mock.enqueue(MockResponse().setBody(body(0)))
        mock.enqueue(MockResponse())
        mock.enqueue(MockResponse().setBody(body(1).replace(start.toString(), tuesday.toString())))
        val shown = plan(0)
        val result = client.change(shown, shown.meals.first())
        assertEquals(ChangeStatus.UNKNOWN, result.status)
        assertEquals("Status unklar", widgetDay(result.week, start, 0) { "" }.status)
        assertTrue(widgetDay(result.week, tuesday, 0) { "" }.booked)
        assertEquals(4, mock.requestCount)
    }
    @Test fun switchDirectly() = change(2, 1)
    @Test fun disconnect() = change(0, 1, MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
    @Test fun noRedirect() = change(0, 1, MockResponse().setResponseCode(302).setHeader("Location", "/again"))
    @Test fun noRetry() = change(0, 1, MockResponse().setResponseCode(503).setHeader("Retry-After", "0"))
    @Test fun changedMenu() = server { mock, portal ->
        mock.enqueue(MockResponse().setBody(body(0).replace("Essen 2", "Anderes Essen")))
        val shown = plan(0)
        assertEquals(ChangeStatus.CHANGED, portal.change(shown, shown.meals.first()).status)
        assertEquals(2, mock.requestCount)
    }
    @Test fun unchangedBookingIsNotSuccess() = server { mock, portal ->
        repeat(3) { mock.enqueue(MockResponse().setBody(body(0))) }
        assertEquals(ChangeStatus.UNKNOWN, portal.change(plan(0), plan(0).meals.first()).status)
    }
    @Test(expected = LoginRequired::class) fun expired() = server { mock, client ->
        mock.enqueue(MockResponse().setResponseCode(401))
        client.read(start)
    }
    @Test fun checkFailed() = server { mock, client ->
        mock.enqueue(MockResponse().setBody(body(0)))
        mock.enqueue(MockResponse())
        mock.enqueue(MockResponse().setResponseCode(500))
        val result = client.change(plan(0), plan(0).meals.first())
        assertEquals(ChangeStatus.UNKNOWN, result.status)
        assertEquals(setOf(start.toString()), result.week.uncertainDays)
        assertEquals(4, mock.requestCount)
    }
    @Test fun defaultImportCoversTwelveCompleteWeeks() {
        val day = LocalDate.of(2027, 1, 3)
        val first = defaultArchiveStart(day)
        assertEquals(LocalDate.of(2026, 10, 5), first)
        assertEquals(12, archiveWeeks(first, monday(day)).size)
        assertEquals(first.plusWeeks(1), defaultArchiveStart(day.plusDays(1)))
    }

    @Test fun datesAndImport() {
        assertEquals("order_placeholders/2026/1/1", weekPath(LocalDate.parse("2025-12-29")))
        assertEquals(LocalDate.parse("2026-03-30"), initialWeek(LocalDate.parse("2026-03-28")))
        assertEquals(LocalDate.parse("2026-10-26"), initialWeek(LocalDate.parse("2026-10-25")))
        val weeks = archiveWeeks(LocalDate.parse("2026-09-02"), LocalDate.parse("2026-09-14"))
        assertEquals(listOf("2026-09-07","2026-08-31"), weeks.map { it.toString() })
        assertTrue(plan(0).archive(start.plusDays(1)).meals.isEmpty())
        assertNull(plan(1).archive(start).balance)
    }
    @Test fun archiveAndFavorites() {
        val old = plan(1)
        val delivered = old.copy(meals = old.meals.map { it.copy(reason = "Bestellung geliefert", open = false) })
        assertEquals(delivered.meals, plan(0).preserve(delivered).meals)
        val salad = old.meals.first().copy(title = "Salatteller «V», mit Feta")
        assertEquals("salatteller", salad.key)
        assertEquals("salad", salad.automatic)
        assertEquals("Salatteller,\nmit Feta", salad.display)
        for (prefix in listOf("Topping", "TOPPING:", "Tagestopping heute:", "Tagestopping,", "Tagestopping, heute:", "Tagestopping heute:,")) {
            val meal = salad.copy(title = "Salatteller «V». $prefix Feta, Gurke")
            assertEquals("Salatteller\n+ Feta, Gurke", meal.display)
            assertEquals("🌱 Vegetarisch", meal.badges)
        }
        assertEquals(salad.key, salad.copy(title = "Salatteller, mit Ei").key)
    }
    @Test fun lockedAndPast() {
        val w = plan(1)
        val first = w.meals.first()
        assertNull(w.action(first, start.plusDays(1)))
        assertNull(w.copy(meals = listOf(first, w.meals.last().copy(open = false, quantity = null))).action(first))
        assertNull(w.copy(meals = listOf(first, w.meals.last().copy(title = first.title))).action(first))
        assertEquals("12,50 €", w.balance)
    }

    @Test fun tuesdayWithUnavailableThirdLine() {
        val tuesday = start.plusDays(1)
        fun response(selected: Int) = body(selected).replace(start.toString(), tuesday.toString())
            .removeSuffix("]}") + """,{"serviceDay":"$tuesday","menuLine":"MENU_3",
                "menuLineDesignation":"Salat & Bowl","orderPlaced":false,"quantity":0,
                "disableOrdering":true,"disableRemoval":true,"mealType":"LUNCH"}]}"""
        for ((before, after, label) in listOf(
            Triple(0, 1, "Bestellen"), Triple(2, 1, "Umbuchen"), Triple(1, 0, "Stornieren")
        )) server { mock, client ->
            val shown = parseWeek(Json.parseToJsonElement(response(before)).jsonObject, start)
            val target = shown.meals.first()
            assertEquals(label, shown.action(target)?.label)
            assertNull(shown.action(shown.meals.last()))
            mock.enqueue(MockResponse().setBody(response(before)))
            mock.enqueue(MockResponse())
            mock.enqueue(MockResponse().setBody(response(after)))
            assertEquals(ChangeStatus.VERIFIED, client.change(shown, target).status)
            mock.takeRequest()
            val operation = if (after == 0) "cancel_order" else "place_order"
            assertEquals("/$operation/$tuesday/MENU_1", mock.takeRequest().path)
        }
    }

    @Test fun unavailableBookedOrDeliveredLineStillBlocksChanges() {
        val week = plan(0)
        val target = week.meals.first()
        val locked = week.meals.last().copy(open = false)
        for (row in listOf(locked.copy(booked = true), locked.copy(quantity = 1),
            locked.copy(reason = "Bestellung geliefert"))) {
            assertNull(week.copy(meals = listOf(target, row)).action(target))
        }
    }

    @Test fun resumeImport() = kotlinx.coroutines.runBlocking {
        val completed = mutableSetOf<LocalDate>()
        val requests = mutableListOf<LocalDate>()
        suspend fun run(limit: Int) = importArchive(start.minusWeeks(3), start,
            stopped = { requests.size >= limit }, completed = completed::contains,
            read = { date ->
                requests.add(date)
                Week(date.toString(), listOf(Meal(date.toString(), "1", "Suppe", false)))
            }, progress = { _, _ -> }, persist = { day, _ -> completed.add(day) })
        assertEquals(1, run(1))
        assertEquals(2, run(3))
        assertEquals(archiveWeeks(start.minusWeeks(3), start), requests)
    }

    @Test fun importExcludesPlaceholders() {
        val placeholder = Meal(start.toString(), "1", "Menü 1 Monat geschlossen", false)
        val saved = Week(start.toString(), listOf(placeholder, placeholder.copy(title="Pizza Monat geschlossen")))
            .archive(start)
        assertEquals(listOf("Pizza"), saved.meals.map { it.title })
    }

    @Test fun missingFlagsAreReadOnly() {
        val value = body(0).replace("\"disableRemoval\":false", "\"disableRemoval\":null")
        val plan = parseWeek(Json.parseToJsonElement(value).jsonObject, start)
        assertNull(plan.action(plan.meals.first()))
    }

    @Test fun evenMatchingPreflightCannotAuthorizeASavedOrUnresolvedTarget() {
        val current = plan(1)
        for (week in listOf(current.copy(savedDays = mapOf(current.start to 10L)),
            current.copy(uncertainDays = setOf(current.start)))) {
            server { mock, client ->
                mock.enqueue(MockResponse().setBody(body(1)))
                assertEquals(ChangeStatus.CHANGED, client.change(week, week.meals.first()).status)
                assertEquals(2, mock.requestCount)
            }
        }
    }
}
