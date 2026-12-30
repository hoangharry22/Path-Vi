package com.sidhant.path.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.path.R
import com.sidhant.path.data.StepRepository
import com.sidhant.path.ui.theme.BACKGROUND_CUSTOM
import com.sidhant.path.ui.theme.BACKGROUND_NONE
import com.sidhant.path.ui.theme.BackgroundPresets
import com.sidhant.path.ui.theme.GradientDirection
import com.sidhant.path.ui.theme.SpaceGroteskFontFamily
import com.sidhant.path.ui.theme.hueColor

/** [revision] changes when the stored settings were replaced, i.e. after restoring a backup. */
@Composable
internal fun BackgroundSection(repository: StepRepository, revision: Int, onChanged: () -> Unit) {
    var style by remember(revision) { mutableStateOf(repository.getBackgroundStyle()) }
    var startHue by remember(revision) { mutableIntStateOf(repository.getBackgroundStartHue()) }
    var endHue by remember(revision) { mutableIntStateOf(repository.getBackgroundEndHue()) }
    var direction by remember(revision) { mutableStateOf(repository.getBackgroundDirection()) }

    fun selectStyle(value: String) {
        style = value
        repository.setBackgroundStyle(value)
        onChanged()
    }

    val names = mapOf(
        BACKGROUND_NONE to R.string.background_none,
        "sunset" to R.string.background_sunset,
        "ocean" to R.string.background_ocean,
        "forest" to R.string.background_forest,
        "lavender" to R.string.background_lavender,
        "blossom" to R.string.background_blossom,
        "midnight" to R.string.background_midnight,
        BACKGROUND_CUSTOM to R.string.background_custom
    )

    Column {
        SectionLabel(stringResource(R.string.label_background))
        Spacer(modifier = Modifier.height(12.dp))
        names.entries.chunked(4).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                row.forEach { (id, name) ->
                    val brush: Brush = when (id) {
                        BACKGROUND_NONE -> SolidColor(MaterialTheme.colorScheme.background)
                        BACKGROUND_CUSTOM -> Brush.verticalGradient(listOf(hueColor(startHue), hueColor(endHue)))
                        else -> BackgroundPresets.getValue(id).let { Brush.verticalGradient(listOf(it.first, it.second)) }
                    }
                    BackgroundSwatch(
                        name = stringResource(name),
                        brush = brush,
                        isSelected = style == id,
                        idleIcon = if (id == BACKGROUND_CUSTOM) Icons.Rounded.Tune else null,
                        iconColor = if (id == BACKGROUND_NONE) MaterialTheme.colorScheme.onBackground else Color.Black,
                        onClick = { selectStyle(id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (style == BACKGROUND_CUSTOM) {
            HueSlider(stringResource(R.string.label_gradient_start), startHue) {
                startHue = it
                repository.setBackgroundStartHue(it)
                onChanged()
            }
            HueSlider(stringResource(R.string.label_gradient_end), endHue) {
                endHue = it
                repository.setBackgroundEndHue(it)
                onChanged()
            }
        }

        if (style != BACKGROUND_NONE) {
            SectionLabel(stringResource(R.string.label_gradient_direction))
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(
                    GradientDirection.VERTICAL to R.string.direction_vertical,
                    GradientDirection.HORIZONTAL to R.string.direction_horizontal,
                    GradientDirection.DIAGONAL to R.string.direction_diagonal
                ).forEach { (option, label) ->
                    val isSelected = direction == option.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                direction = option.id
                                repository.setBackgroundDirection(option.id)
                                onChanged()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(label),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = SpaceGroteskFontFamily,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundSwatch(
    name: String,
    brush: Brush,
    isSelected: Boolean,
    idleIcon: ImageVector?,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outline = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics { selected = isSelected }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(brush, CircleShape)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) outline else outline.copy(alpha = 0.3f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            val icon = if (isSelected) Icons.Rounded.Check else idleIcon
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            fontSize = 11.sp,
            fontFamily = SpaceGroteskFontFamily,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun HueSlider(label: String, hue: Int, onHueChange: (Int) -> Unit) {
    val rainbow = remember { Brush.horizontalGradient((0..360 step 30).map { hueColor(it) }) }
    SectionLabel(label)
    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.fillMaxWidth().height(16.dp).background(rainbow, RoundedCornerShape(8.dp)))
        Slider(
            value = hue.toFloat(),
            onValueChange = { onHueChange(it.toInt()) },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onSurface,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier.semantics { contentDescription = label }
        )
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = SpaceGroteskFontFamily,
        color = Color.Gray,
        letterSpacing = 1.0.sp
    )
}
