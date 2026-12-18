package org.mensaplan.app

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test

class DemoExitTest {
    private val ui = InstrumentationRegistry.getInstrumentation().uiAutomation

    private fun button(label: String): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + 10000
        while (SystemClock.elapsedRealtime() < deadline) {
            val root = ui.rootInActiveWindow
            if (root != null) {
                val nodes = ArrayDeque<AccessibilityNodeInfo>()
                nodes.add(root)
                while (nodes.isNotEmpty()) {
                    val node = nodes.removeFirst()
                    if (node.isVisibleToUser && node.text?.toString() in listOf(label, "Schließen")) {
                        val target = generateSequence(node) { it.parent }
                            .firstOrNull { it.isClickable && it.isEnabled } ?: continue
                        if (node.text.toString() == label) return target
                        // Dismiss the first-run tour on a fresh emulator.
                        target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        break
                    }
                    for (i in 0 until node.childCount) node.getChild(i)?.let(nodes::add)
                }
            }
            SystemClock.sleep(100)
        }
        error("Button missing: $label")
    }

    @Test fun demoReturnsToLoginTwice() {
        ActivityScenario.launch(MainActivity::class.java).use {
            repeat(2) {
                check(button("Offline-Demo ansehen").performAction(AccessibilityNodeInfo.ACTION_CLICK))
                check(button("Demo beenden").performAction(AccessibilityNodeInfo.ACTION_CLICK))
                button("Offline-Demo ansehen")
            }
        }
    }
}
