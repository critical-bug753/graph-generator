package com.yourcollege.graphgenerator

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimal custom scientific vector icons extracted from the Stitch Liquid Glass designs.
 * Avoids pulling in material-icons-extended and keeps every icon crisp and cohesive.
 */
object ThemeIcons {

    val Sun: ImageVector by lazy {
        ImageVector.Builder("Sun", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 8f); curveTo(14.2f, 8f, 16f, 9.8f, 16f, 12f)
                curveTo(16f, 14.2f, 14.2f, 16f, 12f, 16f)
                curveTo(9.8f, 16f, 8f, 14.2f, 8f, 12f)
                curveTo(8f, 9.8f, 9.8f, 8f, 12f, 8f)
                moveTo(12f, 2.5f); verticalLineTo(4.5f)
                moveTo(12f, 19.5f); verticalLineTo(21.5f)
                moveTo(2.5f, 12f); horizontalLineTo(4.5f)
                moveTo(19.5f, 12f); horizontalLineTo(21.5f)
                moveTo(5.3f, 5.3f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(18.7f, 18.7f)
                moveTo(5.3f, 18.7f); lineTo(6.7f, 17.3f)
                moveTo(17.3f, 6.7f); lineTo(18.7f, 5.3f)
            }
        }.build()
    }

    val Moon: ImageVector by lazy {
        ImageVector.Builder("Moon", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.5f, 14.8f)
                arcToRelative(8.5f, 8.5f, 0f, false, true, -11.3f, -11.3f)
                arcToRelative(7.2f, 7.2f, 0f, false, false, 11.3f, 11.3f)
                close()
            }
        }.build()
    }

    // Floating Nav Dock — Home (2x2 bento grid)
    val NavHome: ImageVector by lazy {
        ImageVector.Builder("NavHome", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Top-left
                moveTo(4.5f, 3f); horizontalLineTo(8.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(8.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                // Top-right
                moveTo(15.5f, 3f); horizontalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(8.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(15.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                // Bottom-left
                moveTo(4.5f, 14f); horizontalLineTo(8.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(4.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(15.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                // Bottom-right
                moveTo(15.5f, 14f); horizontalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(19.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(15.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(15.5f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
            }
        }.build()
    }

    // Floating Nav Dock — Plots (axes + polyline)
    val NavPlots: ImageVector by lazy {
        ImageVector.Builder("NavPlots", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f); verticalLineTo(21f); horizontalLineTo(21f)
                moveTo(7f, 15f); lineTo(11f, 10f); lineTo(15f, 13f); lineTo(20f, 6f)
            }
        }.build()
    }

    // Floating Nav Dock — Game (sine wave)
    val NavGame: ImageVector by lazy {
        ImageVector.Builder("NavGame", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                curveTo(4.5f, 6f, 7f, 6f, 9.5f, 12f)
                reflectiveCurveTo(14.5f, 18f, 17f, 12f)
                reflectiveCurveTo(20.5f, 8f, 22f, 8f)
            }
        }.build()
    }

    // Floating Nav Dock — Visuals (double integral)
    val NavVisuals: ImageVector by lazy {
        ImageVector.Builder("NavVisuals", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 4f); curveTo(7.5f, 4f, 7f, 5.2f, 7f, 7f)
                verticalLineTo(17f); curveTo(7f, 18.8f, 6.5f, 20f, 5f, 20f)
                moveTo(17f, 4f); curveTo(15.5f, 4f, 15f, 5.2f, 15f, 7f)
                verticalLineTo(17f); curveTo(15f, 18.8f, 14.5f, 20f, 13f, 20f)
            }
        }.build()
    }

    // Floating Nav Dock — Scan (viewfinder brackets + scan line)
    val NavScan: ImageVector by lazy {
        ImageVector.Builder("NavScan", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f); verticalLineTo(6f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); horizontalLineTo(8f)
                moveTo(16f, 4f); horizontalLineTo(18f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(8f)
                moveTo(20f, 16f); verticalLineTo(18f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(16f)
                moveTo(8f, 20f); horizontalLineTo(6f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(16f)
                moveTo(7f, 12f); horizontalLineTo(17f)
            }
        }.build()
    }

    val FolderOpen: ImageVector by lazy {
        ImageVector.Builder("FolderOpen", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(9f); lineTo(11f, 7f); horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(17f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); close()
            }
        }.build()
    }

    val Tune: ImageVector by lazy {
        ImageVector.Builder("Tune", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 7f); horizontalLineTo(10f); moveTo(14f, 7f); horizontalLineTo(20f)
                moveTo(12f, 5f); verticalLineTo(9f)
                moveTo(4f, 12f); horizontalLineTo(14f); moveTo(18f, 12f); horizontalLineTo(20f)
                moveTo(16f, 10f); verticalLineTo(14f)
                moveTo(4f, 17f); horizontalLineTo(7f); moveTo(11f, 17f); horizontalLineTo(20f)
                moveTo(9f, 15f); verticalLineTo(19f)
            }
        }.build()
    }

    val Backspace: ImageVector by lazy {
        ImageVector.Builder("Backspace", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 6f); horizontalLineTo(9f); lineTo(3f, 12f); lineTo(9f, 18f); horizontalLineTo(21f)
                arcToRelative(1f, 1f, 0f, false, false, 1f, -1f); verticalLineTo(7f)
                arcToRelative(1f, 1f, 0f, false, false, -1f, -1f); close()
                moveTo(12f, 9.5f); lineTo(17f, 14.5f)
                moveTo(17f, 9.5f); lineTo(12f, 14.5f)
            }
        }.build()
    }

    val Torch: ImageVector by lazy {
        ImageVector.Builder("Torch", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 2f); lineTo(4f, 14f); horizontalLineTo(11f); lineTo(10f, 22f)
                lineTo(20f, 10f); horizontalLineTo(13f); close()
            }
        }.build()
    }

    val Photo: ImageVector by lazy {
        ImageVector.Builder("Photo", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f); horizontalLineTo(19f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(18f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(6f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(3f, 16f); lineTo(8f, 11f); lineTo(13f, 16f); lineTo(16f, 13f); lineTo(21f, 18f)
            }
        }.build()
    }

    val Pause: ImageVector by lazy {
        ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9f, 6f); verticalLineTo(18f)
                moveTo(15f, 6f); verticalLineTo(18f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder("ChevronRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }.build()
    }

    val Add: ImageVector by lazy {
        ImageVector.Builder("Add", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }.build()
    }

    val Edit: ImageVector by lazy {
        ImageVector.Builder("Edit", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f); horizontalLineTo(21f)
                moveTo(16.5f, 3.5f); arcToRelative(2.1f, 2.1f, 0f, false, true, 3f, 3f)
                lineTo(7f, 19f); lineTo(3f, 20f); lineTo(4f, 16f); close()
            }
        }.build()
    }

    val Delete: ImageVector by lazy {
        ImageVector.Builder("Delete", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f); horizontalLineTo(21f)
                moveTo(8f, 6f); verticalLineTo(4f); horizontalLineTo(16f); verticalLineTo(6f)
                moveTo(19f, 6f); lineTo(18f, 20f); horizontalLineTo(6f); lineTo(5f, 6f)
                moveTo(10f, 11f); verticalLineTo(16f)
                moveTo(14f, 11f); verticalLineTo(16f)
            }
        }.build()
    }

    val Share: ImageVector by lazy {
        ImageVector.Builder("Share", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); verticalLineTo(15f)
                moveTo(7f, 8f); lineTo(12f, 3f); lineTo(17f, 8f)
                moveTo(5f, 14f); verticalLineTo(19f); arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(17f); arcToRelative(2f, 2f, 0f, false, false, 2f, -2f); verticalLineTo(14f)
            }
        }.build()
    }

    val Help: ImageVector by lazy {
        ImageVector.Builder("Help", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.1f, 9f)
                arcToRelative(3f, 3f, 0f, false, true, 5.8f, 1f)
                curveTo(14.9f, 12f, 12f, 12.5f, 12f, 14.5f)
                moveTo(12f, 18f); lineTo(12.01f, 18f)
            }
        }.build()
    }
}
