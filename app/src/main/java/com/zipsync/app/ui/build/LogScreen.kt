package com.zipsync.app.ui.build

import com.zipsync.app.ui.common.SkeletonLines
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.zipsync.app.build.ErrorCards
import com.zipsync.app.build.LogSection
import com.zipsync.app.build.LogSections
import com.zipsync.app.ui.settings.FieldShape
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.zipsync.app.build.BuildHub
import com.zipsync.app.build.LogParser
import com.zipsync.app.share.FileSharing
import com.zipsync.app.ui.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val SHOWN = 5_000
private const val SECTION_LINES = 300

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(model: AppViewModel, projectId: String) {
    val context = LocalContext.current
    val file = BuildHub.record(projectId)?.failure?.logPath?.let(::File)
    val lines by produceState<List<String>?>(null, file) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val kept = ArrayDeque<String>()
                file!!.forEachLine {
                    kept.addLast(LogParser.clean(it))
                    if (kept.size > SHOWN) kept.removeFirst()
                }
                kept.toList()
            }.getOrDefault(listOf("The log is no longer available."))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Build log") },
                navigationIcon = {
                    IconButton(onClick = model::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            val loaded = lines
            if (loaded == null) {
                SkeletonLines(8, Modifier.padding(16.dp))
            } else {
                LogCards(loaded, file, context)
            }
        }
    }
}

@Composable
private fun LogCards(lines: List<String>, file: File?, context: android.content.Context) {
    val all = remember(lines) { LogSections.split(lines) }
    var query by remember { mutableStateOf("") }
    val shown = remember(all, query) { LogSections.search(all, query) }
    val searching = query.isNotBlank()
    var open by remember(all) { mutableStateOf(all.filter { it.errors > 0 }.map { it.title }.toSet()) }
    var current by remember { mutableStateOf(-1) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { FileSharing.copy(context, lines.joinToString("\n")) }) { Text("Copy") }
        TextButton(onClick = { file?.let { FileSharing.shareText(context, it) } }) { Text("Share") }
        TextButton(
            enabled = LogSections.nextError(shown, current) >= 0,
            onClick = {
                val next = LogSections.nextError(shown, current)
                if (next >= 0) {
                    current = next
                    open = open + shown[next].title
                    scope.launch { state.animateScrollToItem(next) }
                }
            },
        ) { Text("Next error") }
    }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it; current = -1 },
        placeholder = { Text("Search the log") },
        singleLine = true,
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
    )
    if (shown.isEmpty()) {
        Text("Nothing found.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(shown) { _, section ->
            val expanded = searching || section.title in open
            LogCard(section, expanded) { open = if (section.title in open) open - section.title else open + section.title }
        }
    }
}

@Composable
private fun LogCard(section: LogSection, expanded: Boolean, onToggle: () -> Unit) {
    val failed = section.errors > 0
    val container = if (failed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val onContainer = if (failed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = container)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                ErrorCards.wrappable(section.title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = onContainer,
            )
            val count = "${section.lines.size} lines" + if (failed) " · ${section.errors} errors" else ""
            Text(count, style = MaterialTheme.typography.bodySmall, color = onContainer)
            if (expanded) {
                SelectionContainer {
                    Column {
                        section.lines.take(SECTION_LINES).forEach {
                            Text(
                                ErrorCards.wrappable(it),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = onContainer,
                            )
                        }
                    }
                }
                if (section.lines.size > SECTION_LINES) {
                    Text("${section.lines.size - SECTION_LINES} more lines. Search to find them.", style = MaterialTheme.typography.bodySmall, color = onContainer)
                }
            }
        }
    }
}
