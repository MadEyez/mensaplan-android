package org.mensaplan.app

import android.app.Application
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class StudentAccessTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as Application

    private fun load(): PlanModel {
        lateinit var model: PlanModel
        instrumentation.runOnMainSync { model = PlanModel(app) }
        val timeout = SystemClock.elapsedRealtime() + 5000
        while (model.busy && SystemClock.elapsedRealtime() < timeout) SystemClock.sleep(25)
        check(!model.busy)
        return model
    }

    private fun result(call: ((String?) -> Unit) -> Unit): String? {
        val done = CountDownLatch(1)
        var message: String? = null
        instrumentation.runOnMainSync { call { message = it; done.countDown() } }
        assertTrue(done.await(5, TimeUnit.SECONDS))
        instrumentation.waitForIdleSync()
        return message
    }

    @Test fun lockoutIsSharedAcrossDialogsAndSurvivesReload() {
        val prefs = app.getSharedPreferences("settings", 0)
        val vault = LoginVault(app, "student-pin-v1")
        val keys = listOf("student", "pinFailures", "pinUntil", "pinBoot", "pinElapsedUntil", "studentPermissions")
        check(keys.none { prefs.contains(it) } && !vault.contains("student") && !prefs.contains("last"))
        try {
            val model = load()
            val rights = setOf(StudentPermission.CHANGE)
            assertNull(result { done -> model.savePermissions(rights) { done(null) } })
            assertNull(result { model.verifyStudentPin("01234", "01234", false, it) })
            assertTrue(model.student)
            assertNull(result { model.changeStudentPin("01234", "12345", "12345", it) })
            assertEquals(rights, model.permissions)
            assertNotNull(result { model.verifyStudentPin("01234", "", true, it) })
            assertNull(result { model.verifyStudentPin("12345", "", true, it) })
            assertEquals(0, model.attempts.failures)
            val generation = model.accessGeneration
            instrumentation.runOnMainSync { model.lockStudentAccess() }
            assertTrue(model.accessGeneration > generation)
            repeat(2) { assertNotNull(result { model.verifyStudentPin("00000", "", true, it) }) }
            assertNotNull(result { model.changeStudentPin("00000", "22222", "22222", it) })
            val reloaded = load()
            assertTrue(reloaded.student)
            assertEquals(rights, reloaded.permissions)
            assertEquals(3, reloaded.attempts.failures)
            assertNotNull(result { reloaded.verifyStudentPin("12345", "", true, it) })
            assertNotNull(result { reloaded.changeStudentPin("12345", "22222", "22222", it) })
            assertEquals(model.attempts, reloaded.attempts)
        } finally {
            vault.remove("student")
            val edit = prefs.edit()
            keys.forEach { edit.remove(it) }
            edit.commit()
        }
    }
}
