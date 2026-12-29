package com.nash.dayloop.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lucide-style stroke vector icon set (24dp viewport, 1.9dp stroke, rounded caps/joins)
 * kept in pure Compose to preserve consistent styling without extra dependencies.
 */
object DayloopIcons {

    private fun lucideIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.9f,
        fillColor: Color? = null,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = fillColor?.let { SolidColor(it) },
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    val Home: ImageVector by lazy {
        lucideIcon("Home") {
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                close()
            }
            strokePath {
                moveTo(9f, 21f)
                verticalLineTo(13.5f)
                arcTo(1f, 1f, 0f, false, true, 10f, 12.5f)
                horizontalLineTo(14f)
                arcTo(1f, 1f, 0f, false, true, 15f, 13.5f)
                verticalLineTo(21f)
            }
        }
    }

    val Tasks: ImageVector by lazy {
        lucideIcon("Tasks") {
            strokePath {
                moveTo(3.5f, 6.5f)
                lineTo(5.5f, 8.5f)
                lineTo(9f, 4.5f)
            }
            strokePath {
                moveTo(3.5f, 13.5f)
                lineTo(5.5f, 15.5f)
                lineTo(9f, 11.5f)
            }
            strokePath {
                moveTo(12f, 6.5f)
                horizontalLineTo(20.5f)
            }
            strokePath {
                moveTo(12f, 13.5f)
                horizontalLineTo(20.5f)
            }
            strokePath {
                moveTo(4f, 19.5f)
                horizontalLineTo(20.5f)
            }
        }
    }

    val Planner: ImageVector by lazy {
        lucideIcon("Planner") {
            strokePath {
                moveTo(5f, 5f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 7f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 5f)
                close()
            }
            strokePath { moveTo(16f, 2.8f); verticalLineTo(6.5f) }
            strokePath { moveTo(8f, 2.8f); verticalLineTo(6.5f) }
            strokePath { moveTo(3f, 10f); horizontalLineTo(21f) }
            strokePath { moveTo(8f, 14.5f); horizontalLineTo(8.01f) }
            strokePath { moveTo(12f, 14.5f); horizontalLineTo(12.01f) }
            strokePath { moveTo(16f, 14.5f); horizontalLineTo(16.01f) }
            strokePath { moveTo(8f, 17.5f); horizontalLineTo(8.01f) }
            strokePath { moveTo(12f, 17.5f); horizontalLineTo(12.01f) }
        }
    }

    val Insights: ImageVector by lazy {
        lucideIcon("Insights") {
            strokePath {
                moveTo(3.5f, 17f)
                lineTo(9.5f, 11f)
                lineTo(13.5f, 15f)
                lineTo(20.5f, 7.5f)
            }
            strokePath {
                moveTo(15f, 7.5f)
                horizontalLineTo(20.5f)
                verticalLineTo(13f)
            }
            strokePath {
                moveTo(3.5f, 20.5f)
                horizontalLineTo(20.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        lucideIcon("Settings") {
            strokePath {
                moveTo(12f, 15f)
                arcTo(3f, 3f, 0f, true, false, 12f, 9f)
                arcTo(3f, 3f, 0f, true, false, 12f, 15f)
                close()
            }
            strokePath {
                moveTo(19.4f, 15f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.73f, 16.82f)
                lineTo(19.79f, 16.88f)
                arcTo(2f, 2f, 0f, true, true, 16.96f, 19.71f)
                lineTo(16.9f, 19.65f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15.08f, 19.32f)
                arcTo(1.65f, 1.65f, 0f, false, false, 14.08f, 20.83f)
                verticalLineTo(21f)
                arcTo(2f, 2f, 0f, true, true, 10.08f, 21f)
                verticalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 9f, 19.4f)
                arcTo(1.65f, 1.65f, 0f, false, false, 7.18f, 19.73f)
                lineTo(7.12f, 19.79f)
                arcTo(2f, 2f, 0f, true, true, 4.29f, 16.96f)
                lineTo(4.35f, 16.9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.68f, 15.08f)
                arcTo(1.65f, 1.65f, 0f, false, false, 3.17f, 14.08f)
                horizontalLineTo(3f)
                arcTo(2f, 2f, 0f, true, true, 3f, 10.08f)
                horizontalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.6f, 9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.27f, 7.18f)
                lineTo(4.21f, 7.12f)
                arcTo(2f, 2f, 0f, true, true, 7.04f, 4.29f)
                lineTo(7.1f, 4.35f)
                arcTo(1.65f, 1.65f, 0f, false, false, 8.92f, 4.68f)
                horizontalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 10f, 3.17f)
                verticalLineTo(3f)
                arcTo(2f, 2f, 0f, true, true, 14f, 3f)
                verticalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15f, 4.6f)
                arcTo(1.65f, 1.65f, 0f, false, false, 16.82f, 4.27f)
                lineTo(16.88f, 4.21f)
                arcTo(2f, 2f, 0f, true, true, 19.71f, 7.04f)
                lineTo(19.65f, 7.1f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.32f, 8.92f)
                verticalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 20.83f, 10f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, true, true, 21f, 14f)
                horizontalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.4f, 15f)
                close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        lucideIcon("Sun") {
            strokePath {
                moveTo(12f, 2f)
                verticalLineTo(4f)
                moveTo(12f, 20f)
                verticalLineTo(22f)
                moveTo(4.93f, 4.93f)
                lineTo(6.34f, 6.34f)
                moveTo(17.66f, 17.66f)
                lineTo(19.07f, 19.07f)
                moveTo(2f, 12f)
                horizontalLineTo(4f)
                moveTo(20f, 12f)
                horizontalLineTo(22f)
                moveTo(4.93f, 19.07f)
                lineTo(6.34f, 17.66f)
                moveTo(17.66f, 6.34f)
                lineTo(19.07f, 4.93f)
            }
            strokePath {
                moveTo(12f, 18f)
                arcTo(6f, 6f, 0f, false, true, 12f, 6f)
                arcTo(6f, 6f, 0f, false, true, 12f, 18f)
                close()
            }
        }
    }

    val Moon: ImageVector by lazy {
        lucideIcon("Moon") {
            strokePath {
                moveTo(20.5f, 14.2f)
                arcTo(8.5f, 8.5f, 0f, true, true, 9.8f, 3.5f)
                arcTo(6.5f, 6.5f, 0f, false, false, 20.5f, 14.2f)
                close()
            }
        }
    }

    val Monitor: ImageVector by lazy {
        lucideIcon("Monitor") {
            strokePath {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                verticalLineTo(16f)
                arcTo(2f, 2f, 0f, false, true, 19f, 18f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 16f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 5f, 4f)
                close()
            }
            strokePath {
                moveTo(12f, 18f)
                verticalLineTo(21f)
                moveTo(8f, 21f)
                horizontalLineTo(16f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        lucideIcon("Bell") {
            strokePath {
                moveTo(18f, 8f)
                arcTo(6f, 6f, 0f, false, false, 6f, 8f)
                verticalLineTo(11f)
                arcTo(4f, 4f, 0f, false, true, 4f, 15f)
                horizontalLineTo(20f)
                arcTo(4f, 4f, 0f, false, true, 18f, 11f)
                verticalLineTo(8f)
            }
            strokePath {
                moveTo(10f, 19f)
                arcTo(2f, 2f, 0f, false, false, 14f, 19f)
            }
        }
    }

    val Sparkle: ImageVector by lazy {
        lucideIcon("Sparkle") {
            strokePath(strokeWidth = 1.8f, fillColor = Color.Black) {
                moveTo(12f, 3f)
                curveTo(12.6f, 8.1f, 15.9f, 11.4f, 21f, 12f)
                curveTo(15.9f, 12.6f, 12.6f, 15.9f, 12f, 21f)
                curveTo(11.4f, 15.9f, 8.1f, 12.6f, 3f, 12f)
                curveTo(8.1f, 11.4f, 11.4f, 8.1f, 12f, 3f)
                close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        lucideIcon("Clock") {
            strokePath {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                close()
            }
            strokePath {
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val Bolt: ImageVector by lazy {
        lucideIcon("Bolt") {
            strokePath {
                moveTo(13f, 2.5f)
                lineTo(4.5f, 13.5f)
                horizontalLineTo(11.5f)
                lineTo(10.5f, 21.5f)
                lineTo(19.5f, 10.5f)
                horizontalLineTo(12.5f)
                close()
            }
        }
    }

    val Target: ImageVector by lazy {
        lucideIcon("Target") {
            strokePath {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                close()
            }
            strokePath {
                moveTo(12f, 17f)
                arcTo(5f, 5f, 0f, true, false, 12f, 7f)
                arcTo(5f, 5f, 0f, true, false, 12f, 17f)
                close()
            }
            strokePath {
                moveTo(12f, 12.1f)
                verticalLineTo(12f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucideIcon("ArrowRight") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
            strokePath(strokeWidth = 2.0f) {
                moveTo(13f, 6f)
                lineTo(19f, 12f)
                lineTo(13f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("Check") {
            strokePath(strokeWidth = 2.4f) {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17.3f)
                lineTo(19.2f, 7f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon("ChevronRight") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lucideIcon("ChevronLeft") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucideIcon("ChevronDown") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val User: ImageVector by lazy {
        lucideIcon("User") {
            strokePath {
                moveTo(12f, 11.5f)
                arcTo(4f, 4f, 0f, true, false, 12f, 3.5f)
                arcTo(4f, 4f, 0f, true, false, 12f, 11.5f)
                close()
            }
            strokePath {
                moveTo(4.5f, 20.5f)
                curveTo(4.5f, 16.8f, 7.8f, 14.5f, 12f, 14.5f)
                curveTo(16.2f, 14.5f, 19.5f, 16.8f, 19.5f, 20.5f)
            }
        }
    }

    val CalendarSmall: ImageVector by lazy {
        lucideIcon("CalendarSmall") {
            strokePath(strokeWidth = 1.8f) {
                moveTo(5f, 5.5f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 7.5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(7.5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 5.5f)
                close()
            }
            strokePath(strokeWidth = 1.8f) { moveTo(8f, 3f); verticalLineTo(6.5f) }
            strokePath(strokeWidth = 1.8f) { moveTo(16f, 3f); verticalLineTo(6.5f) }
            strokePath(strokeWidth = 1.8f) { moveTo(3f, 10f); horizontalLineTo(21f) }
        }
    }

    val Search: ImageVector by lazy {
        lucideIcon("Search") {
            strokePath {
                moveTo(11f, 19f)
                arcTo(8f, 8f, 0f, true, false, 11f, 3f)
                arcTo(8f, 8f, 0f, true, false, 11f, 19f)
                close()
            }
            strokePath {
                moveTo(21f, 21f)
                lineTo(16.7f, 16.7f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        lucideIcon("Plus") {
            strokePath(strokeWidth = 2.1f) { moveTo(12f, 5f); verticalLineTo(19f) }
            strokePath(strokeWidth = 2.1f) { moveTo(5f, 12f); horizontalLineTo(19f) }
        }
    }

    val Close: ImageVector by lazy {
        lucideIcon("Close") {
            strokePath(strokeWidth = 2.0f) { moveTo(18f, 6f); lineTo(6f, 18f) }
            strokePath(strokeWidth = 2.0f) { moveTo(6f, 6f); lineTo(18f, 18f) }
        }
    }

    val Edit: ImageVector by lazy {
        lucideIcon("Edit") {
            strokePath {
                moveTo(12f, 20f)
                horizontalLineTo(21f)
            }
            strokePath {
                moveTo(16.5f, 3.5f)
                arcTo(2.12f, 2.12f, 0f, false, true, 19.5f, 6.5f)
                lineTo(7f, 19f)
                lineTo(3f, 20f)
                lineTo(4f, 16f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        lucideIcon("Trash") {
            strokePath { moveTo(3f, 6f); horizontalLineTo(21f) }
            strokePath {
                moveTo(19f, 6f)
                lineTo(18.2f, 19.2f)
                arcTo(2f, 2f, 0f, false, true, 16.2f, 21f)
                horizontalLineTo(7.8f)
                arcTo(2f, 2f, 0f, false, true, 5.8f, 19.2f)
                lineTo(5f, 6f)
            }
            strokePath {
                moveTo(8.5f, 6f)
                verticalLineTo(4f)
                arcTo(1f, 1f, 0f, false, true, 9.5f, 3f)
                horizontalLineTo(14.5f)
                arcTo(1f, 1f, 0f, false, true, 15.5f, 4f)
                verticalLineTo(6f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        lucideIcon("Sort") {
            strokePath { moveTo(3f, 6f); horizontalLineTo(15f) }
            strokePath { moveTo(3f, 12f); horizontalLineTo(11f) }
            strokePath { moveTo(3f, 18f); horizontalLineTo(7f) }
            strokePath { moveTo(18f, 7f); verticalLineTo(18f) }
            strokePath { moveTo(15f, 15f); lineTo(18f, 18f); lineTo(21f, 15f) }
        }
    }

    val Flag: ImageVector by lazy {
        lucideIcon("Flag") {
            strokePath { moveTo(5f, 21f); verticalLineTo(4f) }
            strokePath {
                moveTo(5f, 5f)
                horizontalLineTo(18.5f)
                lineTo(15.8f, 9.5f)
                lineTo(18.5f, 14f)
                horizontalLineTo(5f)
            }
        }
    }
}
