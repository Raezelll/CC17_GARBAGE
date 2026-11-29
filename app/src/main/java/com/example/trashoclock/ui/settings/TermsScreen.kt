package com.example.trashoclock.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.signup.RememberMe
import com.example.trashoclock.ui.theme.Ink
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

private val TermsSections: List<Pair<Int, Int>> = listOf(
    R.string.terms_1_title to R.string.terms_1_body,
    R.string.terms_2_title to R.string.terms_2_body,
    R.string.terms_3_title to R.string.terms_3_body,
    R.string.terms_4_title to R.string.terms_4_body,
    R.string.terms_5_title to R.string.terms_5_body,
    R.string.terms_6_title to R.string.terms_6_body,
    R.string.terms_7_title to R.string.terms_7_body,
)

/** 5. The terms in a scrolling card, then the checkbox; Continue saves acceptance and goes back. */
@Composable
fun TermsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel()) {
    val context = LocalContext.current
    val accepted by viewModel.termsAccepted.collectAsState()
    // Starts ticked if they already accepted
    var checked by rememberSaveable(accepted) { mutableStateOf(accepted) }

    SettingsPage(title = stringResource(R.string.terms_title), onBack = onBack, scrollable = false) {
        SettingsCard(Modifier.weight(1f)) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Text(stringResource(R.string.terms_intro), style = poppins(13).copy(lineHeight = 19.sp), color = TextMuted)
                TermsSections.forEach { (title, body) -> TermsSection(title, body) }
            }
        }
        Spacer(Modifier.height(16.dp))
        RememberMe(checked = checked, onToggle = { checked = !checked }, label = stringResource(R.string.terms_checkbox))
        Spacer(Modifier.height(16.dp))
        PillButton(
            stringResource(R.string.terms_continue),
            enabled = checked,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                viewModel.acceptTerms()
                context.toast(uiText(R.string.terms_saved))
                onBack()
            },
        )
    }
}

@Composable
private fun TermsSection(@StringRes title: Int, @StringRes body: Int) {
    Spacer(Modifier.height(14.dp))
    Text(stringResource(title), style = poppins(14, FontWeight.Bold), color = Ink)
    Spacer(Modifier.height(4.dp))
    Text(stringResource(body), style = poppins(13).copy(lineHeight = 19.sp), color = Ink)
}
