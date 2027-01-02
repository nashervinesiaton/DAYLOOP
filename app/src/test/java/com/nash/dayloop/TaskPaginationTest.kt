package com.nash.dayloop

import com.nash.dayloop.ui.components.taskPageCount
import com.nash.dayloop.ui.components.taskPageItems
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskPaginationTest {
    @Test
    fun pagesContainAtMostFiveItemsAndPreserveEveryItemInOrder() {
        val items = (1..12).toList()
        val pages = (0 until taskPageCount(items.size)).map { page ->
            taskPageItems(items, page)
        }

        assertEquals(3, pages.size)
        assertEquals(listOf(1, 2, 3, 4, 5), pages[0])
        assertEquals(listOf(6, 7, 8, 9, 10), pages[1])
        assertEquals(listOf(11, 12), pages[2])
        assertEquals(items, pages.flatten())
    }

    @Test
    fun emptyAndExactPageBoundariesProduceExpectedPageCounts() {
        assertEquals(0, taskPageCount(0))
        assertEquals(1, taskPageCount(5))
        assertEquals(2, taskPageCount(6))
        assertEquals(emptyList<Int>(), taskPageItems<Int>(emptyList(), 0))
    }
}
