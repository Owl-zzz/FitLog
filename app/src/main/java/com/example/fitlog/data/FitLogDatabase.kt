package com.example.fitlog.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutSetEntity::class,
        WorkoutPlanEntity::class,
        PlanItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FitLogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun workoutPlanDao(): WorkoutPlanDao

    companion object {
        @Volatile
        private var INSTANCE: FitLogDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN targetMuscles TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_plans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `weekdaysCsv` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `plan_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `planId` INTEGER NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `muscleGroup` TEXT NOT NULL,
                        `targetMuscles` TEXT NOT NULL,
                        `targetSets` INTEGER NOT NULL,
                        `targetReps` INTEGER NOT NULL,
                        `targetWeightKg` REAL NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`planId`) REFERENCES `workout_plans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_items_planId` ON `plan_items` (`planId`)")
            }
        }

        val DEFAULT_EXERCISES = listOf(
            ExerciseEntity(
                name = "杠铃卧推",
                muscleGroup = "胸部",
                targetMuscles = "胸大肌中束、三角肌前束、肱三头肌"
            ),
            ExerciseEntity(
                name = "上斜哑铃卧推",
                muscleGroup = "胸部",
                targetMuscles = "胸大肌上束、三角肌前束、肱三头肌"
            ),
            ExerciseEntity(
                name = "蝴蝶机夹胸",
                muscleGroup = "胸部",
                targetMuscles = "胸大肌中缝与内侧"
            ),
            ExerciseEntity(
                name = "双杠臂屈伸",
                muscleGroup = "胸部",
                targetMuscles = "胸大肌下束、肱三头肌、三角肌前束"
            ),
            ExerciseEntity(
                name = "引体向上",
                muscleGroup = "背部",
                targetMuscles = "背阔肌上外侧、大圆肌、肱二头肌"
            ),
            ExerciseEntity(
                name = "高位下拉",
                muscleGroup = "背部",
                targetMuscles = "背阔肌宽度、大圆肌、斜方肌下部"
            ),
            ExerciseEntity(
                name = "杠铃划船",
                muscleGroup = "背部",
                targetMuscles = "背阔肌厚度、菱形肌、斜方肌中下部、竖脊肌"
            ),
            ExerciseEntity(
                name = "坐姿划船",
                muscleGroup = "背部",
                targetMuscles = "背阔肌中下部、菱形肌、三角肌后束"
            ),
            ExerciseEntity(
                name = "杠铃深蹲",
                muscleGroup = "腿部",
                targetMuscles = "股四头肌、臀大肌、核心肌群"
            ),
            ExerciseEntity(
                name = "传统硬拉",
                muscleGroup = "腿部",
                targetMuscles = "腘绳肌、臀大肌、竖脊肌、斜方肌"
            ),
            ExerciseEntity(
                name = "倒蹬腿举",
                muscleGroup = "腿部",
                targetMuscles = "股四头肌、臀大肌"
            ),
            ExerciseEntity(
                name = "保加利亚分腿蹲",
                muscleGroup = "腿部",
                targetMuscles = "臀大肌、股四头肌、臀中肌（稳定）"
            ),
            ExerciseEntity(
                name = "哑铃推举",
                muscleGroup = "肩部",
                targetMuscles = "三角肌前束、三角肌中束、肱三头肌"
            ),
            ExerciseEntity(
                name = "哑铃侧平举",
                muscleGroup = "肩部",
                targetMuscles = "三角肌中束"
            ),
            ExerciseEntity(
                name = "绳索面拉",
                muscleGroup = "肩部",
                targetMuscles = "三角肌后束、斜方肌中下部、肩袖肌群"
            ),
            ExerciseEntity(
                name = "哑铃弯举",
                muscleGroup = "手臂",
                targetMuscles = "肱二头肌长短头、肱肌"
            ),
            ExerciseEntity(
                name = "绳索三头下压",
                muscleGroup = "手臂",
                targetMuscles = "肱三头肌外侧头与内侧头"
            ),
            ExerciseEntity(
                name = "悬垂举腿",
                muscleGroup = "核心",
                targetMuscles = "腹直肌下部、髂腰肌"
            ),
            ExerciseEntity(
                name = "卷腹",
                muscleGroup = "核心",
                targetMuscles = "腹直肌上部"
            )
        )

        val DEFAULT_EXERCISE_MAP: Map<String, ExerciseEntity> =
            DEFAULT_EXERCISES.associateBy { it.name }

        data class DefaultPlanSeed(
            val plan: WorkoutPlanEntity,
            val items: List<PlanItemEntity>
        )

        private fun seedItem(
            exerciseName: String,
            sets: Int,
            reps: Int,
            weightKg: Double,
            order: Int
        ): PlanItemEntity {
            val ex = DEFAULT_EXERCISE_MAP[exerciseName]
            return PlanItemEntity(
                planId = 0,
                exerciseName = exerciseName,
                muscleGroup = ex?.muscleGroup ?: "其他",
                targetMuscles = ex?.targetMuscles ?: "",
                targetSets = sets,
                targetReps = reps,
                targetWeightKg = weightKg,
                sortOrder = order
            )
        }

        val DEFAULT_PLANS = listOf(
            DefaultPlanSeed(
                plan = WorkoutPlanEntity(
                    name = "推日 · 胸 / 肩 / 三头",
                    description = "推拉腿三分化：胸大肌、三角肌前中束与肱三头肌",
                    weekdaysCsv = "1,4"
                ),
                items = listOf(
                    seedItem("杠铃卧推", 4, 8, 60.0, 0),
                    seedItem("上斜哑铃卧推", 3, 10, 20.0, 1),
                    seedItem("蝴蝶机夹胸", 3, 12, 35.0, 2),
                    seedItem("哑铃推举", 3, 10, 16.0, 3),
                    seedItem("哑铃侧平举", 3, 15, 8.0, 4),
                    seedItem("绳索三头下压", 3, 12, 25.0, 5)
                )
            ),
            DefaultPlanSeed(
                plan = WorkoutPlanEntity(
                    name = "拉日 · 背 / 后束 / 二头",
                    description = "推拉腿三分化：背阔肌、菱形肌、三角肌后束与肱二头肌",
                    weekdaysCsv = "2,5"
                ),
                items = listOf(
                    seedItem("引体向上", 4, 8, 0.0, 0),
                    seedItem("高位下拉", 3, 10, 45.0, 1),
                    seedItem("杠铃划船", 4, 10, 50.0, 2),
                    seedItem("坐姿划船", 3, 12, 40.0, 3),
                    seedItem("绳索面拉", 3, 15, 20.0, 4),
                    seedItem("哑铃弯举", 3, 12, 12.0, 5)
                )
            ),
            DefaultPlanSeed(
                plan = WorkoutPlanEntity(
                    name = "腿日 · 股四 / 臀腿 / 核心",
                    description = "推拉腿三分化：股四头肌、腘绳肌、臀大肌与核心",
                    weekdaysCsv = "3,6"
                ),
                items = listOf(
                    seedItem("杠铃深蹲", 4, 8, 80.0, 0),
                    seedItem("传统硬拉", 3, 6, 90.0, 1),
                    seedItem("倒蹬腿举", 3, 12, 120.0, 2),
                    seedItem("保加利亚分腿蹲", 3, 10, 16.0, 3),
                    seedItem("悬垂举腿", 3, 15, 0.0, 4)
                )
            )
        )

        fun getInstance(context: Context): FitLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitLogDatabase::class.java,
                    "fitlog.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
