package com.example.trashoclock.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.asString
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.signup.PasswordField
import com.example.trashoclock.ui.theme.ErrorRed
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.Ink
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

/** 1. Profile: the Users/{uid} details, Edit Profile, and Delete account. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAccountDeleted: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.profile.collectAsState()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var askPassword by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    SettingsPage(title = stringResource(R.string.profile_title), onBack = onBack) {
        when (val s = state) {
            ProfileState.Loading -> Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Green, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            }
            is ProfileState.Error -> Text(
                s.message.asString(),
                style = poppins(14, FontWeight.Medium),
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 60.dp)
            )
            is ProfileState.Loaded -> {
                val p = s.profile
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Avatar(p.fullName, size = 84)
                    Spacer(Modifier.height(10.dp))
                    Text(p.fullName, style = poppins(20, FontWeight.Bold), color = Ink, textAlign = TextAlign.Center)
                    Text(p.barangayName, style = poppins(13), color = TextMuted)
                }
                Spacer(Modifier.height(18.dp))
                SettingsCard {
                    InfoRow(stringResource(R.string.profile_full_name), p.fullName)
                    RowDivider(startIndent = 18.dp)
                    InfoRow(stringResource(R.string.profile_phone), p.phone)
                    RowDivider(startIndent = 18.dp)
                    InfoRow(stringResource(R.string.profile_password), "••••••••")
                    RowDivider(startIndent = 18.dp)
                    InfoRow(stringResource(R.string.profile_address), p.address)
                }
                Spacer(Modifier.height(24.dp))
                PillButton(
                    stringResource(R.string.profile_edit),
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextAction(
                    stringResource(R.string.profile_delete_account),
                    onClick = { confirmDelete = true },
                    color = ErrorRed,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (confirmDelete) {
        AppDialog(
            title = stringResource(R.string.delete_title),
            message = stringResource(R.string.delete_message),
            dismissText = stringResource(R.string.cancel),
            onDismiss = { confirmDelete = false },
            confirmText = stringResource(R.string.delete_confirm),
            destructive = true,
            onConfirm = {
                confirmDelete = false
                askPassword = true
            },
        )
    }

    if (askPassword) {
        var password by rememberSaveable { mutableStateOf("") }
        var visible by rememberSaveable { mutableStateOf(false) }
        AppDialog(
            title = stringResource(R.string.delete_password_title),
            message = stringResource(R.string.delete_password_message),
            dismissText = stringResource(R.string.cancel),
            onDismiss = { askPassword = false },
            confirmText = stringResource(R.string.delete_confirm),
            confirmEnabled = password.isNotEmpty(),
            loading = deleting,
            destructive = true,
            onConfirm = {
                deleting = true
                viewModel.deleteAccount(password) { error ->
                    deleting = false
                    if (error == null) {
                        askPassword = false
                        context.toast(uiText(R.string.delete_done))
                        onAccountDeleted()
                    } else {
                        context.toast(error)
                    }
                }
            },
        ) {
            PasswordField(password, { password = it }, visible, isLast = true) { visible = !visible }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(label, style = poppins(12), color = TextMuted)
        Text(value.ifBlank { "—" }, style = poppins(15, FontWeight.Medium), color = Ink)
    }
}
