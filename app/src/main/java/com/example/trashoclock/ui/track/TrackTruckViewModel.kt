package com.example.trashoclock.ui.track

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.pm.PackageManager
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.trashoclock.R
import com.example.trashoclock.data.CollectionPoint
import com.example.trashoclock.data.Eta
import com.example.trashoclock.data.Truck
import com.example.trashoclock.data.TruckTracking
import com.example.trashoclock.data.UiText
import com.example.trashoclock.data.realMessage
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.home.UserAddress
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Date

sealed interface PointsState {
    data object Loading : PointsState
    data class Loaded(val points: List<CollectionPoint>) : PointsState
    data class Error(val message: UiText) : PointsState
}

sealed interface TruckStatus {
    data object Loading : TruckStatus
    /** The user's profile has no BarangayID. */
    data object NoBarangay : TruckStatus
    /** No Trucks/truck_{BarangayID} document. */
    data object NoTruck : TruckStatus
    data class Offline(val lastSeen: Date?) : TruckStatus
    /** [eta] is null when the barangay has no collection points. */
    data class Online(val lat: Double, val lng: Double, val eta: Eta?) : TruckStatus
    /** Live, but too far from every collection point to trust (see [TruckTracking.SERVICE_AREA_LIMIT_METERS]). */
    data class OutsideServiceArea(val lat: Double, val lng: Double) : TruckStatus
    data class Error(val message: UiText) : TruckStatus
}

data class TrackTruckUiState(
    val address: UserAddress? = null,
    val profileError: UiText? = null,
    val barangayId: String? = null,
    /** Users/{uid}.Role == "driver": shows the Driver Mode toggle. */
    val isDriver: Boolean = false,
    val points: PointsState = PointsState.Loading,
    val truck: TruckStatus = TruckStatus.Loading,
    val driverMode: Boolean = false,
    val driverError: UiText? = null,
    val signedOut: Boolean = false,
)

/**
 * Listens to the user's Users/{uid} document, then to their barangay's truck
 * (Trucks/truck_{BarangayID}) and collection points. Re-checks every 15 seconds whether the
 * truck's last update went stale. In Driver Mode it also writes this phone's GPS location
 * to the truck document every 5 seconds, while the screen is in the foreground.
 *
 * The screen calls [start] when it opens and [stop] when it's left, since this ViewModel
 * outlives the tab.
 */
class TrackTruckViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val locationClient = LocationServices.getFusedLocationProviderClient(application)

    private val _state = MutableStateFlow(TrackTruckUiState())
    val state: StateFlow<TrackTruckUiState> = _state.asStateFlow()

    private var started = false
    private var userListener: ListenerRegistration? = null
    private var truckListener: ListenerRegistration? = null
    private var pointsListener: ListenerRegistration? = null
    private var listeningBarangay: String? = null
    private var recheckJob: Job? = null

    // The latest raw data; [recompute] turns it into [TrackTruckUiState.truck]
    private var truck: Truck? = null
    private var truckLoaded = false
    private var truckError: UiText? = null
    private var points: List<CollectionPoint> = emptyList()

    /** True while this phone is sending location updates (Driver Mode on and app in the foreground). */
    private var sendingLocation = false
    /** The truck document Driver Mode writes to; fixed when Driver Mode starts. */
    private var driverTruckId: String? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            stopDriverMode()
            removeListeners()
            _state.value = TrackTruckUiState(signedOut = true)
        } else if (userListener == null) {
            _state.value = TrackTruckUiState()
            listenToUser(uid)
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            writeDriverLocation(location.latitude, location.longitude)
        }
    }

    fun start() {
        if (started) return
        started = true
        auth.addAuthStateListener(authListener)
        recheckJob = viewModelScope.launch {
            while (isActive) {
                delay(TruckTracking.RECHECK_EVERY_MILLIS)
                recompute()
            }
        }
    }

    /** The screen was left: Driver Mode turns off and every listener stops. */
    fun stop() {
        if (!started) return
        started = false
        stopDriverMode()
        auth.removeAuthStateListener(authListener)
        removeListeners()
        recheckJob?.cancel()
        recheckJob = null
        _state.value = TrackTruckUiState()
    }

    private fun listenToUser(uid: String) {
        userListener = db.collection("Users").document(uid).addSnapshotListener { doc, error ->
            if (error != null) {
                Log.e(TAG, "Couldn't load Users/$uid: ${error.message}", error)
                _state.update { it.copy(profileError = uiText(R.string.error_load_address, error.realMessage())) }
                return@addSnapshotListener
            }
            if (doc == null || !doc.exists()) {
                if (doc?.metadata?.isFromCache == false) {
                    _state.update { it.copy(profileError = uiText(R.string.error_profile_missing)) }
                }
                return@addSnapshotListener
            }
            val address = UserAddress(
                street = doc.getString("Street").orEmpty(),
                city = doc.getString("City").orEmpty(),
                province = doc.getString("Province").orEmpty(),
            )
            val isDriver = doc.getString("Role")?.trim().equals("driver", ignoreCase = true)
            val barangayId = doc.getString("BarangayID").orEmpty()
            _state.update { it.copy(address = address, profileError = null, isDriver = isDriver, barangayId = barangayId) }

            if (!isDriver) stopDriverMode()
            if (barangayId != listeningBarangay) {
                // A driver who moves barangay stops reporting for the old truck
                stopDriverMode()
                listeningBarangay = barangayId
                listenToBarangay(barangayId)
            }
        }
    }

    private fun listenToBarangay(barangayId: String) {
        truckListener?.remove()
        pointsListener?.remove()
        truck = null
        truckLoaded = false
        truckError = null
        points = emptyList()

        if (barangayId.isBlank()) {
            _state.update { it.copy(points = PointsState.Loaded(emptyList()), truck = TruckStatus.NoBarangay) }
            return
        }
        _state.update { it.copy(points = PointsState.Loading, truck = TruckStatus.Loading) }

        truckListener = db.collection("Trucks").document(TruckTracking.truckDocId(barangayId))
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    Log.e(TAG, "Couldn't load Trucks/${TruckTracking.truckDocId(barangayId)}: ${error.message}", error)
                    truckError = uiText(R.string.track_error_truck, error.realMessage())
                } else {
                    truckError = null
                    truck = doc?.takeIf { it.exists() }?.let(::truckFrom)
                    truckLoaded = true
                }
                recompute()
            }

        // Equality only, sorted here, so Firestore needs no composite index
        pointsListener = db.collection("CollectionPoints")
            .whereEqualTo("BarangayID", barangayId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Couldn't load CollectionPoints for $barangayId: ${error.message}", error)
                    _state.update { it.copy(points = PointsState.Error(uiText(R.string.track_error_points, error.realMessage()))) }
                    return@addSnapshotListener
                }
                points = snapshot?.documents.orEmpty().mapNotNull(::pointFrom).sortedBy { it.order }
                _state.update { it.copy(points = PointsState.Loaded(points)) }
                recompute()
            }
    }

    /** Turns the latest truck and points into the status the screen shows, using the current time. */
    private fun recompute() {
        if (listeningBarangay.isNullOrBlank()) return
        val status = when {
            truckError != null -> TruckStatus.Error(truckError!!)
            !truckLoaded -> TruckStatus.Loading
            truck == null -> TruckStatus.NoTruck
            TruckTracking.isOnline(truck, System.currentTimeMillis()) -> {
                val t = truck!!
                val lat = t.lat!!
                val lng = t.lng!!
                if (TruckTracking.isOutsideServiceArea(lat, lng, points)) TruckStatus.OutsideServiceArea(lat, lng)
                else TruckStatus.Online(lat, lng, TruckTracking.eta(t, points))
            }
            else -> TruckStatus.Offline(truck!!.updatedAt)
        }
        _state.update { it.copy(truck = status) }
    }

    // ---- Driver Mode ----

    /** Turns Driver Mode on. The screen asks for location permission first. */
    fun startDriverMode() {
        val s = _state.value
        val barangayId = s.barangayId
        if (!s.isDriver || barangayId.isNullOrBlank()) return
        if (!hasLocationPermission()) {
            _state.update { it.copy(driverError = uiText(R.string.driver_permission_needed)) }
            return
        }
        driverTruckId = TruckTracking.truckDocId(barangayId)
        _state.update { it.copy(driverMode = true, driverError = null) }
        resumeDriverUpdates()
    }

    /** Turns Driver Mode off and marks the truck offline. */
    fun stopDriverMode() {
        pauseDriverUpdates()
        driverTruckId = null
        if (_state.value.driverMode) _state.update { it.copy(driverMode = false) }
    }

    /** The app came back to the foreground: Driver Mode carries on if it was on. */
    @SuppressLint("MissingPermission") // Checked by hasLocationPermission()
    fun resumeDriverUpdates() {
        if (!_state.value.driverMode || sendingLocation || driverTruckId == null) return
        if (!hasLocationPermission()) {
            stopDriverMode()
            _state.update { it.copy(driverError = uiText(R.string.driver_permission_needed)) }
            return
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, DRIVER_INTERVAL_MILLIS)
            .setMinUpdateIntervalMillis(DRIVER_INTERVAL_MILLIS)
            .build()
        sendingLocation = true
        locationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            .addOnFailureListener { e ->
                Log.e(TAG, "Couldn't start location updates: ${e.message}", e)
                sendingLocation = false
                _state.update { it.copy(driverMode = false, driverError = uiText(R.string.driver_error_location, e.realMessage())) }
            }
    }

    /** The app went to the background (foreground-only tracking): stop sending and go offline. */
    fun pauseDriverUpdates() {
        if (!sendingLocation) return
        sendingLocation = false
        locationClient.removeLocationUpdates(locationCallback)
        val truckId = driverTruckId ?: return
        db.collection("Trucks").document(truckId)
            .update("IsOnline", false)
            .addOnFailureListener { e -> Log.e(TAG, "Couldn't set Trucks/$truckId offline: ${e.message}", e) }
    }

    private fun writeDriverLocation(lat: Double, lng: Double) {
        val truckId = driverTruckId ?: return
        if (!sendingLocation) return
        db.collection("Trucks").document(truckId)
            .update(
                mapOf(
                    "Lat" to lat,
                    "Lng" to lng,
                    // The server's clock, so every phone judges "2 minutes old" the same way
                    "UpdatedAt" to FieldValue.serverTimestamp(),
                    "IsOnline" to true,
                )
            )
            .addOnSuccessListener {
                if (_state.value.driverError != null) _state.update { it.copy(driverError = null) }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Couldn't write the driver's location to Trucks/$truckId: ${e.message}", e)
                val notFound = (e as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.NOT_FOUND
                if (notFound) stopDriverMode()
                _state.update {
                    it.copy(driverError = if (notFound) uiText(R.string.driver_error_no_truck) else uiText(R.string.driver_error_write, e.realMessage()))
                }
            }
    }

    private fun hasLocationPermission(): Boolean {
        val app = getApplication<Application>()
        return listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(app, it) == PackageManager.PERMISSION_GRANTED }
    }

    fun driverErrorShown() = _state.update { it.copy(driverError = null) }

    private fun removeListeners() {
        userListener?.remove()
        truckListener?.remove()
        pointsListener?.remove()
        userListener = null
        truckListener = null
        pointsListener = null
        listeningBarangay = null
        truck = null
        truckLoaded = false
        truckError = null
        points = emptyList()
    }

    override fun onCleared() {
        stop()
    }

    private companion object {
        const val TAG = "TrackTruckViewModel"
        const val DRIVER_INTERVAL_MILLIS = 5_000L

        fun truckFrom(doc: DocumentSnapshot) = Truck(
            id = doc.id,
            driverName = doc.getString("DriverName").orEmpty(),
            isOnline = doc.getBoolean("IsOnline") == true,
            lat = doc.getDouble("Lat"),
            lng = doc.getDouble("Lng"),
            // A just-written server timestamp is still pending locally; use the estimate meanwhile
            updatedAt = doc.getTimestamp("UpdatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate(),
        )

        /** Null (and logged) if Lat or Lng is missing, since it can't go on the map. */
        fun pointFrom(doc: DocumentSnapshot): CollectionPoint? {
            val lat = doc.getDouble("Lat")
            val lng = doc.getDouble("Lng")
            if (lat == null || lng == null) {
                Log.e(TAG, "CollectionPoints/${doc.id} has no Lat/Lng, so it's left off the map")
                return null
            }
            return CollectionPoint(
                id = doc.id,
                name = doc.getString("Name").orEmpty(),
                address = doc.getString("Address").orEmpty(),
                lat = lat,
                lng = lng,
                order = doc.getLong("Order") ?: Long.MAX_VALUE,
            )
        }
    }
}
