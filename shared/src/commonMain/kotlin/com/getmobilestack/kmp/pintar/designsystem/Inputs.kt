package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search

/** Filled text field of design B: soft surface, 14dp radius, primary border on focus. */
@Composable
fun PpTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    keyboardOptions: KeyboardOptions? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    error: String? = null,
    hint: String? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Pp.colors
    var focused by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        when {
            error != null -> c.danger
            focused -> c.primary
            else -> c.surface2
        },
        label = "fieldBorder",
    )
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        label?.let { Text(it, style = Pp.type.smStrong, color = c.text) }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (singleLine) 52.dp else 104.dp)
                .clip(PpShapes.input)
                .background(if (focused) c.surface else c.surface2)
                .border(1.5.dp, borderColor, PpShapes.input)
                .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            leadingIcon?.let { Icon(it, null, tint = c.text3, modifier = Modifier.size(19.dp)) }
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = Pp.type.body, color = c.text3)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = singleLine,
                    minLines = minLines,
                    textStyle = Pp.type.body.copy(color = c.text),
                    cursorBrush = SolidColor(c.primary),
                    visualTransformation = if (password && !reveal) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = keyboardOptions ?: KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .semantics {
                            if (label != null) contentDescription = label
                            if (error != null) error(error)
                        },
                )
            }
            if (password) {
                PpIconButton(if (reveal) Lucide.EyeOff else Lucide.Eye, if (reveal) "Sembunyikan kata sandi" else "Tampilkan kata sandi", { reveal = !reveal }, size = 36.dp, tint = c.text3)
            }
            trailing?.invoke()
        }
        when {
            error != null -> Text(error, style = Pp.type.xs, color = c.danger)
            hint != null -> Text(hint, style = Pp.type.xs, color = c.text2)
        }
    }
}

/** Search field look; tappable (opens search) when [onClick] is set, editable otherwise. */
@Composable
fun PpSearchBar(
    placeholder: String,
    modifier: Modifier = Modifier,
    value: String = "",
    onValueChange: ((String) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
) {
    val c = Pp.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .ppShadow(PpShapes.button, c, 10.dp)
            .clip(PpShapes.button)
            .background(c.surface)
            .pressable(onClick, label = placeholder)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Lucide.Search, null, tint = c.text3, modifier = Modifier.size(19.dp))
        if (onValueChange == null) {
            Text(placeholder, style = Pp.type.body, color = c.text3, maxLines = 1)
        } else {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = Pp.type.body, color = c.text3, maxLines = 1)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = Pp.type.body.copy(color = c.text),
                    cursorBrush = SolidColor(c.primary),
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
                )
            }
        }
    }
}

@Composable
fun PpSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, enabled: Boolean = true) {
    val c = Pp.colors
    PpListRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        showChevron = false,
        onClick = if (enabled) ({ onCheckedChange(!checked) }) else null,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                colors = SwitchDefaults.colors(checkedTrackColor = c.primary, checkedThumbColor = androidx.compose.ui.graphics.Color.White, uncheckedTrackColor = c.surface2, uncheckedBorderColor = c.border, uncheckedThumbColor = c.text3),
            )
        },
    )
}
