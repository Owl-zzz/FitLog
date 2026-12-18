package com.example.fitlog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.data.WorkoutSetEntity
import com.example.fitlog.ui.screens.AiCoachScreen
import com.example.fitlog.ui.screens.PlansScreen
import com.example.fitlog.ui.screens.RecordsScreen
import com.example.fitlog.ui.screens.TodayScreen
import kotlinx.coroutines.launch

private enum class FitLogTab(val label: String, val icon: ImageVector) {
    TODAY("训练", Icons.Default.FitnessCenter),
    PLANS("计划", Icons.Default.CalendarMonth),
    RECORDS("记录", Icons.Default.Insights)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitLogApp(
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: () -> Unit = {},
    viewModel: FitLogViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(FitLogTab.TODAY) }
    var showAiCoach by remember { mutableStateOf(false) }
    var aiInitialSubTab by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (showAiCoach) "AI 教练" else "FitLog",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (showAiCoach) {
                        IconButton(onClick = { showAiCoach = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    if (!showAiCoach) {
                        IconButton(onClick = onToggleDarkTheme) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkTheme) "切换亮色模式" else "切换黑色模式",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                aiInitialSubTab = 0
                                showAiCoach = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI 教练",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showSettingsDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "偏好设置",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!showAiCoach) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    FitLogTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showAiCoach) {
                AiCoachScreen(
                    aiState = aiState,
                    currentExerciseName = state.draft.exerciseName,
                    currentTargetMuscles = state.draft.targetMuscles,
                    todayTotalSets = state.todayTotalSets,
                    unit = state.weightUnit,
                    initialSubTab = aiInitialSubTab,
                    onSaveConfig = { cfg ->
                        viewModel.saveAiConfig(cfg)
                        scope.launch {
                            snackbarHostState.showSnackbar("已保存模型配置：${cfg.preset.displayName}")
                        }
                    },
                    onSendQuestion = viewModel::askAiCoach,
                    onClearChat = viewModel::clearAiChat,
                    onGeneratePlans = viewModel::generateAiPlans,
                    onImportPlans = { generated ->
                        viewModel.importGeneratedPlans(generated, activateFirst = false)
                        showAiCoach = false
                        currentTab = FitLogTab.PLANS
                        scope.launch {
                            snackbarHostState.showSnackbar("已导入 ${generated.size} 个训练计划")
                        }
                    },
                    onClearGeneratedPlans = viewModel::clearGeneratedPlans
                )
            } else {
                when (currentTab) {
                    FitLogTab.TODAY -> TodayScreen(
                        state = state,
                        onSelectExercise = viewModel::selectExercise,
                        onSelectPlanItem = viewModel::selectPlanItemForLogging,
                        onClearActivePlan = viewModel::clearActivePlan,
                        onOpenPlansTab = { currentTab = FitLogTab.PLANS },
                        onAddCustomExercise = viewModel::addCustomExercise,
                        onDeleteCustomExercise = viewModel::deleteCustomExercise,
                        onWeightChange = viewModel::updateWeightText,
                        onStepWeight = viewModel::stepWeight,
                        onRepsChange = viewModel::updateRepsText,
                        onStepReps = viewModel::stepReps,
                        onNoteChange = viewModel::updateNote,
                        onLogSet = {
                            val ok = viewModel.logCurrentSet()
                            if (!ok) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("请输入有效的重量和次数")
                                }
                            }
                        },
                        onDuplicateSet = viewModel::quickDuplicateSet,
                        onEditSet = viewModel::startEditingSet,
                        onDeleteSet = viewModel::deleteSet,
                        onTimerPreset = viewModel::setRestTimerPreset,
                        onTimerToggle = viewModel::toggleRestTimer,
                        onTimerReset = viewModel::resetRestTimer
                    )

                    FitLogTab.PLANS -> PlansScreen(
                        plans = state.plans,
                        exercises = state.exercises,
                        todayRecommendedPlan = state.todayRecommendedPlan,
                        activePlanId = state.activePlanProgress?.plan?.id,
                        todayWeekday = state.todayWeekday,
                        unit = state.weightUnit,
                        onStartPlan = { plan ->
                            viewModel.activatePlan(plan)
                            currentTab = FitLogTab.TODAY
                            scope.launch {
                                snackbarHostState.showSnackbar("已开始：${plan.plan.name}")
                            }
                        },
                        onSavePlan = { id, name, desc, weekdays, items ->
                            viewModel.savePlan(id, name, desc, weekdays, items)
                            scope.launch {
                                snackbarHostState.showSnackbar("已保存计划：$name")
                            }
                        },
                        onDeletePlan = viewModel::deletePlan,
                        onOpenAiPlanGenerator = {
                            aiInitialSubTab = 1
                            showAiCoach = true
                        }
                    )

                    FitLogTab.RECORDS -> RecordsScreen(
                        days = state.historyDays,
                        stats = state.exerciseStats,
                        unit = state.weightUnit,
                        onEditSet = viewModel::startEditingSet,
                        onDeleteSet = viewModel::deleteSet
                    )
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            isDarkTheme = isDarkTheme,
            weightUnit = state.weightUnit,
            aiSummary = if (aiState.config.isConfigured) {
                "${aiState.config.preset.displayName} · ${aiState.config.model}"
            } else {
                "未配置 API Key"
            },
            onSelectTheme = { dark ->
                if (dark != isDarkTheme) onToggleDarkTheme()
            },
            onSelectUnit = { unit ->
                if (unit != state.weightUnit) viewModel.toggleWeightUnit()
            },
            onOpenAiCoach = {
                showSettingsDialog = false
                aiInitialSubTab = 0
                showAiCoach = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    state.editingSet?.let { setToEdit ->
        EditSetDialog(
            set = setToEdit,
            unit = state.weightUnit,
            onSave = { w, r, note -> viewModel.saveEditedSet(setToEdit, w, r, note) },
            onDismiss = viewModel::dismissEditingSet
        )
    }
}

@Composable
private fun SettingsDialog(
    isDarkTheme: Boolean,
    weightUnit: WeightUnit,
    aiSummary: String,
    onSelectTheme: (Boolean) -> Unit,
    onSelectUnit: (WeightUnit) -> Unit,
    onOpenAiCoach: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("偏好设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("界面风格", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isDarkTheme,
                            onClick = { onSelectTheme(false) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("亮色") }
                        )
                        SegmentedButton(
                            selected = isDarkTheme,
                            onClick = { onSelectTheme(true) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("黑色") }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("重量单位", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = weightUnit == WeightUnit.KG,
                            onClick = { onSelectUnit(WeightUnit.KG) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("公斤 (kg)") }
                        )
                        SegmentedButton(
                            selected = weightUnit == WeightUnit.LB,
                            onClick = { onSelectUnit(WeightUnit.LB) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("磅 (lb)") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI 健身教练", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = aiSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onOpenAiCoach) {
                        Text("前往")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        }
    )
}

@Composable
private fun EditSetDialog(
    set: WorkoutSetEntity,
    unit: WeightUnit,
    onSave: (Double, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialWeight = FitnessCalculator.formatWeight(
        FitnessCalculator.kgToDisplay(set.weightKg, unit)
    )
    var weightText by remember(set.id) { mutableStateOf(initialWeight) }
    var repsText by remember(set.id) { mutableStateOf(set.reps.toString()) }
    var noteText by remember(set.id) { mutableStateOf(set.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑 · ${set.exerciseName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) weightText = it
                    },
                    label = { Text("重量 (${unit.label})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = {
                        if (it.isEmpty() || it.matches(Regex("^\\d+$"))) repsText = it
                    },
                    label = { Text("次数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("备注") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.toDoubleOrNull()
                    val r = repsText.toIntOrNull()
                    if (w != null && r != null && w >= 0.0 && r > 0) {
                        onSave(w, r, noteText)
                    }
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
