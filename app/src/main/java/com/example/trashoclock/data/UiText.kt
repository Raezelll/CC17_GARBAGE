package com.example.trashoclock.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Text a ViewModel hands to the UI: a string resource (so it follows the app language)
 * or [Raw] text such as Firebase's own error message.
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val text: String) : UiText

    fun asString(context: Context): String = when (this) {
        is Res -> context.getString(id, *args.map { if (it is UiText) it.asString(context) else it }.toTypedArray())
        is Raw -> text
    }
}

fun uiText(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Res -> stringResource(id, *args.map { if (it is UiText) it.asString() else it }.toTypedArray())
    is UiText.Raw -> text
}

/** Firebase's own explanation, e.g. "An internal error has occurred. [ CONFIGURATION_NOT_FOUND ]". */
fun Exception.realMessage(): String = localizedMessage ?: javaClass.simpleName
