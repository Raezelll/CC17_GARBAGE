package com.example.trashoclock.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trashoclock.R
import com.example.trashoclock.data.AppPreferences
import com.example.trashoclock.data.asString
import com.example.trashoclock.ui.components.StatusBarIcons
import com.example.trashoclock.ui.signup.RememberMe
import com.example.trashoclock.ui.signup.FieldLabel
import com.example.trashoclock.ui.signup.Header
import com.example.trashoclock.ui.signup.InputField
import com.example.trashoclock.ui.signup.PHONE_DIGITS
import com.example.trashoclock.ui.signup.PasswordField
import com.example.trashoclock.ui.theme.ErrorRed
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.LinkBlue
import com.example.trashoclock.ui.theme.Mint
import com.example.trashoclock.ui.theme.TextDark
import com.example.trashoclock.ui.theme.TrashOClockTheme
import com.example.trashoclock.ui.theme.poppins

/** Phone number + password login, in the same style as Sign Up. Runs [onLoggedIn] on success. */
@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
    onSignUp: () -> Unit,
    viewModel: LoginViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val prefs = AppPreferences.get(LocalContext.current)
    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) {
            prefs.setRememberMe(state.rememberMe)
            onLoggedIn()
        }
    }
    LoginContent(state, onBack, onSignUp, onSubmit = viewModel::logIn, onEdited = viewModel::clearError)
}

@Composable
internal fun LoginContent(
    state: LoginUiState,
    onBack: () -> Unit,
    onSignUp: () -> Unit,
    onSubmit: (phone: String, password: String, rememberMe: Boolean) -> Unit,
    onEdited: () -> Unit = {},
) {
    StatusBarIcons(dark = false)
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(false) }
    val formValid = phone.length == PHONE_DIGITS && password.isNotEmpty()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Mint)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        Header(onBack)
        Spacer(Modifier.height(21.dp))
        Text(stringResource(R.string.login_title), style = poppins(24, FontWeight.Medium), color = TextDark)

        Column(Modifier.width(310.dp)) {
            FieldLabel(stringResource(R.string.field_phone))
            InputField(
                value = phone,
                onValueChange = { new ->
                    phone = new.filter(Char::isDigit).take(PHONE_DIGITS)
                    onEdited()
                },
                prefix = "+63",
                keyboardType = KeyboardType.Phone,
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel(stringResource(R.string.field_password))
            PasswordField(
                value = password,
                onValueChange = {
                    password = it
                    onEdited()
                },
                visible = showPassword,
                isLast = true,
            ) { showPassword = !showPassword }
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
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { onSubmit(phone, password, rememberMe) },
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
                Text(stringResource(R.string.login_title), style = poppins(17, FontWeight.Medium))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.no_account), style = poppins(13), color = TextDark)
        Text(
            stringResource(R.string.sign_up_link),
            style = poppins(14, FontWeight.Medium),
            color = LinkBlue,
            modifier = Modifier.clickable(onClick = onSignUp)
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun LoginScreenPreview() {
    TrashOClockTheme { LoginContent(LoginUiState(), onBack = {}, onSignUp = {}, onSubmit = { _, _, _ -> }) }
}
