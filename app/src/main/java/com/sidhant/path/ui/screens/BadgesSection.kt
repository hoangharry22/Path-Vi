package com.sidhant.path.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.path.R
import com.sidhant.path.data.BadgeCategory
import com.sidhant.path.data.BadgeProgress
import com.sidhant.path.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

@Composable
fun BadgesSection(
    lifetimeSteps: Int,
    bestDaySteps: Int,
    bestStreak: Int,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = stringResource(R.string.label_badges),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = SpaceGroteskFontFamily,
            letterSpacing = 1.2.sp,
            color = Color.Gray
        )
        BadgeRow(stringResource(R.string.badge_lifetime), BadgeProgress(BadgeCategory.LIFETIME, lifetimeSteps), accentColor)
        BadgeRow(stringResource(R.string.badge_best_day), BadgeProgress(BadgeCategory.BEST_DAY, bestDaySteps), accentColor)
        BadgeRow(stringResource(R.string.badge_streak), BadgeProgress(BadgeCategory.STREAK, bestStreak), accentColor)
    }
}

@Composable
private fun BadgeRow(title: String, progress: BadgeProgress, accentColor: Color) {
    Column {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = SpaceGroteskFontFamily,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            progress.category.thresholds.forEachIndexed { index, threshold ->
                Badge(
                    label = badgeLabel(threshold),
                    earned = index < progress.earnedCount,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(3.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.fraction)
                    .fillMaxHeight()
                    .background(accentColor, shape = RoundedCornerShape(3.dp))
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                progress.next == null -> stringResource(R.string.badge_all_earned)
                progress.category == BadgeCategory.STREAK ->
                    stringResource(R.string.badge_days_to_next, progress.remaining)
                else -> stringResource(
                    R.string.badge_steps_to_next,
                    String.format(Locale.getDefault(), "%,d", progress.remaining)
                )
            },
            fontSize = 12.sp,
            fontFamily = SpaceGroteskFontFamily,
            color = Color.Gray
        )
    }
}

@Composable
private fun Badge(label: String, earned: Boolean, accentColor: Color, modifier: Modifier = Modifier) {
    val description = stringResource(if (earned) R.string.cd_badge_earned else R.string.cd_badge_locked, label)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = if (earned) accentColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (earned) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (earned) MaterialTheme.colorScheme.onPrimary else Color.Gray,
                modifier = Modifier.size(if (earned) 24.dp else 18.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = SpaceGroteskFontFamily,
            color = if (earned) MaterialTheme.colorScheme.onSurface else Color.Gray
        )
    }
}

private fun badgeLabel(threshold: Int): String = when {
    threshold >= 1_000_000 -> "${threshold / 1_000_000}M"
    threshold >= 1_000 -> "${threshold / 1_000}K"
    else -> threshold.toString()
}
