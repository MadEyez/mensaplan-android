package org.mensaplan.app

import android.app.Application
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

    private fun load(): PlanModel {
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
        instrumentation.runOnMainSync { model = PlanModel(app, sessions) }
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
}
