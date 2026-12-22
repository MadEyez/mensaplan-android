package org.mensaplan.app

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test
import java.util.concurrent.locks.LockSupport
import kotlin.system.measureNanoTime

class ArchivePerformanceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as Application
    private val start = initialWeek(today())

    // Warm preferences, offline model, including the date list requested by the pager.
    // Log medians for comparison on the same AVD. Timing is not a pass/fail criterion.
    @Test fun smallAndLargeArchive() {
        val settings = app.getSharedPreferences("settings", 0)
        val widgets = app.getSharedPreferences("widgets", 0)
        val accounts = widgets.getStringSet("accounts", null)
        val id = "synthetic-archive"
        val plan = app.getSharedPreferences("plan-$id", 0)
        check(!settings.contains("last") && plan.all.isEmpty())
        check(app.getSharedPreferences("persistent-login-v1", 0).all.isEmpty())
        try {
            settings.edit().putString("last", id).commit()
            for (size in listOf(12, 260)) {
                val edit = plan.edit()
                repeat(size) { offset ->
                    val date = start.minusWeeks(offset.toLong())
                    val meals = List(15) { i ->
                        Meal(date.plusDays(i / 3L).toString(), "MENU_${i % 3 + 1}",
                            "Kartoffelgratin mit Gemüse und Kräutern $i", i % 3 == 0,
                            price = "3,50 €", quantity = if (i % 3 == 0) 1 else 0)
                    }
                    edit.putString("week:$date", Json.encodeToString(Week(date.toString(), meals)))
                }
                check(edit.commit())
                measure(size)
            }
        } finally {
            settings.edit().remove("last").commit()
            widgets.edit().putStringSet("accounts", accounts).commit()
            plan.edit().clear().commit()
        }
    }

    private fun measure(size: Int) {
        lateinit var model: PlanModel
        fun sample(label: String, action: (Int) -> Unit) {
            val times = List(25) { i ->
                val before = System.nanoTime()
                var synchronous = 0L
                instrumentation.runOnMainSync { synchronous = measureNanoTime { action(i) } }
                val timeout = SystemClock.elapsedRealtime() + 5000
                while (model.busy && SystemClock.elapsedRealtime() < timeout) LockSupport.parkNanos(100_000)
                check(!model.busy)
                instrumentation.runOnMainSync {
                    synchronous += measureNanoTime { check(model.dates().size == size) }
                }
                (System.nanoTime() - before) / 1000 to synchronous / 1000
            }.drop(6)
            val total = times.map { it.first }.sorted()[times.size / 2]
            val direct = times.map { it.second }.sorted()[times.size / 2]
            Log.i("ArchiveTest", "$size weeks $label median $total us, direct calls $direct us")
        }
        sample("startup") { model = PlanModel(app, Sessions { error("Offline only") }) }
        sample("switch") { model.load(start.minusWeeks(it % 2 + 1L)) }
        check(model.week?.start == start.minusWeeks(1).toString())
        sample("favorite") { model.put("rating:test", if (it % 2 == 0) "+" else "-") }
        check(model.preference("rating:test") == "+")
        runBlocking(PlanStore.io) { check(PlanStore(app, "synthetic-archive").preference("rating:test") == "+") }
    }
}
