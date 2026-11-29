package com.amdg.jajanyuks.ui.buyer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.amdg.jajanyuks.JajanYuksApp
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.data.VendorRepository
import com.amdg.jajanyuks.domain.MAX_RADIUS_METERS
import com.amdg.jajanyuks.domain.MIN_RADIUS_METERS
import com.amdg.jajanyuks.domain.NEARBY_RADIUS_METERS
import com.amdg.jajanyuks.domain.NearbyResult
import com.amdg.jajanyuks.domain.RateLimiter
import com.amdg.jajanyuks.domain.TESTING_ORDER_ANY_DISTANCE
import com.amdg.jajanyuks.domain.distanceMeters
import com.amdg.jajanyuks.domain.nearbyOrNearest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class LatLng(val lat: Double, val lng: Double)

class BuyerViewModel(repository: VendorRepository) : ViewModel() {
    private val _myLocation = MutableStateFlow<LatLng?>(null)
    val myLocation: StateFlow<LatLng?> = _myLocation

    // Search radius chosen with the slider, 0.5-5 km.
    private val _radiusMeters = MutableStateFlow(NEARBY_RADIUS_METERS)
    val radiusMeters: StateFlow<Double> = _radiusMeters

    // null = search around the buyer; otherwise the map area the buyer chose ("Cari di area ini").
    private val _area = MutableStateFlow<LatLng?>(null)
    val area: StateFlow<LatLng?> = _area

    // One-time message (e.g. "too many searches"), as a string resource id.
    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message
    fun messageShown() { _message.value = null }

    private val areaSearches = RateLimiter(max = 5, windowMillis = 60_000)

    // `combine` recomputes the list whenever the vendors, the buyer, the area or the radius change.
    val nearby: StateFlow<NearbyResult> =
        combine(repository.liveVendors(), _myLocation, _area, _radiusMeters) { vendors, me, area, radius ->
            val center = area ?: me
            nearbyOrNearest(vendors, center?.lat, center?.lng, radius)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NearbyResult(emptyList(), widened = false))

    fun updateMyLocation(lat: Double, lng: Double) {
        _myLocation.value = LatLng(lat, lng)
    }

    fun setRadius(meters: Double) {
        _radiusMeters.value = meters.coerceIn(MIN_RADIUS_METERS, MAX_RADIUS_METERS)
    }

    fun searchArea(center: LatLng) {
        if (areaSearches.tryAcquire()) _area.value = center else _message.value = R.string.search_too_often
    }

    fun backToMyLocation() { _area.value = null }

    // The buyer walks to pick up, so ordering is only allowed within 5 km of where they really are.
    fun canOrderFrom(vendorId: String): Boolean {
        if (TESTING_ORDER_ANY_DISTANCE) return true
        val me = _myLocation.value ?: return true // location unknown: don't block
        val vendor = nearby.value.vendors.find { it.vendor.id == vendorId }?.vendor ?: return true
        return distanceMeters(me.lat, me.lng, vendor.lat, vendor.lng) <= MAX_RADIUS_METERS
    }

    companion object {
        // Tells Compose's viewModel() how to build this ViewModel with its repository.
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as JajanYuksApp
                BuyerViewModel(app.container.vendorRepository)
            }
        }
    }
}
