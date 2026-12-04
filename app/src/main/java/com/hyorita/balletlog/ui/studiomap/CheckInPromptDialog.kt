package com.hyorita.balletlog.ui.studiomap

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.hyorita.balletlog.R
import com.hyorita.balletlog.data.CheckInPrompt
import com.hyorita.balletlog.data.db.BalletLogDatabase
import com.hyorita.balletlog.data.model.PhotoLogTag
import com.hyorita.balletlog.data.model.StudioVisit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Studio check-in nudge after a Health Connect workout syncs — see
 * [CheckInPrompt] and `MainActivity.onStart`. A plain [AlertDialog] hosted at
 * the app root, same pattern as `BackfillPrompt`.
 */
@Composable
fun CheckInPromptDialog() {
    val isPending by CheckInPrompt.isPending.collectAsState()
    if (!isPending) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { BalletLogDatabase.getInstance(context).photoLogDao() }
    val visitDao = remember { BalletLogDatabase.getInstance(context).studioVisitDao() }
    var studios by remember { mutableStateOf<List<PhotoLogTag>>(emptyList()) }

    LaunchedEffect(isPending) {
        if (isPending) {
            studios = dao.getStudioTags().first().sortedByDescending { it.usageCount }
        }
    }

    AlertDialog(
        onDismissRequest = { CheckInPrompt.dismiss() },
        title = { Text(stringResource(R.string.checkin_prompt_title)) },
        text = {
            Column {
                Text(stringResource(R.string.checkin_prompt_body))
            }
        },
        confirmButton = {
            Column {
                studios.forEach { tag ->
                    TextButton(onClick = {
                        scope.launch {
                            visitDao.insert(StudioVisit(studioName = tag.value))
                            CheckInPrompt.dismiss()
                        }
                    }) { Text(tag.value) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { CheckInPrompt.dismiss() }) {
                Text(stringResource(R.string.not_now))
            }
        }
    )
}
