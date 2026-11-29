package com.example.trashoclock.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.UiText
import com.example.trashoclock.data.realMessage
import com.example.trashoclock.data.uiText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The address saved in Users/{uid} at sign up, shown in the Home header. */
data class UserAddress(val street: String, val city: String, val province: String)

sealed interface ScheduleUiState {
    data object Loading : ScheduleUiState
    /** [schedule] is null when the barangay has no Schedules document yet. */
    data class Loaded(val schedule: PickUpSchedule?) : ScheduleUiState
    data class Error(val message: UiText) : ScheduleUiState
}

/** Everything Home shows. [address] is null until the user's profile has loaded. */
data class HomeUiState(
    val address: UserAddress? = null,
    val profileError: UiText? = null,
    val schedule: ScheduleUiState = ScheduleUiState.Loading,
    val announcements: AnnouncementUiState = AnnouncementUiState.Loading,
    /** True when no one is logged in, so the app should leave Home. */
    val signedOut: Boolean = false,
)

/**
 * Reads the logged-in user's Users/{uid} document, then listens to their barangay's
 * schedule and to the announcements for that barangay or for "all". Firestore calls the
 * listeners again whenever the data changes, so Home updates live.
 */
class HomeViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var userListener: ListenerRegistration? = null
    private var scheduleListener: ListenerRegistration? = null
    private var announcementListener: ListenerRegistration? = null
    private var listeningBarangay: String? = null

    // Also fires right away with the current user, which starts everything
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            removeListeners()
            _state.value = HomeUiState(signedOut = true)
        } else if (userListener == null) {
            // Start fresh, so a "signed out" left over from a previous Log Out is cleared
            _state.value = HomeUiState()
            listenToUser(uid)
        }
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    private fun listenToUser(uid: String) {
        userListener = db.collection("Users").document(uid).addSnapshotListener { doc, error ->
            if (error != null) {
                Log.w(TAG, "Couldn't load Users/$uid", error)
                _state.update { it.copy(profileError = uiText(R.string.error_load_address, error.realMessage())) }
                return@addSnapshotListener
            }
            if (doc == null || !doc.exists()) {
                // Can happen for a moment right after sign up, before the write reaches the server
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
            _state.update { it.copy(address = address, profileError = null) }

            val barangayId = doc.getString("BarangayID").orEmpty()
            // Only re-subscribe when the barangay actually changes
            if (barangayId != listeningBarangay) {
                listeningBarangay = barangayId
                listenToBarangay(barangayId)
            }
        }
    }

    private fun listenToBarangay(barangayId: String) {
        scheduleListener?.remove()
        announcementListener?.remove()
        _state.update { it.copy(schedule = ScheduleUiState.Loading, announcements = AnnouncementUiState.Loading) }

        if (barangayId.isBlank()) {
            _state.update { it.copy(schedule = ScheduleUiState.Loaded(null)) }
        } else {
            scheduleListener = db.collection("Schedules").document(barangayId)
                .addSnapshotListener { doc, error ->
                    _state.update { it.copy(schedule = scheduleState(doc, error)) }
                }
        }

        // The "all" announcements are for everyone, so they're shown even without a barangay
        val barangays = listOf(barangayId, "all").filter { it.isNotBlank() }.distinct()
        announcementListener = db.collection("Announcements")
            .whereIn("BarangayID", barangays)
            .orderBy("DatePosted", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                        // The message includes a link that creates the missing index in one click
                        Log.e(TAG, "Announcements need a Firestore index. Open this link to create it: ${error.message}")
                    } else {
                        Log.w(TAG, "Couldn't load announcements", error)
                    }
                    _state.update {
                        it.copy(announcements = AnnouncementUiState.Error(uiText(R.string.error_load_announcements, error.realMessage())))
                    }
                    return@addSnapshotListener
                }
                // The field names in Firestore are capitalized, so they're read one by one
                val announcements = snapshot?.documents.orEmpty().map { d ->
                    Announcement(
                        id = d.id,
                        title = d.getString("Title").orEmpty(),
                        message = d.getString("Message").orEmpty(),
                        postedBy = d.getString("PostedBy")?.takeIf { it.isNotBlank() },
                        datePosted = d.getTimestamp("DatePosted")?.toDate(),
                        imageUrl = d.getString("ImageUrl")?.takeIf { it.isNotBlank() },
                    )
                }
                _state.update { it.copy(announcements = AnnouncementUiState.Loaded(announcements)) }
            }
    }

    private fun scheduleState(doc: DocumentSnapshot?, error: FirebaseFirestoreException?): ScheduleUiState {
        if (error != null) {
            Log.w(TAG, "Couldn't load schedule", error)
            return ScheduleUiState.Error(uiText(R.string.error_load_schedule, error.realMessage()))
        }
        if (doc == null || !doc.exists()) return ScheduleUiState.Loaded(null)
        val days = (doc.get("Days") as? List<*>).orEmpty().filterIsInstance<String>()
        return ScheduleUiState.Loaded(PickUpSchedule.fromFirestore(days, doc.getString("Time").orEmpty()))
    }

    private fun removeListeners() {
        userListener?.remove()
        scheduleListener?.remove()
        announcementListener?.remove()
        userListener = null
        scheduleListener = null
        announcementListener = null
        listeningBarangay = null
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        removeListeners()
    }

    private companion object {
        const val TAG = "HomeViewModel"
    }
}
