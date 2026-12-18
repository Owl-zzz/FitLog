package com.example.fitlog.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["name"], unique = true)]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    /** Specific anatomical muscles worked by this exercise (e.g., 胸大肌中束、肱三头肌、三角肌前束) */
    val targetMuscles: String = "",
    val isCustom: Boolean = false
)

@Entity(
    tableName = "workout_sets",
    indices = [
        Index(value = ["dateKey"]),
        Index(value = ["exerciseName"])
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseName: String,
    val muscleGroup: String,
    val weightKg: Double,
    val reps: Int,
    val note: String = "",
    /** Local date in yyyy-MM-dd format for easy daily grouping */
    val dateKey: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    /** Comma-separated ISO day-of-week values: 1 (Mon) .. 7 (Sun), empty means flexible */
    val weekdaysCsv: String = ""
)

@Entity(
    tableName = "plan_items",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["planId"])]
)
data class PlanItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val exerciseName: String,
    val muscleGroup: String,
    val targetMuscles: String = "",
    val targetSets: Int = 4,
    val targetReps: Int = 10,
    val targetWeightKg: Double = 0.0,
    val sortOrder: Int = 0
)
