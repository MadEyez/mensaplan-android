package org.mensaplan.app

import android.app.Application
import android.content.SharedPreferences
import android.os.Looper
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.*
import org.junit.Assert.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.concurrent.ConcurrentLinkedQueue

class StabilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as Application
    private val settings = app.getSharedPreferences("settings", 0)
    private val widgets = app.getSharedPreferences("widgets", 0)
    private val originalAccounts = widgets.getStringSet("accounts", null)
    private val entries = app.getSharedPreferences("persistent-login-v1", 0)
    private val vault = LoginVault(app)
    private val name = "synthetic-a"
    private val a = accountId(name)
    private val b = accountId("synthetic-b")
    private val plans = listOf(a, b).associateWith { app.getSharedPreferences("plan-$it", 0) }
    private val start = initialWeek(today())
    private val firstDay = maxOf(start, today())
    private val weekKey = "week:$start"
    private val auth = """{"token":"test"}"""
    private val requests = ConcurrentLinkedQueue<String>()
    private val replies = ConcurrentLinkedQueue<Pair<Int, String>>()
    private var prepared = false

    @Before fun prepare() {
        check(!settings.contains("last") && !settings.contains("student") && !settings.contains("studentPermissions"))
        check(entries.all.isEmpty())
        check(plans.values.all { it.all.isEmpty() } && widgets.all.keys.all { it == "accounts" })
        prepared = true
        vault.save(name, "synthetic")
        settings.edit().putString("last", a).putBoolean("student", true).commit()
        widgets.edit().putStringSet("accounts", plans.keys).putString("id:201", a).putString("id:202", b).commit()
    }

    @After fun cleanUp() {
        if (!prepared) return
        entries.edit().remove(a).commit()
        settings.edit().remove("last").remove("student").remove("studentPermissions").commit()
        widgets.edit().remove("id:201").remove("id:202").putStringSet("accounts", originalAccounts).commit()
        plans.values.forEach { it.edit().clear().commit() }
    }

    private fun respond(body: String = "{}", code: Int = 200) { replies.add(code to body) }

    private fun plan(booked: Boolean = true, includeNextDay: Boolean = true): String {
        fun row(day: Long, order: Boolean) = """{"serviceDay":"${firstDay.plusDays(day)}","menuLine":"MENU_1",
            "menuName":"Essen $day","mealType":"LUNCH","orderPlaced":$order,"quantity":${if (order) 1 else 0},
            "disableRemoval":false,"disableOrdering":false}"""
        val rows = listOfNotNull(row(0, booked), if (includeNextDay) row(1, true) else null)
        return """{"orderPlaceholder":[${rows.joinToString()}]}"""
    }

    private fun load(prefs: SharedPreferences = settings, logins: LoginVault = vault): PlanModel {
        // Every request ends here, including unexpected writes.
        val sessions = Sessions {
            Portal("https://example.invalid/", OkHttpClient.Builder().addInterceptor { chain ->
                requests.add(chain.request().url.encodedPath)
                val (code, body) = replies.poll() ?: (500 to "{}")
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(code).message("test").body(body.toResponseBody()).build()
            })
        }
        lateinit var model: PlanModel
        instrumentation.runOnMainSync { model = PlanModel(app, sessions, prefs, logins) }
        awaitIdle(model)
        return model
    }

    private fun awaitIdle(model: PlanModel) {
        val deadline = SystemClock.elapsedRealtime() + 5000
        while (model.busy && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(20)
        check(!model.busy)
    }

    private fun reload(model: PlanModel) {
        instrumentation.runOnMainSync { model.load(start) }
        awaitIdle(model)
    }

    private fun cancelFirstDay(model: PlanModel) {
        instrumentation.runOnMainSync {
            model.savePermissions(setOf(StudentPermission.CANCEL))
        }
        awaitIdle(model)
        instrumentation.runOnMainSync {
            model.confirm = model.week!!.day(firstDay.toString()).single()
            model.submit()
        }
        awaitIdle(model)
    }

    @Test fun restartAndWidgetCannotSwitchFromOfflineStudentToRememberedAccount() {
        settings.edit().putString("last", b).commit()
        val week = Week(start.toString(), listOf(Meal(start.toString(), "1", "Essen B", true)))
        plans.getValue(b).edit().putString(weekKey, Json.encodeToString(week)).commit()
        val model = load()
        assertTrue(name in model.users)
        assertFalse(model.online)
        assertEquals("Essen B", model.week!!.meals.single().title)
        runBlocking(Dispatchers.Main) { model.openWidget(201) }
        assertEquals(b, settings.getString("last", null))
        assertNull(app.widgetAccount(201))
        assertEquals(b, app.widgetAccount(202))
        assertEquals("Essen B", model.week!!.meals.single().title)
        plans.getValue(b).edit().remove(weekKey).commit()
        assertTrue(load().loginScreen)
        settings.edit().remove("last").commit()
        assertTrue(load().loginScreen)
        assertTrue(requests.isEmpty())
    }

    @Test fun technicalLoginFailureAndExpiredRenewedSessionAllowNextRead() {
        respond()
        val model = load()
        assertTrue(vault.contains(name))
        respond(auth)
        respond(code = 401)
        reload(model)
        assertTrue(vault.contains(name))
        respond(auth)
        respond(plan())
        reload(model)
        assertTrue(model.live)
        assertEquals(3, requests.count { it == "/auth" })
    }

    @Test fun rejectedSavedCredentialsRequireManualLogin() {
        respond(code = 401)
        val model = load()
        assertFalse(model.online)
        assertFalse(vault.contains(name))
        assertEquals(listOf("/auth"), requests.toList())
    }

    @Test fun rejectedManualLoginDoesNotRemoveAnotherAccountsSavedPassword() {
        respond(auth)
        respond(plan())
        val model = load()
        respond(code = 401)
        instrumentation.runOnMainSync { model.login("synthetic-b", "wrong", true) }
        awaitIdle(model)
        assertTrue(vault.contains(name))
        assertEquals(name, model.user)
        assertTrue(model.online)
    }

    @Test fun expiryBeforeOrAfterWriteNeverReplaysTheChange() {
        respond(auth)
        respond(plan())
        val model = load()
        respond(code = 401)
        cancelFirstDay(model)
        assertFalse(model.live)
        assertTrue(vault.contains(name))
        assertEquals(1, requests.count { it == "/auth" })
        assertFalse(requests.any { it.startsWith("/cancel_order/") })
        respond(auth)
        respond(plan())
        reload(model)
        respond(plan())
        respond()
        respond(code = 401)
        cancelFirstDay(model)
        assertFalse(model.live)
        assertTrue(vault.contains(name))
        assertEquals(ChangeStatus.UNKNOWN.message, model.notice)
        assertEquals(2, requests.count { it == "/auth" })
        respond(auth)
        respond(plan(booked = false))
        reload(model)
        assertTrue(model.live)
        assertEquals(3, requests.count { it == "/auth" })
        assertEquals(1, requests.count { it.startsWith("/cancel_order/") })
    }

    @Test fun temporarilyUnreadableVaultCanRecoverOnNextRead() {
        val original = entries.getString(a, null)
        entries.edit().putString(a, "unreadable").commit()
        val model = load()
        assertTrue(requests.isEmpty())
        assertTrue(vault.contains(name))
        entries.edit().putString(a, original).commit()
        respond(auth)
        respond(plan())
        reload(model)
        assertTrue(model.live)
        entries.edit().putString(a, "unreadable").commit()
        respond(code = 401)
        reload(model)
        assertTrue(vault.contains(name))
        entries.edit().putString(a, original).commit()
        respond(auth)
        respond(plan())
        reload(model)
        assertTrue(model.live)
    }

    @Test fun confirmedChangeAndStoredNextDaySurvivePartialResponse() {
        respond(auth)
        respond(plan())
        val model = load()
        respond(plan())
        respond()
        respond(plan(booked = false, includeNextDay = false))
        cancelFirstDay(model)
        assertEquals(ChangeStatus.VERIFIED.message, model.notice)
        assertFalse(model.live)
        val saved = Json.decodeFromString<Week>(plans.getValue(a).getString(weekKey, null)!!)
        assertEquals(saved, model.week)
        assertFalse(saved.day(firstDay.toString()).single().booked)
        assertTrue(widgetDay(saved, firstDay.plusDays(1), saved.stamp) { "" }.booked)
        assertEquals(1, requests.count { it.startsWith("/cancel_order/") })
    }

    @Test fun failedRecheckRemainsUnresolvedThroughRestartUntilCompleteRead() {
        respond(auth)
        respond(plan())
        val model = load()
        respond(plan())
        respond()
        respond(code = 500)
        cancelFirstDay(model)
        assertFalse(model.live)
        vault.remove(name)
        val offline = load()
        assertEquals("Status unklar", widgetDay(offline.week, firstDay, 0) { "" }.status)
        vault.save(name, "synthetic")
        respond(auth)
        respond("""{"orderPlaceholder":[]}""")
        val restored = load()
        assertFalse(restored.live)
        assertEquals("Status unklar", widgetDay(restored.week, firstDay, 0) { "" }.status)
        respond(plan(booked = false))
        reload(restored)
        assertTrue(restored.live)
        assertEquals("Nicht gebucht", widgetDay(restored.week, firstDay, 0) { "" }.status)
        assertEquals(1, requests.count { it.startsWith("/cancel_order/") })
    }

    @Test fun deliveredMondayDoesNotBlockFreshFridayAndOnlyFridayIsWritten() {
        val friday = start.plusDays(4).toString()
        val monday = Meal(start.toString(), "MENU_1", "Menü 1", true, "Bestellung geliefert")
        val store = PlanStore(app, a)
        store.save(Week(start.toString(), listOf(monday), stamp = 10L))
        fun response(booked: Boolean) = plan(booked, false).replace(firstDay.toString(), friday)
        respond(auth)
        respond(response(true))
        val model = load()
        val target = model.week!!.day(friday).single()
        assertNull(model.allowedAction(target))
        instrumentation.runOnMainSync {
            model.confirm = target
            model.submit()
        }
        assertEquals(2, requests.size)
        instrumentation.runOnMainSync { model.savePermissions(setOf(StudentPermission.CANCEL)) }
        awaitIdle(model)
        assertNull(model.allowedAction(monday))
        assertEquals(BookingAction.CANCEL, model.allowedAction(target))
        respond(response(true))
        respond()
        respond(response(false))
        instrumentation.runOnMainSync {
            model.confirm = target
            model.submit()
        }
        awaitIdle(model)
        assertEquals(ChangeStatus.VERIFIED.message, model.notice)
        assertEquals(listOf("/auth", "/" + weekPath(start), "/" + weekPath(start),
            "/cancel_order/$friday/MENU_1", "/" + weekPath(start)), requests.toList())
        val saved = store.week(start)!!
        assertEquals(model.week, saved)
        assertEquals(10L, saved.dayStamp(monday.date))
        assertEquals(listOf(monday), saved.day(monday.date))
        assertFalse(saved.day(friday).single().booked)
        assertTrue(widgetDay(saved, start, 10L) { "" }.booked)
    }

    // Model Android's in-memory publication even when commit returns false.
    private class FailedWrites(private val real: SharedPreferences) : SharedPreferences by real {
        var commits = 0
        override fun edit(): SharedPreferences.Editor {
            val editor = real.edit()
            return object : SharedPreferences.Editor by editor {
                override fun commit(): Boolean {
                    assertNotSame(Looper.getMainLooper(), Looper.myLooper())
                    commits++
                    editor.apply()
                    return false
                }
            }
        }
    }

    @Test fun failedRightsWriteDoesNotGrantAccessEvenAfterReload() {
        val rights = setOf(StudentPermission.CHANGE)
        settings.edit().putStringSet("studentPermissions", rights.map { it.name }.toSet()).commit()
        val failed = FailedWrites(settings)
        respond(auth)
        respond(plan())
        val model = load(failed)
        var success = false
        instrumentation.runOnMainSync {
            model.savePermissions(setOf(StudentPermission.CANCEL)) { success = true }
        }
        awaitIdle(model)
        assertEquals(2, failed.commits)
        assertFalse(success)
        assertTrue("nicht gespeichert" in model.notice)
        assertEquals(rights, model.permissions)
        assertNull(model.allowedAction(model.week!!.day(firstDay.toString()).single()))
        respond(auth)
        respond(plan())
        assertEquals(rights, load().permissions)
    }

    @Test fun failedCredentialRemovalNeverReportsSuccessOrErasesThePlan() {
        val failed = FailedWrites(entries)
        respond(auth)
        respond(plan())
        val model = load(logins = LoginVault(failed, "persistent-login-v1"))
        for (operation in listOf({ model.forget() }, { model.logout(true) }, { model.logout(false, true) })) {
            instrumentation.runOnMainSync { operation() }
            awaitIdle(model)
            assertTrue("nicht gelöscht" in model.notice)
            assertTrue(model.remembered)
            assertEquals(name, model.user)
            assertEquals(model.week, PlanStore(app, a).week(start))
            assertEquals(a, settings.getString("last", null))
        }
        assertEquals(6, failed.commits)
        assertTrue(vault.contains(name))
    }

    @Test fun failedAppearanceWriteKeepsCurrentTheme() {
        settings.edit().putString("appearance", Appearance.DARK.name).commit()
        val failed = FailedWrites(settings)
        respond(auth)
        respond(plan())
        val model = load(failed)
        instrumentation.runOnMainSync { model.chooseAppearance(Appearance.LIGHT) }
        awaitIdle(model)
        assertEquals(2, failed.commits)
        assertTrue("nicht gespeichert" in model.notice)
        assertEquals(Appearance.DARK, model.appearance)
        assertEquals(Appearance.DARK.name, settings.getString("appearance", null))
    }

    @Test fun forgettingLoginKeepsTheOfflinePlanAndOtherAccountData() {
        respond(auth)
        respond(plan())
        val model = load()
        val dates = model.dates()
        instrumentation.runOnMainSync {
            model.put("rating:test", "+")
            model.put("icon:test", "Bild A")
            model.put("weekdays", "15")
            model.forget()
        }
        awaitIdle(model)
        assertFalse(model.remembered)
        assertSame(dates, model.dates())
        val offline = load()
        assertFalse(offline.online)
        assertEquals(model.week, offline.week)
        assertEquals("15", offline.preference("weekdays"))
        assertEquals("+", offline.preference("rating:test"))
        assertEquals("Bild A", PlanStore(app, a).preference("icon:test"))
        assertTrue(plans.getValue(b).all.isEmpty())
        assertNull(offline.allowedAction(offline.week!!.meals.first()))
    }

    @Test fun resumeAfterFailedReadSkipsTheStoredWeekAndRetainsItsBookedPlaceholder() {
        settings.edit().putBoolean("student", false).commit()
        val recent = monday(today()).minusWeeks(1)
        val first = recent.minusWeeks(1)
        fun archive(date: LocalDate) = """{"orderPlaceholder":[
            {"serviceDay":"$date","menuLine":"MENU_1","menuLineDesignation":"Menü 1","orderPlaced":true},
            {"serviceDay":"$date","menuLine":"MENU_2","menuName":"Reis","orderPlaced":false}]}"""
        fun runImport(code: Int): PlanModel {
            respond(auth)
            respond(plan())
            val model = load()
            if (code != 200) respond(archive(recent))
            respond(archive(first), code)
            instrumentation.runOnMainSync { model.importFrom(first) }
            awaitIdle(model)
            return model
        }
        val interrupted = runImport(500)
        assertEquals(first.toString(), interrupted.preference("done:$recent"))
        assertTrue(interrupted.preference("done:$first").isEmpty())
        val resumed = runImport(200)
        assertEquals(listOf(first, recent, start), resumed.dates())
        assertEquals(1, requests.count { it == "/" + weekPath(recent) })
        assertEquals(2, requests.count { it == "/" + weekPath(first) })
        for (date in listOf(recent, first)) {
            instrumentation.runOnMainSync { resumed.openArchive(date) }
            awaitIdle(resumed)
            val meals = resumed.week!!.meals
            assertEquals(listOf("Menü 1", "Reis"), meals.map { it.title })
            assertTrue(meals.first().booked)
            assertFalse(meals.last().booked)
            assertNull(resumed.allowedAction(meals.first()))
        }
    }

    @Test fun returningFromDemoRestoresTheOfflineAccountAndSelectedArchiveWeek() {
        vault.remove(name)
        val store = PlanStore(app, a)
        val past = start.minusWeeks(2)
        val selected = Week(past.toString(), listOf(Meal(past.toString(), "1", "Reis", true)))
        store.save(selected)
        store.save(Week(start.toString(), emptyList()))
        store.put("alias", "Offline A")
        store.put("tuesday", "false")
        val model = load()
        instrumentation.runOnMainSync { model.openArchive(past) }
        awaitIdle(model)
        repeat(2) {
            instrumentation.runOnMainSync { model.demoMode() }
            awaitIdle(model)
            assertTrue(model.sample)
            assertEquals(a, settings.getString("last", null))
            instrumentation.runOnMainSync { model.exitDemo() }
            assertTrue(model.loginScreen)
            assertEquals(selected, model.week)
            assertEquals("Offline A", model.headerName)
            assertFalse(DayOfWeek.TUESDAY in model.visibleWeekdays())
            assertEquals(listOf(past, start), model.dates())
        }
        assertTrue(requests.isEmpty())
    }
}
