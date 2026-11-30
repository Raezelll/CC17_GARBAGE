package com.example.trashoclock.ui.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.trashoclock.R
import java.util.Locale

/** The languages listed in Settings. Only [available] ones have translations. */
enum class AppLanguage(val tag: String, val badge: String, @StringRes val label: Int, val available: Boolean) {
    English("en", "EN", R.string.language_english, true),
    // "fil" (Filipino), not "tl": Android lists the values-tl translations under "fil",
    // so asking for "tl" finds no match and falls back to English
    Tagalog("fil", "TL", R.string.language_tagalog, true),
    Cebuano("ceb", "CEB", R.string.language_cebuano, false),
    Ilocano("ilo", "ILO", R.string.language_ilocano, false),
    Kapampangan("pam", "PAM", R.string.language_kapampangan, false),
}

/**
 * The app's language: the one picked in Settings (AppCompat saves it), or else the
 * phone's language if it's Tagalog/Filipino, or else English.
 */
fun currentLanguage(): AppLanguage {
    val picked = AppCompatDelegate.getApplicationLocales()
    val language = if (picked.isEmpty) Locale.getDefault().language else picked[0]?.language
    // Android calls Tagalog both "tl" and "fil"
    return if (language == "tl" || language == "fil") AppLanguage.Tagalog else AppLanguage.English
}

/** Switches the whole app; the screen is redrawn in the new language right away. */
fun setLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
}
