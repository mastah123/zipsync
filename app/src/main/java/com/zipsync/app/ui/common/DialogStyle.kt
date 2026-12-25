package com.zipsync.app.ui.common

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** One look for every pop-up: rounded, on the card color, with an icon above the title. */
object DialogStyle {
    val shape = RoundedCornerShape(28.dp)

    val container: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
}

@Composable
fun DialogIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary) {
    Icon(icon, contentDescription = null, tint = tint)
}
