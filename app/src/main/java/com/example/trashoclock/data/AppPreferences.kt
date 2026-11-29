package com.example.trashoclock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Settings saved on the phone (DataStore), so they survive restarting the app.
 * The chosen language is saved by AppCompat itself (see LanguageScreen).
 */
class AppPreferences private constructor(context: Context) {
    private val store = context.applicationContext.settingsStore

    val darkMode: Flow<Boolean> = store.data.map { it[DARK_MODE] ?: false }
    val notificationsEnabled: Flow<Boolean> = store.data.map { it[NOTIFICATIONS] ?: false }
    val termsAccepted: Flow<Boolean> = store.data.map { it[TERMS_ACCEPTED] ?: false }
    /** Whether "Remember me" was ticked at the last sign up or login. */
    val rememberMe: Flow<Boolean> = store.data.map { it[REMEMBER_ME] ?: false }

    suspend fun setDarkMode(on: Boolean) = set(DARK_MODE, on)
    suspend fun setNotificationsEnabled(on: Boolean) = set(NOTIFICATIONS, on)
    suspend fun setTermsAccepted(accepted: Boolean) = set(TERMS_ACCEPTED, accepted)
    suspend fun setRememberMe(on: Boolean) = set(REMEMBER_ME, on)

    private suspend fun set(key: Preferences.Key<Boolean>, value: Boolean) {
        store.edit { it[key] = value }
    }

    companion object {
        private val DARK_MODE = booleanPreferencesKey("dark_mode")
        private val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        private val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        private val REMEMBER_ME = booleanPreferencesKey("remember_me")

        @Volatile private var instance: AppPreferences? = null

        fun get(context: Context): AppPreferences =
            instance ?: synchronized(this) { instance ?: AppPreferences(context).also { instance = it } }
    }
}
