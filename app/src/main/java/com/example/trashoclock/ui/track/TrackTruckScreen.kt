package com.example.trashoclock.ui.track

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.CollectionPoint
import com.example.trashoclock.data.Eta
import com.example.trashoclock.data.asString
import com.example.trashoclock.ui.components.appLocale
import com.example.trashoclock.ui.components.StatusBarIcons
import com.example.trashoclock.ui.components.card
import com.example.trashoclock.ui.home.Header
import com.example.trashoclock.ui.settings.SettingsSwitch
import com.example.trashoclock.ui.theme.ChipGreen
import com.example.trashoclock.ui.theme.ErrorRed
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.ImagePlaceholderGray
import com.example.trashoclock.ui.theme.Ink
import com.example.trashoclock.ui.theme.Mint
import com.example.trashoclock.ui.theme.ScheduleLine
import com.example.trashoclock.ui.theme.SurfaceColor
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins
import org.osmdroid.util.GeoPoint
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val HeaderHeight = 104.dp
/** The header's and the sheet's rounded corners; the map runs underneath them. */
private val HeaderCorner = 36.dp
private val SheetCorner = 28.dp

private val LocationPermissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/** So the my-location prompt appears once per app launch, not every time the tab opens. */
private var askedForLocationThisLaunch = false

/**
 * 09 Track Truck: the barangay's collection route on an OpenStreetMap map, with the
 * live truck and its ETA when a driver is sharing their location. [onBack] returns to Home.
 * [contentPadding] reserves space for the bottom nav bar drawn by the parent.
 */
@Composable
fun TrackTruckScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: TrackTruckViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    // Listeners (and Driver Mode) run only while this screen is open
    DisposableEffect(viewModel) {
        viewModel.start()
        onDispose { viewModel.stop() }
    }
    // Driver Mode is foreground-only: pause it while the app is in the background
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.resumeDriverUpdates()
                Lifecycle.Event.ON_STOP -> viewModel.pauseDriverUpdates()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }

    var hasLocation by remember { mutableStateOf(context.hasLocationPermission()) }
    var driverWaitingForPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasLocation = result.values.any { it }
        if (driverWaitingForPermission) {
            driverWaitingForPermission = false
            // Without permission the ViewModel explains why Driver Mode can't turn on
            viewModel.startDriverMode()
        }
    }
    // The my-location dot is optional, so this is asked once and the screen works either way
    LaunchedEffect(Unit) {
        if (!hasLocation && !askedForLocationThisLaunch) {
            askedForLocationThisLaunch = true
            permissionLauncher.launch(LocationPermissions)
        }
    }

    TrackTruckContent(
        state = state,
        contentPadding = contentPadding,
        isConnected = rememberIsConnected().value,
        showMyLocation = hasLocation,
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        onDriverModeChange = { on ->
            when {
                !on -> viewModel.stopDriverMode()
                context.hasLocationPermission() -> {
                    hasLocation = true
                    viewModel.startDriverMode()
                }
                else -> {
                    driverWaitingForPermission = true
                    permissionLauncher.launch(LocationPermissions)
                }
            }
        },
    )
}

@Composable
internal fun TrackTruckContent(
    state: TrackTruckUiState,
    contentPadding: PaddingValues,
    isConnected: Boolean,
    showMyLocation: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onDriverModeChange: (Boolean) -> Unit,
) {
    StatusBarIcons(dark = false)
    val density = LocalDensity.current
    var sheetHeight by remember { mutableStateOf(0.dp) }
    var recenter by remember { mutableIntStateOf(0) }
    val navBarHeight = contentPadding.calculateBottomPadding()
    val sheetBottom = (navBarHeight - SheetCorner).coerceAtLeast(0.dp)

    val points = (state.points as? PointsState.Loaded)?.points.orEmpty()
    // The live truck's position, whether or not it's inside the service area. The map never
    // auto-centers on it; only the re-center button moves the view to the truck.
    val live: Pair<Double, Double>? = when (val t = state.truck) {
        is TruckStatus.Online -> t.lat to t.lng
        is TruckStatus.OutsideServiceArea -> t.lat to t.lng
        else -> null
    }
    val truckPosition = remember(live) { live?.let { GeoPoint(it.first, it.second) } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Mint)
    ) {
        TrackMap(
            points = points,
            truck = truckPosition,
            showMyLocation = showMyLocation,
            routeColor = Green,
            recenterOnTruck = recenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = HeaderHeight - HeaderCorner,
                    bottom = (sheetBottom + sheetHeight - SheetCorner).coerceAtLeast(0.dp),
                )
        )

        Header(state.address, state.profileError, onSettings = onOpenSettings)

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HeaderHeight + 12.dp, start = 16.dp, end = 16.dp)
        ) {
            BackButton(onBack)
            if (state.isDriver) {
                DriverModeCard(state.driverMode, state.driverError?.asString(), onDriverModeChange)
            }
            mapNotice(state, isConnected)?.let { Notice(it) }
        }

        if (truckPosition != null) {
            RecenterButton(
                onClick = { recenter++ },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = sheetBottom + sheetHeight + 12.dp)
            )
        }

        StatusSheet(
            status = state.truck,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = sheetBottom)
                .onSizeChanged { sheetHeight = with(density) { it.height.toDp() } },
            // Runs on under the nav bar's rounded corners, so no gap shows there
            extraBottom = navBarHeight - sheetBottom,
        )
    }
}

/** The most important problem with the map's data, or null if there's none. */
@Composable
private fun mapNotice(state: TrackTruckUiState, isConnected: Boolean): String? = when {
    !isConnected -> stringResource(R.string.track_no_internet)
    state.points is PointsState.Error -> state.points.message.asString()
    state.truck == TruckStatus.NoBarangay -> null // The sheet explains this one
    state.points is PointsState.Loaded && state.points.points.isEmpty() -> stringResource(R.string.track_no_points)
    else -> null
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .card(radius = 22.dp, shadowBlur = 7.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(R.string.back_to_home),
            colorFilter = ColorFilter.tint(Ink),
        )
    }
}

@Composable
private fun DriverModeCard(on: Boolean, error: String?, onChange: (Boolean) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .card(radius = 18.dp, shadowBlur = 7.dp)
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.driver_mode), style = poppins(14, FontWeight.Bold), color = Ink)
                Text(
                    stringResource(if (on) R.string.driver_mode_on else R.string.driver_mode_off),
                    style = poppins(11),
                    color = TextMuted,
                )
            }
            SettingsSwitch(checked = on, onCheckedChange = onChange)
        }
        error?.let { Text(it, style = poppins(11, FontWeight.Medium), color = ErrorRed, modifier = Modifier.padding(top = 4.dp)) }
    }
}

@Composable
private fun Notice(text: String) {
    Text(
        text,
        style = poppins(12, FontWeight.Medium),
        color = Ink,
        modifier = Modifier
            .fillMaxWidth()
            .card(radius = 14.dp, shadowBlur = 7.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

@Composable
private fun RecenterButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.track_recenter)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(52.dp)
            .card(radius = 26.dp, shadowBlur = 7.dp, color = Green)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
    ) {
        Image(painterResource(R.drawable.ic_recenter), contentDescription = null)
    }
}

/** The bottom sheet: live ETA, offline, or why there's nothing to show. */
@Composable
private fun StatusSheet(status: TruckStatus, extraBottom: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .card(radius = SheetCorner, shadowBlur = 10.dp, shadowY = (-3).dp)
            .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 18.dp + extraBottom)
    ) {
        // Drag-handle look from the design; the sheet itself doesn't move
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 40.dp, height = 4.dp)
                .background(ScheduleLine, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.height(12.dp))
        when (status) {
            TruckStatus.Loading -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 72.dp)) {
                CircularProgressIndicator(color = Green, strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.track_loading), style = poppins(14, FontWeight.Medium), color = TextMuted)
            }
            is TruckStatus.Online -> OnlineContent(status.eta)
            is TruckStatus.OutsideServiceArea -> {
                StatusChip(live = true)
                SheetTitle(stringResource(R.string.track_outside_area_title))
                SheetBody(stringResource(R.string.track_outside_area_message))
            }
            is TruckStatus.Offline -> {
                StatusChip(live = false)
                SheetTitle(stringResource(R.string.track_offline_title))
                SheetBody(stringResource(R.string.track_offline_message))
                status.lastSeen?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.track_last_seen, formatLastSeen(it, appLocale(), stringResource(R.string.today))),
                        style = poppins(12, FontWeight.Medium),
                        color = TextMuted,
                    )
                }
            }
            TruckStatus.NoTruck -> {
                StatusChip(live = false)
                SheetTitle(stringResource(R.string.track_no_truck_title))
                SheetBody(stringResource(R.string.track_no_truck))
            }
            TruckStatus.NoBarangay -> {
                StatusChip(live = false)
                SheetTitle(stringResource(R.string.track_no_truck_title))
                SheetBody(stringResource(R.string.track_no_barangay))
            }
            is TruckStatus.Error -> {
                SheetTitle(stringResource(R.string.track_error_title))
                SheetBody(status.message.asString())
            }
        }
    }
}

@Composable
private fun OnlineContent(eta: Eta?) {
    StatusChip(live = true)
    if (eta != null) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
            Text(
                if (eta.arrivingNow) stringResource(R.string.track_arriving_now)
                else pluralStringResource(R.plurals.track_minutes, eta.minutes, eta.minutes),
                style = poppins(30, FontWeight.Bold),
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                distanceLabel(eta.distanceMeters),
                style = poppins(16),
                color = TextMuted,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
    SheetBody(stringResource(R.string.track_on_the_way))
    eta?.point?.let { NextStop(it) }
}

@Composable
private fun NextStop(point: CollectionPoint) {
    Spacer(Modifier.height(6.dp))
    Text(
        stringResource(R.string.track_next_stop, point.name),
        style = poppins(12, FontWeight.SemiBold),
        color = Green,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The green "Live" chip with a pulsing dot, or the gray "Offline" one. */
@Composable
private fun StatusChip(live: Boolean) {
    val dotAlpha = if (live) {
        val pulse = rememberInfiniteTransition(label = "live")
        pulse.animateFloat(1f, 0.3f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "dot").value
    } else 1f
    val textColor = if (live) Green else TextMuted
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (live) ChipGreen else ImagePlaceholderGray)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .alpha(dotAlpha)
                .background(textColor, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(if (live) R.string.track_live else R.string.track_offline_chip),
            style = poppins(12, FontWeight.SemiBold),
            color = textColor,
        )
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = poppins(24, FontWeight.Bold), color = Ink, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun SheetBody(text: String) {
    Text(text, style = poppins(13), color = TextMuted, modifier = Modifier.padding(top = 2.dp))
}

/** "(800 m)" rounded to 10 m, or "(1.2 km)" from 1 km up. */
@Composable
private fun distanceLabel(meters: Double): String =
    if (meters < 1000) stringResource(R.string.track_distance_m, ((meters / 10).roundToInt() * 10).coerceAtLeast(0))
    else stringResource(R.string.track_distance_km, String.format(appLocale(), "%.1f", meters / 1000))

private val ManilaZone: ZoneId = ZoneId.of("Asia/Manila")

/** "Today, 3:45 PM" or "Nov 28, 3:45 PM", in Philippine time whatever the phone's time zone. */
internal fun formatLastSeen(date: Date, locale: Locale, todayLabel: String, now: Instant = Instant.now()): String {
    val seen = date.toInstant().atZone(ManilaZone)
    val time = DateTimeFormatter.ofPattern("h:mm a", locale).format(seen)
    return if (seen.toLocalDate() == now.atZone(ManilaZone).toLocalDate()) "$todayLabel, $time"
    else DateTimeFormatter.ofPattern("MMM d, h:mm a", locale).format(seen)
}

private fun Context.hasLocationPermission() =
    LocationPermissions.any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

/** Whether the phone has a network with internet, updated live. */
@Composable
private fun rememberIsConnected(): State<Boolean> {
    val context = LocalContext.current
    val connectivity = remember { context.getSystemService(ConnectivityManager::class.java) }
    val connected = remember { mutableStateOf(connectivity.hasInternet()) }
    DisposableEffect(connectivity) {
        val main = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                main.post { connected.value = hasInternet }
            }

            override fun onLost(network: Network) {
                main.post { connected.value = false }
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }
    return connected
}

private fun ConnectivityManager.hasInternet(): Boolean =
    getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
