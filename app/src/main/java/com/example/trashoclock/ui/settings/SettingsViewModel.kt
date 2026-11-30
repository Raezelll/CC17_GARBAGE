package com.example.trashoclock.ui.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.trashoclock.R
import com.example.trashoclock.data.AppPreferences
import com.example.trashoclock.data.UiText
import com.example.trashoclock.data.realMessage
import com.example.trashoclock.data.uiText
import com.example.trashoclock.notifications.PickupReminders
import com.example.trashoclock.ui.signup.Barangay
import com.example.trashoclock.ui.signup.BarangayOptions
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Users/{uid} document. */
data class UserProfile(
    val fullName: String,
    val phone: String,
    val street: String,
    val barangayId: String,
    val barangayName: String,
    val city: String,
    val province: String,
) {
    /** "Street, City, Province", leaving out empty parts. */
    val address: String get() = listOf(street, city, province).filter { it.isNotBlank() }.joinToString(", ")
}

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Loaded(val profile: UserProfile) : ProfileState
    data class Error(val message: UiText) : ProfileState
}

/**
 * Shared by Settings and its sub-screens. Each action takes an `onResult` callback that
 * gets null on success or the error to show; every error is also logged with Log.e.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val prefs = AppPreferences.get(application)

    private val _profile = MutableStateFlow<ProfileState>(ProfileState.Loading)
    val profile: StateFlow<ProfileState> = _profile.asStateFlow()

    private val _barangays = MutableStateFlow<BarangayOptions>(BarangayOptions.Loading)
    val barangays: StateFlow<BarangayOptions> = _barangays.asStateFlow()

    val notificationsEnabled: StateFlow<Boolean> =
        prefs.notificationsEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val darkMode: StateFlow<Boolean> = prefs.darkMode.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val termsAccepted: StateFlow<Boolean> = prefs.termsAccepted.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private var profileListener: ListenerRegistration? = null
    private var listeningUid: String? = null

    // Follows whoever is logged in, so a new login after Log Out shows the new profile
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid
        if (uid != listeningUid) {
            listeningUid = uid
            profileListener?.remove()
            profileListener = null
            _profile.value = ProfileState.Loading
            if (uid != null) listenToProfile(uid)
        }
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    private fun listenToProfile(uid: String) {
        profileListener = db.collection("Users").document(uid).addSnapshotListener { doc, e ->
            when {
                e != null -> {
                    Log.e(TAG, "Firestore read of Users/$uid failed", e)
                    _profile.value = ProfileState.Error(uiText(R.string.error_load_profile, e.realMessage()))
                }
                doc == null || !doc.exists() -> {
                    if (doc?.metadata?.isFromCache == false) {
                        _profile.value = ProfileState.Error(uiText(R.string.error_profile_missing))
                    }
                }
                else -> _profile.value = ProfileState.Loaded(
                    UserProfile(
                        fullName = doc.getString("FullName").orEmpty(),
                        phone = doc.getString("Phone").orEmpty(),
                        street = doc.getString("Street").orEmpty(),
                        barangayId = doc.getString("BarangayID").orEmpty(),
                        barangayName = doc.getString("BarangayName").orEmpty(),
                        city = doc.getString("City").orEmpty(),
                        province = doc.getString("Province").orEmpty(),
                    )
                )
            }
        }
    }

    fun loadBarangays() {
        if (_barangays.value is BarangayOptions.Loaded) return
        _barangays.value = BarangayOptions.Loading
        db.collection("Barangays").get()
            .addOnSuccessListener { snapshot ->
                _barangays.value = BarangayOptions.Loaded(
                    snapshot.documents.map { doc ->
                        Barangay(
                            id = doc.id,
                            name = doc.getString("Name") ?: doc.id,
                            city = doc.getString("City").orEmpty(),
                            province = doc.getString("Province").orEmpty(),
                        )
                    }.sortedBy { it.name }
                )
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firestore read of Barangays failed", e)
                _barangays.value = BarangayOptions.Error(uiText(R.string.error_load_barangays, e.realMessage()))
            }
    }

    // ---- Edit Profile ----

    /** Updates Users/{uid}. A new barangay also updates its name, city and province, and the reminders. */
    fun saveProfile(fullName: String, street: String, barangay: Barangay, onResult: (UiText?) -> Unit) {
        val user = auth.currentUser ?: return onResult(uiText(R.string.error_not_logged_in))
        val old = (_profile.value as? ProfileState.Loaded)?.profile
        val updates = mapOf(
            "FullName" to fullName.trim(),
            "Street" to street.trim(),
            "BarangayID" to barangay.id,
            "BarangayName" to barangay.name,
            "City" to barangay.city,
            "Province" to barangay.province,
        )
        db.collection("Users").document(user.uid).update(updates)
            .addOnSuccessListener {
                if (old?.barangayId != barangay.id) PickupReminders.refreshIfEnabled(app)
                onResult(null)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firestore update of Users/${user.uid} failed", e)
                onResult(uiText(R.string.error_save_profile, e.realMessage()))
            }
    }

    /** Re-checks the current password (Firebase requires a recent login), then sets the new one. */
    fun changePassword(current: String, new: String, onResult: (UiText?) -> Unit) {
        reauthenticate(current, onResult) { user ->
            user.updatePassword(new)
                .addOnSuccessListener { onResult(null) }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Auth updatePassword failed", e)
                    onResult(uiText(R.string.error_change_password, e.realMessage()))
                }
        }
    }

    // ---- Delete account ----

    /**
     * Re-checks the password, deletes Users/{uid}, then the Auth account, then the
     * phone's saved login and reminders. The profile goes first because once the Auth
     * account is gone, the security rules no longer let this user delete it.
     */
    fun deleteAccount(password: String, onResult: (UiText?) -> Unit) {
        reauthenticate(password, onResult) { user ->
            val uid = user.uid
            db.collection("Users").document(uid).delete()
                .addOnSuccessListener {
                    user.delete()
                        .addOnSuccessListener {
                            clearLocalSession()
                            onResult(null)
                        }
                        .addOnFailureListener { e ->
                            Log.e(TAG, "Auth delete of user $uid failed (its Users doc was already deleted)", e)
                            onResult(uiText(R.string.error_delete_account, e.realMessage()))
                        }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Firestore delete of Users/$uid failed", e)
                    onResult(uiText(R.string.error_delete_account, e.realMessage()))
                }
        }
    }

    private fun reauthenticate(password: String, onResult: (UiText?) -> Unit, then: (FirebaseUser) -> Unit) {
        val user = auth.currentUser
        val email = user?.email
        if (user == null || email == null) return onResult(uiText(R.string.error_not_logged_in))
        user.reauthenticate(EmailAuthProvider.getCredential(email, password))
            .addOnSuccessListener { then(user) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Auth reauthenticate failed", e)
                onResult(
                    when (e) {
                        is FirebaseAuthInvalidCredentialsException -> uiText(R.string.error_wrong_password)
                        is FirebaseNetworkException -> uiText(R.string.error_network, e.realMessage())
                        else -> uiText(R.string.error_reauthenticate, e.realMessage())
                    }
                )
            }
    }

    // ---- Toggles ----

    /** Saves the switch and schedules or cancels the reminders. Turning on can fail (e.g. no schedule). */
    fun setNotificationsEnabled(on: Boolean, onResult: (UiText?) -> Unit) {
        viewModelScope.launch {
            prefs.setNotificationsEnabled(on)
            if (!on) {
                PickupReminders.cancel(app)
                onResult(null)
                return@launch
            }
            PickupReminders.schedule(app) { error ->
                if (error != null) {
                    viewModelScope.launch { prefs.setNotificationsEnabled(false) }
                }
                onResult(error)
            }
        }
    }

    fun setDarkMode(on: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(on) }
    }

    fun acceptTerms() {
        viewModelScope.launch { prefs.setTermsAccepted(true) }
    }

    // ---- Feedback ----

    fun submitFeedback(rating: Int, comment: String, onResult: (UiText?) -> Unit) {
        val feedback = mapOf(
            "Uid" to auth.currentUser?.uid.orEmpty(),
            "Rating" to rating,
            "Comment" to comment.trim(),
            "DateSubmitted" to Timestamp.now(),
        )
        db.collection("Feedback").add(feedback)
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firestore add to Feedback failed", e)
                onResult(uiText(R.string.error_feedback, e.realMessage()))
            }
    }

    // ---- Log Out ----

    fun logOut() {
        auth.signOut()
        clearLocalSession()
    }

    /** Forgets the saved login and stops reminders for this phone. */
    private fun clearLocalSession() {
        PickupReminders.cancel(app)
        viewModelScope.launch { prefs.setRememberMe(false) }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        profileListener?.remove()
    }

    private companion object {
        const val TAG = "Settings"
    }
}
