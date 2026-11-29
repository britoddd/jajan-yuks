package com.amdg.jajanyuks.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

const val NEARBY_RADIUS_METERS = 1_000.0

// TESTING ONLY (added 2026-11-29): the buyer screen shows every live seller, at any distance,
// so a phone and an emulator far apart can test together. Set to false to restore the 1 km limit.
const val TESTING_NO_RADIUS_LIMIT = true

data class NearbyVendor(val vendor: Vendor, val distanceMeters: Double?)

// Online vendors within 1 km of the buyer, closest first.
// If the buyer's location is unknown, show every online vendor (without a distance).
// ponytail: filters on the phone, fine for a few hundred live vendors; switch to a geohash query beyond that.
fun nearbyVendors(
    vendors: List<Vendor>,
    myLat: Double?,
    myLng: Double?,
    now: Long = System.currentTimeMillis(),
    radiusMeters: Double = NEARBY_RADIUS_METERS,
): List<NearbyVendor> {
    val online = vendors.filter { it.isOnline(now) }
    if (myLat == null || myLng == null) return online.map { NearbyVendor(it, null) }
    return online
        .map { NearbyVendor(it, distanceMeters(myLat, myLng, it.lat, it.lng)) }
        .filter { it.distanceMeters!! <= radiusMeters }
        .sortedBy { it.distanceMeters }
}

// Straight-line distance on the Earth's surface (haversine formula).
fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * 6_371_000.0 * asin(sqrt(a))
}
