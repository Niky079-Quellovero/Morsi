package it.morsi.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimal stroke-based icons used across Morsi so the app stays free of
 * extra icon library dependencies while keeping a consistent visual weight.
 */
object MorsiIcons {

    val Plus: ImageVector by lazy {
        strokeIcon(name = "MorsiPlus", strokeWidth = 2f) {
            moveTo(12f, 5f)
            lineTo(12f, 19f)
            moveTo(5f, 12f)
            lineTo(19f, 12f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon(name = "MorsiClose", strokeWidth = 2f) {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon(name = "MorsiChevronLeft", strokeWidth = 2f) {
            moveTo(14.5f, 6f)
            lineTo(8.5f, 12f)
            lineTo(14.5f, 18f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon(name = "MorsiChevronRight", strokeWidth = 2f) {
            moveTo(9.5f, 6f)
            lineTo(15.5f, 12f)
            lineTo(9.5f, 18f)
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon(name = "MorsiCalendar") {
            moveTo(4f, 6.5f)
            lineTo(20f, 6.5f)
            lineTo(20f, 19.5f)
            lineTo(4f, 19.5f)
            close()
            moveTo(4f, 10.5f)
            lineTo(20f, 10.5f)
            moveTo(8f, 4f)
            lineTo(8f, 7.5f)
            moveTo(16f, 4f)
            lineTo(16f, 7.5f)
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon(name = "MorsiSearch") {
            moveTo(16.5f, 11f)
            arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5.5f, 11f)
            arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16.5f, 11f)
            close()
            moveTo(15f, 15f)
            lineTo(19.5f, 19.5f)
        }
    }

    val StarOutline: ImageVector by lazy {
        strokeIcon(name = "MorsiStarOutline") {
            moveTo(12f, 3.8f)
            lineTo(14.6f, 9f)
            lineTo(20.3f, 9.8f)
            lineTo(16.2f, 13.8f)
            lineTo(17.1f, 19.5f)
            lineTo(12f, 16.8f)
            lineTo(6.9f, 19.5f)
            lineTo(7.8f, 13.8f)
            lineTo(3.7f, 9.8f)
            lineTo(9.4f, 9f)
            close()
        }
    }

    val StarFilled: ImageVector by lazy {
        filledIcon(name = "MorsiStarFilled") {
            moveTo(12f, 3.8f)
            lineTo(14.6f, 9f)
            lineTo(20.3f, 9.8f)
            lineTo(16.2f, 13.8f)
            lineTo(17.1f, 19.5f)
            lineTo(12f, 16.8f)
            lineTo(6.9f, 19.5f)
            lineTo(7.8f, 13.8f)
            lineTo(3.7f, 9.8f)
            lineTo(9.4f, 9f)
            close()
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon(name = "MorsiEdit") {
            moveTo(4f, 20f)
            lineTo(8f, 19f)
            lineTo(18.5f, 8.5f)
            lineTo(15.5f, 5.5f)
            lineTo(5f, 16f)
            close()
            moveTo(13.8f, 7.2f)
            lineTo(16.8f, 10.2f)
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon(name = "MorsiTrash") {
            moveTo(5f, 7f)
            lineTo(19f, 7f)
            moveTo(9f, 7f)
            lineTo(9.5f, 4.5f)
            lineTo(14.5f, 4.5f)
            lineTo(15f, 7f)
            moveTo(7f, 7f)
            lineTo(7.8f, 19.5f)
            lineTo(16.2f, 19.5f)
            lineTo(17f, 7f)
            moveTo(10.5f, 10.5f)
            lineTo(10.5f, 16f)
            moveTo(13.5f, 10.5f)
            lineTo(13.5f, 16f)
        }
    }

    val Bolt: ImageVector by lazy {
        strokeIcon(name = "MorsiBolt") {
            moveTo(13f, 3.5f)
            lineTo(6f, 13f)
            lineTo(11.5f, 13f)
            lineTo(10.5f, 20.5f)
            lineTo(18f, 10.5f)
            lineTo(12.5f, 10.5f)
            close()
        }
    }

    val Recipe: ImageVector by lazy {
        strokeIcon(name = "MorsiRecipe") {
            moveTo(5.5f, 4.5f)
            lineTo(18.5f, 4.5f)
            lineTo(18.5f, 19.5f)
            lineTo(5.5f, 19.5f)
            close()
            moveTo(8.5f, 9f)
            lineTo(15.5f, 9f)
            moveTo(8.5f, 12.5f)
            lineTo(15.5f, 12.5f)
            moveTo(8.5f, 16f)
            lineTo(12.5f, 16f)
        }
    }

    val NavDiary: ImageVector by lazy {
        strokeIcon(name = "MorsiNavDiary") {
            moveTo(5f, 4.5f)
            lineTo(19f, 4.5f)
            lineTo(19f, 19.5f)
            lineTo(5f, 19.5f)
            close()
            moveTo(8.5f, 4.5f)
            lineTo(8.5f, 19.5f)
            moveTo(11.5f, 9.5f)
            lineTo(16f, 9.5f)
            moveTo(11.5f, 13f)
            lineTo(15f, 13f)
        }
    }

    val NavFoods: ImageVector by lazy {
        strokeIcon(name = "MorsiNavFoods") {
            moveTo(12f, 8f)
            curveTo(8.5f, 7.2f, 5.5f, 10f, 6f, 14f)
            curveTo(6.4f, 17.2f, 9f, 20f, 11.2f, 19.6f)
            curveTo(11.7f, 19.5f, 12.3f, 19.5f, 12.8f, 19.6f)
            curveTo(15f, 20f, 17.6f, 17.2f, 18f, 14f)
            curveTo(18.5f, 10f, 15.5f, 7.2f, 12f, 8f)
            close()
            moveTo(12f, 8f)
            curveTo(12f, 6f, 13.2f, 4.5f, 15f, 4f)
        }
    }

    val NavStats: ImageVector by lazy {
        strokeIcon(name = "MorsiNavStats") {
            moveTo(5f, 19f)
            lineTo(19f, 19f)
            moveTo(7.5f, 16f)
            lineTo(7.5f, 12f)
            moveTo(12f, 16f)
            lineTo(12f, 7f)
            moveTo(16.5f, 16f)
            lineTo(16.5f, 10f)
        }
    }

    val NavSettings: ImageVector by lazy {
        strokeIcon(name = "MorsiNavSettings") {
            moveTo(4.5f, 7.5f)
            lineTo(19.5f, 7.5f)
            moveTo(4.5f, 12f)
            lineTo(19.5f, 12f)
            moveTo(4.5f, 16.5f)
            lineTo(19.5f, 16.5f)
            moveTo(9f, 5.8f)
            lineTo(9f, 9.2f)
            moveTo(15f, 10.3f)
            lineTo(15f, 13.7f)
            moveTo(10.5f, 14.8f)
            lineTo(10.5f, 18.2f)
        }
    }

    val Breakfast: ImageVector by lazy {
        strokeIcon(name = "MorsiBreakfast") {
            moveTo(3f, 17f)
            lineTo(21f, 17f)
            moveTo(7f, 17f)
            arcTo(
                horizontalEllipseRadius = 5f,
                verticalEllipseRadius = 5f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = true,
                x1 = 17f,
                y1 = 17f
            )
            moveTo(12f, 6f)
            lineTo(12f, 8.5f)
            moveTo(6.2f, 9.2f)
            lineTo(7.8f, 10.8f)
            moveTo(17.8f, 9.2f)
            lineTo(16.2f, 10.8f)
        }
    }

    val MorningSnack: ImageVector by lazy {
        strokeIcon(name = "MorsiMorningSnack") {
            moveTo(12f, 8f)
            curveTo(8.5f, 7.2f, 5.5f, 10f, 6f, 14f)
            curveTo(6.4f, 17.2f, 9f, 20f, 11.2f, 19.6f)
            curveTo(11.7f, 19.5f, 12.3f, 19.5f, 12.8f, 19.6f)
            curveTo(15f, 20f, 17.6f, 17.2f, 18f, 14f)
            curveTo(18.5f, 10f, 15.5f, 7.2f, 12f, 8f)
            close()
            moveTo(12f, 8f)
            curveTo(12f, 6f, 13.2f, 4.5f, 15f, 4f)
        }
    }

    val Lunch: ImageVector by lazy {
        strokeIcon(name = "MorsiLunch") {
            moveTo(15.5f, 12f)
            arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8.5f, 12f)
            arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15.5f, 12f)
            close()
            moveTo(12f, 4f)
            lineTo(12f, 6f)
            moveTo(12f, 18f)
            lineTo(12f, 20f)
            moveTo(4f, 12f)
            lineTo(6f, 12f)
            moveTo(18f, 12f)
            lineTo(20f, 12f)
            moveTo(6.3f, 6.3f)
            lineTo(7.7f, 7.7f)
            moveTo(16.3f, 16.3f)
            lineTo(17.7f, 17.7f)
            moveTo(17.7f, 6.3f)
            lineTo(16.3f, 7.7f)
            moveTo(7.7f, 16.3f)
            lineTo(6.3f, 17.7f)
        }
    }

    val AfternoonSnack: ImageVector by lazy {
        strokeIcon(name = "MorsiAfternoonSnack") {
            moveTo(5.5f, 9f)
            lineTo(16.5f, 9f)
            lineTo(15.7f, 16.5f)
            curveTo(15.5f, 18.2f, 14.1f, 19.5f, 12.4f, 19.5f)
            lineTo(9.6f, 19.5f)
            curveTo(7.9f, 19.5f, 6.5f, 18.2f, 6.3f, 16.5f)
            close()
            moveTo(16.3f, 10.8f)
            lineTo(17.5f, 10.8f)
            arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 15.2f)
            lineTo(15.9f, 15.2f)
            moveTo(9f, 5f)
            lineTo(9f, 6.6f)
            moveTo(13f, 5f)
            lineTo(13f, 6.6f)
        }
    }

    val Dinner: ImageVector by lazy {
        strokeIcon(name = "MorsiDinner") {
            moveTo(4f, 11.5f)
            lineTo(20f, 11.5f)
            moveTo(5f, 11.5f)
            curveTo(5f, 16f, 8f, 19f, 12f, 19f)
            curveTo(16f, 19f, 19f, 16f, 19f, 11.5f)
            moveTo(9.5f, 6f)
            lineTo(9.5f, 8.2f)
            moveTo(14.5f, 6f)
            lineTo(14.5f, 8.2f)
        }
    }

    val EveningSnack: ImageVector by lazy {
        strokeIcon(name = "MorsiEveningSnack") {
            moveTo(18.5f, 14.5f)
            arcTo(
                horizontalEllipseRadius = 6.5f,
                verticalEllipseRadius = 6.5f,
                theta = 0f,
                isMoreThanHalf = true,
                isPositiveArc = true,
                x1 = 9.5f,
                y1 = 5.5f
            )
            arcTo(
                horizontalEllipseRadius = 5.2f,
                verticalEllipseRadius = 5.2f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = false,
                x1 = 18.5f,
                y1 = 14.5f
            )
            close()
        }
    }

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 1.75f,
        commands: PathBuilder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = commands
            )
        }.build()
    }

    private fun filledIcon(
        name: String,
        commands: PathBuilder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathBuilder = commands
            )
        }.build()
    }
}
