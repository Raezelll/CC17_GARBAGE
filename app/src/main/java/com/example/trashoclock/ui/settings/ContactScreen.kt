package com.example.trashoclock.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trashoclock.R
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

const val SUPPORT_EMAIL = "support@trashoclock.example"
const val SUPPORT_PHONE = "+639000000000"

/** 6. Email and phone open the phone's mail and dialer apps; the office row is information only. */
@Composable
fun ContactScreen(onBack: () -> Unit, onSendMessage: () -> Unit) {
    val context = LocalContext.current
    SettingsPage(title = stringResource(R.string.contact_title), onBack = onBack) {
        Text(stringResource(R.string.contact_intro), style = poppins(13).copy(lineHeight = 19.sp), color = TextMuted)
        Spacer(Modifier.height(14.dp))
        SettingsCard {
            SettingsRow(
                icon = R.drawable.ic_set_mail,
                title = stringResource(R.string.contact_email),
                subtitle = SUPPORT_EMAIL,
                onClick = {
                    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL"))
                        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.contact_email_subject))
                    open(context, mail)
                },
            )
            RowDivider()
            SettingsRow(
                icon = R.drawable.ic_set_phone,
                title = stringResource(R.string.contact_phone),
                subtitle = "+63 900 000 0000",
                onClick = { open(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$SUPPORT_PHONE"))) },
            )
            RowDivider()
            SettingsRow(
                icon = R.drawable.ic_set_office,
                title = stringResource(R.string.contact_office_name),
                subtitle = stringResource(R.string.contact_office_hours),
            )
        }
        Spacer(Modifier.height(24.dp))
        PillButton(stringResource(R.string.contact_send_message), onClick = onSendMessage, modifier = Modifier.fillMaxWidth())
    }
}

private fun open(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // e.g. an emulator or tablet with no mail or phone app
        Log.e("Contact", "No app for ${intent.action} ${intent.data}", e)
        context.toast(uiText(R.string.error_no_app, e.localizedMessage.orEmpty()))
    }
}
