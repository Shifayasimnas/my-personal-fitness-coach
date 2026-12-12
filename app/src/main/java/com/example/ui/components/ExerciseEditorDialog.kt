package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.util.DayOfWeekKey

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditorDialog(
    initialDay: DayOfWeekKey,
    existingExercise: ExerciseEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        dayOfWeek: Int,
        name: String,
        instructions: String,
        sets: Int,
        reps: Int,
        durationSeconds: Int?,
        restSeconds: Int,
    ) -> Unit,
) {
    var selectedDay by remember(existingExercise, initialDay) {
        mutableStateOf(
            existingExercise?.let { DayOfWeekKey.fromIsoDay(it.dayOfWeek) } ?: initialDay,
        )
    }
    var name by remember(existingExercise) { mutableStateOf(existingExercise?.name.orEmpty()) }
    var instructions by remember(existingExercise) {
        mutableStateOf(existingExercise?.instructions.orEmpty())
    }
    var setsText by remember(existingExercise) {
        mutableStateOf((existingExercise?.sets ?: 3).toString())
    }
    var repsText by remember(existingExercise) {
        mutableStateOf((existingExercise?.reps ?: 10).toString())
    }
    var hasDuration by remember(existingExercise) {
        mutableStateOf((existingExercise?.durationSeconds ?: 0) > 0)
    }
    var durationText by remember(existingExercise) {
        mutableStateOf((existingExercise?.durationSeconds ?: 45).toString())
    }
    var restText by remember(existingExercise) {
        mutableStateOf((existingExercise?.restSeconds ?: 60).toString())
    }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingExercise == null) "Add Exercise" else "Edit Exercise",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Day of Week",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DayOfWeekKey.entries.forEach { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(day.shortName) },
                            modifier = Modifier.testTag("editor_day_${day.shortName.lowercase()}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = { Text("Exercise name *") },
                    placeholder = { Text("e.g., Goblet Squat") },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exercise_name_input"),
                )

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Step-by-step instructions") },
                    placeholder = {
                        Text("1. Stand with feet shoulder-width apart\n2. Lower with control\n3. Drive through heels")
                    },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exercise_instructions_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { input -> setsText = input.filter { it.isDigit() } },
                        label = { Text("Sets") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exercise_sets_input"),
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { input -> repsText = input.filter { it.isDigit() } },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exercise_reps_input"),
                    )
                }

                OutlinedTextField(
                    value = restText,
                    onValueChange = { input -> restText = input.filter { it.isDigit() } },
                    label = { Text("Rest between sets (seconds)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exercise_rest_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include timed duration",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Optional hold or cardio duration per set",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = hasDuration,
                        onCheckedChange = { hasDuration = it },
                        modifier = Modifier.testTag("exercise_duration_toggle"),
                    )
                }

                if (hasDuration) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { input -> durationText = input.filter { it.isDigit() } },
                        label = { Text("Duration (seconds)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_duration_input"),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = "Please enter an exercise name"
                        return@TextButton
                    }
                    val sets = (setsText.toIntOrNull() ?: 3).coerceAtLeast(1)
                    val reps = (repsText.toIntOrNull() ?: 0).coerceAtLeast(0)
                    val duration = if (hasDuration) {
                        (durationText.toIntOrNull() ?: 30).coerceAtLeast(1)
                    } else {
                        null
                    }
                    val rest = (restText.toIntOrNull() ?: 60).coerceAtLeast(0)
                    onSave(
                        existingExercise?.id ?: 0L,
                        selectedDay.isoDay,
                        trimmedName,
                        instructions.trim().ifEmpty { "Perform $sets sets with controlled form." },
                        sets,
                        reps,
                        duration,
                        rest,
                    )
                },
                modifier = Modifier.testTag("save_exercise_button"),
            ) {
                Text(if (existingExercise == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_exercise_button"),
            ) {
                Text("Cancel")
            }
        },
    )
}
