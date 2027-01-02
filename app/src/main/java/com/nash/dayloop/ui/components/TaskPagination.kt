package com.nash.dayloop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.theme.DayloopTheme

@Composable
internal fun TaskPaginationControls(
    page: Int,
    pageCount: Int,
    itemCount: Int,
    onPageChange: (Int) -> Unit
) {
    val colors = DayloopTheme.colors
    val firstItem = page * TASKS_PER_PAGE + 1
    val lastItem = minOf((page + 1) * TASKS_PER_PAGE, itemCount)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            onClick = { onPageChange(page - 1) },
            enabled = page > 0
        ) {
            Text("Previous")
        }
        Text(
            text = "$firstItem-$lastItem of $itemCount",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        TextButton(
            onClick = { onPageChange(page + 1) },
            enabled = page < pageCount - 1
        ) {
            Text("Next")
        }
    }
}

internal fun taskPageCount(itemCount: Int): Int =
    (itemCount + TASKS_PER_PAGE - 1) / TASKS_PER_PAGE

internal fun <T> taskPageItems(items: List<T>, page: Int): List<T> =
    items.drop(page * TASKS_PER_PAGE).take(TASKS_PER_PAGE)

internal const val TASKS_PER_PAGE = 5
