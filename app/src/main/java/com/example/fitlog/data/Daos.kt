package com.example.fitlog.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlanWithItems(
    @Embedded val plan: WorkoutPlanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val items: List<PlanItemEntity>
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY isCustom ASC, muscleGroup ASC, name ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Query("UPDATE exercises SET targetMuscles = :targetMuscles WHERE name = :name AND targetMuscles = ''")
    suspend fun backfillTargetMuscles(name: String, targetMuscles: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(exercise: ExerciseEntity): Long

    @Delete
    suspend fun delete(exercise: ExerciseEntity)
}

@Dao
interface WorkoutSetDao {
    @Query("SELECT * FROM workout_sets ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE dateKey = :dateKey ORDER BY timestampMillis ASC")
    fun observeByDate(dateKey: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE exerciseName = :exerciseName ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatestForExercise(exerciseName: String): WorkoutSetEntity?

    @Insert
    suspend fun insert(set: WorkoutSetEntity): Long

    @Update
    suspend fun update(set: WorkoutSetEntity)

    @Delete
    suspend fun delete(set: WorkoutSetEntity)
}

@Dao
interface WorkoutPlanDao {
    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY id ASC")
    fun observeAllWithItems(): Flow<List<PlanWithItems>>

    @Query("SELECT COUNT(*) FROM workout_plans")
    suspend fun count(): Int

    @Insert
    suspend fun insertPlan(plan: WorkoutPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: WorkoutPlanEntity)

    @Delete
    suspend fun deletePlan(plan: WorkoutPlanEntity)

    @Insert
    suspend fun insertItems(items: List<PlanItemEntity>)

    @Query("DELETE FROM plan_items WHERE planId = :planId")
    suspend fun deleteItemsByPlanId(planId: Long)

    @Transaction
    suspend fun savePlanWithItems(plan: WorkoutPlanEntity, items: List<PlanItemEntity>): Long {
        val planId = if (plan.id == 0L) {
            insertPlan(plan)
        } else {
            updatePlan(plan)
            deleteItemsByPlanId(plan.id)
            plan.id
        }
        val normalized = items.mapIndexed { index, item ->
            item.copy(id = 0, planId = planId, sortOrder = index)
        }
        if (normalized.isNotEmpty()) {
            insertItems(normalized)
        }
        return planId
    }
}
