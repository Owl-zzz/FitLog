package com.example.fitlog.data

import kotlin.math.roundToInt

enum class WeightUnit(val label: String, val step: Double) {
    KG("kg", 2.5),
    LB("lb", 5.0)
}

object FitnessCalculator {
    private const val KG_TO_LB = 2.20462262

    val WEEKDAY_LABELS: List<Pair<Int, String>> = listOf(
        1 to "周一",
        2 to "周二",
        3 to "周三",
        4 to "周四",
        5 to "周五",
        6 to "周六",
        7 to "周日"
    )

    fun parseWeekdays(csv: String): Set<Int> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }

    fun formatWeekdaysCsv(days: Set<Int>): String {
        return days.filter { it in 1..7 }.sorted().joinToString(",")
    }

    fun formatWeekdaysLabel(csv: String): String {
        val days = parseWeekdays(csv)
        if (days.isEmpty()) return "自由安排"
        val map = WEEKDAY_LABELS.toMap()
        return days.sorted().mapNotNull { map[it] }.joinToString("、")
    }

    fun kgToDisplay(weightKg: Double, unit: WeightUnit): Double {
        return when (unit) {
            WeightUnit.KG -> weightKg
            WeightUnit.LB -> weightKg * KG_TO_LB
        }
    }

    fun displayToKg(displayWeight: Double, unit: WeightUnit): Double {
        return when (unit) {
            WeightUnit.KG -> displayWeight
            WeightUnit.LB -> displayWeight / KG_TO_LB
        }
    }

    /** Epley formula for estimated 1RM (returns 0 for invalid inputs). */
    fun estimateOneRepMax(weight: Double, reps: Int): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weight
        return weight * (1.0 + reps / 30.0)
    }

    /** Single set volume = weight * reps. */
    fun setVolume(weight: Double, reps: Int): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        return weight * reps
    }

    /** Format weight cleanly (e.g., 60 -> "60", 62.5 -> "62.5"). */
    fun formatWeight(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", rounded)
        }
    }
}
