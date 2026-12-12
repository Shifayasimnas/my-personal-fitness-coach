package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.ui.DayPlanUi
import com.example.ui.FitnessUiState
import com.example.util.DateUtils
import com.example.util.DayOfWeekKey
import kotlinx.coroutines.launch

@Composable
fun WeeklyPlannerScreen(
    uiState: FitnessUiState,
    onAddExerciseForDay: (DayOfWeekKey) -> Unit,
    onEditExercise: (ExerciseEntity) -> Unit,
    onDeleteExercise: (ExerciseEntity) -> Unit,
    onToggleRestDay: (DayOfWeekKey, Boolean) -> Unit,
    onOpenExerciseDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var selectedJumpDay by remember(uiState.todayDay) { mutableStateOf(uiState.todayDay) }
    var exercisePendingDelete by remember { mutableStateOf<ExerciseEntity?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Weekly Workout Planner",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Customize Monday through Sunday anytime. Past completion history stays preserved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.weeklyDays.forEachIndexed { index, dayPlan ->
                        FilterChip(
                            selected = selectedJumpDay == dayPlan.day,
                            onClick = {
                                selectedJumpDay = dayPlan.day
                                coroutineScope.launch {
                                    listState.animateScrollToItem(index)
                                }
                            },
                            label = {
                                Text(
                                    text = if (dayPlan.isToday) "${dayPlan.day.shortName} • Today" else dayPlan.day.shortName,
                                )
                            },
                            modifier = Modifier.testTag("planner_jump_${dayPlan.day.shortName.lowercase()}"),
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(
                    items = uiState.weeklyDays,
                    key = { it.day.isoDay },
                ) { dayPlan ->
                    DaySectionCard(
                        dayPlan = dayPlan,
                        onAddExercise = { onAddExerciseForDay(dayPlan.day) },
                        onEditExercise = onEditExercise,
                        onRequestDelete = { exercisePendingDelete = it },
                        onToggleRestDay = { rest -> onToggleRestDay(dayPlan.day, rest) },
                        onOpenExerciseDetail = onOpenExerciseDetail,
                    )
                }
            }
        }
    }

    exercisePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { exercisePendingDelete = null },
            title = { Text("Delete exercise?") },
            text = {
                Text("Remove \"${target.name}\" from ${DayOfWeekKey.fromIsoDay(target.dayOfWeek).fullName}? Your past completion history will be kept.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteExercise(target)
                        exercisePendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier.testTag("confirm_delete_exercise_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { exercisePendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun DaySectionCard(
    dayPlan: DayPlanUi,
    onAddExercise: () -> Unit,
    onEditExercise: (ExerciseEntity) -> Unit,
    onRequestDelete: (ExerciseEntity) -> Unit,
    onToggleRestDay: (Boolean) -> Unit,
    onOpenExerciseDetail: (Long) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("planner_day_section_${dayPlan.day.shortName.lowercase()}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (dayPlan.isToday) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dayPlan.isToday) 2.dp else 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = dayPlan.day.fullName,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (dayPlan.isToday) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = when {
                            dayPlan.isRestDay -> "Marked as Rest Day"
                            dayPlan.exercises.isEmpty() -> "No exercises yet"
                            dayPlan.exercises.size == 1 -> "1 exercise scheduled"
                            else -> "${dayPlan.exercises.size} exercises scheduled"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Rest",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Switch(
                        checked = dayPlan.isRestDay,
                        onCheckedChange = onToggleRestDay,
                        modifier = Modifier.testTag("planner_rest_switch_${dayPlan.day.shortName.lowercase()}"),
                    )
                }
            }

            if (dayPlan.isRestDay) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Hotel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Rest & recovery day. Toggle Rest off or add an exercise to schedule training.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            } else if (dayPlan.exercises.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dayPlan.exercises.forEachIndexed { index, exercise ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        PlannerExerciseRow(
                            exercise = exercise,
                            onClick = { onOpenExerciseDetail(exercise.id) },
                            onEdit = { onEditExercise(exercise) },
                            onDelete = { onRequestDelete(exercise) },
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onAddExercise,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("planner_add_btn_${dayPlan.day.shortName.lowercase()}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Exercise to ${dayPlan.day.shortName}")
            }
        }
    }
}

@Composable
private fun PlannerExerciseRow(
    exercise: ExerciseEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val details = buildList {
                if (exercise.reps > 0) {
                    add("${exercise.sets}×${exercise.reps}")
                } else {
                    add("${exercise.sets} sets")
                }
                exercise.durationSeconds?.takeIf { it > 0 }?.let {
                    add(DateUtils.formatDuration(it))
                }
                add("Rest ${DateUtils.formatDuration(exercise.restSeconds)}")
            }.joinToString(" • ")
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        IconButton(
            onClick = onEdit,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("edit_exercise_${exercise.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit ${exercise.name}",
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("delete_exercise_${exercise.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete ${exercise.name}",
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}
