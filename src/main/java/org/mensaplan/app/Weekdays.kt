package org.mensaplan.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private val allDays = DayOfWeek.entries.toSet()

internal fun encodeWeekdays(days: Set<DayOfWeek>) =
    DayOfWeek.entries.filter { it in days }.joinToString("") { it.value.toString() }

internal fun decodeWeekdays(value: String, legacyTuesday: String): Set<DayOfWeek> {
    if (value.isEmpty()) return if (legacyTuesday == "false") allDays - DayOfWeek.TUESDAY else allDays
    if (value.any { it !in '1'..'7' }) return allDays
    return value.mapTo(mutableSetOf()) { DayOfWeek.of(it.digitToInt()) }
}

internal fun PlanModel.visibleWeekdays() = decodeWeekdays(preference("weekdays"), preference("tuesday"))

@Composable
internal fun WeekdayDialog(current: Set<DayOfWeek>, dismiss: () -> Unit, apply: (Set<DayOfWeek>) -> Unit) {
    var draft by rememberSaveable(current) { mutableStateOf(encodeWeekdays(current)) }
    val selected = if (draft.isEmpty()) emptySet() else decodeWeekdays(draft, "")
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Wochentage") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Ausgeblendete Bestellungen bleiben bestehen.")
                DayOfWeek.entries.forEach { day ->
                    val checked = day in selected
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(checked, role = Role.Checkbox) {
                            draft = encodeWeekdays(if (it) selected + day else selected - day)
                        }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, onCheckedChange = null)
                        Spacer(Modifier.width(12.dp))
                        Text(day.getDisplayName(TextStyle.FULL, Locale.GERMAN))
                    }
                }
                TextButton({ draft = encodeWeekdays(allDays) }) { Text("Alle Tage") }
                if (selected.isEmpty()) Text("Wähle mindestens einen Tag.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton({ apply(selected) }, enabled = selected.isNotEmpty()) { Text("Übernehmen") } },
        dismissButton = { TextButton(dismiss) { Text("Abbrechen") } }
    )
}
