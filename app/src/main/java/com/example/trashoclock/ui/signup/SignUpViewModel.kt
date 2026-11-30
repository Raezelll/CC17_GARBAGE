package com.example.trashoclock.ui.signup

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.trashoclock.auth.normalizePhone
import com.example.trashoclock.auth.phoneToEmail
import com.example.trashoclock.R
import com.example.trashoclock.data.UiText
import com.example.trashoclock.data.realMessage
import com.example.trashoclock.data.uiText
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One document from the Firestore "Barangays" collection; [id] is the document ID ("BA"). */
data class Barangay(val id: String, val name: String, val city: String, val province: String)

sealed interface BarangayOptions {
    data object Loading : BarangayOptions
    data class Loaded(val barangays: List<Barangay>) : BarangayOptions
    data class Error(val message: UiText) : BarangayOptions
}

/** What the user typed, handed to [SignUpViewModel.signUp]. */
data class SignUpForm(
    val fullName: String,
    val phone: String,
    val street: String,
    val barangay: Barangay?,
    val password: String,
    val rememberMe: Boolean = false,
)

data class SignUpUiState(
    val barangays: BarangayOptions = BarangayOptions.Loading,
    val submitting: Boolean = false,
    val error: UiText? = null,
    /** The "Remember me" choice of the last sign up, saved once it succeeds. */
    val rememberMe: Boolean = false,
    val signedUp: Boolean = false,
)

/**
 * Loads the barangay choices, then creates the Firebase Auth account and its Users/{uid}
 * document. Firebase's password sign-in needs an email, so the phone number is turned into
 * one ("639171234567@trashoclock.app") that the user never sees.
 */
class SignUpViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _state = MutableStateFlow(SignUpUiState())
    val state: StateFlow<SignUpUiState> = _state.asStateFlow()

    init {
        loadBarangays()
    }

    fun loadBarangays() {
        _state.update { it.copy(barangays = BarangayOptions.Loading) }
        db.collection("Barangays").get()
            .addOnSuccessListener { snapshot ->
                val barangays = snapshot.documents.map { doc ->
                    Barangay(
                        id = doc.id,
                        name = doc.getString("Name") ?: doc.id,
                        city = doc.getString("City").orEmpty(),
                        province = doc.getString("Province").orEmpty(),
                    )
                }.sortedBy { it.name }
                _state.update { it.copy(barangays = BarangayOptions.Loaded(barangays)) }
            }
            .addOnFailureListener { e ->
                Log.e(LOG_TAG, "Firestore read of Barangays failed", e)
                _state.update {
                    it.copy(barangays = BarangayOptions.Error(uiText(R.string.error_load_barangays, e.realMessage())))
                }
            }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun signUp(form: SignUpForm) {
        if (_state.value.submitting) return
        val phone = normalizePhone(form.phone)
        val error = when {
            form.fullName.isBlank() -> uiText(R.string.error_full_name_enter)
            phone == null -> uiText(R.string.error_phone_invalid)
            form.street.isBlank() -> uiText(R.string.error_street_enter)
            form.barangay == null -> uiText(R.string.error_barangay_select)
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        val barangay = form.barangay!!
        _state.update { it.copy(submitting = true, error = null, rememberMe = form.rememberMe) }

        // Step 1: the Firebase Auth account
        auth.createUserWithEmailAndPassword(phoneToEmail(phone!!), form.password)
            .addOnSuccessListener { result ->
                val user = result.user ?: return@addOnSuccessListener fail(uiText(R.string.error_sign_up_failed, "Firebase returned no user"))
                // Step 2: the Users/{uid} profile; Name, City and Province come from Barangays/{id}
                val profile = mapOf(
                    "FullName" to form.fullName.trim(),
                    "Phone" to "+$phone",
                    "Street" to form.street.trim(),
                    "BarangayID" to barangay.id,
                    "BarangayName" to barangay.name,
                    "City" to barangay.city,
                    "Province" to barangay.province,
                )
                db.collection("Users").document(user.uid).set(profile)
                    .addOnSuccessListener { _state.update { it.copy(submitting = false, signedUp = true) } }
                    .addOnFailureListener { e ->
                        Log.e(LOG_TAG, "Firestore save of Users/${user.uid} failed", e)
                        // Remove the half-made account so the same number can sign up again
                        user.delete()
                        fail(uiText(R.string.error_save_profile, e.realMessage()))
                    }
            }
            .addOnFailureListener { e ->
                Log.e(LOG_TAG, "Auth createUserWithEmailAndPassword failed", e)
                val message = when (e) {
                    is FirebaseAuthUserCollisionException -> uiText(R.string.error_phone_taken)
                    is FirebaseAuthWeakPasswordException -> uiText(R.string.error_weak_password, e.realMessage())
                    is FirebaseNetworkException -> uiText(R.string.error_network, e.realMessage())
                    else -> uiText(R.string.error_sign_up_failed, e.realMessage())
                }
                fail(message)
            }
    }

    private fun fail(message: UiText) {
        _state.update { it.copy(submitting = false, error = message) }
    }

    private companion object {
        const val LOG_TAG = "SignUp"
    }
}

