package com.perio.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimalist custom vector icons crafted for Perio's calm aesthetic.
 * Avoids pulling the multi-megabyte material-icons-extended artifact.
 */
object PerioIcons {

    private fun strokedIcon(
        name: String,
        strokeWidth: Float = 1.85f,
        builder: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(builder).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.85f,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    val Home: ImageVector by lazy {
        strokedIcon("Home") {
            strokePath {
                moveTo(3.5f, 10.5f)
                lineTo(12f, 3.5f)
                lineTo(20.5f, 10.5f)
                moveTo(5.5f, 9f)
                verticalLineTo(19.5f)
                curveTo(5.5f, 20.05f, 5.95f, 20.5f, 6.5f, 20.5f)
                horizontalLineTo(17.5f)
                curveTo(18.05f, 20.5f, 18.5f, 20.05f, 18.5f, 19.5f)
                verticalLineTo(9f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokedIcon("Calendar") {
            strokePath {
                moveTo(4.5f, 6.5f)
                curveTo(4.5f, 5.67f, 5.17f, 5f, 6f, 5f)
                horizontalLineTo(18f)
                curveTo(18.83f, 5f, 19.5f, 5.67f, 19.5f, 6.5f)
                verticalLineTo(18.5f)
                curveTo(19.5f, 19.33f, 18.83f, 20f, 18f, 20f)
                horizontalLineTo(6f)
                curveTo(5.17f, 20f, 4.5f, 19.33f, 4.5f, 18.5f)
                close()
                moveTo(8f, 3.2f)
                verticalLineTo(6.2f)
                moveTo(16f, 3.2f)
                verticalLineTo(6.2f)
                moveTo(4.5f, 9.5f)
                horizontalLineTo(19.5f)
            }
        }
    }

    val LogPlus: ImageVector by lazy {
        strokedIcon("LogPlus") {
            strokePath {
                moveTo(12f, 4.5f)
                arcTo(7.5f, 7.5f, 0f, true, true, 11.99f, 4.5f)
                close()
                moveTo(12f, 8.8f)
                verticalLineTo(15.2f)
                moveTo(8.8f, 12f)
                horizontalLineTo(15.2f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokedIcon("Settings") {
            strokePath {
                moveTo(4f, 7.5f)
                horizontalLineTo(9.5f)
                moveTo(14.5f, 7.5f)
                horizontalLineTo(20f)
                moveTo(12f, 5.2f)
                arcTo(2.3f, 2.3f, 0f, true, true, 11.99f, 5.2f)
                close()
                moveTo(4f, 16.5f)
                horizontalLineTo(14.5f)
                moveTo(19.5f, 16.5f)
                horizontalLineTo(20f)
                moveTo(17f, 14.2f)
                arcTo(2.3f, 2.3f, 0f, true, true, 16.99f, 14.2f)
                close()
            }
        }
    }

    val Drop: ImageVector by lazy {
        ImageVector.Builder(
            name = "Drop",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(12f, 3.2f)
                curveTo(12f, 3.2f, 6.2f, 10.1f, 6.2f, 14.4f)
                curveTo(6.2f, 17.6f, 8.8f, 20.2f, 12f, 20.2f)
                curveTo(15.2f, 20.2f, 17.8f, 17.6f, 17.8f, 14.4f)
                curveTo(17.8f, 10.1f, 12f, 3.2f, 12f, 3.2f)
                close()
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        strokedIcon("Check") {
            strokePath(strokeWidth = 2.2f) {
                moveTo(5.5f, 12.5f)
                lineTo(10f, 17f)
                lineTo(18.5f, 7.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokedIcon("Close") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokedIcon("ArrowBack") {
            strokePath {
                moveTo(19f, 12f)
                horizontalLineTo(5.5f)
                moveTo(11f, 6.5f)
                lineTo(5.5f, 12f)
                lineTo(11f, 17.5f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokedIcon("ChevronLeft") {
            strokePath {
                moveTo(14.5f, 6.5f)
                lineTo(9f, 12f)
                lineTo(14.5f, 17.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokedIcon("ChevronRight") {
            strokePath {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokedIcon("Lock") {
            strokePath {
                moveTo(6.5f, 11f)
                horizontalLineTo(17.5f)
                curveTo(18.33f, 11f, 19f, 11.67f, 19f, 12.5f)
                verticalLineTo(18.5f)
                curveTo(19f, 19.33f, 18.33f, 20f, 17.5f, 20f)
                horizontalLineTo(6.5f)
                curveTo(5.67f, 20f, 5f, 19.33f, 5f, 18.5f)
                verticalLineTo(12.5f)
                curveTo(5f, 11.67f, 5.67f, 11f, 6.5f, 11f)
                close()
                moveTo(8.5f, 11f)
                verticalLineTo(8f)
                curveTo(8.5f, 6.07f, 10.07f, 4.5f, 12f, 4.5f)
                curveTo(13.93f, 4.5f, 15.5f, 6.07f, 15.5f, 8f)
                verticalLineTo(11f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokedIcon("Shield") {
            strokePath {
                moveTo(12f, 3.5f)
                lineTo(19f, 6.2f)
                verticalLineTo(11.8f)
                curveTo(19f, 16.2f, 15.9f, 19.4f, 12f, 20.7f)
                curveTo(8.1f, 19.4f, 5f, 16.2f, 5f, 11.8f)
                verticalLineTo(6.2f)
                close()
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        strokedIcon("Sparkles") {
            strokePath {
                moveTo(12f, 3.5f)
                lineTo(13.8f, 9.2f)
                lineTo(19.5f, 11f)
                lineTo(13.8f, 12.8f)
                lineTo(12f, 18.5f)
                lineTo(10.2f, 12.8f)
                lineTo(4.5f, 11f)
                lineTo(10.2f, 9.2f)
                close()
            }
        }
    }

    val DevicePhone: ImageVector by lazy {
        strokedIcon("DevicePhone") {
            strokePath {
                moveTo(7.5f, 3.5f)
                horizontalLineTo(16.5f)
                curveTo(17.33f, 3.5f, 18f, 4.17f, 18f, 5f)
                verticalLineTo(19f)
                curveTo(18f, 19.83f, 17.33f, 20.5f, 16.5f, 20.5f)
                horizontalLineTo(7.5f)
                curveTo(6.67f, 20.5f, 6f, 19.83f, 6f, 19f)
                verticalLineTo(5f)
                curveTo(6f, 4.17f, 6.67f, 3.5f, 7.5f, 3.5f)
                close()
                moveTo(10.5f, 17.5f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokedIcon("Bell") {
            strokePath {
                moveTo(6.5f, 15.5f)
                horizontalLineTo(17.5f)
                lineTo(16.5f, 13.5f)
                verticalLineTo(10f)
                curveTo(16.5f, 7.5f, 14.5f, 5.5f, 12f, 5.5f)
                curveTo(9.5f, 5.5f, 7.5f, 7.5f, 7.5f, 10f)
                verticalLineTo(13.5f)
                close()
                moveTo(10.2f, 18.2f)
                curveTo(10.6f, 19.1f, 11.2f, 19.5f, 12f, 19.5f)
                curveTo(12.8f, 19.5f, 13.4f, 19.1f, 13.8f, 18.2f)
            }
        }
    }

    val Tap: ImageVector by lazy {
        strokedIcon("Tap") {
            strokePath {
                moveTo(12f, 5.5f)
                arcTo(6.5f, 6.5f, 0f, true, true, 11.99f, 5.5f)
                close()
                moveTo(12f, 9.2f)
                arcTo(2.8f, 2.8f, 0f, true, true, 11.99f, 9.2f)
                close()
            }
        }
    }

    val Chart: ImageVector by lazy {
        strokedIcon("Chart") {
            strokePath {
                moveTo(5.5f, 18.5f)
                verticalLineTo(13f)
                moveTo(12f, 18.5f)
                verticalLineTo(7f)
                moveTo(18.5f, 18.5f)
                verticalLineTo(10.5f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokedIcon("Download") {
            strokePath {
                moveTo(12f, 4.5f)
                verticalLineTo(15f)
                moveTo(7.5f, 11f)
                lineTo(12f, 15.5f)
                lineTo(16.5f, 11f)
                moveTo(5f, 19f)
                horizontalLineTo(19f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        strokedIcon("Trash") {
            strokePath {
                moveTo(5f, 7f)
                horizontalLineTo(19f)
                moveTo(9.5f, 4.5f)
                horizontalLineTo(14.5f)
                moveTo(7f, 7f)
                lineTo(8f, 19f)
                curveTo(8.08f, 19.6f, 8.6f, 20f, 9.2f, 20f)
                horizontalLineTo(14.8f)
                curveTo(15.4f, 20f, 15.92f, 19.6f, 16f, 19f)
                lineTo(17f, 7f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        strokedIcon("Edit") {
            strokePath {
                moveTo(14.5f, 5.5f)
                lineTo(18.5f, 9.5f)
                lineTo(9f, 19f)
                horizontalLineTo(5f)
                verticalLineTo(15f)
                close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokedIcon("Refresh") {
            strokePath {
                moveTo(19f, 12f)
                arcTo(7f, 7f, 0f, true, true, 16.95f, 7.05f)
                moveTo(19f, 4.5f)
                verticalLineTo(8.5f)
                horizontalLineTo(15f)
            }
        }
    }
}
