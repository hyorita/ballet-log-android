package com.hyorita.balletlog.ui.studiomap

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.hyorita.balletlog.R
import com.hyorita.balletlog.data.StudioPlacesClient
import com.hyorita.balletlog.data.StudioSearchResult
import com.hyorita.balletlog.data.db.BalletLogDatabase
import com.hyorita.balletlog.data.model.StudioVisit
import com.hyorita.balletlog.data.model.studioVisitSummary
import com.hyorita.balletlog.util.Coordinate
import com.hyorita.balletlog.util.LocationHelper
import kotlinx.coroutines.launch

/** Seoul — a reasonable fallback center when location isn't available, so the
 *  map never opens empty. */
private val DEFAULT_CENTER = LatLng(37.5665, 126.9780)
private const val CHECK_IN_RADIUS_METERS = 300.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioMapScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember { mutableStateOf(LocationHelper.hasPermission(context)) }
    var userLocation by remember { mutableStateOf<Coordinate?>(null) }
    var studios by remember { mutableStateOf<List<StudioSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var showSearchHereButton by remember { mutableStateOf(false) }
    var selectedStudio by remember { mutableStateOf<StudioSearchResult?>(null) }
    var showManualAdd by remember { mutableStateOf(false) }
    var showMyStudios by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_CENTER, 12f)
    }

    suspend fun runSearch(query: String, near: LatLng) {
        isSearching = true
        studios = StudioPlacesClient.search(
            context, query, Coordinate(near.latitude, near.longitude)
        )
        isSearching = false
        showSearchHereButton = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasLocationPermission = results.values.any { it }
        scope.launch {
            if (hasLocationPermission) {
                val loc = LocationHelper.getCurrentLocation(context)
                if (loc != null) {
                    userLocation = loc
                    cameraPositionState.position =
                        CameraPosition.fromLatLngZoom(LatLng(loc.latitude, loc.longitude), 14f)
                }
            }
            runSearch("ballet", cameraPositionState.position.target)
        }
    }

    LaunchedEffect(Unit) {
        if (!StudioPlacesClient.isConfigured) return@LaunchedEffect
        if (hasLocationPermission) {
            val loc = LocationHelper.getCurrentLocation(context)
            if (loc != null) {
                userLocation = loc
                cameraPositionState.position =
                    CameraPosition.fromLatLngZoom(LatLng(loc.latitude, loc.longitude), 14f)
            }
            runSearch("ballet", cameraPositionState.position.target)
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    BackHandler(onBack = onDismiss)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.studio_map_title)) },
                navigationIcon = {
                    IconButton(onClick = { showMyStudios = true }) {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.my_studios_title))
                    }
                },
                actions = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (!StudioPlacesClient.isConfigured) {
                NotConfiguredState()
            } else {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    onMapClick = { },
                ) {
                    userLocation?.let {
                        Marker(
                            state = MarkerState(LatLng(it.latitude, it.longitude)),
                            title = stringResource(R.string.studio_map_you_are_here)
                        )
                    }
                    studios.forEach { studio ->
                        Marker(
                            state = MarkerState(LatLng(studio.coordinate.latitude, studio.coordinate.longitude)),
                            title = studio.name,
                            snippet = studio.address,
                            onClick = {
                                selectedStudio = studio
                                true
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchBar(
                        value = searchText,
                        onValueChange = { searchText = it },
                        isSearching = isSearching,
                        onSubmit = {
                            if (searchText.isNotBlank()) {
                                scope.launch { runSearch("ballet ${searchText}", cameraPositionState.position.target) }
                            }
                        }
                    )
                    if (showSearchHereButton) {
                        OutlinedButton(
                            onClick = { scope.launch { runSearch("ballet", cameraPositionState.position.target) } },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.height(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.studio_map_search_this_area))
                        }
                    }
                    TextButton(onClick = { showManualAdd = true }) {
                        Text(stringResource(R.string.studio_map_manual_add_link))
                    }
                }

                // Camera-moved-by-user detection: Maps Compose doesn't expose a
                // clean "user panned" callback, so this is a coarse heuristic —
                // once the initial search lands, any further camera change
                // (gesture or programmatic) offers a re-search.
                LaunchedEffect(cameraPositionState.isMoving) {
                    if (!cameraPositionState.isMoving && studios.isNotEmpty()) {
                        showSearchHereButton = true
                    }
                }
            }
        }
    }

    selectedStudio?.let { studio ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { selectedStudio = null }, sheetState = sheetState) {
            StudioDetailSheetContent(
                studio = studio,
                userLocation = userLocation,
                onDirections = {
                    val uri = Uri.parse(
                        "google.navigation:q=${studio.coordinate.latitude},${studio.coordinate.longitude}"
                    )
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            )
        }
    }

    if (showManualAdd) {
        ManualStudioEntryDialog(onDismiss = { showManualAdd = false })
    }

    if (showMyStudios) {
        Surface(modifier = Modifier.fillMaxSize()) {
            MyStudiosScreen(onDismiss = { showMyStudios = false })
        }
    }
}

@Composable
private fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    isSearching: Boolean,
    onSubmit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        stringResource(R.string.studio_map_search_placeholder),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isSearching) {
                CircularProgressIndicator(modifier = Modifier.height(16.dp).width(16.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
private fun NotConfiguredState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Map,
            contentDescription = null,
            modifier = Modifier.height(40.dp).width(40.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.studio_map_not_configured_title),
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.studio_map_not_configured_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun StudioDetailSheetContent(
    studio: StudioSearchResult,
    userLocation: Coordinate?,
    onDirections: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { BalletLogDatabase.getInstance(context).photoLogDao() }
    val visitDao = remember { BalletLogDatabase.getInstance(context).studioVisitDao() }

    var isRegistered by remember { mutableStateOf(false) }
    var visits by remember { mutableStateOf<List<StudioVisit>>(emptyList()) }
    var justCheckedIn by remember { mutableStateOf(false) }

    suspend fun refresh() {
        isRegistered = dao.findTag("studio", studio.name) != null
        visits = visitDao.getForStudio(studio.name)
    }

    LaunchedEffect(studio) { refresh() }

    val canCheckIn = userLocation == null ||
        LocationHelper.distanceMeters(userLocation, studio.coordinate) <= CHECK_IN_RADIUS_METERS

    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(studio.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        studio.address?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            studioVisitSummary(context, visits),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(onClick = onDirections, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.height(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.studio_map_directions))
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    if (isRegistered) {
                        dao.removeStudioTag(studio.name)
                    } else {
                        dao.upsertStudioTag(studio.name, studio.coordinate.latitude, studio.coordinate.longitude)
                    }
                    refresh()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = if (isRegistered)
                ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            else ButtonDefaults.outlinedButtonColors()
        ) {
            Text(
                if (isRegistered) stringResource(R.string.studio_map_remove_from_my_studios)
                else stringResource(R.string.studio_map_add_to_my_studios)
            )
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    if (!isRegistered) {
                        dao.upsertStudioTag(studio.name, studio.coordinate.latitude, studio.coordinate.longitude)
                    }
                    visitDao.insert(StudioVisit(studioName = studio.name))
                    justCheckedIn = true
                    refresh()
                }
            },
            enabled = canCheckIn,
            modifier = Modifier.fillMaxWidth(),
            colors = if (justCheckedIn)
                ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2E7D32))
            else ButtonDefaults.outlinedButtonColors()
        ) {
            Text(
                if (justCheckedIn) stringResource(R.string.studio_map_checked_in)
                else stringResource(R.string.studio_map_check_in)
            )
        }
        if (!canCheckIn) {
            Text(
                stringResource(R.string.studio_map_too_far),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ManualStudioEntryDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { BalletLogDatabase.getInstance(context).photoLogDao() }
    var name by remember { mutableStateOf("") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.studio_map_add_studio_title)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.studio_map_studio_name_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        if (dao.upsertStudioTag(name)) onDismiss()
                    }
                },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.studio_map_add_to_my_studios)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
