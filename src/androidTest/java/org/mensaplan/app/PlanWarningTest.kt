package org.mensaplan.app

import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class PlanWarningTest {
    @Test fun offlineStudentSeesBothWarningsWithoutPrices() = checkWarnings(legacy = false)

    @Test fun legacyPlanShowsUnknownTimeInsteadOfAnInventedDate() = checkWarnings(legacy = true)

    private fun checkWarnings(legacy: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val settings = context.getSharedPreferences("settings", 0)
        val account = "synthetic-warning-test"
        val widgets = context.getSharedPreferences("widgets", 0)
        val originalAccounts = widgets.getStringSet("accounts", null)
        val plan = context.getSharedPreferences("plan-$account", 0)
        check(!settings.contains("last") && !settings.contains("student") && plan.all.isEmpty())
        val start = initialWeek(today())
        val meals = listOf(0L, 1L).map {
            Meal(start.plusDays(it).toString(), "1", "Testessen", true, price = "4,20 €")
        }
        val week = Week(start.toString(), meals, "10,00 €", System.currentTimeMillis() - 49 * 3600000L)
        try {
            val json = if (legacy) """{"start":"$start","meals":${Json.encodeToString(meals)}}"""
                else Json.encodeToString(week)
            plan.edit().putString("week:$start", json).putString("weekdays", "1").commit()
            settings.edit().putString("last", account).putBoolean("student", true).commit()
            ActivityScenario.launch(MainActivity::class.java).use {
                val deadline = SystemClock.elapsedRealtime() + 10000
                while (SystemClock.elapsedRealtime() < deadline) {
                    val root = instrumentation.uiAutomation.rootInActiveWindow
                    if (root != null) {
                        val labels = mutableListOf<String>()
                        val nodes = ArrayDeque<android.view.accessibility.AccessibilityNodeInfo>()
                        nodes.add(root)
                        while (nodes.isNotEmpty()) {
                            val node = nodes.removeFirst()
                            if (node.isVisibleToUser) node.text?.let { labels.add(it.toString()) }
                            for (i in 0 until node.childCount) node.getChild(i)?.let(nodes::add)
                        }
                        fun shown(text: String) = labels.any { text in it }
                        val expected = if (legacy) "Stand unbekannt" else "48 Stunden"
                        if (shown(expected) && shown("Filter ändern") && shown("Testessen")) {
                            if (legacy) check(!shown("48 Stunden") && !shown("Gespeichert "))
                            check(!shown("€"))
                            return
                        }
                    }
                    SystemClock.sleep(100)
                }
                error("Missing offline plan warnings")
            }
        } finally {
            settings.edit().remove("last").remove("student").commit()
            plan.edit().clear().commit()
            widgets.edit().putStringSet("accounts", originalAccounts).commit()
        }
    }
}
