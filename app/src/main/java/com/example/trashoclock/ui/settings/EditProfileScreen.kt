package com.example.trashoclock.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.asString
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.signup.BarangayDropdown
import com.example.trashoclock.ui.signup.BarangayOptions
import com.example.trashoclock.ui.signup.FieldError
import com.example.trashoclock.ui.signup.FieldLabel
import com.example.trashoclock.ui.signup.InputField
import com.example.trashoclock.ui.signup.PasswordField
import com.example.trashoclock.ui.signup.PasswordHint
import com.example.trashoclock.ui.signup.PasswordRules
import com.example.trashoclock.ui.theme.ChipGreen
import com.example.trashoclock.ui.theme.FieldBorder
import com.example.trashoclock.ui.theme.FieldText
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.HintText
import com.example.trashoclock.ui.theme.SurfaceColor
import com.example.trashoclock.ui.theme.poppins

/**
 * 1.2 Edit Profile, pre-filled from Users/{uid}. Phone is shown but can't change (it's
 * the login ID). Save Changes writes the document; Cancel just goes back.
 */
@Composable
fun EditProfileScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.profile.collectAsState()
    val options by viewModel.barangays.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadBarangays() }

    val profile = (state as? ProfileState.Loaded)?.profile
    // Filled once, when the profile first arrives; later edits are the user's own
    var fullName by rememberSaveable(profile != null) { mutableStateOf(profile?.fullName.orEmpty()) }
    var street by rememberSaveable(profile != null) { mutableStateOf(profile?.street.orEmpty()) }
    var barangayId by rememberSaveable(profile != null) { mutableStateOf(profile?.barangayId) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var changingPassword by rememberSaveable { mutableStateOf(false) }

    val barangays = (options as? BarangayOptions.Loaded)?.barangays.orEmpty()
    val barangay = barangays.find { it.id == barangayId }

    SettingsPage(title = stringResource(R.string.edit_profile_title), onBack = onBack) {
        if (profile == null) {
            Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Green, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            }
            return@SettingsPage
        }

        FieldLabel(stringResource(R.string.field_full_name))
        InputField(
            value = fullName,
            onValueChange = { fullName = it },
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Words,
        )
        if (tried && fullName.isBlank()) FieldError(stringResource(R.string.error_full_name_required))
        Spacer(Modifier.height(12.dp))

        FieldLabel(stringResource(R.string.field_phone))
        ReadOnlyField(profile.phone)
        Text(
            stringResource(R.string.edit_profile_phone_note),
            style = poppins(11).copy(lineHeight = 15.sp),
            color = HintText,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(12.dp))

        FieldLabel(stringResource(R.string.field_password))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(SurfaceColor, RoundedCornerShape(10.dp))
                .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                .padding(start = 13.dp)
        ) {
            Text("••••••••", style = poppins(14), color = FieldText, modifier = Modifier.weight(1f))
            TextAction(stringResource(R.string.edit_profile_change), onClick = { changingPassword = true })
        }
        Spacer(Modifier.height(12.dp))

        FieldLabel(stringResource(R.string.field_street))
        InputField(
            value = street,
            onValueChange = { street = it },
            leadingIcon = R.drawable.ic_pin,
            keyboardType = KeyboardType.Text,
            placeholder = stringResource(R.string.field_street_hint),
            capitalization = KeyboardCapitalization.Words,
        )
        if (tried && street.isBlank()) FieldError(stringResource(R.string.error_street_required))
        Spacer(Modifier.height(12.dp))

        FieldLabel(stringResource(R.string.field_barangay))
        BarangayDropdown(
            options = options,
            selected = barangay,
            onSelect = { barangayId = it.id },
            onRetry = viewModel::loadBarangays,
        )
        (options as? BarangayOptions.Error)?.let { FieldError(it.message.asString()) }
        if (tried && barangay == null && options is BarangayOptions.Loaded) FieldError(stringResource(R.string.error_barangay_required))
        if (barangay != null) {
            Text(
                listOf(barangay.city, barangay.province).filter { it.isNotBlank() }.joinToString(", "),
                style = poppins(12),
                color = HintText,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        Spacer(Modifier.height(28.dp))
        PillButton(
            stringResource(R.string.edit_profile_save),
            loading = saving,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                tried = true
                if (fullName.isBlank() || street.isBlank() || barangay == null) return@PillButton
                saving = true
                viewModel.saveProfile(fullName, street, barangay) { error ->
                    saving = false
                    if (error == null) {
                        context.toast(uiText(R.string.edit_profile_saved))
                        onBack()
                    } else {
                        context.toast(error)
                    }
                }
            },
        )
        TextAction(
            stringResource(R.string.cancel),
            onClick = onBack,
            enabled = !saving,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 4.dp)
        )
    }

    if (changingPassword) {
        ChangePasswordDialog(viewModel, onDismiss = { changingPassword = false })
    }
}

@Composable
private fun ReadOnlyField(value: String) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(ChipGreen, RoundedCornerShape(10.dp))
            .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 13.dp)
    ) {
        Text(value.ifBlank { "—" }, style = poppins(14), color = HintText)
    }
}

/** Current password, new password (Sign Up's rules) and confirm; Firebase checks the current one first. */
@Composable
private fun ChangePasswordDialog(viewModel: SettingsViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var current by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showCurrent by rememberSaveable { mutableStateOf(false) }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var busy by rememberSaveable { mutableStateOf(false) }

    val newValid = PasswordRules.all { (_, check) -> check(new) }
    val mismatch = confirm.isNotEmpty() && confirm != new

    AppDialog(
        title = stringResource(R.string.change_password_title),
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss,
        confirmText = stringResource(R.string.change_password_confirm),
        confirmEnabled = current.isNotEmpty() && newValid && confirm == new,
        loading = busy,
        onConfirm = {
            busy = true
            viewModel.changePassword(current, new) { error ->
                busy = false
                if (error == null) {
                    context.toast(uiText(R.string.change_password_done))
                    onDismiss()
                } else {
                    context.toast(error)
                }
            }
        },
    ) {
        FieldLabel(stringResource(R.string.change_password_current))
        PasswordField(current, { current = it }, showCurrent) { showCurrent = !showCurrent }
        Spacer(Modifier.height(10.dp))
        FieldLabel(stringResource(R.string.change_password_new))
        PasswordField(new, { new = it }, showNew) { showNew = !showNew }
        Spacer(Modifier.height(4.dp))
        PasswordHint(new)
        Spacer(Modifier.height(10.dp))
        FieldLabel(stringResource(R.string.change_password_repeat))
        PasswordField(confirm, { confirm = it }, showConfirm, isLast = true) { showConfirm = !showConfirm }
        if (mismatch) FieldError(stringResource(R.string.error_passwords_mismatch))
    }
}
