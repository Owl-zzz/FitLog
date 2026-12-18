package com.example.fitlog.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitlog.ai.AiChatMessage
import com.example.fitlog.ai.AiCoachService
import com.example.fitlog.ai.AiConfig
import com.example.fitlog.ai.AiConfigStore
import com.example.fitlog.ai.GeneratedPlanDraft
import com.example.fitlog.ai.PlanGenerationRequest
import com.example.fitlog.data.ExerciseEntity
import com.example.fitlog.data.FitLogDatabase
import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.PlanItemEntity
import com.example.fitlog.data.PlanWithItems
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.data.WorkoutPlanEntity
import com.example.fitlog.data.WorkoutSetEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ExerciseDayGroup(
    val exerciseName: String,
    val muscleGroup: String,
    val targetMuscles: String,
    val sets: List<WorkoutSetEntity>,
    val totalVolumeKg: Double
)

data class WorkoutDaySummary(
    val dateKey: String,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val exerciseGroups: List<ExerciseDayGroup>
)

data class ExerciseProgressPoint(
    val dateKey: String,
    val maxWeightKg: Double,
    val estimated1RmKg: Double
)

data class ExerciseStats(
    val exerciseName: String,
    val muscleGroup: String,
    val targetMuscles: String,
    val totalSets: Int,
    val maxWeightKg: Double,
    val bestEstimated1RmKg: Double,
    val maxSingleSetVolumeKg: Double,
    val lastPerformedDate: String,
    val trend: List<ExerciseProgressPoint>
)

data class PlanItemProgress(
    val item: PlanItemEntity,
    val completedSets: Int
) {
    val isDone: Boolean get() = completedSets >= item.targetSets
}

data class ActivePlanProgress(
    val plan: WorkoutPlanEntity,
    val items: List<PlanItemProgress>,
    val completedTargetSets: Int,
    val totalTargetSets: Int
)

data class RestTimerState(
    val durationSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val isRunning: Boolean = false
)

data class QuickLogDraft(
    val exerciseName: String = "杠铃卧推",
    val muscleGroup: String = "胸部",
    val targetMuscles: String = "胸大肌中束、三角肌前束、肱三头肌",
    val weightText: String = "60",
    val repsText: String = "10",
    val note: String = ""
)

data class FitLogUiState(
    val todayDateKey: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val todayWeekday: Int = LocalDate.now().dayOfWeek.value,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val exercises: List<ExerciseEntity> = emptyList(),
    val plans: List<PlanWithItems> = emptyList(),
    val activePlanProgress: ActivePlanProgress? = null,
    val todayRecommendedPlan: PlanWithItems? = null,
    val todayGroups: List<ExerciseDayGroup> = emptyList(),
    val todayTotalSets: Int = 0,
    val todayTotalVolumeKg: Double = 0.0,
    val historyDays: List<WorkoutDaySummary> = emptyList(),
    val exerciseStats: List<ExerciseStats> = emptyList(),
    val draft: QuickLogDraft = QuickLogDraft(),
    val restTimer: RestTimerState = RestTimerState(),
    val editingSet: WorkoutSetEntity? = null
)

data class AiCoachUiState(
    val config: AiConfig = AiConfig(),
    val messages: List<AiChatMessage> = emptyList(),
    val isChatLoading: Boolean = false,
    val isGeneratingPlans: Boolean = false,
    val generatedPlans: List<GeneratedPlanDraft> = emptyList(),
    val planGenError: String? = null
)

class FitLogViewModel(application: Application) : AndroidViewModel(application) {
    private val db = FitLogDatabase.getInstance(application)
    private val exerciseDao = db.exerciseDao()
    private val setDao = db.workoutSetDao()
    private val planDao = db.workoutPlanDao()
    private val aiConfigStore = AiConfigStore(application)

    private val _aiState = MutableStateFlow(
        AiCoachUiState(config = aiConfigStore.load())
    )
    val aiState: StateFlow<AiCoachUiState> = _aiState

    private val todayKey: String
        get() = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    private val todayIsoWeekday: Int
        get() = LocalDate.now().dayOfWeek.value

    private val weightUnitFlow = MutableStateFlow(WeightUnit.KG)
    private val draftFlow = MutableStateFlow(QuickLogDraft())
    private val timerFlow = MutableStateFlow(RestTimerState())
    private val editingSetFlow = MutableStateFlow<WorkoutSetEntity?>(null)
    /**
     * null = auto-select today's scheduled plan (if any);
     * -1L = user explicitly dismissed active plan banner;
     * >0L = user explicitly activated a specific plan ID.
     */
    private val activePlanIdFlow = MutableStateFlow<Long?>(null)
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            if (exerciseDao.count() == 0) {
                exerciseDao.insertAll(FitLogDatabase.DEFAULT_EXERCISES)
            } else {
                // Backfill anatomical targetMuscles for existing v1 installations
                FitLogDatabase.DEFAULT_EXERCISES.forEach { ex ->
                    exerciseDao.backfillTargetMuscles(ex.name, ex.targetMuscles)
                }
            }
            if (planDao.count() == 0) {
                FitLogDatabase.DEFAULT_PLANS.forEach { seed ->
                    planDao.savePlanWithItems(seed.plan, seed.items)
                }
            }
            prefillFromLatest(draftFlow.value.exerciseName)
        }
    }

    private data class CoreData(
        val exercises: List<ExerciseEntity>,
        val allSets: List<WorkoutSetEntity>,
        val plans: List<PlanWithItems>,
        val unit: WeightUnit
    )

    private val coreDataFlow = combine(
        exerciseDao.observeAll(),
        setDao.observeAll(),
        planDao.observeAllWithItems(),
        weightUnitFlow
    ) { exercises, allSets, plans, unit ->
        val sortedPlans = plans.map { p ->
            p.copy(items = p.items.sortedBy { it.sortOrder })
        }
        CoreData(exercises, allSets, sortedPlans, unit)
    }

    private val uiControlsFlow = combine(
        draftFlow,
        timerFlow,
        editingSetFlow,
        activePlanIdFlow
    ) { draft, timer, editingSet, activePlanId ->
        UiControls(draft, timer, editingSet, activePlanId)
    }

    private data class UiControls(
        val draft: QuickLogDraft,
        val timer: RestTimerState,
        val editingSet: WorkoutSetEntity?,
        val activePlanId: Long?
    )

    val uiState: StateFlow<FitLogUiState> = combine(
        coreDataFlow,
        uiControlsFlow
    ) { core, controls ->
        val today = todayKey
        val weekday = todayIsoWeekday
        val exerciseLookup = core.exercises.associateBy { it.name }
        val todaySets = core.allSets.filter { it.dateKey == today }.sortedBy { it.timestampMillis }
        val todayGroups = groupSetsByExercise(todaySets, exerciseLookup)
        val historyDays = buildHistoryDays(core.allSets, exerciseLookup)
        val stats = buildExerciseStats(core.allSets, exerciseLookup)

        val recommendedPlan = findRecommendedPlan(core.plans, weekday)
        val selectedPlan: PlanWithItems? = when (controls.activePlanId) {
            -1L -> null
            null -> recommendedPlan
            else -> core.plans.find { it.plan.id == controls.activePlanId } ?: recommendedPlan
        }
        val activeProgress = selectedPlan?.let { buildActivePlanProgress(it, todaySets) }

        FitLogUiState(
            todayDateKey = today,
            todayWeekday = weekday,
            weightUnit = core.unit,
            exercises = core.exercises,
            plans = core.plans,
            activePlanProgress = activeProgress,
            todayRecommendedPlan = recommendedPlan,
            todayGroups = todayGroups,
            todayTotalSets = todaySets.size,
            todayTotalVolumeKg = todaySets.sumOf { FitnessCalculator.setVolume(it.weightKg, it.reps) },
            historyDays = historyDays,
            exerciseStats = stats,
            draft = controls.draft,
            restTimer = controls.timer,
            editingSet = controls.editingSet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FitLogUiState()
    )

    fun toggleWeightUnit() {
        val oldUnit = weightUnitFlow.value
        val newUnit = if (oldUnit == WeightUnit.KG) WeightUnit.LB else WeightUnit.KG
        weightUnitFlow.value = newUnit

        val currentVal = draftFlow.value.weightText.toDoubleOrNull()
        if (currentVal != null && currentVal > 0.0) {
            val kg = FitnessCalculator.displayToKg(currentVal, oldUnit)
            val converted = FitnessCalculator.kgToDisplay(kg, newUnit)
            draftFlow.update { it.copy(weightText = FitnessCalculator.formatWeight(converted)) }
        }
    }

    fun selectExercise(exerciseName: String, muscleGroup: String, targetMuscles: String) {
        draftFlow.update {
            it.copy(
                exerciseName = exerciseName,
                muscleGroup = muscleGroup,
                targetMuscles = targetMuscles
            )
        }
        viewModelScope.launch {
            prefillFromLatest(exerciseName)
        }
    }

    fun selectPlanItemForLogging(item: PlanItemEntity) {
        val unit = weightUnitFlow.value
        val targetWeightDisplay = FitnessCalculator.kgToDisplay(item.targetWeightKg, unit)
        draftFlow.update {
            it.copy(
                exerciseName = item.exerciseName,
                muscleGroup = item.muscleGroup,
                targetMuscles = item.targetMuscles,
                weightText = FitnessCalculator.formatWeight(targetWeightDisplay),
                repsText = item.targetReps.toString()
            )
        }
        // If the user has logged this exercise before, prefer their latest actual weight/reps
        viewModelScope.launch {
            prefillFromLatest(item.exerciseName)
        }
    }

    private suspend fun prefillFromLatest(exerciseName: String) {
        val latest = setDao.getLatestForExercise(exerciseName) ?: return
        val unit = weightUnitFlow.value
        val displayWeight = FitnessCalculator.kgToDisplay(latest.weightKg, unit)
        draftFlow.update {
            if (it.exerciseName == exerciseName) {
                it.copy(
                    weightText = FitnessCalculator.formatWeight(displayWeight),
                    repsText = latest.reps.toString()
                )
            } else {
                it
            }
        }
    }

    fun updateWeightText(text: String) {
        if (text.isEmpty() || text.matches(Regex("^\\d*\\.?\\d*$"))) {
            draftFlow.update { it.copy(weightText = text) }
        }
    }

    fun stepWeight(delta: Double) {
        val current = draftFlow.value.weightText.toDoubleOrNull() ?: 0.0
        val next = (current + delta).coerceAtLeast(0.0)
        draftFlow.update { it.copy(weightText = FitnessCalculator.formatWeight(next)) }
    }

    fun updateRepsText(text: String) {
        if (text.isEmpty() || text.matches(Regex("^\\d+$"))) {
            draftFlow.update { it.copy(repsText = text) }
        }
    }

    fun stepReps(delta: Int) {
        val current = draftFlow.value.repsText.toIntOrNull() ?: 0
        val next = (current + delta).coerceAtLeast(1)
        draftFlow.update { it.copy(repsText = next.toString()) }
    }

    fun updateNote(note: String) {
        draftFlow.update { it.copy(note = note) }
    }

    fun logCurrentSet(): Boolean {
        val draft = draftFlow.value
        val displayWeight = draft.weightText.toDoubleOrNull() ?: return false
        val reps = draft.repsText.toIntOrNull() ?: return false
        if (displayWeight < 0.0 || reps <= 0 || draft.exerciseName.isBlank()) return false

        val weightKg = FitnessCalculator.displayToKg(displayWeight, weightUnitFlow.value)
        val trimmedName = draft.exerciseName.trim()
        val muscle = draft.muscleGroup.ifBlank { "其他" }
        val targets = draft.targetMuscles.trim().ifBlank { muscle }

        viewModelScope.launch {
            exerciseDao.insert(
                ExerciseEntity(
                    name = trimmedName,
                    muscleGroup = muscle,
                    targetMuscles = targets,
                    isCustom = true
                )
            )
            setDao.insert(
                WorkoutSetEntity(
                    exerciseName = trimmedName,
                    muscleGroup = muscle,
                    weightKg = weightKg,
                    reps = reps,
                    note = draft.note.trim(),
                    dateKey = todayKey,
                    timestampMillis = System.currentTimeMillis()
                )
            )
            draftFlow.update { it.copy(note = "") }
        }
        return true
    }

    fun quickDuplicateSet(set: WorkoutSetEntity) {
        viewModelScope.launch {
            setDao.insert(
                set.copy(
                    id = 0,
                    dateKey = todayKey,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun startEditingSet(set: WorkoutSetEntity) {
        editingSetFlow.value = set
    }

    fun dismissEditingSet() {
        editingSetFlow.value = null
    }

    fun saveEditedSet(original: WorkoutSetEntity, displayWeight: Double, reps: Int, note: String) {
        if (displayWeight < 0.0 || reps <= 0) return
        val weightKg = FitnessCalculator.displayToKg(displayWeight, weightUnitFlow.value)
        viewModelScope.launch {
            setDao.update(
                original.copy(
                    weightKg = weightKg,
                    reps = reps,
                    note = note.trim()
                )
            )
            editingSetFlow.value = null
        }
    }

    fun deleteSet(set: WorkoutSetEntity) {
        viewModelScope.launch {
            setDao.delete(set)
        }
    }

    fun addCustomExercise(name: String, muscleGroup: String, targetMuscles: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanMuscle = muscleGroup.trim().ifEmpty { "其他" }
        val cleanTargets = targetMuscles.trim().ifEmpty { cleanMuscle }
        viewModelScope.launch {
            exerciseDao.insert(
                ExerciseEntity(
                    name = cleanName,
                    muscleGroup = cleanMuscle,
                    targetMuscles = cleanTargets,
                    isCustom = true
                )
            )
            selectExercise(cleanName, cleanMuscle, cleanTargets)
        }
    }

    fun deleteCustomExercise(exercise: ExerciseEntity) {
        if (!exercise.isCustom) return
        viewModelScope.launch {
            exerciseDao.delete(exercise)
        }
    }

    // --- Workout Plan Controls ---

    fun activatePlan(plan: PlanWithItems) {
        activePlanIdFlow.value = plan.plan.id
        val firstItem = plan.items.firstOrNull()
        if (firstItem != null) {
            selectPlanItemForLogging(firstItem)
        }
    }

    fun clearActivePlan() {
        activePlanIdFlow.value = -1L
    }

    fun savePlan(
        planId: Long,
        name: String,
        description: String,
        weekdays: Set<Int>,
        items: List<PlanItemEntity>
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val entity = WorkoutPlanEntity(
            id = planId,
            name = cleanName,
            description = description.trim(),
            weekdaysCsv = FitnessCalculator.formatWeekdaysCsv(weekdays)
        )
        viewModelScope.launch {
            planDao.savePlanWithItems(entity, items)
        }
    }

    fun deletePlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch {
            if (activePlanIdFlow.value == plan.id) {
                activePlanIdFlow.value = null
            }
            planDao.deletePlan(plan)
        }
    }

    // --- Rest Timer Controls ---

    fun setRestTimerPreset(seconds: Int) {
        timerJob?.cancel()
        timerFlow.value = RestTimerState(
            durationSeconds = seconds,
            remainingSeconds = seconds,
            isRunning = false
        )
    }

    fun toggleRestTimer() {
        val current = timerFlow.value
        if (current.isRunning) {
            timerJob?.cancel()
            timerFlow.update { it.copy(isRunning = false) }
        } else {
            val startFrom = if (current.remainingSeconds <= 0) current.durationSeconds else current.remainingSeconds
            timerFlow.update { it.copy(remainingSeconds = startFrom, isRunning = true) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (timerFlow.value.remainingSeconds > 0 && timerFlow.value.isRunning) {
                    delay(1_000L)
                    timerFlow.update { state ->
                        val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                        state.copy(remainingSeconds = next, isRunning = next > 0)
                    }
                }
            }
        }
    }

    fun resetRestTimer() {
        timerJob?.cancel()
        timerFlow.update {
            it.copy(remainingSeconds = it.durationSeconds, isRunning = false)
        }
    }

    // --- AI Coach & Plan Generation Controls ---

    fun saveAiConfig(config: AiConfig) {
        aiConfigStore.save(config)
        _aiState.update { it.copy(config = config, planGenError = null) }
    }

    fun askAiCoach(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _aiState.value.isChatLoading) return

        val snapshot = uiState.value
        val contextSummary = AiCoachService.buildWorkoutContextSummary(
            todayDateKey = snapshot.todayDateKey,
            unit = snapshot.weightUnit,
            draft = snapshot.draft,
            activePlan = snapshot.activePlanProgress,
            todayGroups = snapshot.todayGroups,
            stats = snapshot.exerciseStats
        )
        val priorMessages = _aiState.value.messages
        val userMsg = AiChatMessage(isUser = true, content = clean)

        _aiState.update {
            it.copy(
                messages = it.messages + userMsg,
                isChatLoading = true
            )
        }

        viewModelScope.launch {
            val result = AiCoachService.askCoach(
                config = _aiState.value.config,
                workoutContext = contextSummary,
                history = priorMessages,
                userQuestion = clean
            )
            val replyMsg = result.fold(
                onSuccess = { text -> AiChatMessage(isUser = false, content = text) },
                onFailure = { err ->
                    AiChatMessage(
                        isUser = false,
                        content = err.message ?: "请求失败，请检查网络或模型配置。",
                        isError = true
                    )
                }
            )
            _aiState.update {
                it.copy(
                    messages = it.messages + replyMsg,
                    isChatLoading = false
                )
            }
        }
    }

    fun clearAiChat() {
        _aiState.update { it.copy(messages = emptyList()) }
    }

    fun generateAiPlans(request: PlanGenerationRequest) {
        if (_aiState.value.isGeneratingPlans) return
        val snapshot = uiState.value
        val contextSummary = AiCoachService.buildWorkoutContextSummary(
            todayDateKey = snapshot.todayDateKey,
            unit = snapshot.weightUnit,
            draft = snapshot.draft,
            activePlan = snapshot.activePlanProgress,
            todayGroups = snapshot.todayGroups,
            stats = snapshot.exerciseStats
        )
        val existingNames = snapshot.exercises.map { it.name }

        _aiState.update {
            it.copy(
                isGeneratingPlans = true,
                planGenError = null,
                generatedPlans = emptyList()
            )
        }

        viewModelScope.launch {
            val result = AiCoachService.generatePlans(
                config = _aiState.value.config,
                request = request,
                existingExerciseNames = existingNames,
                workoutContext = contextSummary
            )
            result.fold(
                onSuccess = { plans ->
                    _aiState.update {
                        it.copy(
                            isGeneratingPlans = false,
                            generatedPlans = plans,
                            planGenError = null
                        )
                    }
                },
                onFailure = { err ->
                    _aiState.update {
                        it.copy(
                            isGeneratingPlans = false,
                            planGenError = err.message ?: "生成失败，请检查 API 配置与网络连接。"
                        )
                    }
                }
            )
        }
    }

    fun clearGeneratedPlans() {
        _aiState.update { it.copy(generatedPlans = emptyList(), planGenError = null) }
    }

    fun importGeneratedPlans(plans: List<GeneratedPlanDraft>, activateFirst: Boolean = false) {
        if (plans.isEmpty()) return
        viewModelScope.launch {
            var firstSavedId: Long? = null
            plans.forEach { draft ->
                // Ensure any new exercises exist in the exercise library with their targetMuscles
                draft.items.forEach { item ->
                    exerciseDao.insert(
                        ExerciseEntity(
                            name = item.exerciseName,
                            muscleGroup = item.muscleGroup,
                            targetMuscles = item.targetMuscles,
                            isCustom = true
                        )
                    )
                }
                val savedId = planDao.savePlanWithItems(
                    WorkoutPlanEntity(
                        id = 0L,
                        name = draft.name,
                        description = draft.description,
                        weekdaysCsv = FitnessCalculator.formatWeekdaysCsv(draft.weekdays)
                    ),
                    draft.items
                )
                if (firstSavedId == null) firstSavedId = savedId
            }
            if (activateFirst && firstSavedId != null) {
                activePlanIdFlow.value = firstSavedId
            }
            _aiState.update { it.copy(generatedPlans = emptyList(), planGenError = null) }
        }
    }

    companion object {
        internal fun findRecommendedPlan(
            plans: List<PlanWithItems>,
            isoWeekday: Int
        ): PlanWithItems? {
            return plans.firstOrNull { planWithItems ->
                isoWeekday in FitnessCalculator.parseWeekdays(planWithItems.plan.weekdaysCsv)
            }
        }

        internal fun buildActivePlanProgress(
            planWithItems: PlanWithItems,
            todaySets: List<WorkoutSetEntity>
        ): ActivePlanProgress {
            val countsByExercise = todaySets.groupingBy { it.exerciseName }.eachCount()
            val itemProgressList = planWithItems.items
                .sortedBy { it.sortOrder }
                .map { item ->
                    PlanItemProgress(
                        item = item,
                        completedSets = countsByExercise[item.exerciseName] ?: 0
                    )
                }
            val totalTarget = itemProgressList.sumOf { it.item.targetSets }
            val completedTarget = itemProgressList.sumOf {
                it.completedSets.coerceAtMost(it.item.targetSets)
            }
            return ActivePlanProgress(
                plan = planWithItems.plan,
                items = itemProgressList,
                completedTargetSets = completedTarget,
                totalTargetSets = totalTarget
            )
        }

        internal fun groupSetsByExercise(
            sets: List<WorkoutSetEntity>,
            exerciseLookup: Map<String, ExerciseEntity> = emptyMap()
        ): List<ExerciseDayGroup> {
            return sets
                .groupBy { it.exerciseName }
                .map { (name, exerciseSets) ->
                    val ordered = exerciseSets.sortedBy { it.timestampMillis }
                    val meta = exerciseLookup[name] ?: FitLogDatabase.DEFAULT_EXERCISE_MAP[name]
                    ExerciseDayGroup(
                        exerciseName = name,
                        muscleGroup = ordered.first().muscleGroup,
                        targetMuscles = meta?.targetMuscles.orEmpty(),
                        sets = ordered,
                        totalVolumeKg = ordered.sumOf { FitnessCalculator.setVolume(it.weightKg, it.reps) }
                    )
                }
        }

        internal fun buildHistoryDays(
            allSets: List<WorkoutSetEntity>,
            exerciseLookup: Map<String, ExerciseEntity> = emptyMap()
        ): List<WorkoutDaySummary> {
            return allSets
                .groupBy { it.dateKey }
                .entries
                .sortedByDescending { it.key }
                .map { (dateKey, daySets) ->
                    WorkoutDaySummary(
                        dateKey = dateKey,
                        totalSets = daySets.size,
                        totalVolumeKg = daySets.sumOf { FitnessCalculator.setVolume(it.weightKg, it.reps) },
                        exerciseGroups = groupSetsByExercise(daySets, exerciseLookup)
                    )
                }
        }

        internal fun buildExerciseStats(
            allSets: List<WorkoutSetEntity>,
            exerciseLookup: Map<String, ExerciseEntity> = emptyMap()
        ): List<ExerciseStats> {
            return allSets
                .groupBy { it.exerciseName }
                .map { (name, exerciseSets) ->
                    val meta = exerciseLookup[name] ?: FitLogDatabase.DEFAULT_EXERCISE_MAP[name]
                    val maxWeight = exerciseSets.maxOf { it.weightKg }
                    val best1Rm = exerciseSets.maxOf {
                        FitnessCalculator.estimateOneRepMax(it.weightKg, it.reps)
                    }
                    val maxVolume = exerciseSets.maxOf {
                        FitnessCalculator.setVolume(it.weightKg, it.reps)
                    }
                    val lastDate = exerciseSets.maxOf { it.dateKey }
                    val trend = exerciseSets
                        .groupBy { it.dateKey }
                        .entries
                        .sortedBy { it.key }
                        .map { (dateKey, daySets) ->
                            ExerciseProgressPoint(
                                dateKey = dateKey,
                                maxWeightKg = daySets.maxOf { it.weightKg },
                                estimated1RmKg = daySets.maxOf {
                                    FitnessCalculator.estimateOneRepMax(it.weightKg, it.reps)
                                }
                            )
                        }
                    ExerciseStats(
                        exerciseName = name,
                        muscleGroup = exerciseSets.first().muscleGroup,
                        targetMuscles = meta?.targetMuscles.orEmpty(),
                        totalSets = exerciseSets.size,
                        maxWeightKg = maxWeight,
                        bestEstimated1RmKg = best1Rm,
                        maxSingleSetVolumeKg = maxVolume,
                        lastPerformedDate = lastDate,
                        trend = trend
                    )
                }
                .sortedByDescending { it.totalSets }
        }
    }
}
