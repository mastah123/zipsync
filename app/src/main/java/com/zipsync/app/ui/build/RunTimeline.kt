package com.zipsync.app.ui.build

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildRecord
import com.zipsync.app.build.RunStatus
import com.zipsync.app.ui.common.ArrowUpRightThick

/** The workflow runs of the build as steps with icons. Tapping one opens it on GitHub. */
@Composable
fun RunTimeline(record: BuildRecord) {
    if (record.runs.isEmpty()) return
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Steps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        // A failed step comes first, so the problem is the first thing you see.
        val ordered = record.runs.sortedByDescending { RunStatus.of(it.status, it.conclusion) == RunStatus.FAILED }
        ordered.forEach { run ->
            val state = RunStatus.of(run.status, run.conclusion)
            val (icon, tint) = when (state) {
                RunStatus.PASSED -> Icons.Default.CheckCircle to Color(0xFF2E9E44)
                RunStatus.FAILED -> Icons.Default.Warning to MaterialTheme.colorScheme.error
                RunStatus.RUNNING -> Icons.Default.Refresh to Color(0xFF3B82F6)
                RunStatus.WAITING -> Icons.Default.Info to MaterialTheme.colorScheme.outline
            }
            val failed = state == RunStatus.FAILED
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (failed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = run.url.startsWith("https://")) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(run.url))) }
                    },
            ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = state.name.lowercase(), tint = tint, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(run.name, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        (run.conclusion ?: run.status).replace('_', ' ') + if (run.attempt > 1) " · attempt ${run.attempt}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    ArrowUpRightThick,
                    contentDescription = "Open on GitHub",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            }
        }
    }
}
