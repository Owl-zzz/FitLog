package com.example.fitlog.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.ui.ExerciseProgressPoint
import com.example.fitlog.ui.ExerciseStats
import com.example.fitlog.ui.components.MuscleDiagramCard

@Composable
fun StatsScreen(
    stats: List<ExerciseStats>,
    unit: WeightUnit
) {
    if (stats.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "暂无统计数据",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "记录训练后自动生成最大重量、1RM 和趋势图",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedExerciseName by remember(stats) {
        mutableStateOf(stats.first().exerciseName)
    }
    var showMuscleDialog by remember { mutableStateOf(false) }
    val selectedStat = stats.find { it.exerciseName == selectedExerciseName } ?: stats.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ProgressChartCard(
                stat = selectedStat,
                unit = unit,
                onShowMuscles = { showMuscleDialog = true }
            )
        }

        items(stats, key = { it.exerciseName }) { stat ->
            val isSelected = stat.exerciseName == selectedStat.exerciseName
            val maxWeight = FitnessCalculator.kgToDisplay(stat.maxWeightKg, unit)
            val est1Rm = FitnessCalculator.kgToDisplay(stat.bestEstimated1RmKg, unit)
            val maxVol = FitnessCalculator.kgToDisplay(stat.maxSingleSetVolumeKg, unit)

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedExerciseName = stat.exerciseName },
                shape = RoundedCornerShape(14.dp),
                colors = if (isSelected) {
                    CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                } else {
                    CardDefaults.elevatedCardColors()
                }
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stat.exerciseName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stat.totalSets} 组",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PrMetric("最大", "${FitnessCalculator.formatWeight(maxWeight)} ${unit.label}")
                        PrMetric("1RM", "${FitnessCalculator.formatWeight(est1Rm)} ${unit.label}")
                        PrMetric("单组容量", "${FitnessCalculator.formatWeight(maxVol)} ${unit.label}")
                    }
                }
            }
        }
    }

    if (showMuscleDialog) {
        AlertDialog(
            onDismissRequest = { showMuscleDialog = false },
            title = { Text("${selectedStat.exerciseName} · 发力部位") },
            text = {
                MuscleDiagramCard(
                    exerciseName = selectedStat.exerciseName,
                    muscleGroup = selectedStat.muscleGroup,
                    targetMuscles = selectedStat.targetMuscles,
                    compact = false
                )
            },
            confirmButton = {
                TextButton(onClick = { showMuscleDialog = false }) { Text("关闭") }
            }
        )
    }
}

@Composable
private fun PrMetric(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProgressChartCard(
    stat: ExerciseStats,
    unit: WeightUnit,
    onShowMuscles: () -> Unit
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stat.exerciseName} · 趋势 (${unit.label})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = onShowMuscles,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("发力图例", style = MaterialTheme.typography.labelMedium)
                }
            }

            val points: List<ExerciseProgressPoint> = stat.trend
            val values = points.map { FitnessCalculator.kgToDisplay(it.maxWeightKg, unit) }
            val minVal = values.minOrNull() ?: 0.0
            val maxVal = values.maxOrNull() ?: 0.0
            val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 10.0

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val padX = 24f
                val padY = 16f
                val chartW = size.width - padX * 2
                val chartH = size.height - padY * 2

                for (i in 0..2) {
                    val y = padY + chartH * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.5f
                    )
                }

                val coords = values.mapIndexed { idx, v ->
                    val x = if (values.size == 1) {
                        padX + chartW / 2f
                    } else {
                        padX + chartW * (idx.toFloat() / (values.size - 1))
                    }
                    val normalized = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                    val y = padY + chartH * (1f - if (values.size == 1) 0.5f else normalized)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        coords.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = lineColor, radius = 8f, center = pt)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${points.first().dateKey} · ${FitnessCalculator.formatWeight(values.first())}${unit.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${points.last().dateKey} · ${FitnessCalculator.formatWeight(values.last())}${unit.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
