package org.mensaplan.app

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekdaysTest {
    private val all = DayOfWeek.entries.toSet()

    @Test fun previousTuesdaySettingIsOnlyUsedBeforeFirstSave() {
        assertEquals(all, decodeWeekdays("", ""))
        assertEquals(all, decodeWeekdays("", "true"))
        assertEquals(all - DayOfWeek.TUESDAY, decodeWeekdays("", "false"))
        assertEquals(all, decodeWeekdays(encodeWeekdays(all), "false"))
        assertEquals(all, decodeWeekdays("0", "false"))
    }

    @Test fun everyNonEmptySelectionSurvivesReload() {
        for (mask in 1..127) {
            val selection = all.filterTo(mutableSetOf()) { mask and (1 shl it.ordinal) != 0 }
            assertEquals(selection, decodeWeekdays(encodeWeekdays(selection), "false"))
        }
    }
}
