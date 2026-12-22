package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Achievement
import com.example.data.AchievementCalculator
import com.example.data.AchievementIcon
import com.example.data.AchievementScope
import com.example.data.GoalRecord
import com.example.data.HabitRecord
import com.example.ui.components.CompletionDonutChart
import com.example.ui.theme.LocalTrackerColors

@Composable
fun AchievementsScreen(
    habitsByMonth: Map<String, List<HabitRecord>>,
    goalsByMonth: Map<String, List<GoalRecord>>,
    modifier: Modifier = Modifier,
) {
    val summary = remember(habitsByMonth, goalsByMonth) {
        AchievementCalculator.compute(habitsByMonth, goalsByMonth)
    }
    var selectedScope by remember { mutableStateOf<AchievementScope?>(null) }
    val ext = LocalTrackerColors.current

    val filteredScopes = remember(selectedScope) {
        if (selectedScope == null) AchievementScope.entries else listOf(selectedScope!!)
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Summary Card
        item(key = "awards_hero") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.amberSoft,
                                border = BorderStroke(1.dp, ext.amberAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.EmojiEvents,
                                        contentDescription = "Achievements",
                                        tint = ext.amberAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "MILESTONES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = ext.amberAccent
                                )
                                Text(
                                    text = "Achievements",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${summary.unlockedCount} of ${summary.totalCount} badges unlocked across days, weeks, and months.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    CompletionDonutChart(
                        percentage = summary.unlockedPct,
                        subtitle = "${summary.unlockedCount}/${summary.totalCount}",
                        ringSize = 86.dp,
                        strokeWidth = 9.dp
                    )
                }
            }
        }

        // Quick 3-stat strip
        item(key = "awards_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AwardStatCard(
                    label = "Best Streak",
                    value = "${summary.longestStreak}d",
                    icon = Icons.Outlined.LocalFireDepartment,
                    tint = ext.amberAccent,
                    modifier = Modifier.weight(1f)
                )
                AwardStatCard(
                    label = "Perfect Days",
                    value = "${summary.perfectDays}",
                    icon = Icons.Outlined.Star,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                AwardStatCard(
                    label = "Strong Mos",
                    value = "${summary.strongMonths}",
                    icon = Icons.Outlined.WorkspacePremium,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Day / Week / Month Filter Chips
        item(key = "awards_filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScopeFilterChip(
                    label = "All",
                    selected = selectedScope == null,
                    onClick = { selectedScope = null },
                    modifier = Modifier.weight(1f).testTag("award_filter_all")
                )
                AchievementScope.entries.forEach { scope ->
                    ScopeFilterChip(
                        label = scope.label,
                        selected = selectedScope == scope,
                        onClick = { selectedScope = scope },
                        modifier = Modifier.weight(1f).testTag("award_filter_${scope.name.lowercase()}")
                    )
                }
            }
        }

        // Grouped Achievement Cards
        filteredScopes.forEach { scope ->
            val list = summary.byScope(scope)
            val scopeUnlocked = list.count { it.unlocked }
            val sectionTitle = when (scope) {
                AchievementScope.DAY -> "Daily Achievements"
                AchievementScope.WEEK -> "Weekly & Streak Achievements"
                AchievementScope.MONTH -> "Monthly Achievements"
            }
            item(key = "header_${scope.name}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$scopeUnlocked / ${list.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (scopeUnlocked == list.size) ext.amberAccent else ext.mutedText
                    )
                }
            }
            items(list, key = { it.id }) { achievement ->
                AchievementCard(achievement = achievement)
            }
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun AwardStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = LocalTrackerColors.current.mutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ScopeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        label = "chip_bg_$label"
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = border
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AchievementCard(achievement: Achievement) {
    val ext = LocalTrackerColors.current
    val cardBg = if (achievement.unlocked) ext.goalsCardBg else MaterialTheme.colorScheme.surface
    val cardBorder = if (achievement.unlocked) {
        BorderStroke(1.2.dp, ext.amberAccent.copy(alpha = 0.7f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    val iconBg = if (achievement.unlocked) ext.amberSoft else MaterialTheme.colorScheme.surfaceVariant
    val iconTint = if (achievement.unlocked) ext.amberAccent else ext.mutedText

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_${achievement.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = achievement.icon.toVector(),
                    contentDescription = achievement.title,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = achievement.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    if (achievement.unlocked) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.amberSoft
                        ) {
                            Text(
                                text = "Unlocked",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ext.amberAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = achievement.progressLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ext.mutedText
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { achievement.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (achievement.unlocked) ext.amberAccent else MaterialTheme.colorScheme.primary,
                    trackColor = if (achievement.unlocked) {
                        ext.amberAccent.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

private fun AchievementIcon.toVector(): ImageVector = when (this) {
    AchievementIcon.CHECK -> Icons.Outlined.CheckCircle
    AchievementIcon.SPARK -> Icons.Outlined.AutoAwesome
    AchievementIcon.STAR -> Icons.Outlined.Star
    AchievementIcon.BOLT -> Icons.Outlined.Bolt
    AchievementIcon.FLAME -> Icons.Outlined.LocalFireDepartment
    AchievementIcon.CALENDAR_WEEK -> Icons.Outlined.DateRange
    AchievementIcon.FLAG -> Icons.Outlined.Flag
    AchievementIcon.TARGET -> Icons.Outlined.TrackChanges
    AchievementIcon.MEDAL -> Icons.Outlined.WorkspacePremium
    AchievementIcon.CROWN -> Icons.Outlined.EmojiEvents
    AchievementIcon.SWEEP -> Icons.Outlined.DoneAll
    AchievementIcon.TROPHY -> Icons.Outlined.EmojiEvents
}
