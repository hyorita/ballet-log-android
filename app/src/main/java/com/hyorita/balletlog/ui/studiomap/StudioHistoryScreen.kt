package com.hyorita.balletlog.ui.studiomap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hyorita.balletlog.R
import com.hyorita.balletlog.data.db.BalletLogDatabase
import com.hyorita.balletlog.data.model.ClassLog
import java.text.DateFormat
import java.util.Date

/**
 * Everything tagged with one studio — the Ballet Log entries behind a My
 * Studios row, not a map or check-in view. Same tag-matching rule the Class
 * and Log tabs already use for their own filter chips. Read-only (no edit/
 * delete here, same as tapping through from a search result elsewhere).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioHistoryScreen(studioName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val classLogDao = remember { BalletLogDatabase.getInstance(context).classLogDao() }
    val photoLogDao = remember { BalletLogDatabase.getInstance(context).photoLogDao() }

    val allClassLogs by classLogDao.getAll().collectAsState(initial = emptyList())
    val allPhotoLogs by photoLogDao.getAll().collectAsState(initial = emptyList())

    val classLogs = remember(allClassLogs, studioName) {
        allClassLogs.filter { it.tags.contains(studioName) }
    }
    val photoLogs = remember(allPhotoLogs, studioName) {
        allPhotoLogs.filter { it.tags.contains(studioName) }
    }

    BackHandler(onBack = onDismiss)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(studioName) },
                actions = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
                }
            )
        }
    ) { padding ->
        if (classLogs.isEmpty() && photoLogs.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.studio_no_logs_tagged))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (photoLogs.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.studio_history_logs), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(photoLogs, key = { it.id }) { photoLog ->
                        com.hyorita.balletlog.ui.history.HistoryPhotoLogBanner(photoLog = photoLog, onTap = {})
                    }
                }
                if (classLogs.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.studio_history_class_log), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(classLogs, key = { it.id }) { log ->
                        ClassLogPreviewRow(log)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassLogPreviewRow(log: ClassLog) {
    val preview = remember(log) {
        val steps = log.barreSteps + log.centerSteps
        steps.firstOrNull { it.name.isNotBlank() }?.name
            ?: steps.joinToString(" · ") { it.name }.ifBlank { null }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(log.date)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                preview ?: stringResource(R.string.studio_history_no_combo),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
