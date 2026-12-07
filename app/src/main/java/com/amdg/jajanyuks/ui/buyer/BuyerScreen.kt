package com.amdg.jajanyuks.ui.buyer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.domain.MAX_RADIUS_METERS
import com.amdg.jajanyuks.domain.MIN_RADIUS_METERS
import com.amdg.jajanyuks.domain.NearbyVendor
import com.amdg.jajanyuks.location.locationUpdates
import com.amdg.jajanyuks.ui.components.AccountTab
import com.amdg.jajanyuks.ui.components.JajanCard
import com.amdg.jajanyuks.ui.components.JajanLogo
import com.amdg.jajanyuks.ui.components.LogoutConfirmDialog
import com.amdg.jajanyuks.ui.components.LogoutNavItem
import com.amdg.jajanyuks.ui.components.StatusBadge
import com.amdg.jajanyuks.ui.components.formatDistance
import com.amdg.jajanyuks.ui.theme.JajanTheme
import com.amdg.jajanyuks.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng as MapLatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

// Free OpenStreetMap-based tiles: no API key, no billing. Swap for Google Maps later.
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val VENDORS = "vendors"
private const val ME = "me"
private const val VENDOR_DOTS = "vendor-dots"
private val JAKARTA = MapLatLng(-6.2, 106.8)

@Composable
fun BuyerScreen(
    onOpenVendor: (vendorId: String, tooFar: Boolean) -> Unit,
    onOpenOrder: (orderId: String) -> Unit,
    onLogout: () -> Unit,
    viewModel: BuyerViewModel = viewModel(factory = BuyerViewModel.Factory),
) {
    val context = LocalContext.current
    val result by viewModel.nearby.collectAsStateWithLifecycle()
    val nearby = result.vendors
    val me by viewModel.myLocation.collectAsStateWithLifecycle()
    val radius by viewModel.radiusMeters.collectAsStateWithLifecycle()
    val area by viewModel.area.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val openVendor = { id: String -> onOpenVendor(id, !viewModel.canOrderFrom(id)) }

    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    LaunchedEffect(Unit) {
        // Location for the map; on Android 13+ also notifications for "order ready".
        // Already-granted permissions are skipped by the system without showing a dialog.
        val wanted = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        launcher.launch(wanted.toTypedArray())
    }
    // While this screen is visible and permission is granted, follow the buyer's location every ~30 s.
    LaunchedEffect(hasPermission) {
        if (hasPermission) context.locationUpdates(30_000).collect { viewModel.updateMyLocation(it.latitude, it.longitude) }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val isSearching = searchFocused || searchQuery.isNotEmpty()
    val displayPoint = area ?: me
    var locationName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(displayPoint) {
        locationName = displayPoint?.let { reverseGeocode(context, it.lat, it.lng) }
    }

    BackHandler(enabled = selectedTab == 0 && isSearching) {
        searchQuery = ""
        searchFocused = false
        focusManager.clearFocus()
    }
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }
    val filtered = remember(nearby, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) nearby
        else nearby.filter {
            (it.vendor.name ?: "").contains(q, ignoreCase = true) ||
                (it.vendor.statusText ?: "").contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets(0),
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.Map, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_map)) },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_orders)) },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_account)) },
                    )
                    LogoutNavItem(onClick = { confirmLogout = true })
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> Column(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.xxs, bottom = Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        if (!isSearching) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        stringResource(if (area != null) R.string.map_area_label else R.string.your_location),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        locationName ?: stringResource(
                                            if (displayPoint == null) R.string.location_loading else R.string.location_active,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                JajanLogo(size = 40.dp, shape = MaterialTheme.shapes.extraSmall)
                            }
                            Text(
                                stringResource(R.string.buyer_greeting),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(R.string.search_vendors_hint)) },
                            leadingIcon = {
                                if (isSearching) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.close_search))
                                    }
                                } else {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                }
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_search))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { searchFocused = it.isFocused },
                        )
                    }
                    if (isSearching) {
                        val defaultName = stringResource(R.string.vendor_default_name)
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            if (filtered.isEmpty()) {
                                item {
                                    Text(
                                        stringResource(R.string.nearby_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            items(filtered, key = { it.vendor.id }) { item ->
                                VendorCardRow(item, defaultName) {
                                    focusManager.clearFocus()
                                    openVendor(item.vendor.id)
                                }
                            }
                        }
                    } else {
                        // weight(1f) gives the map all the height the list below doesn't use.
                        Box(
                            Modifier
                                .weight(1f)
                                .padding(horizontal = Spacing.md)
                                .clip(MaterialTheme.shapes.large),
                        ) {
                            VendorMap(
                                nearby = nearby,
                                me = me,
                                followingMe = area == null,
                                onOpenVendor = openVendor,
                                onSearchHere = viewModel::searchArea,
                                onBackToMe = viewModel::backToMyLocation,
                            )
                        }
                        NearbyList(
                            nearby = nearby,
                            hasPermission = hasPermission,
                            widened = result.widened,
                            radius = radius,
                            browsingArea = area != null,
                            onRadiusChange = viewModel::setRadius,
                            onOpenVendor = openVendor,
                            modifier = Modifier.weight(0.85f),
                        )
                    }
                }
                1 -> MyOrdersScreen(
                    onBack = { selectedTab = 0 },
                    onOpenOrder = onOpenOrder,
                    showBack = false,
                )
                2 -> AccountTab()
            }
        }
    }

    if (confirmLogout) {
        LogoutConfirmDialog(
            isLiveBlocked = false,
            onDismiss = { confirmLogout = false },
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
        )
    }

    message?.let {
        AlertDialog(
            onDismissRequest = viewModel::messageShown,
            text = { Text(stringResource(it)) },
            confirmButton = { TextButton(onClick = viewModel::messageShown) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
private fun NearbyList(
    nearby: List<NearbyVendor>,
    hasPermission: Boolean,
    widened: Boolean,
    radius: Double,
    browsingArea: Boolean,
    onRadiusChange: (Double) -> Unit,
    onOpenVendor: (String) -> Unit,
    modifier: Modifier,
) {
    val defaultName = stringResource(R.string.vendor_default_name)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                stringResource(
                    if (browsingArea) R.string.nearby_title_area else R.string.nearby_title,
                    formatDistance(radius),
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = Spacing.md, end = Spacing.md, top = Spacing.md),
            )
            // 0.5 to 5 km in 0.5 km steps: `steps` counts the stops between the two ends.
            Slider(
                value = radius.toFloat(),
                onValueChange = { onRadiusChange(it.toDouble()) },
                valueRange = MIN_RADIUS_METERS.toFloat()..MAX_RADIUS_METERS.toFloat(),
                steps = 8,
                modifier = Modifier.padding(horizontal = Spacing.md),
            )
            when {
                !browsingArea && !hasPermission -> Text(
                    stringResource(R.string.location_needed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.md),
                )
                nearby.isEmpty() -> Text(
                    stringResource(R.string.nearby_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.md),
                )
                // Nobody inside the radius: these are the nearest sellers anywhere.
                widened -> Text(
                    stringResource(R.string.nearby_widened, formatDistance(radius)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.md),
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                items(nearby, key = { it.vendor.id }) { item ->
                    VendorCardRow(item, defaultName) { onOpenVendor(item.vendor.id) }
                }
            }
        }
    }
}

@Composable
private fun VendorCardRow(item: NearbyVendor, defaultName: String, onClick: () -> Unit) {
    JajanCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.padding(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Icon(
                    Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(item.vendor.name ?: defaultName, style = MaterialTheme.typography.titleMedium)
                item.vendor.statusText?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusBadge(
                    text = stringResource(R.string.vendor_open_badge),
                    textColor = JajanTheme.extra.open,
                    containerColor = JajanTheme.extra.openContainer,
                )
            }
            item.distanceMeters?.let {
                Text(
                    formatDistance(it),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun VendorMap(
    nearby: List<NearbyVendor>,
    me: LatLng?,
    followingMe: Boolean,
    onOpenVendor: (String) -> Unit,
    onSearchHere: (LatLng) -> Unit,
    onBackToMe: () -> Unit,
) {
    val context = LocalContext.current
    val defaultName = stringResource(R.string.vendor_default_name)
    val mapView = remember { MapView(context) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) } // set once the style has loaded
    var centered by remember { mutableStateOf(false) }
    // The map's click listener is created once; this keeps it calling the latest callback.
    val openVendor by rememberUpdatedState(onOpenVendor)

    MapViewLifecycle(mapView)
    // Back on "my location": center the map on the buyer again.
    LaunchedEffect(followingMe) { if (followingMe) centered = false }

    Box(Modifier.fillMaxSize()) {
    // AndroidView embeds a classic Android View (MapLibre's MapView) inside Compose.
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
            mapView.getMapAsync { m ->
                m.cameraPosition = CameraPosition.Builder().target(JAKARTA).zoom(12.0).build()
                m.setStyle(STYLE_URL) { style ->
                    style.addSource(GeoJsonSource(ME))
                    style.addLayer(
                        CircleLayer("me-dot", ME).withProperties(
                            PropertyFactory.circleRadius(7f),
                            PropertyFactory.circleColor("#2563EB"),
                            PropertyFactory.circleStrokeWidth(3f),
                            PropertyFactory.circleStrokeColor("#FFFFFF"),
                        ),
                    )
                    style.addSource(GeoJsonSource(VENDORS))
                    style.addLayer(
                        CircleLayer(VENDOR_DOTS, VENDORS).withProperties(
                            PropertyFactory.circleRadius(9f),
                            PropertyFactory.circleColor("#F28A2E"),
                            PropertyFactory.circleStrokeWidth(2f),
                            PropertyFactory.circleStrokeColor("#FFFFFF"),
                        ),
                    )
                    style.addLayer(
                        SymbolLayer("vendor-names", VENDORS).withProperties(
                            PropertyFactory.textField(Expression.get("name")),
                            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
                            PropertyFactory.textSize(12f),
                            PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
                        ),
                    )
                    // Tapping a vendor dot opens that vendor's detail screen.
                    m.addOnMapClickListener { point ->
                        val hit = m.queryRenderedFeatures(m.projection.toScreenLocation(point), VENDOR_DOTS).firstOrNull()
                        hit?.getStringProperty("id")?.let { openVendor(it) }
                        hit != null
                    }
                    map = m
                }
            }
            mapView
        },
    )
        // Search around wherever the map is pointing now (e.g. another city).
        val mapActionColors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            Modifier.align(Alignment.BottomCenter).padding(Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            FilledTonalButton(
                colors = mapActionColors,
                onClick = { map?.cameraPosition?.target?.let { onSearchHere(LatLng(it.latitude, it.longitude)) } },
            ) { Text(stringResource(R.string.search_here)) }
            if (!followingMe) {
                FilledTonalButton(colors = mapActionColors, onClick = onBackToMe) {
                    Text(stringResource(R.string.back_to_me))
                }
            }
        }
    }

    // Re-runs whenever the vendors, the buyer's location or the map change: redraw the dots.
    LaunchedEffect(map, nearby, me, centered) {
        val m = map ?: return@LaunchedEffect
        val style = m.style ?: return@LaunchedEffect
        val features = nearby.map { (v, _) ->
            Feature.fromGeometry(Point.fromLngLat(v.lng, v.lat)).apply {
                addStringProperty("id", v.id)
                addStringProperty("name", v.name ?: defaultName)
            }
        }
        style.getSourceAs<GeoJsonSource>(VENDORS)?.setGeoJson(FeatureCollection.fromFeatures(features))
        val meFeatures = listOfNotNull(me?.let { Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)) })
        style.getSourceAs<GeoJsonSource>(ME)?.setGeoJson(FeatureCollection.fromFeatures(meFeatures))

        // Center once (and again after "back to my location"): on the buyer if known, else the first vendor.
        val target = me?.let { MapLatLng(it.lat, it.lng) } ?: nearby.firstOrNull()?.let { MapLatLng(it.vendor.lat, it.vendor.lng) }
        if (!centered && followingMe && target != null) {
            m.cameraPosition = CameraPosition.Builder().target(target).zoom(15.0).build()
            centered = true
        }
    }
}

// MapView needs to hear the screen's lifecycle (start, pause, ...) to load tiles and free memory.
@Composable
private fun MapViewLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            // Leaving the screen: wind the map down unless the activity already did.
            val state = lifecycle.currentState
            if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            if (state.isAtLeast(Lifecycle.State.CREATED)) mapView.onDestroy()
        }
    }
}

// Turns GPS coordinates into a short neighborhood + city label using Android's built-in Geocoder.
private suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
    val address: Address? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lng, 1) { list ->
                    if (cont.isActive) cont.resume(list.firstOrNull())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
        }
    }.getOrNull()
    listOfNotNull(address?.subLocality ?: address?.thoroughfare, address?.subAdminArea ?: address?.locality)
        .distinct()
        .joinToString(", ")
        .ifBlank { null }
}
