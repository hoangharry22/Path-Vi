package com.sidhant.path.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.path.R
import com.sidhant.path.data.StepRepository
import com.sidhant.path.ui.theme.SpaceGroteskFontFamily
import com.sidhant.path.widget.WidgetData
import com.sidhant.path.widget.WidgetRenderer
import com.sidhant.path.widget.WidgetStyle

/** Stands in for the wallpaper: light at the top and dark at the bottom, like the real ones vary. */
private val PreviewWallpaper = Brush.linearGradient(listOf(Color(0xFFF3B7C4), Color(0xFF7D7FB8), Color(0xFF1B2A4A)))

/** [revision] changes when the stored settings were replaced, i.e. after restoring a backup. */
@Composable
internal fun WidgetStyleSection(repository: StepRepository, revision: Int, onChanged: () -> Unit) {
    val context = LocalContext.current
    var style by remember(revision) { mutableStateOf(WidgetStyle.of(repository.getWidgetStyle())) }
    // Read on every recomposition, so that the previews follow a new accent colour or unit.
    val data = WidgetData.load(context)

    Column {
        SectionLabel(stringResource(R.string.label_widget_style))
        Spacer(modifier = Modifier.height(12.dp))
        listOf(
            WidgetStyle.RING to R.string.widget_style_ring,
            WidgetStyle.WAVE to R.string.widget_style_wave,
            WidgetStyle.WEEK to R.string.widget_style_week,
            WidgetStyle.CLASSIC to R.string.widget_style_classic
        ).chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { (option, name) ->
                    WidgetPreview(
                        name = stringResource(name),
                        data = data.copy(style = option),
                        isSelected = style == option,
                        onClick = {
                            style = option
                            repository.setWidgetStyle(option.id)
                            onChanged()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetPreview(
    name: String,
    data: WidgetData,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val outline = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
            .semantics { selected = isSelected },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(PreviewWallpaper)
                .border(if (isSelected) 3.dp else 1.dp, if (isSelected) outline else outline.copy(alpha = 0.3f), shape)
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val side = minOf(maxWidth, 170.dp)
            val image = remember(data, side) {
                WidgetRenderer.render(context, data, side.value, side.value).bitmap.asImageBitmap()
            }
            Image(bitmap = image, contentDescription = null, modifier = Modifier.size(side))
        }
        Text(
            text = if (isSelected) "✓ $name" else name,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontFamily = SpaceGroteskFontFamily,
            color = outline,
            modifier = Modifier.padding(vertical = 6.dp)
        )
    }
}
