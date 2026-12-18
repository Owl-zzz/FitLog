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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.ExerciseEntity
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.PlanItemEntity
import com.example.fitlog.data.PlanWithItems
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.data.WorkoutPlanEntity
import com.example.fitlog.ui.components.MuscleDiagramCard

@Composable
fun PlansScreen(
    plans: List<PlanWithItems>,
    exercises: List<ExerciseEntity>,
    todayRecommendedPlan: PlanWithItems?,
    activePlanId: Long?,
    todayWeekday: Int,
    unit: WeightUnit,
    onStartPlan: (PlanWithItems) -> Unit,
    onSavePlan: (Long, String, String, Set<Int>, List<PlanItemEntity>) -> Unit,
    onDeletePlan: (WorkoutPlanEntity) -> Unit,
    onOpenAiPlanGenerator: () -> Unit
) {
    var editingPlan by remember { mutableStateOf<PlanWithItems?>(null) }
    var creatingNewPlan by remember { mutableStateOf(false) }
    var previewingItem by remember { mutableStateOf<PlanItemEntity?>(null) }

    val todayLabel = FitnessCalculator.WEEKDAY_LABELS.toMap()[todayWeekday].orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact today recommendation strip
        if (todayRecommendedPlan != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "今日排班 · $todayLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                            Text(
                                text = todayRecommendedPlan.plan.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Button(
                            onClick = { onStartPlan(todayRecommendedPlan) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("开始")
                        }
                    }
                }
            }
        }

        // Action row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "训练计划 (${plans.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onOpenAiPlanGenerator,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI 生成", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { creatingNewPlan = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("新建", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (plans.isEmpty()) {
            item {
                Text(
                    text = "暂无计划，点击右上角「新建」或「AI 生成」创建",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(plans, key = { it.plan.id }) { planWithItems ->
                CollapsiblePlanCard(
                    planWithItems = planWithItems,
                    isActive = planWithItems.plan.id == activePlanId,
                    unit = unit,
                    onStart = { onStartPlan(planWithItems) },
                    onEdit = { editingPlan = planWithItems },
                    onDelete = { onDeletePlan(planWithItems.plan) },
                    onPreviewItem = { previewingItem = it }
                )
            }
        }
    }

    previewingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { previewingItem = null },
            title = { Text("${item.exerciseName} · 发力部位") },
            text = {
                MuscleDiagramCard(
                    exerciseName = item.exerciseName,
                    muscleGroup = item.muscleGroup,
                    targetMuscles = item.targetMuscles,
                    compact = false
                )
            },
            confirmButton = {
                TextButton(onClick = { previewingItem = null }) { Text("关闭") }
            }
        )
    }

    if (creatingNewPlan || editingPlan != null) {
        PlanEditorDialog(
            initialPlan = editingPlan,
            exercises = exercises,
            unit = unit,
            onSave = { id, name, desc, weekdays, items ->
                onSavePlan(id, name, desc, weekdays, items)
                creatingNewPlan = false
                editingPlan = null
            },
            onDismiss = {
                creatingNewPlan = false
                editingPlan = null
            }
        )
    }
}

@Composable
private fun CollapsiblePlanCard(
    planWithItems: PlanWithItems,
    isActive: Boolean,
    unit: WeightUnit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPreviewItem: (PlanItemEntity) -> Unit
) {
    var expanded by remember(planWithItems.plan.id) { mutableStateOf(false) }
    val plan = planWithItems.plan
    val totalSets = planWithItems.items.sumOf { it.targetSets }
    val scheduleLabel = FitnessCalculator.formatWeekdaysLabel(plan.weekdaysCsv)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (isActive) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "进行中",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$scheduleLabel · ${planWithItems.items.size} 动作 · $totalSets 组",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = onStart,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("开始", style = MaterialTheme.typography.labelMedium)
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "收起" else "展开",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))

                    planWithItems.items.forEachIndexed { idx, item ->
                        val wDisplay = FitnessCalculator.kgToDisplay(item.targetWeightKg, unit)
                        val targetDesc = if (item.targetWeightKg > 0.0) {
                            "${item.targetSets}×${item.targetReps} · ${FitnessCalculator.formatWeight(wDisplay)}${unit.label}"
                        } else {
                            "${item.targetSets}×${item.targetReps} · 自重"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPreviewItem(item) }
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${item.exerciseName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                if (item.targetMuscles.isNotBlank()) {
                                    Text(
                                        text = "${item.targetMuscles} · 点看图例",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = targetDesc,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onEdit) { Text("编辑") }
                        TextButton(onClick = onDelete) {
                            Text("删除", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

private data class DraftPlanItem(
    val exerciseName: String,
    val muscleGroup: String,
    val targetMuscles: String,
    val targetSets: String,
    val targetReps: String,
    val targetWeightDisplay: String
)

@Composable
private fun PlanEditorDialog(
    initialPlan: PlanWithItems?,
    exercises: List<ExerciseEntity>,
    unit: WeightUnit,
    onSave: (Long, String, String, Set<Int>, List<PlanItemEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialPlan) { mutableStateOf(initialPlan?.plan?.name.orEmpty()) }
    var description by remember(initialPlan) { mutableStateOf(initialPlan?.plan?.description.orEmpty()) }
    var selectedWeekdays by remember(initialPlan) {
        mutableStateOf(FitnessCalculator.parseWeekdays(initialPlan?.plan?.weekdaysCsv.orEmpty()))
    }
    val draftItems = remember(initialPlan) {
        mutableStateListOf<DraftPlanItem>().apply {
            initialPlan?.items?.forEach { item ->
                add(
                    DraftPlanItem(
                        exerciseName = item.exerciseName,
                        muscleGroup = item.muscleGroup,
                        targetMuscles = item.targetMuscles,
                        targetSets = item.targetSets.toString(),
                        targetReps = item.targetReps.toString(),
                        targetWeightDisplay = FitnessCalculator.formatWeight(
                            FitnessCalculator.kgToDisplay(item.targetWeightKg, unit)
                        )
                    )
                )
            }
        }
    }
    var pickingExercise by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialPlan == null) "新建计划" else "编辑计划") },
        text = {
            if (pickingExercise) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(exercises, key = { it.id }) { ex ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftItems.add(
                                        DraftPlanItem(
                                            exerciseName = ex.name,
                                            muscleGroup = ex.muscleGroup,
                                            targetMuscles = ex.targetMuscles,
                                            targetSets = "4",
                                            targetReps = "10",
                                            targetWeightDisplay = "20"
                                        )
                                    )
                                    pickingExercise = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = ex.targetMuscles.ifBlank { ex.muscleGroup },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("计划名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(FitnessCalculator.WEEKDAY_LABELS) { (dayNum, label) ->
                                val selected = dayNum in selectedWeekdays
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedWeekdays = if (selected) {
                                            selectedWeekdays - dayNum
                                        } else {
                                            selectedWeekdays + dayNum
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("动作 (${draftItems.size})", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { pickingExercise = true }) { Text("+ 添加动作") }
                        }
                    }
                    items(draftItems.size) { index ->
                        val item = draftItems[index]
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}. ${item.exerciseName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { draftItems.removeAt(index) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "移除",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = item.targetSets,
                                        onValueChange = { v ->
                                            if (v.isEmpty() || v.matches(Regex("^\\d+$"))) {
                                                draftItems[index] = item.copy(targetSets = v)
                                            }
                                        },
                                        label = { Text("组") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = item.targetReps,
                                        onValueChange = { v ->
                                            if (v.isEmpty() || v.matches(Regex("^\\d+$"))) {
                                                draftItems[index] = item.copy(targetReps = v)
                                            }
                                        },
                                        label = { Text("次") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = item.targetWeightDisplay,
                                        onValueChange = { v ->
                                            if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) {
                                                draftItems[index] = item.copy(targetWeightDisplay = v)
                                            }
                                        },
                                        label = { Text(unit.label) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!pickingExercise) {
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val entities = draftItems.mapIndexed { idx, d ->
                            val sets = (d.targetSets.toIntOrNull() ?: 4).coerceAtLeast(1)
                            val reps = (d.targetReps.toIntOrNull() ?: 10).coerceAtLeast(1)
                            val wDisp = (d.targetWeightDisplay.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            PlanItemEntity(
                                planId = initialPlan?.plan?.id ?: 0L,
                                exerciseName = d.exerciseName,
                                muscleGroup = d.muscleGroup,
                                targetMuscles = d.targetMuscles,
                                targetSets = sets,
                                targetReps = reps,
                                targetWeightKg = FitnessCalculator.displayToKg(wDisp, unit),
                                sortOrder = idx
                            )
                        }
                        onSave(initialPlan?.plan?.id ?: 0L, name, description, selectedWeekdays, entities)
                    }
                ) {
                    Text("保存")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (pickingExercise) pickingExercise = false else onDismiss() }) {
                Text(if (pickingExercise) "返回" else "取消")
            }
        }
    )
}
