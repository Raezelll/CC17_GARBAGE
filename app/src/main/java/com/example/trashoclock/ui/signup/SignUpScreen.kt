package com.example.trashoclock.ui.signup

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.AppPreferences
import com.example.trashoclock.data.asString
import com.example.trashoclock.ui.components.StatusBarIcons
import com.example.trashoclock.ui.theme.CheckboxLabel
import com.example.trashoclock.ui.theme.ErrorRed
import com.example.trashoclock.ui.theme.FieldBorder
import com.example.trashoclock.ui.theme.FieldText
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.HeaderGreen
import com.example.trashoclock.ui.theme.HintText
import com.example.trashoclock.ui.theme.LabelText
import com.example.trashoclock.ui.theme.LinkBlue
import com.example.trashoclock.ui.theme.Mint
import com.example.trashoclock.ui.theme.TextDark
import com.example.trashoclock.ui.theme.SurfaceColor
import com.example.trashoclock.ui.theme.TrashOClockTheme
import com.example.trashoclock.ui.theme.poppins

internal const val PHONE_DIGITS = 10 // Philippine mobile number after +63

/** The live password rules, in the order the design's hint lists them. */
internal val PasswordRules: List<Pair<Int, (String) -> Boolean>> = listOf(
    R.string.password_rule_length to { it.length >= 8 },
    R.string.password_rule_upper to { p -> p.any { it.isUpperCase() } },
    R.string.password_rule_lower to { p -> p.any { it.isLowerCase() } },
    R.string.password_rule_special to { p -> p.any { !it.isLetterOrDigit() && !it.isWhitespace() } },
)

/** Creates the account in Firebase, then runs [onSignedUp]. */
@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onSignedUp: () -> Unit,
    onLogin: () -> Unit,
    viewModel: SignUpViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val prefs = AppPreferences.get(LocalContext.current)
    LaunchedEffect(state.signedUp) {
        if (state.signedUp) {
            prefs.setRememberMe(state.rememberMe)
            onSignedUp()
        }
    }
    SignUpContent(
        state = state,
        onBack = onBack,
        onLogin = onLogin,
        onSubmit = viewModel::signUp,
        onRetryBarangays = viewModel::loadBarangays,
        onEdited = viewModel::clearError,
    )
}

/**
 * The form for a given [state]; tests and the preview pass fixed data. [onEdited] runs
 * whenever the user changes a field, so an old error message goes away.
 */
@Composable
internal fun SignUpContent(
    state: SignUpUiState,
    onBack: () -> Unit,
    onSubmit: (SignUpForm) -> Unit,
    onLogin: () -> Unit = {},
    onRetryBarangays: () -> Unit = {},
    onEdited: () -> Unit = {},
) {
    StatusBarIcons(dark = false)

    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var street by rememberSaveable { mutableStateOf("") }
    var streetTouched by rememberSaveable { mutableStateOf(false) }
    var barangayId by rememberSaveable { mutableStateOf<String?>(null) }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(false) }

    val barangays = (state.barangays as? BarangayOptions.Loaded)?.barangays.orEmpty()
    val barangay = barangays.find { it.id == barangayId }
    val passwordValid = PasswordRules.all { (_, check) -> check(password) }
    val confirmMismatch = confirm.isNotEmpty() && confirm != password
    val formValid = fullName.isNotBlank() && phone.length == PHONE_DIGITS && street.isNotBlank() &&
        barangay != null && passwordValid && confirm == password

    fun edit(change: () -> Unit) {
        change()
        onEdited()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Mint)
            // Shrink the viewport above the keyboard so the focused field scrolls into view
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        Header(onBack)
        Spacer(Modifier.height(21.dp))
        Text(stringResource(R.string.sign_up), style = poppins(24, FontWeight.Medium), color = TextDark)

        Column(Modifier.width(310.dp)) {
            FieldLabel(stringResource(R.string.field_full_name))
            InputField(
                value = fullName,
                onValueChange = { edit { fullName = it } },
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.Words,
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel(stringResource(R.string.field_phone))
            InputField(
                value = phone,
                onValueChange = { new -> edit { phone = new.filter(Char::isDigit).take(PHONE_DIGITS) } },
                prefix = "+63",
                keyboardType = KeyboardType.Phone,
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel(stringResource(R.string.field_street))
            InputField(
                value = street,
                onValueChange = { edit { street = it; streetTouched = true } },
                leadingIcon = R.drawable.ic_pin,
                keyboardType = KeyboardType.Text,
                placeholder = stringResource(R.string.field_street_hint),
                capitalization = KeyboardCapitalization.Words,
            )
            if (streetTouched && street.isBlank()) FieldError(stringResource(R.string.error_street_required))
            Spacer(Modifier.height(12.dp))

            FieldLabel(stringResource(R.string.field_barangay))
            BarangayDropdown(
                options = state.barangays,
                selected = barangay,
                onSelect = { edit { barangayId = it.id } },
                onRetry = onRetryBarangays,
            )
            if (state.barangays is BarangayOptions.Error) FieldError(state.barangays.message.asString())
            Spacer(Modifier.height(12.dp))

            FieldLabel(stringResource(R.string.field_password))
            PasswordField(password, { edit { password = it } }, showPassword) { showPassword = !showPassword }
            Spacer(Modifier.height(4.dp))
            PasswordHint(password)
            Spacer(Modifier.height(6.dp))

            FieldLabel(stringResource(R.string.field_confirm_password))
            PasswordField(confirm, { edit { confirm = it } }, showConfirm, isLast = true) { showConfirm = !showConfirm }
            if (confirmMismatch) FieldError(stringResource(R.string.error_passwords_mismatch))
            Spacer(Modifier.height(22.dp))

            RememberMe(checked = rememberMe, onToggle = { rememberMe = !rememberMe })
        }

        state.error?.asString()?.let {
            Text(
                it,
                style = poppins(12).copy(lineHeight = 16.sp),
                color = ErrorRed,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(310.dp)
                    .padding(top = 14.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { onSubmit(SignUpForm(fullName, phone, street, barangay, password, rememberMe)) },
            enabled = formValid && !state.submitting,
            shape = RoundedCornerShape(25.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green,
                contentColor = Color.White,
                disabledContainerColor = Green.copy(alpha = 0.4f),
                disabledContentColor = Color.White.copy(alpha = 0.8f),
            ),
            modifier = Modifier.size(width = 200.dp, height = 50.dp)
        ) {
            if (state.submitting) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            } else {
                Text(stringResource(R.string.sign_up), style = poppins(17, FontWeight.Medium))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.have_account), style = poppins(13), color = TextDark)
        Text(
            stringResource(R.string.login_link),
            style = poppins(14, FontWeight.Medium),
            color = LinkBlue,
            modifier = Modifier.clickable(onClick = onLogin)
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun Header(onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(175.dp)
            .background(HeaderGreen, RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
    ) {
        Image(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(R.string.back),
            modifier = Modifier
                .offset(12.dp, 42.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onBack)
        )
        Image(
            painter = painterResource(R.drawable.logo_small),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 49.dp)
        )
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(text, style = poppins(13, FontWeight.Medium), color = LabelText)
}

/** White, bordered single-line field from the design (310 × 44, radius 10). */
@Composable
internal fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    prefix: String? = null,
    @DrawableRes leadingIcon: Int? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    imeAction: ImeAction = ImeAction.Next,
    placeholder: String? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val textStyle = poppins(14).copy(color = FieldText)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(Green),
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(SurfaceColor, RoundedCornerShape(10.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                    .padding(start = if (leadingIcon == null) 13.dp else 0.dp)
            ) {
                // Icons are 44 × 44 and keep their exact Figma position inside the field
                leadingIcon?.let { Image(painterResource(it), contentDescription = null) }
                prefix?.let { Text("$it ", style = textStyle) }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = textStyle, color = HintText, maxLines = 1)
                    }
                    innerTextField()
                }
                trailing?.invoke()
            }
        },
    )
}

@Composable
internal fun FieldError(text: String) {
    Text(
        text,
        style = poppins(11).copy(lineHeight = 15.sp),
        color = ErrorRed,
        modifier = Modifier.padding(top = 4.dp)
    )
}

/**
 * Looks like [InputField]; tapping it lists the barangays from Firestore by name.
 * While they load it says so, and if loading failed, tapping tries again.
 */
@Composable
internal fun BarangayDropdown(
    options: BarangayOptions,
    selected: Barangay?,
    onSelect: (Barangay) -> Unit,
    onRetry: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val textStyle = poppins(14).copy(color = FieldText)
    val (label, isHint) = when {
        selected != null -> selected.name to false
        options is BarangayOptions.Loading -> stringResource(R.string.barangay_loading) to true
        else -> stringResource(R.string.barangay_select) to true
    }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceColor, RoundedCornerShape(10.dp))
                .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                .clickable(role = Role.DropdownList) {
                    when (options) {
                        is BarangayOptions.Loaded -> expanded = true
                        is BarangayOptions.Error -> onRetry()
                        BarangayOptions.Loading -> Unit
                    }
                }
                .padding(start = 13.dp, end = 14.dp)
        ) {
            Text(
                label,
                style = textStyle,
                color = if (isHint) HintText else FieldText,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text("⌄", style = poppins(16, FontWeight.Medium), color = HintText)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SurfaceColor,
            modifier = Modifier.width(310.dp)
        ) {
            val barangays = (options as? BarangayOptions.Loaded)?.barangays.orEmpty()
            if (barangays.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.barangay_none), style = textStyle, color = HintText) },
                    onClick = { expanded = false },
                    enabled = false,
                )
            }
            barangays.forEach { barangay ->
                DropdownMenuItem(
                    text = { Text(barangay.name, style = textStyle) },
                    onClick = {
                        onSelect(barangay)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    isLast: Boolean = false,
    onToggleVisible: () -> Unit,
) {
    InputField(
        value = value,
        onValueChange = onValueChange,
        keyboardType = KeyboardType.Password,
        leadingIcon = R.drawable.ic_lock,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        trailing = {
            Image(
                painter = painterResource(if (visible) R.drawable.ic_eye else R.drawable.ic_eye_off),
                contentDescription = stringResource(if (visible) R.string.password_hide else R.string.password_show),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onToggleVisible)
            )
        },
    )
}

/**
 * The design's hint while the password is empty; once typing starts,
 * each rule is listed and turns green when it's met.
 */
@Composable
internal fun PasswordHint(password: String) {
    val style = poppins(11).copy(lineHeight = 15.sp)
    if (password.isEmpty()) {
        Text(
            stringResource(R.string.password_hint),
            style = style,
            color = HintText,
        )
        return
    }
    Column {
        PasswordRules.forEach { (label, check) ->
            val color = if (check(password)) Green else ErrorRed
            Row {
                // Fixed-width marker column so ✓ and ✗ labels line up
                Text(if (check(password)) "✓" else "✗", style = style, color = color, modifier = Modifier.width(14.dp))
                Text(stringResource(label), style = style, color = color)
            }
        }
    }
}

@Composable
internal fun RememberMe(checked: Boolean, onToggle: () -> Unit, label: String = stringResource(R.string.remember_me)) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.clickable(role = Role.Checkbox, onClick = onToggle)
    ) {
        Box(
            Modifier
                .size(22.dp)
                .background(if (checked) Green else SurfaceColor, RoundedCornerShape(4.dp))
                .border(1.dp, Green, RoundedCornerShape(4.dp))
        ) {
            if (checked) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val stroke = 2.dp.toPx()
                    drawLine(Color.White, Offset(w * 0.25f, w * 0.52f), Offset(w * 0.43f, w * 0.7f), stroke, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.43f, w * 0.7f), Offset(w * 0.76f, w * 0.32f), stroke, StrokeCap.Round)
                }
            }
        }
        Text(label, style = poppins(14), color = CheckboxLabel, modifier = Modifier.weight(1f, fill = false))
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SignUpScreenPreview() {
    val barangays = listOf(Barangay("BA", "Barangay A", "Baguio", "Benguet"), Barangay("BB", "Barangay B", "Baguio", "Benguet"))
    TrashOClockTheme {
        SignUpContent(SignUpUiState(barangays = BarangayOptions.Loaded(barangays)), onBack = {}, onSubmit = {})
    }
}
