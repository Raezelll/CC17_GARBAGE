package com.example.trashoclock.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.trashoclock.R
import com.example.trashoclock.data.UiText
import com.example.trashoclock.ui.components.StatusBarIcons
import com.example.trashoclock.ui.components.card
import com.example.trashoclock.ui.theme.Blush
import com.example.trashoclock.ui.theme.ChipGreen
import com.example.trashoclock.ui.theme.ErrorRed
import com.example.trashoclock.ui.theme.FieldBorder
import com.example.trashoclock.ui.theme.Green
import com.example.trashoclock.ui.theme.HeaderGreen
import com.example.trashoclock.ui.theme.Ink
import com.example.trashoclock.ui.theme.Mint
import com.example.trashoclock.ui.theme.Pink
import com.example.trashoclock.ui.theme.SurfaceColor
import com.example.trashoclock.ui.theme.TextMuted
import com.example.trashoclock.ui.theme.poppins

/**
 * A Settings page: the dark green header with a back arrow and [title] (same as
 * Public Chat's), over the sage background, with [content] scrolling below it.
 */
@Composable
fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    StatusBarIcons(dark = false)
    Column(
        modifier
            .fillMaxSize()
            .background(Mint)
            .imePadding()
    ) {
        SettingsHeader(title, onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
fun SettingsHeader(title: String, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(HeaderGreen, RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
    ) {
        Image(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(R.string.back),
            modifier = Modifier
                .offset(12.dp, 56.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onBack)
        )
        Text(
            title,
            style = poppins(20, FontWeight.Medium),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .offset(60.dp, 60.dp)
                .padding(end = 76.dp)
        )
    }
}

/** The design's white card holding a group of rows. */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .card(radius = 22.dp)
            .clip(RoundedCornerShape(22.dp)),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = poppins(13, FontWeight.SemiBold),
        color = TextMuted,
        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 8.dp)
    )
}

/** A round icon bubble; [accent] uses the pink accent instead of green. */
@Composable
fun IconBubble(@DrawableRes icon: Int, accent: Boolean = false, size: Dp = 36.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(if (accent) Blush else ChipGreen, CircleShape)
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (accent) ErrorRed else Green, modifier = Modifier.size(size * 0.55f))
    }
}

/**
 * One Settings row: icon, title, optional [subtitle], then [trailing] (a chevron when
 * the row opens something). Disabled rows are dimmed and ignore taps.
 */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    role: Role = Role.Button,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = if (onClick != null) ({ Chevron() }) else null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = role, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (leading != null) leading() else if (icon != null) IconBubble(icon, accent)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = poppins(15, FontWeight.Medium),
                color = if (accent) ErrorRed else Ink.copy(alpha = if (enabled) 1f else 0.45f),
            )
            if (subtitle != null) {
                Text(subtitle, style = poppins(12).copy(lineHeight = 16.sp), color = TextMuted.copy(alpha = if (enabled) 1f else 0.6f))
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun Chevron() {
    Icon(painterResource(R.drawable.ic_set_chevron), contentDescription = null, tint = TextMuted)
}

@Composable
fun RowDivider(startIndent: Dp = 66.dp) {
    Box(
        Modifier
            .padding(start = startIndent, end = 16.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(FieldBorder)
    )
}

@Composable
fun SettingsSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Green,
            checkedBorderColor = Green,
            uncheckedThumbColor = TextMuted,
            uncheckedTrackColor = SurfaceColor,
            uncheckedBorderColor = TextMuted,
        ),
    )
}

/** The design's green pill button; [pink] is the accent version for destructive actions. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    pink: Boolean = false,
) {
    val container = if (pink) Pink else Green
    val content = if (pink) Ink else Color.White
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(25.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.4f),
            disabledContentColor = content.copy(alpha = 0.8f),
        ),
        modifier = modifier.height(50.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(text, style = poppins(16, FontWeight.Medium), maxLines = 1)
        }
    }
}

/** A text-only button, e.g. "Cancel". */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Green, enabled: Boolean = true) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp)
    ) {
        Text(text, style = poppins(15, FontWeight.Medium), color = color.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

/**
 * A dialog in the app's card style: [title], optional [message], extra [content],
 * then the buttons side by side.
 */
@Composable
fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    message: String? = null,
    confirmEnabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest = { if (!loading) onDismiss() }) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .card(radius = 28.dp)
                // Tall dialogs (Change password) scroll on short screens and above the keyboard
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Text(title, style = poppins(18, FontWeight.Bold), color = Ink, textAlign = TextAlign.Center)
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = poppins(13).copy(lineHeight = 19.sp), color = TextMuted, textAlign = TextAlign.Center)
            }
            if (content != null) {
                Spacer(Modifier.height(14.dp))
                Column(Modifier.fillMaxWidth(), content = content)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextAction(dismissText, onDismiss, enabled = !loading, color = TextMuted)
                PillButton(
                    confirmText,
                    onConfirm,
                    enabled = confirmEnabled,
                    loading = loading,
                    pink = destructive,
                    modifier = Modifier.width(140.dp)
                )
            }
        }
    }
}

fun Context.toast(text: UiText) {
    Toast.makeText(this, text.asString(this), Toast.LENGTH_LONG).show()
}
