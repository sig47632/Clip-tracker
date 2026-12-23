package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClipEntity
import com.example.ui.PerformanceStats
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusReady
import com.example.ui.theme.ViralGold
import com.example.util.ClipUtils

@Composable
fun PerformanceContent(
    performance: PerformanceStats,
    onChangeDailyTarget: (Int) -> Unit,
    onEditClip: (ClipEntity) -> Unit,
    onOpenBackupMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressTarget = if (performance.dailyTarget > 0) {
        (performance.postedToday.toFloat() / performance.dailyTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(),
        label = "target_progress"
    )
    val reachedGoal = performance.postedToday >= performance.dailyTarget

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "perf_header") {
            val glowGold = ViralGold.copy(alpha = 0.14f)
            val glowCoral = AccentCoral.copy(alpha = 0.14f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowGold, Color.Transparent),
                                center = Offset(size.width * 0.15f, 0f),
                                radius = size.width * 0.6f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowCoral, Color.Transparent),
                                center = Offset(size.width * 0.9f, size.height * 0.2f),
                                radius = size.width * 0.45f
                            )
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ViralGold, AccentCoral)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.perf_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.perf_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenBackupMenu,
                    modifier = Modifier.testTag("perf_backup_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_menu_backup),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Daily Target & Streak Hero Card
        item(key = "perf_target_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (reachedGoal) StatusReady.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.perf_daily_target),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (reachedGoal) "Target tercapai hari ini!"
                                else "Butuh ${performance.dailyTarget - performance.postedToday} clip lagi hari ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reachedGoal) StatusReady else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Streak pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = ViralGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${performance.streakDays} hari",
                                style = MonoBadgeStyle,
                                color = ViralGold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${performance.postedToday}/${performance.dailyTarget}",
                            style = MonoMetricStyle,
                            color = if (reachedGoal) StatusReady else MaterialTheme.colorScheme.onBackground
                        )
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = if (reachedGoal) StatusReady else AccentCoral,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(CircleShape)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Atur target harian",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { onChangeDailyTarget(performance.dailyTarget - 1) },
                                enabled = performance.dailyTarget > 1,
                                modifier = Modifier.testTag("target_decrement_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Kurangi target",
                                    tint = if (performance.dailyTarget > 1) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    }
                                )
                            }
                            Text(
                                text = "${performance.dailyTarget} clip",
                                style = MonoBadgeStyle,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            IconButton(
                                onClick = { onChangeDailyTarget(performance.dailyTarget + 1) },
                                enabled = performance.dailyTarget < 20,
                                modifier = Modifier.testTag("target_increment_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah target",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // Views / Likes / Avg Row
        item(key = "perf_metrics_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    icon = Icons.Rounded.Visibility,
                    iconColor = AccentCyan,
                    label = stringResource(R.string.perf_total_views),
                    value = ClipUtils.formatCompactNumber(performance.totalViews),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    icon = Icons.Rounded.Favorite,
                    iconColor = AccentCoral,
                    label = stringResource(R.string.perf_total_likes),
                    value = ClipUtils.formatCompactNumber(performance.totalLikes),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    icon = Icons.Rounded.TrendingUp,
                    iconColor = StatusReady,
                    label = stringResource(R.string.perf_avg_views),
                    value = ClipUtils.formatCompactNumber(performance.averageViews),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category breakdown
        item(key = "perf_category_card") {
            val maxViews = (performance.categoryBreakdowns.maxOfOrNull { it.totalViews } ?: 0L).coerceAtLeast(1L)
            val maxCount = (performance.categoryBreakdowns.maxOfOrNull { it.totalCount } ?: 0).coerceAtLeast(1)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.perf_by_category),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    performance.categoryBreakdowns.forEach { item ->
                        val ratio = if (performance.totalViews > 0L) {
                            (item.totalViews.toFloat() / maxViews.toFloat()).coerceIn(0f, 1f)
                        } else {
                            (item.totalCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                        }
                        val catColor = item.category.colors().content
                        BreakdownBarRow(
                            label = item.category.label,
                            detail = "${item.totalCount} clip • ${ClipUtils.formatCompactNumber(item.totalViews)} views",
                            progress = ratio,
                            barColor = catColor
                        )
                    }
                }
            }
        }

        // Platform breakdown
        item(key = "perf_platform_card") {
            val maxViews = (performance.platformBreakdowns.maxOfOrNull { it.totalViews } ?: 0L).coerceAtLeast(1L)
            val maxCount = (performance.platformBreakdowns.maxOfOrNull { it.totalCount } ?: 0).coerceAtLeast(1)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.perf_by_platform),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    performance.platformBreakdowns.forEach { item ->
                        val ratio = if (performance.totalViews > 0L) {
                            (item.totalViews.toFloat() / maxViews.toFloat()).coerceIn(0f, 1f)
                        } else {
                            (item.totalCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                        }
                        BreakdownBarRow(
                            label = item.platform.label,
                            detail = "${item.postedCount}/${item.totalCount} posted • ${ClipUtils.formatCompactNumber(item.totalViews)} views",
                            progress = ratio,
                            barColor = AccentCyan
                        )
                    }
                }
            }
        }

        // Top Clips
        item(key = "perf_top_header") {
            Text(
                text = stringResource(R.string.perf_top_clips),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
            )
        }

        if (performance.topClips.isEmpty()) {
            item(key = "perf_top_empty") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.perf_empty_top),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = performance.topClips,
                key = { _, clip -> "top_${clip.id}" }
            ) { index, clip ->
                Surface(
                    onClick = { onEditClip(clip) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (index == 0) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MonoBadgeStyle,
                                color = if (index == 0) ViralGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.hook,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${clip.categoryEnum.label} • ${clip.platformEnum.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = ClipUtils.formatCompactNumber(clip.viewsCount ?: 0L),
                                style = MonoBadgeStyle,
                                color = AccentCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${ClipUtils.formatCompactNumber(clip.likesCount ?: 0L)} likes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownBarRow(
    label: String,
    detail: String,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}
