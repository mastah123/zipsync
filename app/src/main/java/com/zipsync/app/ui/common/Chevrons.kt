package com.zipsync.app.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun chevron(name: String, build: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = build,
        )
    }.build()

/** The thin arrow at the right of a settings row that opens another page. */
val ChevronRightIcon: ImageVector = chevron("ChevronRight") {
    moveTo(9f, 5f)
    lineTo(16f, 12f)
    lineTo(9f, 19f)
}

/** Up and down chevrons for a row that opens a small menu of choices. */
val ChevronUpDownIcon: ImageVector = chevron("ChevronUpDown") {
    moveTo(8f, 9f)
    lineTo(12f, 5f)
    lineTo(16f, 9f)
    moveTo(8f, 15f)
    lineTo(12f, 19f)
    lineTo(16f, 15f)
}
