package com.example.trashoclock.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trashoclock.R
import com.example.trashoclock.ui.theme.ChipGreen
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

/** 7. Picking English or Tagalog switches the app at once; the others aren't translated yet. */
@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val current = currentLanguage()
    SettingsPage(title = stringResource(R.string.language_title), onBack = onBack) {
        Text(stringResource(R.string.language_intro), style = poppins(13).copy(lineHeight = 19.sp), color = TextMuted)
        Spacer(Modifier.height(14.dp))
        SettingsCard {
            AppLanguage.entries.forEachIndexed { i, language ->
                if (i > 0) RowDivider()
                SettingsRow(
                    icon = null,
                    leading = { LanguageBadge(language) },
                    title = stringResource(language.label),
                    subtitle = if (language.available) null else stringResource(R.string.coming_soon),
                    enabled = language.available,
                    role = Role.RadioButton,
                    onClick = { if (language != current) setLanguage(language) },
                    trailing = { RadioDot(selected = language == current, enabled = language.available) },
                )
            }
        }
    }
}

@Composable
private fun LanguageBadge(language: AppLanguage) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).background(ChipGreen, CircleShape)) {
        Text(language.badge, style = poppins(11), color = Green)
    }
}

@Composable
private fun RadioDot(selected: Boolean, enabled: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(22.dp)
            .border(2.dp, if (selected) Green else TextMuted.copy(alpha = if (enabled) 1f else 0.35f), CircleShape)
    ) {
        if (selected) Box(Modifier.size(12.dp).background(Green, CircleShape))
    }
    Spacer(Modifier.padding(end = 2.dp))
}
