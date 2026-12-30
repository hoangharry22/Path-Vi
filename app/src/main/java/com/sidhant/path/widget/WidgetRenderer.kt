package com.sidhant.path.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import com.sidhant.path.R
import com.sidhant.path.ui.screens.shortDayLabel
import com.sidhant.path.ui.theme.getAccentColor
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The picture of a widget and the place of its pause button, in dp. */
class RenderedWidget(val bitmap: Bitmap, val button: RectF)

/**
 * Draws a widget into a bitmap, because launchers cannot show curves, gradients or the app's font.
 * The previews in the settings come from here too, so they always match the real widget.
 */
object WidgetRenderer {
    /** Launchers refuse updates whose bitmaps are too large, so big widgets are drawn less sharply. */
    private const val MAX_PIXELS = 900_000f

    fun render(context: Context, data: WidgetData, width: Float, height: Float): RenderedWidget {
        val density = context.resources.displayMetrics.density
        val scale = min(density, sqrt(MAX_PIXELS / (width * height)))
        val bitmap = createBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        val button = WidgetPainter(context, canvas, data, width, height).draw()
        return RenderedWidget(bitmap, button)
    }
}

/** All sizes are in dp: the canvas is already scaled. */
private class WidgetPainter(
    private val context: Context,
    private val canvas: Canvas,
    private val data: WidgetData,
    private val width: Float,
    private val height: Float
) {
    private val accent = readable(getAccentColor(data.accentName).toArgb())
    private val steps = number(data.steps)
    private val isPaused = data.isPaused

    /** Shrinks margins and buttons on widgets smaller than a usual 2x2 one. */
    private val scale = (min(width, height) / 170f).coerceIn(0.65f, 1f)
    private val margin = 16f * scale
    private val buttonSize = 36f * scale.coerceAtLeast(0.8f)

    private val brandFont = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.space_grotesk)
        fontVariationSettings = "'wght' 700"
    }
    private val systemFont = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val font = if (data.style == WidgetStyle.CLASSIC) systemFont else brandFont

    fun draw(): RectF = when (data.style) {
        WidgetStyle.RING -> drawRing()
        WidgetStyle.WAVE -> drawWave()
        WidgetStyle.WEEK -> drawWeek()
        WidgetStyle.CLASSIC -> drawClassic()
    }

    // Ring

    private fun drawRing(): RectF {
        drawPanel(28f, fill(0x8C1C1B21.toInt()), 0x30FFFFFF)

        val diameter = min(width, height) - 2 * margin
        val columnX = margin + diameter + 18f * scale
        val columnWidth = width - margin - columnX
        val isWide = columnWidth >= 84f
        val left = if (isWide) margin else (width - diameter) / 2
        val top = (height - diameter) / 2
        val stroke = diameter * 0.094f
        val oval = RectF(left, top, left + diameter, top + diameter).apply { inset(stroke / 2, stroke / 2) }

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = 0x2EFFFFFF
        }
        canvas.drawOval(oval, ringPaint)
        if (data.progress > 0f) {
            if (isPaused) {
                ringPaint.color = 0xA0FFFFFF.toInt()
            } else {
                ringPaint.color = Color.BLACK
                ringPaint.shader = verticalGradient(top, top + diameter, accent, shiftHue(accent, 88f))
            }
            canvas.drawArc(oval, -90f, 360f * data.progress, false, ringPaint)
        }

        val innerWidth = (diameter - 2 * stroke) * 0.82f
        val stepsSize = fit(steps, innerWidth, diameter * 0.215f)
        val caption = if (isPaused) text(R.string.widget_state_paused) else "/ ${number(data.goal)}"
        val centerX = left + diameter / 2
        val centerY = top + diameter / 2
        text(steps, centerX, centerY + stepsSize * 0.22f, stepsSize, Color.WHITE, Paint.Align.CENTER)
        // On the smallest widgets the button would cover the caption.
        if (isWide || diameter >= 80f) {
            val captionSize = fit(caption, innerWidth * 0.86f, (diameter * 0.09f).coerceAtLeast(9f))
            text(caption, centerX, centerY + stepsSize * 0.22f + captionSize * 1.45f, captionSize, 0xE0FFFFFF.toInt(), Paint.Align.CENTER)
        }

        val buttonBackground = if (isPaused) accent else if (isWide) 0x2BFFFFFF else 0xFF4B4A52.toInt()
        val buttonColor = if (isPaused) DARK else Color.WHITE
        if (!isWide) {
            val inset = 10f * scale
            return drawButton(width - inset, height - inset, buttonBackground, buttonColor, Edge.END, Edge.END)
        }

        val button = drawButton(columnX, height - margin, buttonBackground, buttonColor, Edge.START, Edge.END, columnWidth)
        val rows = listOf(
            Icon.FLAG to longestFitting(columnWidth - 24f, 14f, remainingTexts()),
            Icon.PLACE to distanceText(),
            Icon.FIRE to caloriesText()
        )
        val space = button.top - margin
        val count = (space / 20f).toInt().coerceIn(0, rows.size)
        for (i in 0 until count) {
            val centerRow = margin + space / count * (i + 0.5f) - 2f
            drawIconRow(rows[i].first, rows[i].second, columnX, centerRow, columnWidth, accent, Color.WHITE)
        }
        return button
    }

    // Wave

    private fun drawWave(): RectF {
        val panel = drawPanel(28f, fill(0x9EFFFFFF.toInt()), 0xB0FFFFFF.toInt())
        val topColor = if (isPaused) 0xFFB9BCC4.toInt() else accent
        val bottomColor = if (isPaused) 0xFF8F939C.toInt() else ColorUtils.blendARGB(accent, readable(shiftHue(accent, 60f)), 0.7f)
        if (data.progress > 0f) {
            // The crest is a little above the level, so a full widget needs a bit of extra height.
            val level = height - data.progress * (height + 8f)
            val water = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = verticalGradient(level, height, topColor, bottomColor)
                alpha = 235
            }
            canvas.withClip(panel) {
                drawPath(wavePath(level - 4f, 2f), fill(ColorUtils.setAlphaComponent(topColor, 102)))
                drawPath(wavePath(level, 0f), water)
            }
        }

        val isWide = width >= 220f
        val inset = 12f * scale
        val button = drawButton(
            width - inset, inset, DARK, Color.WHITE, Edge.END, Edge.START,
            if (isWide) width * 0.45f else buttonSize
        )
        val captionWidth = button.left - margin - 6f
        val captions = if (isPaused) listOf(text(R.string.widget_state_paused)) else remainingTexts()
        val caption = longestFitting(captionWidth, 13f, captions)
        val captionSize = fit(caption, captionWidth, 13f)
        text(caption, margin, button.centerY() + captionSize * 0.35f, captionSize, DARK)

        val space = height - margin - button.bottom - 4f
        val label = text(R.string.widget_steps_today)
        val showLabel = space >= 40f
        val metricsWidth = if (isWide) 92f else 0f
        val stepsWidth = width - 2 * margin - metricsWidth
        val stepsSize = fit(steps, stepsWidth, min(if (isWide) 48f else 38f, (space - (if (showLabel) 17f else 0f)) * 1.2f))
        var baseline = height - margin
        if (showLabel) {
            text(label, margin, baseline - 1f, fit(label, stepsWidth, 13f), 0xD914161A.toInt())
            baseline -= 19f
        }
        text(steps, margin, baseline, stepsSize, DARK)

        if (isWide) {
            val x = width - margin - 80f
            drawIconRow(Icon.FIRE, caloriesText(), x, height - margin - 8f, 80f, DARK, DARK)
            if (space >= 40f) drawIconRow(Icon.PLACE, distanceText(), x, height - margin - 32f, 80f, DARK, DARK)
        }
        return button
    }

    private fun wavePath(level: Float, phase: Float) = Path().apply {
        moveTo(0f, height)
        var x = 0f
        while (x <= width + WAVE_STEP) {
            lineTo(x, level + 7f * scale * sin(x / WAVE_LENGTH * 2 * PI.toFloat() + phase))
            x += WAVE_STEP
        }
        lineTo(width, height)
        close()
    }

    // Week

    private fun drawWeek(): RectF {
        drawPanel(28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width, height, 0xCC3E308C.toInt(), 0xBD963478.toInt(), Shader.TileMode.CLAMP)
        }, 0x3AFFFFFF)
        val buttonBackground = if (isPaused) accent else 0x38FFFFFF
        val buttonColor = if (isPaused) DARK else Color.WHITE
        val soft = 0xE6FFFFFF.toInt()
        val status = if (isPaused) listOf(text(R.string.widget_state_paused)) else remainingTexts()

        if (width < 220f) {
            val button = drawButton(width - 12f * scale, 12f * scale, buttonBackground, buttonColor, Edge.END, Edge.START)
            val textWidth = button.left - margin - 4f
            val stepsSize = fit(steps, textWidth, 32f * scale)
            val baseline = margin + stepsSize * 0.74f
            text(steps, margin, baseline, stepsSize, Color.WHITE)
            val caption = longestFitting(textWidth, 13f * scale.coerceAtLeast(0.8f), status)
            val captionSize = fit(caption, textWidth, 13f * scale.coerceAtLeast(0.8f))
            text(caption, margin, baseline + captionSize * 1.4f, captionSize, soft)
            val barsTop = maxOf(baseline + captionSize * 1.9f, button.bottom + 4f)
            drawBars(margin, barsTop, width - margin, height - margin, showDays = height - margin - barsTop >= 74f)
            return button
        }

        val columnWidth = (width - 2 * margin) * 0.44f
        val button = drawButton(margin, height - margin, buttonBackground, buttonColor, Edge.START, Edge.END, columnWidth)
        val space = button.top - 6f - margin
        val showTitle = space >= 76f
        val showStatus = space >= 40f
        var y = margin
        if (showTitle) {
            text(text(R.string.tab_today), margin, y + 11f, 13f, soft)
            y += 18f
        }
        val stepsSize = fit(steps, columnWidth, min(42f, (space - (y - margin) - (if (showStatus) 18f else 0f)) * 1.25f))
        text(steps, margin, y + stepsSize * 0.74f, stepsSize, Color.WHITE)
        if (showStatus) {
            val caption = longestFitting(columnWidth, 13f, status)
            text(caption, margin, y + stepsSize * 0.74f + 18f, fit(caption, columnWidth, 13f), soft)
        }
        drawBars(margin + columnWidth + 16f, margin, width - margin, height - margin, showDays = true)
        return button
    }

    private fun drawBars(left: Float, top: Float, right: Float, bottom: Float, showDays: Boolean) {
        val barsBottom = if (showDays) bottom - 18f else bottom
        if (barsBottom - top < 12f) return
        val slot = (right - left) / data.week.size
        val barWidth = min(slot * 0.56f, 16f)
        val most = data.week.max().coerceAtLeast(1)
        data.week.forEachIndexed { i, value ->
            val isToday = i == data.week.lastIndex
            val center = left + slot * (i + 0.5f)
            val barHeight = ((barsBottom - top) * value / most).coerceAtLeast(barWidth)
            val color = when {
                !isToday -> 0x70FFFFFF
                isPaused -> 0xFFD7D5E6.toInt()
                else -> accent
            }
            canvas.drawRoundRect(
                center - barWidth / 2, barsBottom - barHeight, center + barWidth / 2, barsBottom,
                barWidth / 2, barWidth / 2, fill(color)
            )
            if (showDays) {
                val day = if (isToday) text(R.string.day_initial_today)
                else shortDayLabel(data.today.minusDays((data.week.lastIndex - i).toLong()))
                text(day, center, bottom - 1f, fit(day, slot, 11f), if (isToday) Color.WHITE else 0xCCFFFFFF.toInt(), Paint.Align.CENTER)
            }
        }
    }

    // Classic

    private fun drawClassic(): RectF {
        val panel = drawPanel(20f, fill(0x8C323232.toInt()), 0xCC202020.toInt())
        val header = RectF(1f, 1f, width - 1f, 39f)
        canvas.withClip(panel) { drawRect(header, fill(0x80323232.toInt())) }

        val isCompact = width < 200f
        val inner = width - 26f
        val button = drawButton(
            width - 9f, 6f, 0x40FFFFFF, Color.WHITE, Edge.END, Edge.START,
            if (isCompact) 28f else width * 0.5f, size = 28f
        )
        val goalWidth = button.left - 6f - 13f
        val fullGoal = context.getString(R.string.widget_goal, number(data.goal))
        val goal = if (fit(fullGoal, goalWidth, 11f) >= 8.5f) fullGoal else number(data.goal)
        text(goal, 13f, 24f, fit(goal, goalWidth, 11f), Color.WHITE)

        val remaining = if (data.remaining == 0) text(R.string.label_achieved)
        else context.getString(R.string.widget_remaining, number(data.remaining))
        val caption = when {
            isPaused -> text(R.string.widget_paused)
            isCompact -> remaining
            else -> "${text(R.string.label_daily_steps)} · $remaining"
        }
        val stepsSize = fit(steps, inner, ((height - 82f) * 0.65f).coerceIn(16f, 40f))
        val showCaption = height >= 95f
        val captionSize = if (showCaption) fit(caption, inner, 12f) else 0f
        val middle = (39f + height - 19f) / 2
        val baseline = middle + (stepsSize * 0.72f - captionSize * 1.5f) / 2
        text(steps, width / 2, baseline, stepsSize, Color.WHITE, Paint.Align.CENTER)
        if (showCaption) text(caption, width / 2, baseline + captionSize * 1.5f, captionSize, Color.WHITE, Paint.Align.CENTER)

        val barTop = height - 19f
        canvas.drawRoundRect(13f, barTop, 13f + inner, barTop + 6f, 3f, 3f, fill(0x4DFFFFFF))
        if (data.progress > 0f) {
            val end = 13f + (inner * data.progress).coerceAtLeast(6f)
            canvas.drawRoundRect(13f, barTop, end, barTop + 6f, 3f, 3f, fill(if (isPaused) 0x99FFFFFF.toInt() else accent))
        }
        return button
    }

    // Shared parts

    private enum class Edge { START, END }

    private enum class Icon(data: String) {
        PAUSE("M6 5h4v14H6zM14 5h4v14h-4z"),
        PLAY("M8 5v14l11-7z"),
        FLAG("M6 3v18h2v-7h10l-3-4 3-4H8V3z"),
        PLACE("M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z"),
        FIRE("M13.5 1s.7 3-1.6 5.4C9.5 9 6 11.500 6 15.500 6 19.100 8.800 22 12.300 22s6.200-2.800 6.200-6.300C18.500 10.500 16 6.500 13.500 1z");

        val path: Path = PathParser.createPathFromPathData(data)
    }

    /** Returns the outline, for clipping what is drawn inside. */
    private fun drawPanel(radius: Float, background: Paint, borderColor: Int): Path {
        val bounds = RectF(0.5f, 0.5f, width - 0.5f, height - 0.5f)
        canvas.drawRoundRect(bounds, radius, radius, background)
        canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        })
        return Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) }
    }

    /** The button shows its name only when [maxWidth] leaves room for it. */
    private fun drawButton(
        x: Float, y: Float, background: Int, color: Int, horizontal: Edge, vertical: Edge,
        maxWidth: Float = 0f, size: Float = buttonSize
    ): RectF {
        val isClassic = data.style == WidgetStyle.CLASSIC
        val labels = (if (isClassic) listOf(R.string.btn_pause, R.string.btn_resume)
        else listOf(R.string.widget_pause, R.string.widget_resume)).map { text(it) }
        val label = labels[if (isPaused) 1 else 0]
        val labelSize = if (isClassic) 11f else 13f
        val iconSize = if (isClassic) 18f else size * 0.46f
        val padding = size * 0.32f
        val labelledWidth = padding * 2 + iconSize + 5f + measure(label, labelSize)
        // Decided by the longer name, so that the name does not come and go with each press.
        val showLabel = padding * 2 + iconSize + 5f + labels.maxOf { measure(it, labelSize) } <= maxWidth
        val buttonWidth = if (showLabel) labelledWidth else size
        val left = if (horizontal == Edge.START) x else x - buttonWidth
        val top = if (vertical == Edge.START) y else y - size
        val bounds = RectF(left, top, left + buttonWidth, top + size)
        canvas.drawRoundRect(bounds, size / 2, size / 2, fill(background))
        val iconLeft = if (showLabel) left + padding else left + (size - iconSize) / 2
        drawIcon(if (isPaused) Icon.PLAY else Icon.PAUSE, iconLeft, bounds.centerY(), iconSize, color)
        if (showLabel) text(label, iconLeft + iconSize + 5f, bounds.centerY() + labelSize * 0.35f, labelSize, color)
        return bounds
    }

    private fun drawIconRow(icon: Icon, label: String, x: Float, centerY: Float, maxWidth: Float, iconColor: Int, color: Int) {
        drawIcon(icon, x, centerY, 16f, iconColor)
        val size = fit(label, maxWidth - 23f, 14f)
        text(label, x + 23f, centerY + size * 0.35f, size, color)
    }

    private fun drawIcon(icon: Icon, left: Float, centerY: Float, size: Float, color: Int) {
        canvas.withTranslation(left, centerY - size / 2) {
            scale(size / 24f, size / 24f)
            drawPath(icon.path, fill(color))
        }
    }

    private fun remainingTexts(): List<String> =
        if (data.remaining == 0) listOf(text(R.string.widget_goal_reached), text(R.string.widget_goal_reached_short))
        else listOf(
            context.getString(R.string.widget_steps_left, number(data.remaining)),
            context.getString(R.string.widget_steps_left_short, number(data.remaining))
        )

    private fun distanceText() = context.getString(
        if (data.distanceUnit == "mi") R.string.format_mi else R.string.format_km,
        String.format(Locale.getDefault(), "%.2f", data.distance)
    )

    private fun caloriesText() = context.getString(R.string.format_kcal, data.calories)

    private fun text(@StringRes id: Int) = context.getString(id)

    private fun number(value: Int) = String.format(Locale.getDefault(), "%,d", value)

    private fun text(text: String, x: Float, baseline: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT) {
        font.textSize = size
        font.color = color
        font.textAlign = align
        canvas.drawText(text, x, baseline, font)
    }

    private fun measure(text: String, size: Float): Float {
        // Measured large, because text widths are rounded at small sizes.
        font.textSize = 100f
        return font.measureText(text) * size / 100f
    }

    /** The largest size up to [max] at which the text fits. */
    private fun fit(text: String, maxWidth: Float, max: Float): Float =
        min(max, max * maxWidth / measure(text, max)).coerceAtLeast(1f)

    /** The first text that fits at full size, or else the last and shortest one. */
    private fun longestFitting(maxWidth: Float, size: Float, texts: List<String>): String =
        texts.firstOrNull { measure(it, size) <= maxWidth } ?: texts.last()

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun verticalGradient(top: Float, bottom: Float, start: Int, end: Int) =
        LinearGradient(0f, top, 0f, bottom, start, end, Shader.TileMode.CLAMP)

    /** Custom accent colours can be very dark; dark text and dark panels both need a light one. */
    private fun readable(color: Int): Int {
        var result = color
        while (ColorUtils.calculateLuminance(result) < 0.35) {
            result = ColorUtils.blendARGB(result, Color.WHITE, 0.1f)
        }
        return result
    }

    private fun shiftHue(color: Int, degrees: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[0] = (hsv[0] + degrees) % 360f
        hsv[1] *= 0.75f
        return Color.HSVToColor(hsv)
    }

    private companion object {
        const val DARK = 0xFF14161A.toInt()
        const val WAVE_LENGTH = 190f
        const val WAVE_STEP = 3f
    }
}
