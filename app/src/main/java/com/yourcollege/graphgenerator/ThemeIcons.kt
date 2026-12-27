package com.yourcollege.graphgenerator

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight sun/moon icons for the theme toggle — avoids pulling in
 * material-icons-extended.
 */
object ThemeIcons {

    val Sun: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sun",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                arcToRelative(5f, 5f, 0f, false, true, 0f, 10f)
                arcToRelative(5f, 5f, 0f, false, true, 0f, -10f)
                moveTo(12f, 9f)
                arcToRelative(3f, 3f, 0f, false, true, 0f, 6f)
                arcToRelative(3f, 3f, 0f, false, true, 0f, -6f)
                moveTo(13f, 2f)
                verticalLineTo(5f)
                horizontalLineTo(11f)
                verticalLineTo(2f)
                close()
                moveTo(13f, 19f)
                verticalLineTo(22f)
                horizontalLineTo(11f)
                verticalLineTo(19f)
                close()
                moveTo(2f, 11f)
                horizontalLineTo(5f)
                verticalLineTo(13f)
                horizontalLineTo(2f)
                close()
                moveTo(19f, 11f)
                horizontalLineTo(22f)
                verticalLineTo(13f)
                horizontalLineTo(19f)
                close()
                moveTo(4.93f, 4.93f)
                lineTo(7.05f, 7.05f)
                lineTo(6.34f, 7.76f)
                lineTo(4.22f, 5.64f)
                close()
                moveTo(16.95f, 16.95f)
                lineTo(19.07f, 19.07f)
                lineTo(18.36f, 19.78f)
                lineTo(16.24f, 17.66f)
                close()
                moveTo(7.05f, 16.95f)
                lineTo(7.76f, 17.66f)
                lineTo(5.64f, 19.78f)
                lineTo(4.93f, 19.07f)
                close()
                moveTo(19.07f, 4.93f)
                lineTo(17.66f, 6.34f)
                lineTo(16.95f, 5.64f)
                lineTo(19.07f, 4.22f)
                close()
            }
        }.build()
    }

    val Moon: ImageVector by lazy {
        ImageVector.Builder(
            name = "Moon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.05f, 15.44f)
                arcToRelative(8.92f, 8.92f, 0f, false, true, -11.49f, -11.49f)
                arcToRelative(7f, 7f, 0f, false, false, 11.49f, 11.49f)
                close()
            }
        }.build()
    }
}
