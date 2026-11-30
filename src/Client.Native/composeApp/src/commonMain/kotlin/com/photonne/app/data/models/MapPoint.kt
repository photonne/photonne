package com.photonne.app.data.models

import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Raw GPS-tagged asset returned by `/api/assets/map/points`. The client
 * clusters these on-the-fly in screen space so that markers split and
 * merge smoothly as the user pans and zooms — same UX as the PWA's
 * Leaflet.markercluster.
 */
@Serializable
data class MapPoint(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("hasThumbnail") val hasThumbnail: Boolean = false,
    @Serializable(with = FlexibleInstantSerializer::class) val date: Instant,
    /** The asset is a video (server 2.18+; an older one leaves it false). */
    val isVideo: Boolean = false,
    /** Marked as a favorite (server 2.19+; an older one leaves it false). */
    val isFavorite: Boolean = false,
    /** An iOS Live Photo (server 2.19+; an older one leaves it false). */
    val isLivePhoto: Boolean = false
)
