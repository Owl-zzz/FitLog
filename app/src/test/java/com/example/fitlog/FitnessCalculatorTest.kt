package com.example.fitlog

import com.example.fitlog.data.FitLogDatabase
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.MuscleMapResolver
import com.example.fitlog.data.MuscleRegion
import com.example.fitlog.data.PlanItemEntity
import com.example.fitlog.data.PlanWithItems
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.data.WorkoutPlanEntity
import com.example.fitlog.data.WorkoutSetEntity
import com.example.fitlog.ui.FitLogViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessCalculatorTest {

    @Test
    fun estimateOneRepMax_handlesSingleAndMultipleReps() {
        assertEquals(100.0, FitnessCalculator.estimateOneRepMax(100.0, 1), 0.01)
        assertEquals(80.0, FitnessCalculator.estimateOneRepMax(60.0, 10), 0.01)
        assertEquals(0.0, FitnessCalculator.estimateOneRepMax(0.0, 10), 0.01)
        assertEquals(0.0, FitnessCalculator.estimateOneRepMax(60.0, 0), 0.01)
    }

    @Test
    fun unitConversion_roundTripsCleanly() {
        val kg = 60.0
        val lb = FitnessCalculator.kgToDisplay(kg, WeightUnit.LB)
        val backToKg = FitnessCalculator.displayToKg(lb, WeightUnit.LB)
        assertEquals(kg, backToKg, 0.001)
    }

    @Test
    fun formatWeight_removesTrailingDotZero() {
        assertEquals("60", FitnessCalculator.formatWeight(60.0))
        assertEquals("62.5", FitnessCalculator.formatWeight(62.5))
    }

    @Test
    fun weekdayHelpers_parseAndFormatProperly() {
        assertEquals(setOf(1, 4), FitnessCalculator.parseWeekdays("1,4"))
        assertEquals("1,3,5", FitnessCalculator.formatWeekdaysCsv(setOf(5, 1, 3)))
        assertEquals("周一、周四", FitnessCalculator.formatWeekdaysLabel("4,1"))
        assertEquals("自由安排", FitnessCalculator.formatWeekdaysLabel(""))
    }

    @Test
    fun defaultExercises_allHaveTargetMusclesPopulated() {
        assertTrue(FitLogDatabase.DEFAULT_EXERCISES.isNotEmpty())
        FitLogDatabase.DEFAULT_EXERCISES.forEach { ex ->
            assertTrue("Missing targetMuscles for ${ex.name}", ex.targetMuscles.isNotBlank())
            val activation = MuscleMapResolver.resolve(ex.targetMuscles, ex.muscleGroup)
            assertTrue("No primary muscle mapped for ${ex.name}", activation.primary.isNotEmpty())
        }

        val bench = MuscleMapResolver.resolve("胸大肌中束、三角肌前束、肱三头肌", "胸部")
        assertTrue(MuscleRegion.CHEST in bench.primary)
        assertTrue(MuscleRegion.SHOULDER_FRONT in bench.secondary)
        assertTrue(MuscleRegion.TRICEPS in bench.secondary)
        assertFalse(MuscleRegion.CHEST in bench.secondary)
    }

    @Test
    fun planRecommendationAndProgress_trackCompletedSetsAccurately() {
        val pushPlan = PlanWithItems(
            plan = WorkoutPlanEntity(id = 1, name = "推日", weekdaysCsv = "1,4"),
            items = listOf(
                PlanItemEntity(
                    id = 10,
                    planId = 1,
                    exerciseName = "杠铃卧推",
                    muscleGroup = "胸部",
                    targetMuscles = "胸大肌中束、三角肌前束、肱三头肌",
                    targetSets = 3,
                    targetReps = 8,
                    targetWeightKg = 60.0,
                    sortOrder = 0
                ),
                PlanItemEntity(
                    id = 11,
                    planId = 1,
                    exerciseName = "哑铃侧平举",
                    muscleGroup = "肩部",
                    targetMuscles = "三角肌中束",
                    targetSets = 2,
                    targetReps = 15,
                    targetWeightKg = 8.0,
                    sortOrder = 1
                )
            )
        )

        val recommended = FitLogViewModel.findRecommendedPlan(listOf(pushPlan), isoWeekday = 4)
        assertNotNull(recommended)
        assertEquals("推日", recommended!!.plan.name)

        val todaySets = listOf(
            WorkoutSetEntity(id = 1, exerciseName = "杠铃卧推", muscleGroup = "胸部", weightKg = 60.0, reps = 8, dateKey = "2026-12-17"),
            WorkoutSetEntity(id = 2, exerciseName = "杠铃卧推", muscleGroup = "胸部", weightKg = 60.0, reps = 8, dateKey = "2026-12-17"),
            WorkoutSetEntity(id = 3, exerciseName = "杠铃卧推", muscleGroup = "胸部", weightKg = 60.0, reps = 8, dateKey = "2026-12-17"),
            WorkoutSetEntity(id = 4, exerciseName = "杠铃卧推", muscleGroup = "胸部", weightKg = 60.0, reps = 8, dateKey = "2026-12-17"),
            WorkoutSetEntity(id = 5, exerciseName = "哑铃侧平举", muscleGroup = "肩部", weightKg = 8.0, reps = 15, dateKey = "2026-12-17")
        )

        val progress = FitLogViewModel.buildActivePlanProgress(pushPlan, todaySets)
        assertEquals(5, progress.totalTargetSets)
        // 杠铃卧推 capped at 3 target sets + 哑铃侧平举 1 set = 4
        assertEquals(4, progress.completedTargetSets)
        assertTrue(progress.items[0].isDone)
        assertFalse(progress.items[1].isDone)
    }

    @Test
    fun statsAndHistoryAggregation_groupsAndComputesPrs() {
        val sets = listOf(
            WorkoutSetEntity(
                id = 1,
                exerciseName = "杠铃卧推",
                muscleGroup = "胸部",
                weightKg = 60.0,
                reps = 10,
                dateKey = "2026-12-15",
                timestampMillis = 1000L
            ),
            WorkoutSetEntity(
                id = 2,
                exerciseName = "杠铃卧推",
                muscleGroup = "胸部",
                weightKg = 70.0,
                reps = 8,
                dateKey = "2026-12-16",
                timestampMillis = 2000L
            ),
            WorkoutSetEntity(
                id = 3,
                exerciseName = "杠铃深蹲",
                muscleGroup = "腿部",
                weightKg = 100.0,
                reps = 5,
                dateKey = "2026-12-16",
                timestampMillis = 3000L
            )
        )

        val history = FitLogViewModel.buildHistoryDays(sets)
        assertEquals(2, history.size)
        assertEquals("2026-12-16", history[0].dateKey)
        assertEquals(2, history[0].totalSets)
        assertEquals(70.0 * 8 + 100.0 * 5, history[0].totalVolumeKg, 0.01)

        val stats = FitLogViewModel.buildExerciseStats(sets)
        val bench = stats.first { it.exerciseName == "杠铃卧推" }
        assertEquals(2, bench.totalSets)
        assertEquals(70.0, bench.maxWeightKg, 0.01)
        assertEquals("胸大肌中束、三角肌前束、肱三头肌", bench.targetMuscles)
        assertEquals(2, bench.trend.size)
    }
}
