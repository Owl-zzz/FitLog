package com.example.fitlog.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.ExerciseEntity
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.PlanItemEntity
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.data.WorkoutSetEntity
import com.example.fitlog.ui.ActivePlanProgress
import com.example.fitlog.ui.ExerciseDayGroup
import com.example.fitlog.ui.FitLogUiState
import com.example.fitlog.ui.RestTimerState
import com.example.fitlog.ui.components.MuscleDiagramCard

@Composable
fun TodayScreen(
    state: FitLogUiState,
    onSelectExercise: (String, String, String) -> Unit,
    onSelectPlanItem: (PlanItemEntity) -> Unit,
    onClearActivePlan: () -> Unit,
    onOpenPlansTab: () -> Unit,
    onAddCustomExercise: (String, String, String) -> Unit,
    onDeleteCustomExercise: (ExerciseEntity) -> Unit,
    onWeightChange: (String) -> Unit,
    onStepWeight: (Double) -> Unit,
    onRepsChange: (String) -> Unit,
    onStepReps: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onLogSet: () -> Unit,
    onDuplicateSet: (WorkoutSetEntity) -> Unit,
    onEditSet: (WorkoutSetEntity) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit,
    onTimerPreset: (Int) -> Unit,
    onTimerToggle: () -> Unit,
    onTimerReset: () -> Unit
) {
    var showExercisePicker by remember { mutableStateOf(false) }
    var showMuscleDialog by remember { mutableStateOf(false) }
    var showTimerControls by remember { mutableStateOf(false) }
    var showPlanChecklist by remember { mutableStateOf(false) }
    var showNoteField by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Minimal 1-line daily summary + compact timer pill
        item {
            CompactHeaderBar(
                totalSets = state.todayTotalSets,
                totalVolumeDisplay = FitnessCalculator.kgToDisplay(state.todayTotalVolumeKg, state.weightUnit),
                unit = state.weightUnit,
                timer = state.restTimer,
                timerExpanded = showTimerControls,
                onToggleTimerExpand = { showTimerControls = !showTimerControls },
                onTimerPreset = onTimerPreset,
                onTimerToggle = onTimerToggle,
                onTimerReset = onTimerReset
            )
        }

        // 2. Collapsible active plan strip (collapsed by default to stay super clean)
        state.activePlanProgress?.let { planProgress ->
            item {
                CollapsiblePlanStrip(
                    progress = planProgress,
                    expanded = showPlanChecklist,
                    selectedExerciseName = state.draft.exerciseName,
                    unit = state.weightUnit,
                    onToggleExpand = { showPlanChecklist = !showPlanChecklist },
                    onSelectItem = {
                        onSelectPlanItem(it)
                        showPlanChecklist = false
                    },
                    onSwitchPlan = onOpenPlansTab,
                    onDismissPlan = onClearActivePlan
                )
            }
        }

        // 3. Clean, focused Quick-Log Card (side-by-side weight & reps)
        item {
            MinimalQuickLogCard(
                state = state,
                showNoteField = showNoteField || state.draft.note.isNotBlank(),
                onToggleNoteField = { showNoteField = !showNoteField },
                onOpenExercisePicker = { showExercisePicker = true },
                onOpenMuscleDiagram = { showMuscleDialog = true },
                onWeightChange = onWeightChange,
                onStepWeight = onStepWeight,
                onRepsChange = onRepsChange,
                onStepReps = onStepReps,
                onNoteChange = onNoteChange,
                onLogSet = onLogSet
            )
        }

        // 4. Today's logged sets immediately visible below
        if (state.todayGroups.isEmpty()) {
            item {
                Text(
                    text = "今天还没有记录，选好动作点击「记录这一组」开始",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                )
            }
        } else {
            item {
                Text(
                    text = "今日记录 · ${state.todayTotalSets} 组",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }

            items(state.todayGroups, key = { it.exerciseName }) { group ->
                CleanExerciseGroupCard(
                    group = group,
                    unit = state.weightUnit,
                    onDuplicateSet = onDuplicateSet,
                    onEditSet = onEditSet,
                    onDeleteSet = onDeleteSet
                )
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            exercises = state.exercises,
            selectedName = state.draft.exerciseName,
            onSelect = { ex ->
                onSelectExercise(ex.name, ex.muscleGroup, ex.targetMuscles)
                showExercisePicker = false
            },
            onAddCustom = { name, muscle, targets ->
                onAddCustomExercise(name, muscle, targets)
                showExercisePicker = false
            },
            onDeleteCustom = onDeleteCustomExercise,
            onDismiss = { showExercisePicker = false }
        )
    }

    if (showMuscleDialog) {
        AlertDialog(
            onDismissRequest = { showMuscleDialog = false },
            title = { Text("${state.draft.exerciseName} · 发力部位") },
            text = {
                MuscleDiagramCard(
                    exerciseName = state.draft.exerciseName,
                    muscleGroup = state.draft.muscleGroup,
                    targetMuscles = state.draft.targetMuscles,
                    compact = false
                )
            },
            confirmButton = {
                TextButton(onClick = { showMuscleDialog = false }) {
                    Text("关闭")
                }
            }
        )
    }
}

@Composable
private fun CompactHeaderBar(
    totalSets: Int,
    totalVolumeDisplay: Double,
    unit: WeightUnit,
    timer: RestTimerState,
    timerExpanded: Boolean,
    onToggleTimerExpand: () -> Unit,
    onTimerPreset: (Int) -> Unit,
    onTimerToggle: () -> Unit,
    onTimerReset: () -> Unit
) {
    val minutes = timer.remainingSeconds / 60
    val seconds = timer.remainingSeconds % 60
    val formatted = String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$totalSets 组",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "容量 ${FitnessCalculator.formatWeight(totalVolumeDisplay)} ${unit.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Compact timer pill
            Surface(
                color = if (timer.isRunning) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.clickable { onToggleTimerExpand() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "休息计时",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (timer.remainingSeconds == 0) "结束" else formatted,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (timer.isRunning) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }

        AnimatedVisibility(visible = timerExpanded) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 90, 120).forEach { preset ->
                            FilterChip(
                                selected = timer.durationSeconds == preset,
                                onClick = { onTimerPreset(preset) },
                                label = { Text("${preset}s", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onTimerToggle) {
                            Icon(
                                imageVector = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (timer.isRunning) "暂停" else "开始",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onTimerReset) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "重置")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsiblePlanStrip(
    progress: ActivePlanProgress,
    expanded: Boolean,
    selectedExerciseName: String,
    unit: WeightUnit,
    onToggleExpand: () -> Unit,
    onSelectItem: (PlanItemEntity) -> Unit,
    onSwitchPlan: () -> Unit,
    onDismissPlan: () -> Unit
) {
    val ratio = if (progress.totalTargetSets > 0) {
        progress.completedTargetSets.toFloat() / progress.totalTargetSets.toFloat()
    } else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = progress.plan.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { ratio.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${progress.completedTargetSets}/${progress.totalTargetSets}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "收起计划" else "展开计划",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    progress.items.forEach { itemProg ->
                        val item = itemProg.item
                        val isSel = item.exerciseName == selectedExerciseName
                        val wDisp = FitnessCalculator.kgToDisplay(item.targetWeightKg, unit)
                        val hint = if (item.targetWeightKg > 0.0) {
                            "${item.targetSets}×${item.targetReps} · ${FitnessCalculator.formatWeight(wDisp)}${unit.label}"
                        } else {
                            "${item.targetSets}×${item.targetReps} · 自重"
                        }
                        Surface(
                            color = if (isSel) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectItem(item) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (itemProg.isDone) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Column {
                                        Text(
                                            text = item.exerciseName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${itemProg.completedSets}/${item.targetSets}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (itemProg.isDone) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onSwitchPlan) { Text("更换计划") }
                        TextButton(onClick = onDismissPlan) { Text("隐藏") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalQuickLogCard(
    state: FitLogUiState,
    showNoteField: Boolean,
    onToggleNoteField: () -> Unit,
    onOpenExercisePicker: () -> Unit,
    onOpenMuscleDiagram: () -> Unit,
    onWeightChange: (String) -> Unit,
    onStepWeight: (Double) -> Unit,
    onRepsChange: (String) -> Unit,
    onStepReps: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onLogSet: () -> Unit
) {
    val draft = state.draft
    val unit = state.weightUnit

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Exercise title row + compact diagram button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenExercisePicker() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = draft.exerciseName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "切换 ▾",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = draft.targetMuscles.ifBlank { draft.muscleGroup },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { onOpenMuscleDiagram() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessibilityNew,
                            contentDescription = "查看发力图例",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "图例",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Side-by-side Weight & Reps inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactNumberInput(
                    label = "重量 (${unit.label})",
                    value = draft.weightText,
                    stepText = FitnessCalculator.formatWeight(unit.step),
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = onWeightChange,
                    onMinus = { onStepWeight(-unit.step) },
                    onPlus = { onStepWeight(unit.step) },
                    modifier = Modifier.weight(1f)
                )
                CompactNumberInput(
                    label = "次数",
                    value = draft.repsText,
                    stepText = "1",
                    keyboardType = KeyboardType.Number,
                    onValueChange = onRepsChange,
                    onMinus = { onStepReps(-1) },
                    onPlus = { onStepReps(1) },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = showNoteField) {
                OutlinedTextField(
                    value = draft.note,
                    onValueChange = onNoteChange,
                    placeholder = { Text("备注（如 热身组 / RPE 8）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Action row: primary Log button + subtle Note toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLogSet,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "记录这一组", style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onToggleNoteField) {
                    Text(if (showNoteField) "收起" else "+备注")
                }
            }
        }
    }
}

@Composable
private fun CompactNumberInput(
    label: String,
    value: String,
    stepText: String,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onMinus() }
            ) {
                Text(
                    text = "-$stepText",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onPlus() }
            ) {
                Text(
                    text = "+$stepText",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CleanExerciseGroupCard(
    group: ExerciseDayGroup,
    unit: WeightUnit,
    onDuplicateSet: (WorkoutSetEntity) -> Unit,
    onEditSet: (WorkoutSetEntity) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${group.exerciseName} · ${group.sets.size} 组",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = { onDuplicateSet(group.sets.last()) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("+ 同组")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            group.sets.forEachIndexed { index, set ->
                val weightDisplay = FitnessCalculator.kgToDisplay(set.weightKg, unit)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(26.dp)
                        )
                        Column {
                            Text(
                                text = "${FitnessCalculator.formatWeight(weightDisplay)} ${unit.label} × ${set.reps}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (set.note.isNotBlank()) {
                                Text(
                                    text = set.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { onEditSet(set) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "编辑",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSet(set) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExercisePickerDialog(
    exercises: List<ExerciseEntity>,
    selectedName: String,
    onSelect: (ExerciseEntity) -> Unit,
    onAddCustom: (String, String, String) -> Unit,
    onDeleteCustom: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val muscleGroups = listOf("全部", "胸部", "背部", "腿部", "肩部", "手臂", "核心", "其他")
    var selectedMuscle by remember { mutableStateOf("全部") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customMuscle by remember { mutableStateOf("胸部") }
    var customTargetMuscles by remember { mutableStateOf("") }

    val filtered = exercises.filter { ex ->
        val matchesMuscle = selectedMuscle == "全部" || ex.muscleGroup == selectedMuscle
        val q = searchQuery.trim()
        val matchesQuery = q.isBlank() ||
            ex.name.contains(q, ignoreCase = true) ||
            ex.targetMuscles.contains(q, ignoreCase = true)
        matchesMuscle && matchesQuery
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (showAddForm) "新增动作" else "选择动作") },
        text = {
            if (showAddForm) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("动作名称（如 哈克深蹲）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(muscleGroups.drop(1)) { group ->
                            FilterChip(
                                selected = customMuscle == group,
                                onClick = { customMuscle = group },
                                label = { Text(group) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customTargetMuscles,
                        onValueChange = { customTargetMuscles = it },
                        label = { Text("锻炼部位（如 股四头肌、臀大肌）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("搜索动作或部位…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(muscleGroups) { group ->
                            FilterChip(
                                selected = selectedMuscle == group,
                                onClick = { selectedMuscle = group },
                                label = { Text(group) }
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(filtered, key = { it.id }) { ex ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(ex) }
                                    .padding(vertical = 9.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (ex.name == selectedName) FontWeight.Bold else FontWeight.Medium,
                                        color = if (ex.name == selectedName) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = ex.targetMuscles.ifBlank { ex.muscleGroup },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (ex.isCustom) {
                                    IconButton(onClick = { onDeleteCustom(ex) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "删除",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (showAddForm) {
                Button(
                    onClick = {
                        if (customName.isNotBlank()) {
                            onAddCustom(customName, customMuscle, customTargetMuscles)
                        }
                    }
                ) {
                    Text("添加")
                }
            } else {
                TextButton(onClick = { showAddForm = true }) {
                    Text("+ 自定义动作")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (showAddForm) showAddForm = false else onDismiss() }) {
                Text(if (showAddForm) "返回" else "关闭")
            }
        }
    )
}
