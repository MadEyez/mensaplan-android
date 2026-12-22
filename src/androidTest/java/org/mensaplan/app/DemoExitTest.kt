package org.mensaplan.app

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test

class DemoExitTest {
    private val ui = InstrumentationRegistry.getInstrumentation().uiAutomation

    private fun button(label: String, click: Boolean = false) {
        val deadline = SystemClock.elapsedRealtime() + 10000
        while (SystemClock.elapsedRealtime() < deadline) {
            val root = ui.rootInActiveWindow
            if (root != null) {
                val nodes = ArrayDeque<AccessibilityNodeInfo>()
                nodes.add(root)
                while (nodes.isNotEmpty()) {
                    val node = nodes.removeFirst()
                    val description = (node.text ?: node.contentDescription)?.toString()
                    if (node.isVisibleToUser && description in listOf(label, "Schließen")) {
                        val target = generateSequence(node) { it.parent }
                            .firstOrNull { it.isClickable && it.isEnabled } ?: continue
                        if (description == label) {
                            // Compose can replace the node during the screen transition.
                            if (!click || target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
                            break
                        }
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
                button("Offline-Demo ansehen", click = true)
                button("Demo beenden", click = true)
                button("Offline-Demo ansehen")
            }
        }
    }
}
