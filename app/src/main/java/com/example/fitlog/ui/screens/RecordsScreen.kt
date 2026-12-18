package com.example.fitlog.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.data.WorkoutSetEntity
import com.example.fitlog.ui.ExerciseStats
import com.example.fitlog.ui.WorkoutDaySummary

@Composable
fun RecordsScreen(
    days: List<WorkoutDaySummary>,
    stats: List<ExerciseStats>,
    unit: WeightUnit,
    onEditSet: (WorkoutSetEntity) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    val options = listOf("历史明细", "进步统计")

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedSegment == index,
                    onClick = { selectedSegment = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = { Text(label) }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (selectedSegment == 0) {
                HistoryScreen(
                    days = days,
                    unit = unit,
                    onEditSet = onEditSet,
                    onDeleteSet = onDeleteSet
                )
            } else {
                StatsScreen(
                    stats = stats,
                    unit = unit
                )
            }
        }
    }
}
