package com.example.trashoclock.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trashoclock.R
import com.example.trashoclock.ui.theme.FieldBorder
import com.example.trashoclock.ui.theme.FieldText
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.HintText
import com.example.trashoclock.ui.theme.Ink
import com.example.trashoclock.ui.theme.Pink
import com.example.trashoclock.ui.theme.SurfaceColor
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

enum class FaqCategory(@StringRes val label: Int) {
    General(R.string.faq_general),
    Account(R.string.faq_account),
    Services(R.string.faq_services),
}

private class Faq(val category: FaqCategory, @StringRes val question: Int, @StringRes val answer: Int)

private val Faqs = listOf(
    Faq(FaqCategory.General, R.string.faq_schedule_q, R.string.faq_schedule_a),
    Faq(FaqCategory.General, R.string.faq_track_q, R.string.faq_track_a),
    Faq(FaqCategory.General, R.string.faq_missed_q, R.string.faq_missed_a),
    Faq(FaqCategory.Account, R.string.faq_reset_password_q, R.string.faq_reset_password_a),
    Faq(FaqCategory.Account, R.string.faq_update_info_q, R.string.faq_update_info_a),
    Faq(FaqCategory.Account, R.string.faq_delete_q, R.string.faq_delete_a),
    Faq(FaqCategory.Services, R.string.faq_notifications_q, R.string.faq_notifications_a),
    Faq(FaqCategory.Services, R.string.faq_language_q, R.string.faq_language_a),
    Faq(FaqCategory.Services, R.string.faq_feedback_q, R.string.faq_feedback_a),
)

/**
 * 8. FAQ: tap a category chip to show only that category (tap again for all), type in
 * the search box to filter questions and answers as you type, and tap a question to
 * open or close its answer.
 */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<FaqCategory?>(null) }
    var openQuestion by rememberSaveable { mutableStateOf<Int?>(null) }

    // Resolved here so the search matches the text in the current language
    val faqs = Faqs.map { Triple(it, stringResource(it.question), stringResource(it.answer)) }
    val words = query.trim().lowercase().split(" ").filter { it.isNotBlank() }
    val shown = faqs.filter { (faq, q, a) ->
        (category == null || faq.category == category) &&
            words.all { w -> q.lowercase().contains(w) || a.lowercase().contains(w) }
    }

    SettingsPage(title = stringResource(R.string.help_title), onBack = onBack) {
        Text(stringResource(R.string.help_heading), style = poppins(18, FontWeight.Bold), color = Ink)
        Spacer(Modifier.height(10.dp))
        SearchBox(query, onQueryChange = { query = it })
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            FaqCategory.entries.forEach { c ->
                CategoryChip(stringResource(c.label), selected = category == c) {
                    category = if (category == c) null else c
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.help_no_results),
                style = poppins(14, FontWeight.Medium),
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp)
            )
        } else {
            SettingsCard {
                shown.forEachIndexed { i, (faq, question, answer) ->
                    if (i > 0) RowDivider(startIndent = 16.dp)
                    FaqItem(
                        question = question,
                        answer = answer,
                        open = openQuestion == faq.question,
                        onToggle = { openQuestion = if (openQuestion == faq.question) null else faq.question },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBox(value: String, onQueryChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = poppins(14).copy(color = FieldText),
        cursorBrush = SolidColor(Green),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(SurfaceColor, RoundedCornerShape(23.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(23.dp))
                    .padding(horizontal = 14.dp)
            ) {
                Icon(painterResource(R.drawable.ic_set_search), contentDescription = null, tint = HintText, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(stringResource(R.string.help_search_hint), style = poppins(14), color = HintText)
                    inner()
                }
            }
        },
    )
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) Pink else SurfaceColor, shape)
            .border(1.dp, if (selected) Pink else FieldBorder, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 18.dp)
    ) {
        Text(label, style = poppins(13, FontWeight.Medium), color = Ink)
    }
}

@Composable
private fun FaqItem(question: String, answer: String, open: Boolean, onToggle: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .animateContentSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(question, style = poppins(14, FontWeight.SemiBold), color = Ink, modifier = Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.ic_set_expand),
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.rotate(if (open) 180f else 0f)
            )
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Text(answer, style = poppins(13).copy(lineHeight = 19.sp), color = TextMuted)
        }
    }
}
