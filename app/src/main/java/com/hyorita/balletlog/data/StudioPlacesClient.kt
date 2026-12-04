package com.hyorita.balletlog.data

import android.content.Context
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchByTextRequest
import com.hyorita.balletlog.BuildConfig
import com.hyorita.balletlog.util.Coordinate
import com.hyorita.balletlog.util.debugLog
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class StudioSearchResult(
    val id: String,
    val name: String,
    val address: String?,
    val coordinate: Coordinate
)

/**
 * Thin wrapper over the Places SDK's text search — the Android counterpart to
 * iOS's `MKLocalSearch`. Apple's and Google's maps both lack a dedicated
 * dance-studio category, so a natural-language "ballet" query biased to the
 * visible region is the only way to get relevant results.
 *
 * Requires MAPS_API_KEY (see app/build.gradle.kts) — [isConfigured] is false
 * until the user sets one up in Google Cloud Console, and every search just
 * returns an empty list rather than crashing.
 */
object StudioPlacesClient {
    val isConfigured: Boolean get() = BuildConfig.MAPS_API_KEY.isNotBlank()

    private val searchFields = listOf(
        Place.Field.ID,
        Place.Field.NAME,
        Place.Field.LAT_LNG,
        Place.Field.ADDRESS
    )

    private var client: PlacesClient? = null

    private fun client(context: Context): PlacesClient? {
        if (!isConfigured) return null
        if (!Places.isInitialized()) {
            Places.initialize(context.applicationContext, BuildConfig.MAPS_API_KEY)
        }
        return client ?: Places.createClient(context.applicationContext).also { client = it }
    }

    /** `near`, when known, biases results to a ~20km radius around it; without
     *  it the query runs unbiased (global, Places' own relevance ranking). */
    suspend fun search(context: Context, query: String, near: Coordinate?): List<StudioSearchResult> {
        val placesClient = client(context) ?: return emptyList()
        val request = SearchByTextRequest.builder(query, searchFields).apply {
            if (near != null) {
                locationBias = CircularBounds.newInstance(
                    LatLng(near.latitude, near.longitude), 20_000.0
                )
            }
        }.build()

        return suspendCancellableCoroutine { cont ->
            placesClient.searchByText(request)
                .addOnSuccessListener { response ->
                    val results = response.places.mapNotNull { place ->
                        val latLng = place.latLng ?: return@mapNotNull null
                        val id = place.id ?: return@mapNotNull null
                        StudioSearchResult(
                            id = id,
                            name = place.name ?: "Ballet Studio",
                            address = place.address,
                            coordinate = Coordinate(latLng.latitude, latLng.longitude)
                        )
                    }
                    cont.resume(results)
                }
                .addOnFailureListener { error ->
                    debugLog("StudioPlacesClient", "search failed", error)
                    cont.resume(emptyList())
                }
        }
    }
}
