package org.mensaplan.app

import android.content.SharedPreferences
import androidx.annotation.WorkerThread

// The KTX edit helper does not return the result of commit().
@WorkerThread
internal fun SharedPreferences.commitResult(change: SharedPreferences.Editor.() -> Unit): Boolean {
    try {
        val editor = edit()
        editor.change()
        return editor.commit()
    } catch (_: RuntimeException) {
        return false
    }
}

// Android publishes edits in memory even if writing the file fails. Restore only
// the affected keys so a later, unrelated edit cannot persist a failed change.
@WorkerThread
internal fun SharedPreferences.commitChecked(
    change: SharedPreferences.Editor.() -> Unit,
    restore: SharedPreferences.Editor.() -> Unit
): Boolean {
    if (commitResult(change)) return true
    commitResult(restore)
    return false
}

@WorkerThread
internal fun SharedPreferences.saveStudentMode(enabled: Boolean): Boolean {
    val previous = if (contains("student")) getBoolean("student", false) else null
    return commitChecked({ putBoolean("student", enabled) }, {
        if (previous == null) remove("student") else putBoolean("student", previous)
    })
}

@WorkerThread
internal fun SharedPreferences.saveRights(value: Set<StudentPermission>): Boolean {
    val previous = getStringSet("studentPermissions", null)?.toSet()
    return commitChecked({ putStringSet("studentPermissions", value.map { it.name }.toSet()) },
        { putStringSet("studentPermissions", previous) })
}

@WorkerThread
internal fun SharedPreferences.saveAppearance(value: Appearance): Boolean {
    val previous = getString("appearance", null)
    return commitChecked({ putString("appearance", value.name) }, { putString("appearance", previous) })
}
