package com.example.trashoclock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.trashoclock.data.AppPreferences
import com.example.trashoclock.notifications.PickupReminders
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.trashoclock.ui.login.LoginScreen
import com.example.trashoclock.ui.main.MainScreen
import com.example.trashoclock.ui.settings.ContactScreen
import com.example.trashoclock.ui.settings.EditProfileScreen
import com.example.trashoclock.ui.settings.FeedbackScreen
import com.example.trashoclock.ui.settings.HelpScreen
import com.example.trashoclock.ui.settings.LanguageScreen
import com.example.trashoclock.ui.settings.ProfileScreen
import com.example.trashoclock.ui.settings.SettingsNavigation
import com.example.trashoclock.ui.settings.SettingsScreen
import com.example.trashoclock.ui.settings.TermsScreen
import com.example.trashoclock.ui.signup.SignUpScreen
import com.example.trashoclock.ui.splash.SplashScreen
import com.example.trashoclock.ui.welcome.WelcomeScreen
import com.google.firebase.auth.FirebaseAuth

enum class Screen { Splash, Welcome, SignUp, Login, Main, Settings, Profile, EditProfile, Terms, Contact, Feedback, Language, Help }

@Composable
fun TrashOClockApp() {
    val context = LocalContext.current
    var backStack by rememberSaveable { mutableStateOf(listOf(Screen.Splash)) }
    val current = backStack.last()

    fun navigate(to: Screen) { backStack = backStack + to }
    fun replace(to: Screen) { backStack = backStack.dropLast(1) + to }
    fun back() { backStack = backStack.dropLast(1) }

    BackHandler(enabled = backStack.size > 1, onBack = ::back)

    when (current) {
        // Firebase remembers the login between launches, so a signed-in user goes straight to Home
        // A signed-in user who ticked "Remember me" goes straight to Home. Without it,
        // they're logged out when the app starts again, as the checkbox promises.
        Screen.Splash -> SplashScreen(onFinished = {
            val auth = FirebaseAuth.getInstance()
            val remembered = runBlocking { AppPreferences.get(context).rememberMe.first() }
            if (auth.currentUser != null && !remembered) auth.signOut()
            replace(if (auth.currentUser != null) Screen.Main else Screen.Welcome)
        })
        Screen.Welcome -> WelcomeScreen(onSignUp = { navigate(Screen.SignUp) }, onLogin = { navigate(Screen.Login) })
        // Signing up or logging in clears the stack, so Back from Home exits instead of returning to the form.
        // Their "Login" / "Sign Up" links swap one form for the other, so Back still goes to Welcome.
        Screen.SignUp -> SignUpScreen(
            onBack = ::back,
            onSignedUp = {
                PickupReminders.refreshIfEnabled(context)
                backStack = listOf(Screen.Main)
            },
            onLogin = { replace(Screen.Login) },
        )
        Screen.Login -> LoginScreen(
            onBack = ::back,
            onLoggedIn = {
                PickupReminders.refreshIfEnabled(context)
                backStack = listOf(Screen.Main)
            },
            onSignUp = { replace(Screen.SignUp) },
        )
        // Welcome is where Sign Up and Login start
        Screen.Main -> MainScreen(
            onSignedOut = { backStack = listOf(Screen.Welcome) },
            onOpenSettings = { navigate(Screen.Settings) },
        )
        Screen.Settings -> SettingsScreen(
            SettingsNavigation(
                onBack = ::back,
                onProfile = { navigate(Screen.Profile) },
                onTerms = { navigate(Screen.Terms) },
                onContact = { navigate(Screen.Contact) },
                onFeedback = { navigate(Screen.Feedback) },
                onLanguage = { navigate(Screen.Language) },
                onHelp = { navigate(Screen.Help) },
                // Nothing to go Back to, so Home can't be reached after logging out
                onLoggedOut = { backStack = listOf(Screen.Welcome) },
            )
        )
        Screen.Profile -> ProfileScreen(
            onBack = ::back,
            onEdit = { navigate(Screen.EditProfile) },
            onAccountDeleted = { backStack = listOf(Screen.Welcome) },
        )
        Screen.EditProfile -> EditProfileScreen(onBack = ::back)
        Screen.Terms -> TermsScreen(onBack = ::back)
        Screen.Contact -> ContactScreen(onBack = ::back, onSendMessage = { navigate(Screen.Feedback) })
        Screen.Feedback -> FeedbackScreen(onBack = ::back)
        Screen.Language -> LanguageScreen(onBack = ::back)
        Screen.Help -> HelpScreen(onBack = ::back)
    }
}
