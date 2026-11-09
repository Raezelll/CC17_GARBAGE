package com.example.trashoclock.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Every color the app uses, in a light and a dark version. Screens keep using the
 * same names (Green, Mint, Ink…); each name reads from the palette of the current
 * theme, so Dark Mode applies everywhere at once.
 */
@Immutable
data class AppPalette(
    val greenDark: Color,
    val green: Color,
    val greenMuted: Color,
    val textMuted: Color,
    val headerGreen: Color,
    val mint: Color,
    val paleGreen: Color,
    val pink: Color,
    val blush: Color,
    val linkBlue: Color,
    val textDark: Color,
    val fieldBorder: Color,
    val fieldText: Color,
    val labelText: Color,
    val hintText: Color,
    val checkboxLabel: Color,
    val ink: Color,
    val chipGreen: Color,
    val scheduleLine: Color,
    val scrim: Color,
    val shadowGreen: Color,
    val chatText: Color,
    val placeholder: Color,
    val errorRed: Color,
    val imagePlaceholderGray: Color,
    val splashGradientTop: Color,
    val splashGradientMid: Color,
    val splashGradientBottom: Color,
    /** Cards and fields: white in light mode. */
    val surface: Color,
)

// Colors taken from the Trash O'Clock Figma file
val LightPalette = AppPalette(
    greenDark = Color(0xFF365329),
    green = Color(0xFF3F6B3C),
    greenMuted = Color(0xFF6B8559),
    textMuted = Color(0xFF6F7F66),
    headerGreen = Color(0xFF2E4A2C),
    mint = Color(0xFFEEF4E8),
    paleGreen = Color(0xFFDDE8D3),
    pink = Color(0xFFF6B8B8),
    blush = Color(0xFFF8DAD5),
    linkBlue = Color(0xFF0B4FB5),
    textDark = Color(0xFF111111),
    fieldBorder = Color(0xFFE1E9DA),
    fieldText = Color(0xFF222222),
    labelText = Color(0xFF1F2A1A),
    hintText = Color(0xFF5E6B55),
    checkboxLabel = Color(0xFF3F4B38),
    ink = Color(0xFF1F2D1B),
    chipGreen = Color(0xFFE3EDDA),
    scheduleLine = Color(0xFFA8B79B),
    scrim = Color(0xFF2B4021),
    shadowGreen = Color(0xFF21401A),
    chatText = Color(0xFF2B3A27),
    placeholder = Color(0xFF9AA790),
    // Not in the design: used for validation errors
    errorRed = Color(0xFFB3261E),
    // Not in the design: shown while an announcement image loads, or if it fails
    imagePlaceholderGray = Color(0xFFDADADA),
    splashGradientTop = Color(0xFFEEF4E8),
    splashGradientMid = Color(0xFFFBE4E1),
    splashGradientBottom = Color(0xFFF7C3C2),
    surface = Color.White,
)

// Not in the design: the same greens and pinks on dark sage surfaces, with light text
val DarkPalette = AppPalette(
    greenDark = Color(0xFFB9D4AC),
    green = Color(0xFF5C9558),
    greenMuted = Color(0xFF93AD82),
    textMuted = Color(0xFFA7B69E),
    headerGreen = Color(0xFF1F331E),
    mint = Color(0xFF131A12),
    paleGreen = Color(0xFFDDE8D3),
    pink = Color(0xFFE8A3A3),
    blush = Color(0xFF4A3432),
    linkBlue = Color(0xFF8AB4F8),
    textDark = Color(0xFFE9EEE5),
    fieldBorder = Color(0xFF34442F),
    fieldText = Color(0xFFE9EEE5),
    labelText = Color(0xFFD7E1CF),
    hintText = Color(0xFF9EAB95),
    checkboxLabel = Color(0xFFC4CFBC),
    ink = Color(0xFFE4EBDE),
    chipGreen = Color(0xFF2B3B27),
    scheduleLine = Color(0xFF4B5B44),
    scrim = Color(0xFF000000),
    shadowGreen = Color(0xFF000000),
    chatText = Color(0xFFDCE5D5),
    placeholder = Color(0xFF7E8B75),
    errorRed = Color(0xFFF2B8B5),
    imagePlaceholderGray = Color(0xFF3A4037),
    splashGradientTop = Color(0xFF131A12),
    splashGradientMid = Color(0xFF2A1F1E),
    splashGradientBottom = Color(0xFF3A2627),
    surface = Color(0xFF1E291C),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

private val palette: AppPalette
    @Composable @ReadOnlyComposable get() = LocalPalette.current

val GreenDark: Color @Composable @ReadOnlyComposable get() = palette.greenDark
val Green: Color @Composable @ReadOnlyComposable get() = palette.green
val GreenMuted: Color @Composable @ReadOnlyComposable get() = palette.greenMuted
val TextMuted: Color @Composable @ReadOnlyComposable get() = palette.textMuted
val HeaderGreen: Color @Composable @ReadOnlyComposable get() = palette.headerGreen
val Mint: Color @Composable @ReadOnlyComposable get() = palette.mint
val PaleGreen: Color @Composable @ReadOnlyComposable get() = palette.paleGreen
val Pink: Color @Composable @ReadOnlyComposable get() = palette.pink
val Blush: Color @Composable @ReadOnlyComposable get() = palette.blush
val LinkBlue: Color @Composable @ReadOnlyComposable get() = palette.linkBlue
val TextDark: Color @Composable @ReadOnlyComposable get() = palette.textDark
val FieldBorder: Color @Composable @ReadOnlyComposable get() = palette.fieldBorder
val FieldText: Color @Composable @ReadOnlyComposable get() = palette.fieldText
val LabelText: Color @Composable @ReadOnlyComposable get() = palette.labelText
val HintText: Color @Composable @ReadOnlyComposable get() = palette.hintText
val CheckboxLabel: Color @Composable @ReadOnlyComposable get() = palette.checkboxLabel
val Ink: Color @Composable @ReadOnlyComposable get() = palette.ink
val ChipGreen: Color @Composable @ReadOnlyComposable get() = palette.chipGreen
val ScheduleLine: Color @Composable @ReadOnlyComposable get() = palette.scheduleLine
val Scrim: Color @Composable @ReadOnlyComposable get() = palette.scrim
val ShadowGreen: Color @Composable @ReadOnlyComposable get() = palette.shadowGreen
val ChatText: Color @Composable @ReadOnlyComposable get() = palette.chatText
val Placeholder: Color @Composable @ReadOnlyComposable get() = palette.placeholder
val ErrorRed: Color @Composable @ReadOnlyComposable get() = palette.errorRed
val ImagePlaceholderGray: Color @Composable @ReadOnlyComposable get() = palette.imagePlaceholderGray
val SplashGradientTop: Color @Composable @ReadOnlyComposable get() = palette.splashGradientTop
val SplashGradientMid: Color @Composable @ReadOnlyComposable get() = palette.splashGradientMid
val SplashGradientBottom: Color @Composable @ReadOnlyComposable get() = palette.splashGradientBottom
val SurfaceColor: Color @Composable @ReadOnlyComposable get() = palette.surface
