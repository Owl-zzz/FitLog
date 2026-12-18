package com.example.fitlog

import com.example.fitlog.ai.AiCoachService
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.ui.QuickLogDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCoachServiceTest {

    @Test
    fun parseGeneratedPlansJson_stripsMarkdownFencesAndNormalizesFields() {
        val raw = """
            ```json
            [
              {
                "name": "上肢力量日",
                "description": "卧推与划船为主",
                "weekdays": [1, 4, 99],
                "items": [
                  {
                    "exerciseName": "杠铃卧推",
                    "muscleGroup": "胸部",
                    "targetMuscles": "胸大肌中束、三角肌前束、肱三头肌",
                    "targetSets": 4,
                    "targetReps": 8,
                    "targetWeightKg": 65
                  },
                  {
                    "exerciseName": "引体向上",
                    "muscleGroup": "不存在的分组",
                    "targetMuscles": "背阔肌上外侧、肱二头肌",
                    "targetSets": 0,
                    "targetReps": 10,
                    "targetWeightKg": -5
                  }
                ]
              }
            ]
            ```
        """.trimIndent()

        val plans = AiCoachService.parseGeneratedPlansJson(raw)
        assertEquals(1, plans.size)
        val plan = plans.first()
        assertEquals("上肢力量日", plan.name)
        assertEquals(setOf(1, 4), plan.weekdays)
        assertEquals(2, plan.items.size)

        assertEquals("胸部", plan.items[0].muscleGroup)
        assertEquals(65.0, plan.items[0].targetWeightKg, 0.01)

        // Unknown group falls back to 其他; sets clamped >= 1; negative weight clamped to 0
        assertEquals("其他", plan.items[1].muscleGroup)
        assertEquals(1, plan.items[1].targetSets)
        assertEquals(0.0, plan.items[1].targetWeightKg, 0.01)
    }

    @Test
    fun buildWorkoutContextSummary_includesCurrentExerciseAndDraft() {
        val summary = AiCoachService.buildWorkoutContextSummary(
            todayDateKey = "2026-12-18",
            unit = WeightUnit.KG,
            draft = QuickLogDraft(
                exerciseName = "杠铃深蹲",
                muscleGroup = "腿部",
                targetMuscles = "股四头肌、臀大肌、核心肌群",
                weightText = "100",
                repsText = "5"
            ),
            activePlan = null,
            todayGroups = emptyList(),
            stats = emptyList()
        )
        assertTrue(summary.contains("2026-12-18"))
        assertTrue(summary.contains("杠铃深蹲"))
        assertTrue(summary.contains("股四头肌、臀大肌、核心肌群"))
        assertTrue(summary.contains("100kg × 5次"))
    }
}
