package org.mensaplan.app

import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Test

class CheckedPreferencesTest {
    private class FailingPreferences(
        initial: Map<String, Any?> = emptyMap(),
        var failNextCommit: Boolean = false
    ) : SharedPreferences {
        private val data = initial.toMutableMap()
        var commitCalls = 0
            private set
        var applyCalls = 0
            private set

        override fun getAll(): MutableMap<String, *> = HashMap(data)
        override fun getString(key: String, defValue: String?) = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defValues: MutableSet<String>?) =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String, defValue: Int) = data[key] as? Int ?: defValue
        override fun getLong(key: String, defValue: Long) = data[key] as? Long ?: defValue
        override fun getFloat(key: String, defValue: Float) = data[key] as? Float ?: defValue
        override fun getBoolean(key: String, defValue: Boolean) = data[key] as? Boolean ?: defValue
        override fun contains(key: String) = key in data
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private var clearAll = false
            private val updates = linkedMapOf<String, Any?>()

            override fun putString(key: String, value: String?) = apply { updates[key] = value }
            override fun putStringSet(key: String, values: MutableSet<String>?) =
                apply { updates[key] = values?.toSet() }
            override fun putInt(key: String, value: Int) = apply { updates[key] = value }
            override fun putLong(key: String, value: Long) = apply { updates[key] = value }
            override fun putFloat(key: String, value: Float) = apply { updates[key] = value }
            override fun putBoolean(key: String, value: Boolean) = apply { updates[key] = value }
            override fun remove(key: String) = apply { updates[key] = null }
            override fun clear() = apply { clearAll = true }

            private fun applyInMemory() {
                if (clearAll) data.clear()
                for ((key, value) in updates) {
                    if (value == null) data.remove(key) else data[key] = value
                }
            }

            override fun commit(): Boolean {
                commitCalls++
                applyInMemory()
                if (failNextCommit) {
                    failNextCommit = false
                    return false
                }
                return true
            }

            override fun apply() {
                applyCalls++
                applyInMemory()
            }
        }
    }

    @Test fun commitCheckedRollsBackSynchronouslyWithoutApply() {
        val prefs = FailingPreferences(mapOf("appearance" to Appearance.DARK.name), failNextCommit = true)
        assertFalse(prefs.saveAppearance(Appearance.LIGHT))
        assertEquals(Appearance.DARK.name, prefs.getString("appearance", null))
        assertEquals(2, prefs.commitCalls)
        assertEquals(0, prefs.applyCalls)
    }

    @Test fun saveRightsRollsBackPreviousSetOnFailure() {
        val initial = setOf(StudentPermission.RATE.name)
        val prefs = FailingPreferences(mapOf("studentPermissions" to initial), failNextCommit = true)
        assertFalse(prefs.saveRights(setOf(StudentPermission.ORDER)))
        assertEquals(initial, prefs.getStringSet("studentPermissions", null))
        assertEquals(2, prefs.commitCalls)
        assertEquals(0, prefs.applyCalls)
    }

    @Test fun loginVaultClearRollbackIgnoresNonStringEntries() {
        val prefs = FailingPreferences(
            mapOf("valid-id" to "cipher-text", "corrupt-int" to 42),
            failNextCommit = true
        )
        val vault = LoginVault(prefs, "test-alias")
        assertFalse(vault.clear())
        assertEquals("cipher-text", prefs.getString("valid-id", null))
        assertFalse(prefs.contains("corrupt-int"))
        assertEquals(2, prefs.commitCalls)
        assertEquals(0, prefs.applyCalls)
    }
}
