package org.mensaplan.app

import android.app.Application
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class WidgetAccountTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as Application
    private val settings = app.getSharedPreferences("settings", 0)
    private val widgets = app.getSharedPreferences("widgets", 0)
    private val ids = listOf("widget-test-a", "widget-test-b")

    private fun load(): PlanModel {
        lateinit var model: PlanModel
        instrumentation.runOnMainSync { model = PlanModel(app) }
        val timeout = SystemClock.elapsedRealtime() + 5000
        while (model.busy && SystemClock.elapsedRealtime() < timeout) SystemClock.sleep(20)
        check(!model.busy)
        return model
    }

    @Test fun widgetSwitchesOfflinePlansButCannotBypassStudentLock() {
        val plans = ids.map { app.getSharedPreferences("plan-$it", 0) }
        check(!settings.contains("student") && !settings.contains("last"))
        check(plans.all { it.all.isEmpty() } && widgets.all.keys.all { it == "accounts" })
        val original = widgets.getStringSet("accounts", null)
        try {
            val start = monday(today()).toString()
            for ((i, store) in plans.withIndex()) {
                val meal = Meal(today().toString(), "1", "Gericht $i", true)
                store.edit().putString("week:$start", Json.encodeToString(Week(start, listOf(meal))))
                    .putString("alias", "Name $i").putString("icon:reis", "Bild $i").commit()
            }
            settings.edit().putString("last", ids[0]).commit()
            widgets.edit().putStringSet("accounts", ids.toSet())
                .putString("id:101", ids[0]).putString("id:102", ids[1]).commit()
            val parent = load()
            assertEquals("Name 0", parent.headerName)
            runBlocking(Dispatchers.Main) { parent.openWidget(102) }
            assertEquals("Name 1", parent.headerName)
            assertEquals("Bild 1", parent.preference("icon:reis"))
            assertEquals("Gericht 1", parent.week!!.meals.single().title)
            settings.edit().putBoolean("student", true).commit()
            val student = load()
            assertNull(app.widgetAccount(101))
            assertEquals(ids[1], app.widgetAccount(102))
            runBlocking(Dispatchers.Main) { student.openWidget(101) }
            assertEquals("Name 1", student.headerName)
            assertEquals("Bild 1", student.preference("icon:reis"))
            settings.edit().remove("last").commit()
            app.removeWidgetAccount(ids[1], all = true)
            assertNull(app.widgetAccount(102))
        } finally {
            settings.edit().remove("last").remove("student").commit()
            widgets.edit().remove("id:101").remove("id:102").putStringSet("accounts", original).commit()
            plans.forEach { it.edit().clear().commit() }
        }
    }
}
