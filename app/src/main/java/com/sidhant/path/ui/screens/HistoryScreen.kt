package com.sidhant.path.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.path.R
import com.sidhant.path.ui.theme.accentOnBackground
import com.sidhant.path.ui.theme.appBackground
import com.sidhant.path.data.HistoryBucket
import com.sidhant.path.data.HistoryPeriod
import com.sidhant.path.data.HistorySummary
import com.sidhant.path.data.summarizeHistory
import com.sidhant.path.ui.theme.SpaceGroteskFontFamily
import com.sidhant.path.ui.theme.getAccentColor
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun HistoryScreen(
    stepsByDay: Map<LocalDate, Int>,
    distanceOf: (Int) -> Float,
    accentColorName: String,
    distanceUnit: String,
    onBack: () -> Unit
) {
    val accentColor = getAccentColor(accentColorName)
    val textColor = MaterialTheme.colorScheme.onBackground
    var period by rememberSaveable { mutableStateOf(HistoryPeriod.WEEK) }
    var periodsAgo by rememberSaveable { mutableIntStateOf(0) }

    val today = LocalDate.now()
    val summary = summarizeHistory(
        stepsByDay = stepsByDay,
        period = period,
        periodsAgo = periodsAgo,
        today = today,
        firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = textColor
                )
            }
            HistoryText(
                text = stringResource(R.string.title_history),
                size = 16,
                color = textColor,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            PeriodTabs(selected = period, accentColor = accentColor) {
                period = it
                periodsAgo = 0
            }
            Spacer(modifier = Modifier.height(8.dp))
            PeriodNavigator(
                title = periodTitle(summary),
                hasPrevious = summary.hasPrevious,
                hasNext = periodsAgo > 0,
                onPrevious = { periodsAgo++ },
                onNext = { periodsAgo-- }
            )
            Spacer(modifier = Modifier.height(8.dp))
            HistoryChart(summary = summary, today = today, accentColor = accentColor)
            Spacer(modifier = Modifier.height(16.dp))
            SummaryCards(summary = summary, distance = distanceText(distanceOf(summary.totalSteps), distanceUnit))
            Spacer(modifier = Modifier.height(16.dp))

            val rows = summary.buckets.filter { it.steps > 0 }.reversed()
            if (rows.isEmpty()) {
                HistoryText(
                    text = stringResource(R.string.history_empty),
                    size = 14,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
            rows.forEach { bucket ->
                HistoryRow(
                    title = formatDate(bucket.start, if (summary.period == HistoryPeriod.YEAR) "MMMM" else "EEEEdMMMM"),
                    distance = distanceText(distanceOf(bucket.steps), distanceUnit),
                    steps = bucket.steps,
                    accentColor = accentColor
                )
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PeriodTabs(selected: HistoryPeriod, accentColor: Color, onSelect: (HistoryPeriod) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        listOf(
            HistoryPeriod.WEEK to R.string.period_week,
            HistoryPeriod.MONTH to R.string.period_month,
            HistoryPeriod.YEAR to R.string.period_year
        ).forEach { (period, label) ->
            val isSelected = period == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .background(
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(period) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                HistoryText(
                    text = stringResource(label),
                    size = 13,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun PeriodNavigator(
    title: String,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val arrowColor = MaterialTheme.colorScheme.onBackground
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = hasPrevious) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_previous_period),
                tint = arrowColor.copy(alpha = if (hasPrevious) 1f else 0.3f)
            )
        }
        HistoryText(
            text = title,
            size = 16,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onNext, enabled = hasNext) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_next_period),
                tint = arrowColor.copy(alpha = if (hasNext) 1f else 0.3f)
            )
        }
    }
}

@Composable
private fun HistoryChart(summary: HistorySummary, today: LocalDate, accentColor: Color) {
    val maxSteps = (summary.buckets.maxOfOrNull { it.steps } ?: 0).coerceAtLeast(1)
    val barGap = if (summary.period == HistoryPeriod.MONTH) 1.dp else 5.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        summary.buckets.forEach { bucket ->
            val isCurrent = when (summary.period) {
                HistoryPeriod.YEAR -> bucket.start == today.withDayOfMonth(1)
                else -> bucket.start == today
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = barGap),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (bucket.steps > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight((bucket.steps.toFloat() / maxSteps).coerceAtLeast(0.02f))
                                .background(
                                    color = if (isCurrent) accentColor else accentColor.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Reserves the label height in every column; month labels may overflow their narrow bar.
                Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.Center) {
                    HistoryText(
                        text = bucketLabel(summary.period, bucket),
                        size = 11,
                        color = Color.Gray,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(unbounded = true)
                    )
                }
            }
        }
    }
}

private fun bucketLabel(period: HistoryPeriod, bucket: HistoryBucket): String = when (period) {
    HistoryPeriod.WEEK -> shortDayLabel(bucket.start)
    HistoryPeriod.MONTH -> if (bucket.start.dayOfMonth % 7 == 1) bucket.start.dayOfMonth.toString() else ""
    HistoryPeriod.YEAR -> bucket.start.monthValue.toString()
}

@Composable
private fun SummaryCards(summary: HistorySummary, distance: String) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryCard(
                label = stringResource(R.string.label_total_steps),
                value = formatSteps(summary.totalSteps),
                detail = stringResource(R.string.format_active_days, summary.activeDays),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            SummaryCard(
                label = stringResource(R.string.label_daily_average),
                value = formatSteps(summary.averageSteps),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryCard(
                label = stringResource(R.string.label_best_day),
                value = formatSteps(summary.bestDay?.steps ?: 0),
                detail = summary.bestDay?.let { formatDate(it.start, "dMMMM") }.orEmpty(),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            SummaryCard(
                label = stringResource(R.string.label_distance),
                value = distance,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier, detail: String = "") {
    Column(
        modifier = modifier
            .height(96.dp)
            .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        HistoryText(text = label, size = 10, color = Color.Gray)
        Spacer(modifier = Modifier.height(6.dp))
        HistoryText(text = value, size = 20, color = MaterialTheme.colorScheme.onSurface)
        if (detail.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            HistoryText(text = detail, size = 11, color = Color.Gray)
        }
    }
}

@Composable
private fun HistoryRow(title: String, distance: String, steps: Int, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            HistoryText(text = title, size = 16, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(2.dp))
            HistoryText(text = distance, size = 12, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f))
        }
        HistoryText(text = formatSteps(steps), size = 20, color = accentOnBackground(accentColor))
    }
}

@Composable
private fun HistoryText(
    text: String,
    size: Int,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true
) {
    Text(
        text = text,
        fontSize = size.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = SpaceGroteskFontFamily,
        color = color,
        textAlign = textAlign,
        softWrap = softWrap,
        modifier = modifier
    )
}

private fun periodTitle(summary: HistorySummary): String = when (summary.period) {
    HistoryPeriod.WEEK -> "${formatDate(summary.start, "dMMM")} – ${formatDate(summary.end, "dMMMyyyy")}"
    HistoryPeriod.MONTH -> formatDate(summary.start, "MMMMyyyy")
    HistoryPeriod.YEAR -> summary.start.year.toString()
}

@Composable
private fun distanceText(distance: Float, unit: String): String = stringResource(
    if (unit == "mi") R.string.format_mi else R.string.format_km,
    String.format(Locale.getDefault(), "%.1f", distance)
)

private fun formatSteps(steps: Int): String = String.format(Locale.getDefault(), "%,d", steps)
