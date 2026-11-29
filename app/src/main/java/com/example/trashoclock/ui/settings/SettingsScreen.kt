package com.example.trashoclock.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.asString
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.theme.LightPalette
import com.example.trashoclock.ui.theme.Pink
import com.example.trashoclock.ui.theme.poppins

/** Where each Settings row leads; the app's navigation fills these in. */
class SettingsNavigation(
    val onBack: () -> Unit,
    val onProfile: () -> Unit,
    val onTerms: () -> Unit,
    val onContact: () -> Unit,
    val onFeedback: () -> Unit,
    val onLanguage: () -> Unit,
    val onHelp: () -> Unit,
    /** After Log Out: back to Welcome with nothing to go Back to. */
    val onLoggedOut: () -> Unit,
)

@Composable
fun SettingsScreen(nav: SettingsNavigation, viewModel: SettingsViewModel = viewModel()) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsState()
    val notifications by viewModel.notificationsEnabled.collectAsState()
    val darkMode by viewModel.darkMode.collectAsState()
    var confirmLogOut by rememberSaveable { mutableStateOf(false) }

    fun enableNotifications() = viewModel.setNotificationsEnabled(true) { error ->
        if (error == null) context.toast(uiText(R.string.notifications_on))
        else context.toast(error)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            enableNotifications()
        } else {
            // The switch never turned on, so it simply stays off
            Log.e("Settings", "POST_NOTIFICATIONS was denied")
            context.toast(uiText(R.string.notifications_denied))
        }
    }

    fun onNotificationsToggled(on: Boolean) {
        when {
            !on -> viewModel.setNotificationsEnabled(false) {}
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> enableNotifications()
        }
    }

    SettingsPage(title = stringResource(R.string.settings_title), onBack = nav.onBack) {
        SectionLabel(stringResource(R.string.settings_section_account))
        SettingsCard {
            val loaded = (profile as? ProfileState.Loaded)?.profile
            SettingsRow(
                icon = null,
                leading = { Avatar(loaded?.fullName.orEmpty()) },
                title = when (val p = profile) {
                    is ProfileState.Loaded -> p.profile.fullName.ifBlank { stringResource(R.string.settings_profile) }
                    is ProfileState.Error -> p.message.asString()
                    ProfileState.Loading -> stringResource(R.string.loading)
                },
                subtitle = stringResource(R.string.settings_profile_subtitle),
                onClick = nav.onProfile,
            )
        }

        SectionLabel(stringResource(R.string.settings_section_preferences))
        SettingsCard {
            SettingsRow(
                icon = R.drawable.ic_set_bell,
                title = stringResource(R.string.settings_notification),
                subtitle = stringResource(R.string.settings_notification_subtitle),
                role = Role.Switch,
                onClick = { onNotificationsToggled(!notifications) },
                trailing = { SettingsSwitch(notifications, ::onNotificationsToggled) },
            )
            RowDivider()
            SettingsRow(
                icon = R.drawable.ic_set_moon,
                title = stringResource(R.string.settings_dark_mode),
                role = Role.Switch,
                onClick = { viewModel.setDarkMode(!darkMode) },
                trailing = { SettingsSwitch(darkMode, viewModel::setDarkMode) },
            )
            RowDivider()
            SettingsRow(
                icon = R.drawable.ic_set_globe,
                title = stringResource(R.string.settings_language),
                subtitle = stringResource(currentLanguage().label),
                onClick = nav.onLanguage,
            )
        }

        SectionLabel(stringResource(R.string.settings_section_more))
        SettingsCard {
            SettingsRow(R.drawable.ic_set_share, stringResource(R.string.settings_share), onClick = { shareApp(context) })
            RowDivider()
            SettingsRow(R.drawable.ic_set_terms, stringResource(R.string.settings_terms), onClick = nav.onTerms)
            RowDivider()
            SettingsRow(R.drawable.ic_set_phone, stringResource(R.string.settings_contact), onClick = nav.onContact)
            RowDivider()
            SettingsRow(R.drawable.ic_set_star, stringResource(R.string.settings_feedback), onClick = nav.onFeedback)
            RowDivider()
            SettingsRow(R.drawable.ic_set_help, stringResource(R.string.settings_help), onClick = nav.onHelp)
        }

        Spacer(Modifier.height(16.dp))
        SettingsCard {
            SettingsRow(
                R.drawable.ic_set_logout,
                stringResource(R.string.settings_log_out),
                accent = true,
                onClick = { confirmLogOut = true },
                trailing = null,
            )
        }
    }

    if (confirmLogOut) {
        AppDialog(
            title = stringResource(R.string.log_out_title),
            message = stringResource(R.string.log_out_message),
            dismissText = stringResource(R.string.cancel),
            onDismiss = { confirmLogOut = false },
            confirmText = stringResource(R.string.settings_log_out),
            destructive = true,
            onConfirm = {
                confirmLogOut = false
                viewModel.logOut()
                nav.onLoggedOut()
            },
        )
    }
}

/** The initials avatar used on Settings and Profile. */
@Composable
fun Avatar(name: String, size: Int = 44) {
    val initials = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size.dp)
            .background(Pink, CircleShape)
    ) {
        // Always dark: the pink circle stays light in both themes
        Text(initials.ifEmpty { "?" }, style = poppins(size * 2 / 5, FontWeight.Bold), color = LightPalette.ink)
    }
}

/** Opens the system share sheet with the invitation text. */
fun shareApp(context: Context) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_text, SHARE_LINK))
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser_title)))
    } catch (e: ActivityNotFoundException) {
        Log.e("Settings", "No app can share text", e)
        context.toast(uiText(R.string.error_no_app, e.localizedMessage.orEmpty()))
    }
}

/** Placeholder until the app is published. */
const val SHARE_LINK = "https://trashoclock.example/download"
