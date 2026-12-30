package com.sidhant.path.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

enum class GradientDirection(val id: String) {
    VERTICAL("vertical"),
    HORIZONTAL("horizontal"),
    DIAGONAL("diagonal")
}

const val BACKGROUND_NONE = "none"
const val BACKGROUND_CUSTOM = "custom"

val BackgroundPresets: Map<String, Pair<Color, Color>> = linkedMapOf(
    "sunset" to (Color(0xFFFF8A5B) to Color(0xFFC2417C)),
    "ocean" to (Color(0xFF22B8CF) to Color(0xFF1C4FB0)),
    "forest" to (Color(0xFF7CC04B) to Color(0xFF0B7A75)),
    "lavender" to (Color(0xFF7F7BFF) to Color(0xFFE58BE0)),
    "blossom" to (Color(0xFFFF8FA8) to Color(0xFFFFC9A8)),
    "midnight" to (Color(0xFF2F4BC0) to Color(0xFF7A2FB0))
)

data class BackgroundGradient(val start: Color, val end: Color, val direction: GradientDirection) {
    /** Blended towards black or white so that text stays readable whatever colors are picked. */
    fun brush(darkTheme: Boolean): Brush {
        val base = if (darkTheme) Color.Black else Color.White
        val colors = listOf(lerp(base, start, TINT), lerp(base, end, TINT))
        return when (direction) {
            GradientDirection.VERTICAL -> Brush.verticalGradient(colors)
            GradientDirection.HORIZONTAL -> Brush.horizontalGradient(colors)
            GradientDirection.DIAGONAL -> Brush.linearGradient(colors, Offset.Zero, Offset.Infinite)
        }
    }

    private companion object {
        const val TINT = 0.48f
    }
}

fun hueColor(hue: Int): Color = Color.hsv(hue.coerceIn(0, 360).toFloat(), 0.8f, 1f)

/** Returns null when the plain black or white background is selected. */
fun resolveBackground(style: String, startHue: Int, endHue: Int, directionId: String): BackgroundGradient? {
    val colors = if (style == BACKGROUND_CUSTOM) {
        hueColor(startHue) to hueColor(endHue)
    } else {
        BackgroundPresets[style] ?: return null
    }
    val direction = GradientDirection.entries.firstOrNull { it.id == directionId } ?: GradientDirection.VERTICAL
    return BackgroundGradient(colors.first, colors.second, direction)
}

val LocalAppBackground = staticCompositionLocalOf<Brush> { SolidColor(Color.Black) }

/** The accent color, or the plain text color where a bright accent would vanish on a light background. */
@Composable
fun accentOnBackground(accent: Color): Color {
    val text = MaterialTheme.colorScheme.onBackground
    return if (text == Color.Black && accent.luminance() > 0.3f) text else accent
}

@Composable
fun Modifier.appBackground(): Modifier = background(LocalAppBackground.current)
