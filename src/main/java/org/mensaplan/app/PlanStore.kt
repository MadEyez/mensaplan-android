package org.mensaplan.app

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.WorkerThread
import androidx.core.content.edit
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// One immutable account binding per reader/writer. The widget only needs individual
// keys, so opening a store does not enumerate or deserialize the archive.
internal class PlanStore(context: Context, val id: String) {
    private val entries = context.getSharedPreferences("plan-$id", Context.MODE_PRIVATE)

    companion object {
        // Queue quick preference edits in order, also across switches and erasure.
        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        val io = Dispatchers.IO.limitedParallelism(1)
    }

    @WorkerThread
    fun week(start: LocalDate): Week? {
        return runCatching {
            val json = entries.getString("week:$start", null) ?: return null
            Json.decodeFromString<Week>(json).takeIf { it.start == start.toString() }
        }.getOrNull()
    }

    @WorkerThread
    fun preference(key: String) = entries.getString(key, "").orEmpty()

    class Index(val dates: List<LocalDate>, val preferences: MutableMap<String, String>)

    @WorkerThread
    fun index(): Index {
        val dates = mutableListOf<LocalDate>()
        val preferences = mutableMapOf<String, String>()
        for ((key, value) in entries.all) {
            if (value !is String) continue
            if (key.startsWith("week:")) {
                runCatching { LocalDate.parse(key.substringAfter(':')) }.getOrNull()?.let(dates::add)
            } else preferences[key] = value
        }
        dates.sort()
        return Index(dates, preferences)
    }

    @WorkerThread
    fun put(key: String, value: String) {
        require(!key.startsWith("week:"))
        entries.edit { putString(key, value) }
    }

    private fun SharedPreferences.Editor.putWeek(week: Week) {
        putString("week:${week.start}", Json.encodeToString(week))
    }

    // A confirmed or unresolved change must reach disk before the task ends.
    @WorkerThread
    fun save(week: Week): Boolean = entries.commitResult { putWeek(week) }

    class ImportFailed : Exception()

    @WorkerThread
    fun importWeek(start: LocalDate, data: Week, first: LocalDate): Week? {
        require(data.start == start.toString())
        val merged = data.takeIf { it.meals.isNotEmpty() }?.preserve(week(start), keepMissing = true)
        // The resume marker must never be ahead of the actual week.
        val previous = entries.getString("week:$start", null)
        val marker = entries.getString("done:$start", null)
        val saved = entries.commitChecked({
            if (merged != null) putWeek(merged)
            putString("done:$start", first.toString())
        }, {
            putString("week:$start", previous)
            putString("done:$start", marker)
        })
        if (!saved) throw ImportFailed()
        return merged
    }

    @WorkerThread
    fun clear() = entries.commitResult { clear() }
}

internal fun List<LocalDate>.including(start: LocalDate): List<LocalDate> {
    val index = binarySearch(start)
    return if (index >= 0) this else toMutableList().apply { add(-index - 1, start) }
}
