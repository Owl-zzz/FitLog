package com.example.fitlog.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.fitlog.ai.AiChatMessage
import com.example.fitlog.ai.AiConfig
import com.example.fitlog.ai.AiProtocol
import com.example.fitlog.ai.AiProviderPreset
import com.example.fitlog.ai.GeneratedPlanDraft
import com.example.fitlog.ai.PlanGenerationRequest
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.ui.AiCoachUiState

@Composable
fun AiCoachScreen(
    aiState: AiCoachUiState,
    currentExerciseName: String,
    currentTargetMuscles: String,
    todayTotalSets: Int,
    unit: WeightUnit,
    initialSubTab: Int = 0,
    onSaveConfig: (AiConfig) -> Unit,
    onSendQuestion: (String) -> Unit,
    onClearChat: () -> Unit,
    onGeneratePlans: (PlanGenerationRequest) -> Unit,
    onImportPlans: (List<GeneratedPlanDraft>) -> Unit,
    onClearGeneratedPlans: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(initialSubTab) }
    var showConfigDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialSubTab) {
        selectedSubTab = initialSubTab
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Provider status banner
        Surface(
            color = if (aiState.config.isConfigured) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (aiState.config.isConfigured) {
                            "已连接：${aiState.config.preset.displayName} · ${aiState.config.model}"
                        } else {
                            "尚未配置大模型 API Key"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (aiState.config.isConfigured) {
                            "上下文已同步：${currentExerciseName} · 今日已练 $todayTotalSets 组"
                        } else {
                            "支持 Gemini / DeepSeek / 通义千问 / Kimi / OpenAI"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showConfigDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("模型设置", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        TabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("教练问答") }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("AI 生成计划") }
            )
        }

        when (selectedSubTab) {
            0 -> CoachChatTab(
                aiState = aiState,
                currentExerciseName = currentExerciseName,
                currentTargetMuscles = currentTargetMuscles,
                onSendQuestion = { q ->
                    if (!aiState.config.isConfigured) {
                        showConfigDialog = true
                    } else {
                        onSendQuestion(q)
                    }
                },
                onClearChat = onClearChat,
                onOpenSettings = { showConfigDialog = true }
            )

            1 -> PlanGeneratorTab(
                aiState = aiState,
                unit = unit,
                onGenerate = { req ->
                    if (!aiState.config.isConfigured) {
                        showConfigDialog = true
                    } else {
                        onGeneratePlans(req)
                    }
                },
                onImportAll = onImportPlans,
                onClearGenerated = onClearGeneratedPlans,
                onOpenSettings = { showConfigDialog = true }
            )
        }
    }

    if (showConfigDialog) {
        AiConfigDialog(
            initialConfig = aiState.config,
            onSave = {
                onSaveConfig(it)
                showConfigDialog = false
            },
            onDismiss = { showConfigDialog = false }
        )
    }
}

@Composable
private fun CoachChatTab(
    aiState: AiCoachUiState,
    currentExerciseName: String,
    currentTargetMuscles: String,
    onSendQuestion: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "${currentExerciseName}的发力要点和防伤细节是什么？",
        "根据我今天的记录，下一组建议用什么重量和次数？",
        "点评一下我今天的训练容量够不够？",
        "今天有点疲劳，怎么调整后续训练强度？"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (aiState.messages.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "FitLog AI 私人教练已就绪",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "提问时会自动带上你当前动作（$currentExerciseName · $currentTargetMuscles）、今日已练组数、当前计划和历史 PR。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!aiState.config.isConfigured) {
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedButton(onClick = onOpenSettings) {
                                    Text("去填写 API Key")
                                }
                            }
                        }
                    }
                }
            }

            items(aiState.messages, key = { it.id }) { msg ->
                ChatBubble(msg = msg)
            }

            if (aiState.isChatLoading) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "AI 教练正在结合你的训练记录分析中…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick-ask chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                AssistChip(
                    onClick = { onSendQuestion(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        HorizontalDivider()

        // Input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (aiState.messages.isNotEmpty()) {
                IconButton(onClick = onClearChat) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "清空对话",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("问问教练，如：卧推肩前束酸怎么办？") },
                maxLines = 3,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                enabled = inputText.isNotBlank() && !aiState.isChatLoading,
                onClick = {
                    val q = inputText.trim()
                    if (q.isNotEmpty()) {
                        inputText = ""
                        onSendQuestion(q)
                    }
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "发送")
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: AiChatMessage) {
    val alignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val containerColor = when {
        msg.isError -> MaterialTheme.colorScheme.errorContainer
        msg.isUser -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val textColor = when {
        msg.isError -> MaterialTheme.colorScheme.onErrorContainer
        msg.isUser -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (msg.isUser) "你" else "AI 健身教练",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = msg.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun PlanGeneratorTab(
    aiState: AiCoachUiState,
    unit: WeightUnit,
    onGenerate: (PlanGenerationRequest) -> Unit,
    onImportAll: (List<GeneratedPlanDraft>) -> Unit,
    onClearGenerated: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val goals = listOf("增肌塑形", "提升最大力量", "减脂体能", "居家全身均衡")
    val equipments = listOf("健身房全器械", "仅哑铃 + 卧推凳", "居家徒手 + 弹力带")

    var selectedGoal by remember { mutableStateOf(goals.first()) }
    var daysPerWeek by remember { mutableIntStateOf(4) }
    var selectedEquipment by remember { mutableStateOf(equipments.first()) }
    var extraNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "定制你的专属周计划",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text("训练目标", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(goals) { g ->
                            FilterChip(
                                selected = selectedGoal == g,
                                onClick = { selectedGoal = g },
                                label = { Text(g) }
                            )
                        }
                    }

                    Text("每周训练天数：$daysPerWeek 天", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(2, 3, 4, 5, 6)) { d ->
                            FilterChip(
                                selected = daysPerWeek == d,
                                onClick = { daysPerWeek = d },
                                label = { Text("${d}天/周") }
                            )
                        }
                    }

                    Text("可用器械", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(equipments) { eq ->
                            FilterChip(
                                selected = selectedEquipment == eq,
                                onClick = { selectedEquipment = eq },
                                label = { Text(eq) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = extraNotes,
                        onValueChange = { extraNotes = it },
                        label = { Text("补充要求（选填，如 侧重胸肩 / 每次50分钟内）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !aiState.isGeneratingPlans,
                        onClick = {
                            onGenerate(
                                PlanGenerationRequest(
                                    goal = selectedGoal,
                                    daysPerWeek = daysPerWeek,
                                    equipment = selectedEquipment,
                                    extraNotes = extraNotes.trim()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (aiState.isGeneratingPlans) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在生成结构化训练计划…")
                        } else {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (aiState.config.isConfigured) "AI 一键生成计划" else "先配置 API Key 再生成")
                        }
                    }
                }
            }
        }

        aiState.planGenError?.let { err ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (!aiState.config.isConfigured) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(onClick = onOpenSettings) {
                                Text("打开模型设置")
                            }
                        }
                    }
                }
            }
        }

        if (aiState.generatedPlans.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "生成结果预览 (${aiState.generatedPlans.size} 个计划)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onClearGenerated) {
                        Text("丢弃")
                    }
                }
            }

            items(aiState.generatedPlans) { draft ->
                val scheduleLabel = FitnessCalculator.formatWeekdaysLabel(
                    FitnessCalculator.formatWeekdaysCsv(draft.weekdays)
                )
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = draft.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "排班：$scheduleLabel · ${draft.items.size} 个动作",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (draft.description.isNotBlank()) {
                            Text(
                                text = draft.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                        draft.items.forEachIndexed { idx, item ->
                            val w = FitnessCalculator.kgToDisplay(item.targetWeightKg, unit)
                            val targetDesc = if (item.targetWeightKg > 0.0) {
                                "${item.targetSets}×${item.targetReps} · ${FitnessCalculator.formatWeight(w)}${unit.label}"
                            } else {
                                "${item.targetSets}×${item.targetReps} · 自重"
                            }
                            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${item.exerciseName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = targetDesc,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "锻炼部位：${item.targetMuscles}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onImportAll(aiState.generatedPlans) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("一键全部导入到「训练计划」")
                }
            }
        }
    }
}

@Composable
private fun AiConfigDialog(
    initialConfig: AiConfig,
    onSave: (AiConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var preset by remember(initialConfig) { mutableStateOf(initialConfig.preset) }
    var protocol by remember(initialConfig) { mutableStateOf(initialConfig.protocol) }
    var baseUrl by remember(initialConfig) { mutableStateOf(initialConfig.baseUrl) }
    var model by remember(initialConfig) { mutableStateOf(initialConfig.model) }
    var apiKey by remember(initialConfig) { mutableStateOf(initialConfig.apiKey) }
    var showKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("大模型接口配置") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(
                        text = "API Key 仅保存在本机，直接请求你选择的服务商。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    Text("快速选择服务商：", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AiProviderPreset.entries) { p ->
                            FilterChip(
                                selected = preset == p,
                                onClick = {
                                    preset = p
                                    protocol = p.protocol
                                    if (p != AiProviderPreset.CUSTOM) {
                                        baseUrl = p.defaultBaseUrl
                                        model = p.defaultModel
                                    }
                                },
                                label = { Text(p.displayName) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProtocol.entries.forEach { proto ->
                            FilterChip(
                                selected = protocol == proto,
                                onClick = { protocol = proto },
                                label = { Text(proto.label) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("API Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("模型名称（如 gemini-2.5-flash / deepseek-chat）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showKey) "隐藏" else "显示"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AiConfig(
                            preset = preset,
                            protocol = protocol,
                            baseUrl = baseUrl.trim(),
                            model = model.trim(),
                            apiKey = apiKey.trim()
                        )
                    )
                }
            ) {
                Text("保存配置")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
