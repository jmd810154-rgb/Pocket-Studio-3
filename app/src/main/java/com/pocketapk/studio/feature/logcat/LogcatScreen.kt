package com.pocketapk.studio.feature.logcat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.model.LogEntry
import com.pocketapk.studio.ui.theme.consoleTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogcatScreen(projectId: String) {
    val services = LocalServices.current
    val vm: LogcatViewModel = viewModel(
        factory = LogcatViewModel.factory(
            services.logcatManager,
            services.projectRepository,
            projectId
        )
    )
    val state by vm.state.collectAsStateWithLifecycle()

    val filtered = state.entries.filter { e ->
        state.levelFilter.contains(e.level) &&
            (state.search.isBlank() || e.message.contains(state.search, ignoreCase = true) ||
                e.tag.contains(state.search, ignoreCase = true))
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.isRunning) {
                IconButton(onClick = vm::stop) { Icon(Icons.Filled.Stop, "Pause") }
            } else {
                IconButton(onClick = vm::start) { Icon(Icons.Filled.PlayArrow, "Resume") }
            }
            IconButton(onClick = vm::clear) { Icon(Icons.Filled.Clear, "Clear") }
        }
        Spacer(Modifier.height(4.dp))

        // Level filter chips
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            LogEntry.Level.values().forEach { level ->
                FilterChip(
                    selected = state.levelFilter.contains(level),
                    onClick = { vm.toggleLevel(level) },
                    label = { Text(level.shortCode) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        OutlinedTextField(
            value = state.search,
            onValueChange = vm::setSearch,
            placeholder = { Text("Filter…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            )
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(400.dp)
            ) {
                items(filtered) { entry ->
                    LogcatRow(entry)
                }
            }
        }
    }
}

@Composable
private fun LogcatRow(entry: LogEntry) {
    val color = when (entry.level) {
        LogEntry.Level.VERBOSE -> MaterialTheme.colorScheme.onSurfaceVariant
        LogEntry.Level.DEBUG -> MaterialTheme.colorScheme.primary
        LogEntry.Level.INFO -> MaterialTheme.colorScheme.onSurface
        LogEntry.Level.WARN -> MaterialTheme.colorScheme.secondary
        LogEntry.Level.ERROR -> MaterialTheme.colorScheme.error
        LogEntry.Level.FATAL -> MaterialTheme.colorScheme.error
    }
    val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.timestampMs))
    Text(
        text = "$ts ${entry.level.shortCode}/${entry.tag}: ${entry.message}",
        style = consoleTextStyle(11),
        color = color,
        fontFamily = FontFamily.Monospace
    )
}
