package com.amdg.jajanyuks.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

const val NEARBY_RADIUS_METERS = 1_000.0 // default search radius
const val MIN_RADIUS_METERS = 500.0
const val MAX_RADIUS_METERS = 5_000.0 // the buyer can widen the search up to this, and order only within it

// TESTING ONLY (added 2026-11-29): lets a buyer order from a seller at any distance,
// so a phone and an emulator far apart can test together. Set to false before the demo.
const val TESTING_ORDER_ANY_DISTANCE = true

data class NearbyVendor(val vendor: Vendor, val distanceMeters: Double?)

// widened = nobody was inside the radius, so `vendors` are the nearest ones at any distance.
data class NearbyResult(val vendors: List<NearbyVendor>, val widened: Boolean)

const val WIDE_RESULTS = 10 // how many nearest sellers to show when widening

// Sellers inside the radius; if there are none, "go wide": the nearest WIDE_RESULTS sellers anywhere.
fun nearbyOrNearest(
    vendors: List<Vendor>,
    lat: Double?,
    lng: Double?,
    radiusMeters: Double,
    now: Long = System.currentTimeMillis(),
): NearbyResult {
    val inRadius = nearbyVendors(vendors, lat, lng, now, radiusMeters)
    if (inRadius.isNotEmpty() || lat == null || lng == null) return NearbyResult(inRadius, widened = false)
    return NearbyResult(nearbyVendors(vendors, lat, lng, now, Double.MAX_VALUE).take(WIDE_RESULTS), widened = true)
}

// Online vendors within `radiusMeters` of a point (the buyer, or a map area), closest first.
// If the point is unknown, show every online vendor (without a distance).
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
