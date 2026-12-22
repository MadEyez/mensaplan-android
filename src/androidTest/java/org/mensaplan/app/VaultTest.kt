package org.mensaplan.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

@org.junit.FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
class VaultTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val alias = "vault-instrumentation-only"
    private val vault = LoginVault(context, alias)

    @Test fun aSaveForRestart() {
        vault.clear()
        vault.save("test-alpha", "synthetic-Ä&1")
        vault.save("test-beta", "synthetic-ß2")
        val stored = context.getSharedPreferences(alias, 0).all.toString()
        assertFalse(stored.contains("synthetic"))
        assertFalse(stored.contains("test-alpha"))
    }

    @Test fun bAfterRestart() {
        assertEquals(setOf("test-alpha", "test-beta"), vault.restore().toSet())
        assertEquals("synthetic-Ä&1", vault.password("test-alpha"))
        vault.remove("test-alpha")
        assertNull(vault.password("test-alpha"))
        assertEquals("synthetic-ß2", vault.password("test-beta"))
        vault.clear()
        assertTrue(vault.restore().isEmpty())
    }

    @Test fun tamperedEntryFailsClosed() {
        val store = LoginVault(context, "tamper-only")
        store.save("first", "synthetic")
        val prefs = context.getSharedPreferences("tamper-only", 0)
        prefs.edit().putString(accountId("second"), prefs.getString(accountId("first"), null)).commit()
        assertTrue(runCatching { store.password("second") }.exceptionOrNull() is VaultUnavailable)
        assertTrue(store.contains("second"))
        store.clear()
    }
}
