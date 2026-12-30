package com.sidhant.path.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.path.R
import com.sidhant.path.data.Bmi
import com.sidhant.path.data.BmiCategory
import com.sidhant.path.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

private fun BmiCategory.color(): Color = when (this) {
    BmiCategory.UNDERWEIGHT -> Color(0xFF3B9EFF)
    BmiCategory.NORMAL -> Color(0xFF2EB872)
    BmiCategory.OVERWEIGHT -> Color(0xFFF5A623)
    BmiCategory.OBESE -> Color(0xFFE5484D)
}

private fun BmiCategory.label(): Int = when (this) {
    BmiCategory.UNDERWEIGHT -> R.string.bmi_underweight
    BmiCategory.NORMAL -> R.string.bmi_normal
    BmiCategory.OVERWEIGHT -> R.string.bmi_overweight
    BmiCategory.OBESE -> R.string.bmi_obese
}

@Composable
internal fun BmiCard(bmi: Bmi?, onClick: () -> Unit) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            // Opaque: the card sits on top of the moving wave.
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (bmi == null) {
            BmiText(stringResource(R.string.label_bmi), 13, textColor)
            Spacer(modifier = Modifier.height(4.dp))
            BmiText(stringResource(R.string.bmi_missing), 13, textColor.copy(alpha = 0.7f))
            return@Column
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BmiText(stringResource(R.string.label_bmi), 13, textColor.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.width(8.dp))
                BmiText(formatBmi(bmi.value), 22, textColor)
            }
            Box(
                modifier = Modifier
                    .background(bmi.category.color(), shape = RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                BmiText(stringResource(bmi.category.label()), 13, Color.Black)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        BmiScale(bmi, textColor)
    }
}

@Composable
private fun BmiScale(bmi: Bmi, textColor: Color) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val scaleWidth = maxWidth
        val markerSize = 16.dp
        val labelWidth = 36.dp
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(markerSize), contentAlignment = Alignment.CenterStart) {
                Row(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))) {
                    val categories = BmiCategory.entries
                    categories.forEachIndexed { index, category ->
                        val from = Bmi.scalePositionOf(category.from)
                        val to = categories.getOrNull(index + 1)?.let { Bmi.scalePositionOf(it.from) } ?: 1f
                        Box(modifier = Modifier.weight(to - from).fillMaxHeight().background(category.color()))
                    }
                }
                Box(
                    modifier = Modifier
                        .offset(x = (scaleWidth - markerSize) * bmi.scalePosition)
                        .size(markerSize)
                        .background(Color.White, CircleShape)
                        .border(3.dp, Color.Black, CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                BmiCategory.entries.drop(1).forEach { category ->
                    BmiText(
                        text = formatBmi(category.from),
                        size = 11,
                        color = textColor.copy(alpha = 0.7f),
                        modifier = Modifier
                            .offset(x = scaleWidth * Bmi.scalePositionOf(category.from) - labelWidth / 2)
                            .width(labelWidth)
                    )
                }
            }
        }
    }
}

@Composable
private fun BmiText(text: String, size: Int, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = size.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = SpaceGroteskFontFamily,
        color = color,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

private fun formatBmi(value: Float): String =
    String.format(Locale.getDefault(), if (value % 1f == 0f) "%.0f" else "%.1f", value)
