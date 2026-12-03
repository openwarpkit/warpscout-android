package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal val ScanGlyph: ImageVector by lazy {
    ImageVector.Builder("Scan", 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 9f)
            verticalLineTo(6f)
            quadTo(3f, 3f, 6f, 3f)
            horizontalLineTo(9f)
            moveTo(15f, 3f)
            horizontalLineTo(18f)
            quadTo(21f, 3f, 21f, 6f)
            verticalLineTo(9f)
            moveTo(21f, 15f)
            verticalLineTo(18f)
            quadTo(21f, 21f, 18f, 21f)
            horizontalLineTo(15f)
            moveTo(9f, 21f)
            horizontalLineTo(6f)
            quadTo(3f, 21f, 3f, 18f)
            verticalLineTo(15f)
            moveTo(6f, 12f)
            horizontalLineTo(18f)
        }
    }.build()
}
