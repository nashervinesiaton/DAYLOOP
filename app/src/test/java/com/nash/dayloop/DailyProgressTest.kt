package com.nash.dayloop

import com.nash.dayloop.ui.model.dailyProgressMilestoneAfterCompletion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyProgressTest {
    @Test
    fun fourScheduledTasksReachEachMilestoneAsTheyAreCompleted() {
        assertEquals(25, dailyProgressMilestoneAfterCompletion(0, 4))
        assertEquals(50, dailyProgressMilestoneAfterCompletion(1, 4))
        assertEquals(75, dailyProgressMilestoneAfterCompletion(2, 4))
        assertEquals(100, dailyProgressMilestoneAfterCompletion(3, 4))
    }

    @Test
    fun completionCrossingMultipleMilestonesCelebratesTheHighestReachedOne() {
        assertEquals(100, dailyProgressMilestoneAfterCompletion(2, 3))
    }

    @Test
    fun noMilestoneIsReturnedWhenProgressCannotIncrease() {
        assertNull(dailyProgressMilestoneAfterCompletion(0, 0))
        assertNull(dailyProgressMilestoneAfterCompletion(4, 4))
    }
}
