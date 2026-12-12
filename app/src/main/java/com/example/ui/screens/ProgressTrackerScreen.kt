package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DailySummaryEntity
import com.example.ui.FitnessUiState
import com.example.ui.WeeklyDayProgress
import com.example.util.DateUtils
import com.example.util.DayOfWeekKey

@Composable
fun ProgressTrackerScreen(
    uiState: FitnessUiState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Progress Tracker",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Your daily and weekly workout completion saved by date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatSummaryCard(
                        title = "Completed Today",
                        primaryValue = uiState.todayCompletedCount.toString(),
                        subtitle = if (uiState.isTodayRestDay) {
                            "Rest day"
                        } else {
                            "${uiState.todayPendingCount} pending"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("progress_today_card"),
                    )
                    StatSummaryCard(
                        title = "Weekly Completion",
                        primaryValue = "${uiState.weeklyCompletionPercent}%",
                        subtitle = "${uiState.weeklyCompletedTotal} of ${uiState.weeklyPlannedTotal} exercises",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("progress_weekly_card"),
                    )
                }
            }

            item {
                WeeklyBarChartCard(bars = uiState.weeklyProgressBars)
            }

            item {
                Text(
                    text = "Completion History by Date",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (uiState.historyEntries.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Text(
                            text = "No daily workout logs recorded yet. Check off exercises on Today's Workout to build your history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(
                    items = uiState.historyEntries,
                    key = { it.dateKey },
                ) { entry ->
                    HistoryEntryRow(entry = entry)
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    title: String,
    primaryValue: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    bars: List<WeeklyDayProgress>,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val todayColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val restTrackColor = MaterialTheme.colorScheme.secondaryContainer

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_progress_chart_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "This Week (Mon – Sun)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Daily %",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.forEach { bar ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val topLabel = when {
                            bar.isRestDay -> "Rest"
                            bar.plannedCount == 0 -> "—"
                            else -> "${bar.percent}%"
                        }
                        Text(
                            text = topLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bar.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Canvas(
                            modifier = Modifier
                                .widthIn(min = 20.dp, max = 28.dp)
                                .fillMaxWidth(0.55f)
                                .height(110.dp),
                        ) {
                            val corner = CornerRadius(12f, 12f)
                            val bg = if (bar.isRestDay) restTrackColor else trackColor
                            drawRoundRect(
                                color = bg,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = corner,
                            )

                            if (!bar.isRestDay && bar.fraction > 0f) {
                                val fillHeight = (size.height * bar.fraction).coerceAtLeast(12f)
                                drawRoundRect(
                                    color = if (bar.isToday) todayColor else primaryColor,
                                    topLeft = Offset(0f, size.height - fillHeight),
                                    size = Size(size.width, fillHeight),
                                    cornerRadius = corner,
                                )
                            }
                        }

                        Text(
                            text = bar.day.shortName,
                            style = if (bar.isToday) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                            color = if (bar.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryRow(entry: DailySummaryEntity) {
    val dayName = DayOfWeekKey.fromIsoDay(entry.dayOfWeek).fullName
    val formattedDate = DateUtils.formatShortDate(entry.dateKey)
    val ratio = if (entry.plannedCount > 0) {
        (entry.completedCount.toFloat() / entry.plannedCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_entry_${entry.dateKey}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "$dayName • $formattedDate",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = when {
                            entry.isRestDay -> "Rest Day"
                            entry.plannedCount == 0 -> "No exercises planned"
                            else -> "${entry.completedCount} completed • ${(entry.plannedCount - entry.completedCount).coerceAtLeast(0)} pending"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (entry.isRestDay) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = when {
                            entry.isRestDay -> "Rest"
                            entry.plannedCount == 0 -> "0%"
                            else -> "${(ratio * 100).toInt()}%"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (entry.isRestDay) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (!entry.isRestDay && entry.plannedCount > 0) {
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}
