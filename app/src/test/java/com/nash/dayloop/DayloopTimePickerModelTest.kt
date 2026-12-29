package com.nash.dayloop

import com.nash.dayloop.ui.components.displayHourFor
import com.nash.dayloop.ui.components.hourOfDayFromSelection
import org.junit.Assert.assertEquals
import org.junit.Test

class DayloopTimePickerModelTest {
    @Test
    fun twelveHourDisplayPreservesMidnightAndNoon() {
        assertEquals(12, displayHourFor(0, is24Hour = false))
        assertEquals(12, displayHourFor(12, is24Hour = false))
        assertEquals(11, displayHourFor(23, is24Hour = false))
    }

    @Test
    fun twelveHourSelectionConvertsAmAndPmCorrectly() {
        assertEquals(0, hourOfDayFromSelection(12, isPm = false, is24Hour = false))
        assertEquals(12, hourOfDayFromSelection(12, isPm = true, is24Hour = false))
        assertEquals(23, hourOfDayFromSelection(11, isPm = true, is24Hour = false))
    }

    @Test
    fun twentyFourHourSelectionKeepsTheSelectedHour() {
        assertEquals(0, hourOfDayFromSelection(0, isPm = false, is24Hour = true))
        assertEquals(23, hourOfDayFromSelection(23, isPm = false, is24Hour = true))
    }
}
