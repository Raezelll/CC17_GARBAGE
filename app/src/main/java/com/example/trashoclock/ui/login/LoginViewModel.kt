package com.example.trashoclock.ui.login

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
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LoginUiState(
    val submitting: Boolean = false,
    val error: UiText? = null,
    val rememberMe: Boolean = false,
    val loggedIn: Boolean = false,
)

/** Logs in with the phone number + password, using the same stand-in email as Sign Up. */
class LoginViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun logIn(phoneInput: String, password: String, rememberMe: Boolean) {
        if (_state.value.submitting) return
        val phone = normalizePhone(phoneInput)
        if (phone == null) {
            _state.update { it.copy(error = uiText(R.string.error_phone_invalid)) }
            return
        }
        _state.update { it.copy(submitting = true, error = null, rememberMe = rememberMe) }
        auth.signInWithEmailAndPassword(phoneToEmail(phone), password)
            .addOnSuccessListener { _state.update { it.copy(submitting = false, loggedIn = true) } }
            .addOnFailureListener { e ->
                Log.e(TAG, "Auth signInWithEmailAndPassword failed", e)
                val message = when (e) {
                    // Newer Firebase projects report both cases the same way, to hide which numbers have accounts
                    is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException ->
                        uiText(R.string.error_wrong_credentials)
                    is FirebaseNetworkException -> uiText(R.string.error_network, e.realMessage())
                    else -> uiText(R.string.error_login_failed, e.realMessage())
                }
                _state.update { it.copy(submitting = false, error = message) }
            }
    }

    private companion object {
        const val TAG = "Login"
    }
}
