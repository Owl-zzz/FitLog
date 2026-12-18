package com.example.fitlog.ai

import com.example.fitlog.data.FitnessCalculator
import com.example.fitlog.data.PlanItemEntity
import com.example.fitlog.data.WeightUnit
import com.example.fitlog.ui.ActivePlanProgress
import com.example.fitlog.ui.ExerciseDayGroup
import com.example.fitlog.ui.ExerciseStats
import com.example.fitlog.ui.QuickLogDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AiChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val content: String,
    val isError: Boolean = false
)

data class GeneratedPlanDraft(
    val name: String,
    val description: String,
    val weekdays: Set<Int>,
    val items: List<PlanItemEntity>
)

data class PlanGenerationRequest(
    val goal: String,
    val daysPerWeek: Int,
    val equipment: String,
    val extraNotes: String
)

object AiCoachService {

    fun buildWorkoutContextSummary(
        todayDateKey: String,
        unit: WeightUnit,
        draft: QuickLogDraft,
        activePlan: ActivePlanProgress?,
        todayGroups: List<ExerciseDayGroup>,
        stats: List<ExerciseStats>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("【用户当前训练上下文】")
        sb.appendLine("- 日期：$todayDateKey，偏好重量单位：${unit.label}")
        sb.appendLine("- 当前选中动作：${draft.exerciseName}（${draft.muscleGroup}，锻炼部位：${draft.targetMuscles.ifBlank { draft.muscleGroup }}），草稿参数：${draft.weightText}${unit.label} × ${draft.repsText}次")

        if (activePlan != null) {
            sb.appendLine("- 当前执行的计划：${activePlan.plan.name}（已完成 ${activePlan.completedTargetSets}/${activePlan.totalTargetSets} 组）")
            activePlan.items.forEach { ip ->
                sb.appendLine("  * ${ip.item.exerciseName}：已完成 ${ip.completedSets}/${ip.item.targetSets} 组，目标 ${ip.item.targetReps}次")
            }
        } else {
            sb.appendLine("- 当前执行的计划：无（自由训练）")
        }

        if (todayGroups.isNotEmpty()) {
            sb.appendLine("- 今日已记录训练：")
            todayGroups.forEach { g ->
                val setsText = g.sets.joinToString(", ") { s ->
                    val w = FitnessCalculator.formatWeight(FitnessCalculator.kgToDisplay(s.weightKg, unit))
                    val noteSuffix = if (s.note.isNotBlank()) "(${s.note})" else ""
                    "${w}${unit.label}×${s.reps}${noteSuffix}"
                }
                sb.appendLine("  * ${g.exerciseName}：$setsText")
            }
        } else {
            sb.appendLine("- 今日已记录训练：暂无")
        }

        if (stats.isNotEmpty()) {
            sb.appendLine("- 近期个人纪录 (PR，最多列 8 项)：")
            stats.take(8).forEach { st ->
                val maxW = FitnessCalculator.formatWeight(FitnessCalculator.kgToDisplay(st.maxWeightKg, unit))
                val est1Rm = FitnessCalculator.formatWeight(FitnessCalculator.kgToDisplay(st.bestEstimated1RmKg, unit))
                sb.appendLine("  * ${st.exerciseName}：最大 ${maxW}${unit.label}，估算1RM ${est1Rm}${unit.label}，累计 ${st.totalSets} 组")
            }
        }
        return sb.toString().trim()
    }

    suspend fun askCoach(
        config: AiConfig,
        workoutContext: String,
        history: List<AiChatMessage>,
        userQuestion: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在右上角「模型设置」中填写 API Key、模型和接口地址。"))
        }

        val systemPrompt = """
            你是 FitLog 安卓健身 App 内置的专业私人健身教练与运动康复顾问。
            请基于用户的实时训练数据给出简洁、可执行、安全且有针对性的中文建议：
            1. 优先结合用户当前动作、已记录组数重量、历史 PR 与当前计划进度给出具体数字建议（重量、次数、组间休息、动作控制要点）。
            2. 如果用户提到关节不适或疼痛，先提醒降低负荷/调整轨迹并注意安全，不给出医疗诊断。
            3. 回复尽量条理清晰（使用短要点），控制在 250 字以内，方便用户在健身房组间快速阅读。

            $workoutContext
        """.trimIndent()

        val recentHistory = history
            .filter { !it.isError }
            .takeLast(8)

        runCatching {
            when (config.protocol) {
                AiProtocol.GEMINI -> callGemini(
                    config = config,
                    systemPrompt = systemPrompt,
                    messages = recentHistory + AiChatMessage(isUser = true, content = userQuestion),
                    jsonOnly = false
                )

                AiProtocol.OPENAI_COMPAT -> callOpenAiCompat(
                    config = config,
                    systemPrompt = systemPrompt,
                    messages = recentHistory + AiChatMessage(isUser = true, content = userQuestion),
                    jsonOnly = false
                )
            }
        }
    }

    suspend fun generatePlans(
        config: AiConfig,
        request: PlanGenerationRequest,
        existingExerciseNames: List<String>,
        workoutContext: String
    ): Result<List<GeneratedPlanDraft>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「模型设置」中填写 API Key 后再使用 AI 生成计划。"))
        }

        val systemPrompt = """
            你是 FitLog 健身计划架构师。请根据用户需求生成结构化周训练计划，并且**只输出合法 JSON 数组**，不要输出任何解释或额外文字。
            每个计划对象格式如下：
            [
              {
                "name": "推日 · 胸肩三头",
                "description": "简短说明（20字以内）",
                "weekdays": [1, 4],
                "items": [
                  {
                    "exerciseName": "杠铃卧推",
                    "muscleGroup": "胸部",
                    "targetMuscles": "胸大肌中束、三角肌前束、肱三头肌",
                    "targetSets": 4,
                    "targetReps": 8,
                    "targetWeightKg": 60
                  }
                ]
              }
            ]
            规则：
            - muscleGroup 只能从以下 7 个值中选一个："胸部","背部","腿部","肩部","手臂","核心","其他"。
            - targetMuscles 必须写具体解剖部位，用中文顿号「、」分隔，第一项为主发力肌群，后面为协同肌群（用于人体发力图例高亮）。
            - weekdays 是 1(周一) 到 7(周日) 的整数数组，总训练天数需匹配用户的每周天数要求。
            - targetWeightKg 统一以 kg 给出合理参考重量，自重动作填 0。
            - 优先复用用户已有动作库名称：${existingExerciseNames.joinToString("、")}；如需新动作也可补充标准中文动作名。
        """.trimIndent()

        val userPrompt = """
            请为我生成训练计划：
            - 训练目标：${request.goal}
            - 每周训练天数：${request.daysPerWeek} 天
            - 可用器械：${request.equipment}
            - 补充要求：${request.extraNotes.ifBlank { "无特殊限制，安排科学均衡即可" }}

            参考我的近期记录（如有）：
            $workoutContext
        """.trimIndent()

        runCatching {
            val rawText = when (config.protocol) {
                AiProtocol.GEMINI -> callGemini(
                    config = config,
                    systemPrompt = systemPrompt,
                    messages = listOf(AiChatMessage(isUser = true, content = userPrompt)),
                    jsonOnly = true
                )

                AiProtocol.OPENAI_COMPAT -> callOpenAiCompat(
                    config = config,
                    systemPrompt = systemPrompt,
                    messages = listOf(AiChatMessage(isUser = true, content = userPrompt)),
                    jsonOnly = false
                )
            }
            parseGeneratedPlansJson(rawText)
        }
    }

    internal fun parseGeneratedPlansJson(rawText: String): List<GeneratedPlanDraft> {
        val cleaned = extractJsonArray(rawText)
        val array = JSONArray(cleaned)
        val allowedGroups = setOf("胸部", "背部", "腿部", "肩部", "手臂", "核心", "其他")
        val plans = mutableListOf<GeneratedPlanDraft>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val description = obj.optString("description", "").trim()

            val weekdays = mutableSetOf<Int>()
            val wdArr = obj.optJSONArray("weekdays")
            if (wdArr != null) {
                for (w in 0 until wdArr.length()) {
                    val day = wdArr.optInt(w, -1)
                    if (day in 1..7) weekdays.add(day)
                }
            }

            val items = mutableListOf<PlanItemEntity>()
            val itemArr = obj.optJSONArray("items")
            if (itemArr != null) {
                for (j in 0 until itemArr.length()) {
                    val itemObj = itemArr.optJSONObject(j) ?: continue
                    val exName = itemObj.optString("exerciseName", "").trim()
                    if (exName.isEmpty()) continue
                    val rawGroup = itemObj.optString("muscleGroup", "其他").trim()
                    val muscleGroup = if (rawGroup in allowedGroups) rawGroup else "其他"
                    val targetMuscles = itemObj.optString("targetMuscles", "").trim().ifBlank { muscleGroup }
                    val targetSets = itemObj.optInt("targetSets", 4).coerceIn(1, 15)
                    val targetReps = itemObj.optInt("targetReps", 10).coerceIn(1, 100)
                    val targetWeightKg = itemObj.optDouble("targetWeightKg", 0.0)
                        .let { if (it.isNaN() || it < 0.0) 0.0 else it }

                    items.add(
                        PlanItemEntity(
                            planId = 0L,
                            exerciseName = exName,
                            muscleGroup = muscleGroup,
                            targetMuscles = targetMuscles,
                            targetSets = targetSets,
                            targetReps = targetReps,
                            targetWeightKg = targetWeightKg,
                            sortOrder = items.size
                        )
                    )
                }
            }

            if (items.isNotEmpty()) {
                plans.add(
                    GeneratedPlanDraft(
                        name = name,
                        description = description,
                        weekdays = weekdays,
                        items = items
                    )
                )
            }
        }

        if (plans.isEmpty()) {
            throw IllegalArgumentException("模型未返回有效的训练计划结构，请重试。")
        }
        return plans
    }

    internal fun extractJsonArray(rawText: String): String {
        val trimmed = rawText.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('[')
        val end = trimmed.lastIndexOf(']')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        return trimmed
    }

    private fun callOpenAiCompat(
        config: AiConfig,
        systemPrompt: String,
        messages: List<AiChatMessage>,
        jsonOnly: Boolean
    ): String {
        val base = config.baseUrl.trim().trimEnd('/')
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val msgArray = JSONArray()
        msgArray.put(JSONObject().put("role", "system").put("content", systemPrompt))
        messages.forEach { m ->
            msgArray.put(
                JSONObject()
                    .put("role", if (m.isUser) "user" else "assistant")
                    .put("content", m.content)
            )
        }

        val body = JSONObject()
            .put("model", config.model.trim())
            .put("messages", msgArray)
            .put("temperature", if (jsonOnly) 0.3 else 0.7)

        val responseText = postJson(
            urlStr = endpoint,
            headers = mapOf(
                "Authorization" to "Bearer ${config.apiKey.trim()}",
                "Content-Type" to "application/json; charset=utf-8"
            ),
            body = body.toString()
        )

        val root = JSONObject(responseText)
        val choices = root.optJSONArray("choices")
            ?: throw IllegalStateException("接口返回格式异常：缺少 choices 字段")
        if (choices.length() == 0) {
            throw IllegalStateException("模型未返回任何内容")
        }
        val content = choices.getJSONObject(0)
            .optJSONObject("message")
            ?.optString("content", "")
            ?.trim()
            .orEmpty()
        if (content.isEmpty()) {
            throw IllegalStateException("模型返回内容为空")
        }
        return content
    }

    private fun callGemini(
        config: AiConfig,
        systemPrompt: String,
        messages: List<AiChatMessage>,
        jsonOnly: Boolean
    ): String {
        val base = config.baseUrl.trim().trimEnd('/')
        val model = config.model.trim().removePrefix("models/")
        val endpoint = "$base/models/$model:generateContent"

        val contents = JSONArray()
        messages.forEach { m ->
            contents.put(
                JSONObject()
                    .put("role", if (m.isUser) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", m.content)))
            )
        }

        val genConfig = JSONObject().put("temperature", if (jsonOnly) 0.3 else 0.7)
        if (jsonOnly) {
            genConfig.put("responseMimeType", "application/json")
        }

        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put("contents", contents)
            .put("generationConfig", genConfig)

        val responseText = postJson(
            urlStr = endpoint,
            headers = mapOf(
                "x-goog-api-key" to config.apiKey.trim(),
                "Content-Type" to "application/json; charset=utf-8"
            ),
            body = body.toString()
        )

        val root = JSONObject(responseText)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("Gemini 返回异常：缺少 candidates 字段")
        if (candidates.length() == 0) {
            throw IllegalStateException("Gemini 未返回候选回复")
        }
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IllegalStateException("Gemini 返回内容为空")

        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val text = parts.optJSONObject(i)?.optString("text", "").orEmpty()
            if (text.isNotEmpty()) sb.append(text)
        }
        val result = sb.toString().trim()
        if (result.isEmpty()) {
            throw IllegalStateException("Gemini 返回文本为空")
        }
        return result
    }

    private fun postJson(
        urlStr: String,
        headers: Map<String, String>,
        body: String
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }

        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { br -> br.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                val errMsg = extractApiError(text).ifBlank { "HTTP $code 请求失败" }
                throw IllegalStateException("请求失败 ($code)：$errMsg")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun extractApiError(rawError: String): String {
        return try {
            val obj = JSONObject(rawError)
            obj.optJSONObject("error")?.optString("message", "").orEmpty()
                .ifBlank { obj.optString("message", "") }
        } catch (_: Exception) {
            rawError.take(180)
        }
    }
}
