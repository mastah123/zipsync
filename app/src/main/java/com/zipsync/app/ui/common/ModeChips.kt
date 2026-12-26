package com.zipsync.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.zipsync.app.model.CommitMode

@Composable
fun ModeChips(selected: CommitMode?, enabled: Boolean = true, onSelect: (CommitMode) -> Unit) {
    ChipRow {
        CommitMode.entries.forEach { mode ->
            FilterChip(
                selected = mode == selected,
                enabled = enabled,
                onClick = { onSelect(mode) },
                label = { Text(if (mode == CommitMode.AUTO) "Auto commit" else "Manual review") },
            )
        }
    }
}
