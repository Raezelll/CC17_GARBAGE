package com.example.trashoclock.data

import java.util.Date
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** One document from the Firestore "CollectionPoints" collection. [order] is its place on the route. */
data class CollectionPoint(
    val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val order: Long,
)

/** One document from the Firestore "Trucks" collection, e.g. Trucks/truck_BA. */
data class Truck(
    val id: String,
    val driverName: String,
    val isOnline: Boolean,
    val lat: Double?,
    val lng: Double?,
    val updatedAt: Date?,
)

/** Where the truck is heading and how long until it gets there. */
data class Eta(
    val point: CollectionPoint,
    val distanceMeters: Double,
    /** Rounded up; 0 when [arrivingNow]. */
    val minutes: Int,
    val arrivingNow: Boolean,
)

/** The rules for Track Truck, kept free of Android so they can be unit-tested. */
object TruckTracking {
    /** A truck that hasn't sent its location for this long counts as offline. */
    const val STALE_AFTER_MILLIS = 2 * 60 * 1000L

    /** How often the screen re-checks whether the truck went stale. */
    const val RECHECK_EVERY_MILLIS = 15 * 1000L

    /** The truck's assumed average speed on its route. */
    const val TRUCK_SPEED_KMH = 15.0

    /** Closer than this to the next stop shows "Arriving now". */
    const val ARRIVING_NOW_METERS = 50.0

    /**
     * A live truck farther than this from every collection point in the barangay is treated
     * as outside the service area (most likely a GPS error), so no ETA is shown.
     */
    const val SERVICE_AREA_LIMIT_METERS = 20_000.0

    /** The Trucks document for a barangay: one truck per barangay. */
    fun truckDocId(barangayId: String) = "truck_$barangayId"

    /**
     * Online only if the driver's app says so AND the last location is under 2 minutes old,
     * so a driver who lost signal or whose app was closed shows as offline.
     */
    fun isOnline(truck: Truck?, nowMillis: Long): Boolean {
        if (truck == null || !truck.isOnline) return false
        if (truck.lat == null || truck.lng == null) return false
        val updated = truck.updatedAt ?: return false
        return nowMillis - updated.time < STALE_AFTER_MILLIS
    }

    /** Straight-line (great-circle) distance in meters. */
    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * earthRadius * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * The collection point the truck is heading to: the one nearest the truck, unless the
     * truck has already passed it on the way to the following point in Order. "Passed" means
     * the truck is closer to that following point than the nearest point itself is.
     * Returns null when there are no points.
     */
    fun nextStop(truckLat: Double, truckLng: Double, points: List<CollectionPoint>): CollectionPoint? {
        val route = points.sortedBy { it.order }
        if (route.isEmpty()) return null
        fun dist(p: CollectionPoint) = distanceMeters(truckLat, truckLng, p.lat, p.lng)

        val nearestIndex = route.indices.minBy { dist(route[it]) }
        val nearest = route[nearestIndex]
        // Still at (or almost at) the nearest stop, or it's the last stop: that's where it's going
        if (dist(nearest) < ARRIVING_NOW_METERS || nearestIndex == route.lastIndex) return nearest

        val following = route[nearestIndex + 1]
        val nearestToFollowing = distanceMeters(nearest.lat, nearest.lng, following.lat, following.lng)
        return if (dist(following) < nearestToFollowing) following else nearest
    }

    /**
     * True when the truck is more than [SERVICE_AREA_LIMIT_METERS] from the nearest of [points].
     * False when there are no points, since there's nothing to measure against.
     */
    fun isOutsideServiceArea(truckLat: Double, truckLng: Double, points: List<CollectionPoint>): Boolean {
        val nearest = points.minOfOrNull { distanceMeters(truckLat, truckLng, it.lat, it.lng) } ?: return false
        return nearest > SERVICE_AREA_LIMIT_METERS
    }

    /** ETA from the truck to its next stop at [TRUCK_SPEED_KMH]; null without a location or points. */
    fun eta(truck: Truck, points: List<CollectionPoint>): Eta? {
        val lat = truck.lat ?: return null
        val lng = truck.lng ?: return null
        val stop = nextStop(lat, lng, points) ?: return null
        val meters = distanceMeters(lat, lng, stop.lat, stop.lng)
        val arriving = meters < ARRIVING_NOW_METERS
        val minutes = if (arriving) 0 else ceil(meters / 1000.0 / TRUCK_SPEED_KMH * 60.0).toInt().coerceAtLeast(1)
        return Eta(stop, meters, minutes, arriving)
    }
}
