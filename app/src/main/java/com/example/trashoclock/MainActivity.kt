package com.example.trashoclock

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.trashoclock.data.AppPreferences
import com.example.trashoclock.notifications.PickupReminders
import com.example.trashoclock.ui.TrashOClockApp
import com.example.trashoclock.ui.theme.TrashOClockTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

// AppCompatActivity (not ComponentActivity) so Settings → Language can switch the app's locale
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PickupReminders.createChannel(this)
        // Keeps the reminder chain on the latest schedule, in case it changed in Firestore
        if (savedInstanceState == null) PickupReminders.refreshIfEnabled(this)

        val prefs = AppPreferences.get(this)
        // Read once up front so the first frame already has the saved theme (no light flash)
        val savedDarkMode = runBlocking { prefs.darkMode.first() }

        setContent {
            val darkMode by prefs.darkMode.collectAsState(initial = savedDarkMode)
            // Every screen has a dark green header, so status bar icons are always light.
            // The navigation bar follows the background: dark icons on sage, light on dark.
            LaunchedEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                    navigationBarStyle = if (darkMode) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                )
            }
            TrashOClockTheme(darkTheme = darkMode) {
                TrashOClockApp()
            }
        }
    }
}
