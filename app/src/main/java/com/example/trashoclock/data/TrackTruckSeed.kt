package com.example.trashoclock.data

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/**
 * One-time test data for Track Truck. No screen calls this; to seed, call
 * `TrackTruckSeed.run()` once yourself (e.g. temporarily from a debug build), or add the
 * documents by hand in the Firestore console.
 *
 * PLACEHOLDER COORDINATES: these are made-up spots in Baguio City, a few hundred meters
 * apart. Replace them with your barangays' real collection points (or edit the documents
 * in the Firestore console after seeding).
 */
object TrackTruckSeed {
    private data class SeedPoint(val name: String, val address: String, val lat: Double, val lng: Double)

    // Barangay "BA": a route heading north-east from around Session Road
    private const val BA_POINT_A_LAT = 16.4119
    private const val BA_POINT_A_LNG = 120.5960
    private const val BA_POINT_B_LAT = 16.4137
    private const val BA_POINT_B_LNG = 120.5978
    private const val BA_POINT_C_LAT = 16.4155
    private const val BA_POINT_C_LNG = 120.5996

    // Barangay "BB": a route heading south-east
    private const val BB_POINT_A_LAT = 16.4092
    private const val BB_POINT_A_LNG = 120.5985
    private const val BB_POINT_B_LAT = 16.4074
    private const val BB_POINT_B_LNG = 120.6003
    private const val BB_POINT_C_LAT = 16.4056
    private const val BB_POINT_C_LNG = 120.6021

    private val points = mapOf(
        "BA" to listOf(
            SeedPoint("Collection Point A", "Placeholder address A, Barangay BA", BA_POINT_A_LAT, BA_POINT_A_LNG),
            SeedPoint("Collection Point B", "Placeholder address B, Barangay BA", BA_POINT_B_LAT, BA_POINT_B_LNG),
            SeedPoint("Collection Point C", "Placeholder address C, Barangay BA", BA_POINT_C_LAT, BA_POINT_C_LNG),
        ),
        "BB" to listOf(
            SeedPoint("Collection Point A", "Placeholder address A, Barangay BB", BB_POINT_A_LAT, BB_POINT_A_LNG),
            SeedPoint("Collection Point B", "Placeholder address B, Barangay BB", BB_POINT_B_LAT, BB_POINT_B_LNG),
            SeedPoint("Collection Point C", "Placeholder address C, Barangay BB", BB_POINT_C_LAT, BB_POINT_C_LNG),
        ),
    )

    /**
     * Writes 3 CollectionPoints per barangay (IDs BA_1…BB_3) and Trucks/truck_BA and
     * Trucks/truck_BB, offline and parked at their first point. Fixed IDs make it safe to
     * run again: it overwrites the same documents instead of adding duplicates.
     */
    fun run(db: FirebaseFirestore = FirebaseFirestore.getInstance()): Task<Void> {
        val batch = db.batch()
        points.forEach { (barangayId, route) ->
            route.forEachIndexed { i, p ->
                val order = i + 1
                batch.set(
                    db.collection("CollectionPoints").document("${barangayId}_$order"),
                    mapOf(
                        "BarangayID" to barangayId,
                        "Name" to p.name,
                        "Address" to p.address,
                        "Lat" to p.lat,
                        "Lng" to p.lng,
                        "Order" to order,
                    )
                )
            }
            val start = route.first()
            batch.set(
                db.collection("Trucks").document(TruckTracking.truckDocId(barangayId)),
                mapOf(
                    "BarangayID" to barangayId,
                    "DriverName" to "Driver $barangayId",
                    "IsOnline" to false,
                    "Lat" to start.lat,
                    "Lng" to start.lng,
                    "UpdatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        return batch.commit()
    }
}
