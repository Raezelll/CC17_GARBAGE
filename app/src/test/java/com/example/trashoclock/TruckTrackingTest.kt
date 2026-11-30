package com.example.trashoclock

import com.example.trashoclock.data.CollectionPoint
import com.example.trashoclock.data.Truck
import com.example.trashoclock.data.TruckTracking
import com.example.trashoclock.ui.track.formatLastSeen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.Date
import java.util.Locale

class TruckTrackingTest {
    private val now = 1_800_000_000_000L

    // Three stops due north of each other, ~222 m apart (0.002° of latitude)
    private val a = CollectionPoint("BA_1", "Collection Point A", "", 16.4100, 120.5960, 1)
    private val b = CollectionPoint("BA_2", "Collection Point B", "", 16.4120, 120.5960, 2)
    private val c = CollectionPoint("BA_3", "Collection Point C", "", 16.4140, 120.5960, 3)
    private val route = listOf(c, a, b) // Out of order on purpose: Order decides the route

    private fun truck(lat: Double = 16.41, lng: Double = 120.596, online: Boolean = true, ageMillis: Long? = 10_000) =
        Truck("truck_BA", "Driver", online, lat, lng, ageMillis?.let { Date(now - it) })

    @Test
    fun onlineNeedsTheFlagAndAFreshUpdate() {
        assertTrue(TruckTracking.isOnline(truck(), now))
        assertFalse(TruckTracking.isOnline(truck(online = false), now))
        assertFalse(TruckTracking.isOnline(truck(ageMillis = null), now))
        assertFalse(TruckTracking.isOnline(null, now))
    }

    @Test
    fun goesOfflineAfterTwoMinutesWithoutAnUpdate() {
        assertTrue(TruckTracking.isOnline(truck(ageMillis = 119_000), now))
        assertFalse(TruckTracking.isOnline(truck(ageMillis = 120_000), now))
        assertFalse(TruckTracking.isOnline(truck(ageMillis = 30 * 60_000), now))
    }

    @Test
    fun distanceIsAboutRight() {
        // 0.002° of latitude ≈ 222 m
        assertEquals(222.4, TruckTracking.distanceMeters(a.lat, a.lng, b.lat, b.lng), 1.0)
    }

    @Test
    fun headsToTheNearestStopWhenApproachingIt() {
        // South of A, coming up the route
        assertEquals(a, TruckTracking.nextStop(16.4090, 120.5960, route))
    }

    @Test
    fun headsToTheFollowingStopOnceItPassedTheNearestOne() {
        // Just past A (75 m north of it), so A is nearest but B is next
        assertEquals(b, TruckTracking.nextStop(16.41068, 120.5960, route))
    }

    @Test
    fun theLastStopIsAlwaysTheTarget() {
        assertEquals(c, TruckTracking.nextStop(16.4150, 120.5960, route))
    }

    @Test
    fun etaRoundsUpAt15KmH() {
        // 400 m south of A: 400 m at 15 km/h = 1.6 min → 2 min
        val eta = TruckTracking.eta(truck(lat = a.lat - 0.0036), route)!!
        assertEquals(a, eta.point)
        assertEquals(400.0, eta.distanceMeters, 2.0)
        assertEquals(2, eta.minutes)
        assertFalse(eta.arrivingNow)
    }

    @Test
    fun arrivingNowUnder50m() {
        val eta = TruckTracking.eta(truck(lat = b.lat - 0.0003), route)!! // ~33 m
        assertEquals(b, eta.point)
        assertTrue(eta.arrivingNow)
        assertEquals(0, eta.minutes)
    }

    @Test
    fun noEtaWithoutPoints() {
        assertNull(TruckTracking.eta(truck(), emptyList()))
    }

    @Test
    fun farAwayTruckIsOutsideTheServiceArea() {
        // 0.18° of latitude ≈ 20 km: just inside vs. just past the limit from the nearest stop (C)
        assertFalse(TruckTracking.isOutsideServiceArea(c.lat + 0.17, c.lng, route))   // ~18.9 km
        assertTrue(TruckTracking.isOutsideServiceArea(c.lat + 0.19, c.lng, route))    // ~21.1 km
        // A GPS glitch to the other side of the country
        assertTrue(TruckTracking.isOutsideServiceArea(7.07, 125.61, route))
        // On the route is never outside
        assertFalse(TruckTracking.isOutsideServiceArea(a.lat, a.lng, route))
        // With no points there's nothing to compare against
        assertFalse(TruckTracking.isOutsideServiceArea(7.07, 125.61, emptyList()))
    }

    @Test
    fun lastSeenUsesManilaTime() {
        // 2026-11-29 07:45 UTC is 3:45 PM in Manila (UTC+8)
        val seen = Date.from(Instant.parse("2026-11-29T07:45:00Z"))
        assertEquals("Today, 3:45 PM", formatLastSeen(seen, Locale.US, "Today", Instant.parse("2026-11-29T10:00:00Z")))
        assertEquals("Nov 29, 3:45 PM", formatLastSeen(seen, Locale.US, "Today", Instant.parse("2026-11-30T10:00:00Z")))
    }
}
