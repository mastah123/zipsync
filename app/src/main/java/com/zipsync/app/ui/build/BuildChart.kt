package com.zipsync.app.ui.build

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.BuildStats
import com.zipsync.app.model.DurationText
import com.zipsync.app.ui.common.DiffColors

/** Pass rate, average time and one bar per build: green passed, red failed, height is how long it took. */
@Composable
fun BuildChart(stats: BuildStats, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Figure("${stats.passRate}%", "passed")
                Figure("${stats.passed}/${stats.total}", "builds")
                Figure(stats.averageMs?.let { DurationText.format(it) } ?: "-", "average")
                Figure(if (stats.longestMs > 0) DurationText.format(stats.longestMs) else "-", "longest")
            }
            Bars(stats)
            Text(
                "Oldest on the left. Bar height is the build time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Figure(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Bars(stats: BuildStats) {
    val failed = MaterialTheme.colorScheme.error
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.fillMaxWidth().height(72.dp)) {
        val count = stats.bars.size
        if (count == 0) return@Canvas
        val gap = 3.dp.toPx()
        val width = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
        val top = stats.bars.maxOf { it.ms }.coerceAtLeast(1L).toFloat()
        stats.bars.forEachIndexed { index, bar ->
            // A build with no known time still shows as a short stub, so its pass or fail is visible.
            val height = (size.height * bar.ms / top).coerceAtLeast(size.height * 0.12f)
            val x = index * (width + gap)
            drawRoundRect(track, Offset(x, 0f), Size(width, size.height), CornerRadius(2.dp.toPx()))
            drawRoundRect(
                if (bar.passed) DiffColors.Added else failed,
                Offset(x, size.height - height),
                Size(width, height),
                CornerRadius(2.dp.toPx()),
            )
        }
    }
}
