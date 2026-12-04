package com.hyorita.balletlog.ui.studiomap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hyorita.balletlog.R
import com.hyorita.balletlog.data.db.BalletLogDatabase
import com.hyorita.balletlog.data.model.PhotoLogTag
import com.hyorita.balletlog.data.model.StudioVisit
import com.hyorita.balletlog.data.model.studioVisitSummary
import kotlinx.coroutines.launch

/**
 * Manage every studio registered from the map (or typed in directly) — a
 * check-in leaderboard, most-visited first. Checking in itself happens from
 * the map pin's detail sheet (where proximity can be verified); this screen
 * is for reviewing history and removing studios.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyStudiosScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { BalletLogDatabase.getInstance(context).photoLogDao() }
    val visitDao = remember { BalletLogDatabase.getInstance(context).studioVisitDao() }

    val studioTags by dao.getStudioTags().collectAsState(initial = emptyList())
    val allVisits by visitDao.getAll().collectAsState(initial = emptyList())

    var studioToOpen by remember { mutableStateOf<String?>(null) }
    var studioToDelete by remember { mutableStateOf<PhotoLogTag?>(null) }

    val ranked = remember(studioTags, allVisits) {
        studioTags.sortedByDescending { tag -> allVisits.count { it.studioName == tag.value } }
    }

    BackHandler(onBack = onDismiss)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_studios_title)) },
                actions = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
                }
            )
        }
    ) { padding ->
        if (ranked.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.studio_none_registered), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.studio_add_from_map),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(ranked, key = { it.id }) { tag ->
                    val visits = allVisits.filter { it.studioName == tag.value }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { studioToOpen = tag.value }
                        ) {
                            Text(tag.value, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                studioVisitSummary(context, visits),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            stringResource(R.string.studio_checkins_count, visits.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { studioToDelete = tag }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove))
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    studioToOpen?.let { name ->
        Surface(modifier = Modifier.fillMaxSize()) {
            StudioHistoryScreen(studioName = name, onDismiss = { studioToOpen = null })
        }
    }

    studioToDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = { studioToDelete = null },
            title = { Text(stringResource(R.string.studio_remove_title)) },
            text = { Text(stringResource(R.string.studio_remove_message, tag.value)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        visitDao.deleteAllForStudio(tag.value)
                        dao.deleteTag(tag)
                        studioToDelete = null
                    }
                }) { Text(stringResource(R.string.remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { studioToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
