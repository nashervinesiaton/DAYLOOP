package com.nash.dayloop

import com.nash.dayloop.ui.settings.DayloopAppInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class DayloopAppInfoTest {

    @Test
    fun formatsVersionNameAndBuildNumber() {
        val info = DayloopAppInfo(
            appName = "DAYLOOP",
            versionName = "1.0",
            versionCode = 1L,
            packageName = "com.nash.dayloop"
        )
        assertEquals("1.0 (1)", info.formattedVersion("Unavailable"))
    }

    @Test
    fun omitsVersionCodeWhenZeroOrNegative() {
        val info = DayloopAppInfo(
            appName = "DAYLOOP",
            versionName = "2.1.0",
            versionCode = 0L,
            packageName = "com.nash.dayloop"
        )
        assertEquals("2.1.0", info.formattedVersion("Unavailable"))
    }

    @Test
    fun returnsUnavailableWhenVersionNameIsBlank() {
        val info = DayloopAppInfo(
            appName = "DAYLOOP",
            versionName = "  ",
            versionCode = 5L,
            packageName = "com.nash.dayloop"
        )
        assertEquals("Unavailable", info.formattedVersion("Unavailable"))
    }
}
