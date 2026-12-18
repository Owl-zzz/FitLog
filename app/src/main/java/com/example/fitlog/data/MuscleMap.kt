package com.example.fitlog.data

enum class MuscleRegion(val label: String) {
    CHEST("胸部"),
    SHOULDER_FRONT("三角肌前束"),
    SHOULDER_SIDE("三角肌中束"),
    SHOULDER_REAR("三角肌后束"),
    BICEPS("肱二头肌"),
    TRICEPS("肱三头肌"),
    FOREARMS("前臂"),
    ABS("腹部核心"),
    TRAPS("斜方肌"),
    LATS("背阔肌"),
    MID_BACK("中下背/竖脊肌"),
    GLUTES("臀部"),
    QUADS("股四头肌"),
    HAMSTRINGS("腘绳肌"),
    CALVES("小腿")
}

data class MuscleActivation(
    val primary: Set<MuscleRegion>,
    val secondary: Set<MuscleRegion>,
    val primaryLabels: List<String>,
    val secondaryLabels: List<String>
)

object MuscleMapResolver {
    fun resolve(targetMuscles: String, muscleGroup: String): MuscleActivation {
        val parts = targetMuscles
            .split("、", ",", "，", "/", "；", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val primary = linkedSetOf<MuscleRegion>()
        val secondary = linkedSetOf<MuscleRegion>()
        val primaryLabels = mutableListOf<String>()
        val secondaryLabels = mutableListOf<String>()

        parts.forEachIndexed { index, part ->
            val matched = matchRegions(part)
            if (index == 0) {
                primary.addAll(matched)
                primaryLabels.add(part)
            } else {
                secondary.addAll(matched.filter { it !in primary })
                secondaryLabels.add(part)
            }
        }

        // Fallback to broad muscleGroup if no specific anatomical keyword matched
        if (primary.isEmpty()) {
            val fallback = matchGroupFallback(muscleGroup)
            primary.addAll(fallback)
            if (primaryLabels.isEmpty() && muscleGroup.isNotBlank()) {
                primaryLabels.add(muscleGroup)
            }
        }

        // Ensure secondary never overlaps primary
        secondary.removeAll(primary)

        return MuscleActivation(
            primary = primary,
            secondary = secondary,
            primaryLabels = primaryLabels,
            secondaryLabels = secondaryLabels
        )
    }

    private fun matchRegions(text: String): Set<MuscleRegion> {
        val result = linkedSetOf<MuscleRegion>()
        val t = text.lowercase()

        if ("胸" in t) result.add(MuscleRegion.CHEST)
        if ("前束" in t) result.add(MuscleRegion.SHOULDER_FRONT)
        if ("中束" in t && "胸" !in t) result.add(MuscleRegion.SHOULDER_SIDE)
        if ("后束" in t) result.add(MuscleRegion.SHOULDER_REAR)
        if ("肩袖" in t) result.add(MuscleRegion.SHOULDER_REAR)
        if ("三角肌" in t && "前束" !in t && "中束" !in t && "后束" !in t) {
            result.add(MuscleRegion.SHOULDER_FRONT)
            result.add(MuscleRegion.SHOULDER_SIDE)
        }
        if ("二头" in t || "肱肌" in t) result.add(MuscleRegion.BICEPS)
        if ("三头" in t) result.add(MuscleRegion.TRICEPS)
        if ("前臂" in t || "小臂" in t) result.add(MuscleRegion.FOREARMS)
        if ("腹" in t || "核心" in t || "髂腰" in t) result.add(MuscleRegion.ABS)
        if ("斜方" in t) result.add(MuscleRegion.TRAPS)
        if ("背阔" in t || "大圆" in t) result.add(MuscleRegion.LATS)
        if ("菱形" in t || "竖脊" in t || "下背" in t || "中背" in t || "腰背" in t) {
            result.add(MuscleRegion.MID_BACK)
        }
        if ("臀" in t) result.add(MuscleRegion.GLUTES)
        if ("股四" in t || "大腿前" in t) result.add(MuscleRegion.QUADS)
        if ("腘绳" in t || "股二" in t || "大腿后" in t) result.add(MuscleRegion.HAMSTRINGS)
        if ("小腿" in t || "腓肠" in t || "比目鱼" in t) result.add(MuscleRegion.CALVES)

        return result
    }

    private fun matchGroupFallback(group: String): Set<MuscleRegion> {
        return when (group.trim()) {
            "胸部" -> setOf(MuscleRegion.CHEST)
            "背部" -> setOf(MuscleRegion.LATS, MuscleRegion.MID_BACK)
            "腿部" -> setOf(MuscleRegion.QUADS, MuscleRegion.GLUTES, MuscleRegion.HAMSTRINGS)
            "肩部" -> setOf(MuscleRegion.SHOULDER_FRONT, MuscleRegion.SHOULDER_SIDE)
            "手臂" -> setOf(MuscleRegion.BICEPS, MuscleRegion.TRICEPS)
            "核心" -> setOf(MuscleRegion.ABS)
            else -> emptySet()
        }
    }
}
