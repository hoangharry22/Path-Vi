package com.sidhant.path.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** On: accent track with a check mark. Off: hollow track with a cross. Both are outlined. */
@Composable
internal fun PathSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outline = colors.onSurface.copy(alpha = 0.75f)
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.primary,
            checkedThumbColor = colors.onPrimary,
            checkedIconColor = colors.primary,
            checkedBorderColor = outline,
            uncheckedTrackColor = Color.Transparent,
            uncheckedThumbColor = outline,
            uncheckedIconColor = if (colors.onSurface == Color.White) Color.Black else Color.White,
            uncheckedBorderColor = outline
        )
    )
}
