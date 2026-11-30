package com.example.trashoclock.ui.track

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Paint
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.trashoclock.R
import com.example.trashoclock.data.CollectionPoint
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.infowindow.InfoWindow
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/** Zoom level that fits a barangay's few collection points, a few hundred meters apart. */
private const val ROUTE_ZOOM = 17.0

/**
 * OpenStreetMap's standard tiles, the same as osmdroid's built-in MAPNIK source except for one
 * flag. MAPNIK sends its own "packageName/versionCode" User-Agent, and OSM blocks every
 * "com.example.…" one, so the map would be "Access blocked" tiles. Without
 * FLAG_USER_AGENT_NORMALIZED, osmdroid sends our userAgentValue (set in [createMapView]) instead.
 */
private val OsmTiles = XYTileSource(
    "Mapnik", 0, 19, 256, ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors",
    TileSourcePolicy(
        2,
        TileSourcePolicy.FLAG_NO_BULK or TileSourcePolicy.FLAG_NO_PREVENTIVE or TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL,
    ),
)

/** How much of the map's bottom edge the bottom sheet's rounded corners cover. */
private const val SHEET_OVERLAP_DP = 32

/** How long the truck marker glides from one location update to the next (updates come every 5 s). */
private const val TRUCK_GLIDE_MILLIS = 1_500L

/**
 * The OpenStreetMap map for Track Truck: collection point pins joined by the route line,
 * the truck marker when [truck] isn't null, and the my-location dot when [showMyLocation].
 * Each change of [recenterOnTruck] (after the first) moves the map to the truck.
 */
@Composable
internal fun TrackMap(
    points: List<CollectionPoint>,
    truck: GeoPoint?,
    showMyLocation: Boolean,
    routeColor: Color,
    recenterOnTruck: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val controller = remember { TrackMapController(createMapView(context)) }

    // MapView needs onResume/onPause to start and stop tile loading and the GPS overlay
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> controller.onResume()
                Lifecycle.Event.ON_PAUSE -> controller.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            controller.onPause()
            controller.detach()
        }
    }

    LaunchedEffect(controller, points, routeColor) { controller.setPoints(points, routeColor.toArgb()) }
    LaunchedEffect(controller, truck) { controller.setTruck(truck) }
    LaunchedEffect(controller, showMyLocation) { controller.setMyLocation(showMyLocation) }
    LaunchedEffect(controller, recenterOnTruck) { if (recenterOnTruck > 0) controller.centerOnTruck() }

    AndroidView(factory = { controller.map }, modifier = modifier)
}

private fun createMapView(context: Context): MapView {
    // OpenStreetMap's tile servers require an app-specific User-Agent, set before any MapView exists.
    // The package name alone isn't enough: OSM answers "com.example.…" (and "osmdroid") with an
    // "Access blocked" image instead of the map, so it's "TrashOClock/1.0 (com.example.trashoclock)".
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0"
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        userAgentValue = "TrashOClock/$version (${context.packageName})"
    }
    return MapView(context).apply {
        setTileSource(OsmTiles)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        // Keep the map from scrolling past the poles or zooming out to repeated worlds
        isVerticalMapRepetitionEnabled = false
        minZoomLevel = 4.0
        controller.setZoom(ROUTE_ZOOM)
    }
}

/** Owns the osmdroid overlays, so Compose only has to hand it new data. */
private class TrackMapController(val map: MapView) {
    private val context = map.context
    private val density = context.resources.displayMetrics.density

    private val route = Polyline(map).apply {
        outlinePaint.strokeWidth = 5f * density
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
        // Tapping the line shouldn't open an empty bubble
        infoWindow = null
    }
    // OSM's tile policy requires visible attribution; lifted clear of the sheet's rounded top
    private val attribution = CopyrightOverlay(context).apply {
        setTextSize(10)
        setOffset((8 * density).toInt(), (SHEET_OVERLAP_DP * density).toInt())
    }
    private var pointMarkers: List<Marker> = emptyList()
    private var truckMarker: Marker? = null
    private var myLocation: MyLocationNewOverlay? = null
    private var glide: ValueAnimator? = null
    private var resumed = false

    /** The point IDs the map was last centered on, so live updates don't keep yanking the view. */
    private var centeredOn: List<String>? = null

    fun setPoints(points: List<CollectionPoint>, routeColor: Int) {
        InfoWindow.closeAllInfoWindowsOn(map)
        route.outlinePaint.color = routeColor
        route.setPoints(points.map { GeoPoint(it.lat, it.lng) })
        pointMarkers = points.map { p ->
            Marker(map).apply {
                position = GeoPoint(p.lat, p.lng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = ContextCompat.getDrawable(context, R.drawable.ic_map_collection_point)
                // The default bubble shows these when the pin is tapped
                title = p.name
                snippet = p.address
            }
        }
        rebuildOverlays()

        val ids = points.map { it.id }
        if (points.isNotEmpty() && ids != centeredOn) {
            centeredOn = ids
            map.controller.setZoom(ROUTE_ZOOM)
            map.controller.setCenter(
                GeoPoint(points.map { it.lat }.average(), points.map { it.lng }.average())
            )
        }
    }

    fun setTruck(position: GeoPoint?) {
        val marker = truckMarker
        when {
            position == null -> {
                glide?.cancel()
                if (marker != null) {
                    marker.closeInfoWindow()
                    truckMarker = null
                    rebuildOverlays()
                }
            }
            marker == null -> {
                truckMarker = Marker(map).apply {
                    this.position = position
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_map_truck)
                    title = context.getString(R.string.track_truck_marker)
                    setInfoWindow(null)
                }
                rebuildOverlays()
            }
            else -> glideTo(marker, position)
        }
    }

    /** Moves the truck smoothly from wherever it is now (even mid-glide) to [target]. */
    private fun glideTo(marker: Marker, target: GeoPoint) {
        glide?.cancel()
        val start = GeoPoint(marker.position.latitude, marker.position.longitude)
        if (start.latitude == target.latitude && start.longitude == target.longitude) return
        glide = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = TRUCK_GLIDE_MILLIS
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedFraction.toDouble()
                marker.position = GeoPoint(
                    start.latitude + (target.latitude - start.latitude) * t,
                    start.longitude + (target.longitude - start.longitude) * t,
                )
                map.invalidate()
            }
            start()
        }
    }

    fun centerOnTruck() {
        val position = truckMarker?.position ?: return
        map.controller.animateTo(position, ROUTE_ZOOM, 600L)
    }

    fun setMyLocation(show: Boolean) {
        if (show && myLocation == null) {
            myLocation = MyLocationNewOverlay(GpsMyLocationProvider(context), map).also {
                if (resumed) it.enableMyLocation()
            }
            rebuildOverlays()
        } else if (!show && myLocation != null) {
            myLocation?.disableMyLocation()
            myLocation = null
            rebuildOverlays()
        }
    }

    /** Draw order, bottom to top: route line, pins, my location, truck, attribution. */
    private fun rebuildOverlays() {
        map.overlays.clear()
        map.overlays.add(route)
        map.overlays.addAll(pointMarkers)
        myLocation?.let { map.overlays.add(it) }
        truckMarker?.let { map.overlays.add(it) }
        map.overlays.add(attribution)
        map.invalidate()
    }

    fun onResume() {
        resumed = true
        map.onResume()
        myLocation?.enableMyLocation()
    }

    fun onPause() {
        if (!resumed) return
        resumed = false
        glide?.cancel()
        myLocation?.disableMyLocation()
        map.onPause()
    }

    fun detach() {
        glide?.cancel()
        InfoWindow.closeAllInfoWindowsOn(map)
        map.onDetach()
    }
}
