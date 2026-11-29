package com.example.trashoclock.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.theme.FieldBorder
import com.example.trashoclock.ui.theme.FieldText
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.HintText
import com.example.trashoclock.ui.theme.Ink
import com.example.trashoclock.ui.theme.Pink
import com.example.trashoclock.ui.theme.SurfaceColor
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

/** Rating 1–5, worst to best. */
private val Faces: List<Pair<String, Int>> = listOf(
    "😠" to R.string.feedback_rating_1,
    "🙁" to R.string.feedback_rating_2,
    "😐" to R.string.feedback_rating_3,
    "🙂" to R.string.feedback_rating_4,
    "😍" to R.string.feedback_rating_5,
)

/** Saves Feedback/{autoId}: Uid, Rating, Comment, DateSubmitted. */
@Composable
fun FeedbackScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel()) {
    val context = LocalContext.current
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }
    var sending by rememberSaveable { mutableStateOf(false) }

    SettingsPage(title = stringResource(R.string.feedback_title), onBack = onBack) {
        SettingsCard {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Text(
                    stringResource(R.string.feedback_question),
                    style = poppins(18, FontWeight.Bold),
                    color = Ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Faces.forEachIndexed { i, (face, label) ->
                        Face(face, label, selected = rating == i + 1, onClick = { rating = i + 1 })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (rating == 0) stringResource(R.string.feedback_tap_face) else stringResource(Faces[rating - 1].second),
                    style = poppins(13, FontWeight.Medium),
                    color = TextMuted
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.feedback_comment_label), style = poppins(13, FontWeight.Medium), color = Ink)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = comment,
            onValueChange = { comment = it.take(1000) },
            textStyle = poppins(14).copy(color = FieldText, lineHeight = 20.sp),
            cursorBrush = SolidColor(Green),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .background(SurfaceColor, RoundedCornerShape(14.dp))
                        .border(1.dp, FieldBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    if (comment.isEmpty()) Text(stringResource(R.string.feedback_comment_hint), style = poppins(14), color = HintText)
                    inner()
                }
            },
        )
        Spacer(Modifier.height(24.dp))
        PillButton(
            stringResource(R.string.feedback_submit),
            enabled = rating > 0,
            loading = sending,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                sending = true
                viewModel.submitFeedback(rating, comment) { error ->
                    sending = false
                    if (error == null) {
                        context.toast(uiText(R.string.feedback_thanks))
                        onBack()
                    } else {
                        context.toast(error)
                    }
                }
            },
        )
    }
}

@Composable
private fun Face(face: String, @StringRes label: Int, selected: Boolean, onClick: () -> Unit) {
    val description = stringResource(label)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .background(if (selected) Pink else SurfaceColor, CircleShape)
            .border(if (selected) 2.dp else 1.dp, if (selected) Pink else FieldBorder, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Text(face, fontSize = if (selected) 30.sp else 26.sp)
    }
}
