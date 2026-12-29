package com.fitsaathi.health.model

enum class DietType(val label: String) {
    EGGETARIAN("Eggetarian (Veg + Egg, occasional Non-Veg)"),
    VEG("Pure Veg"),
    NON_VEG("Non-Veg")
}

enum class DietTag(val badge: String) {
    VEG("VEG"),
    EGG("EGG"),
    NON_VEG("OCCASIONAL")
}

enum class ActivityLevel(val factor: Double, val label: String) {
    SEDENTARY(1.2, "Desk Job (<4k steps)"),
    LIGHT(1.375, "Light Active (5k-8k steps)"),
    MODERATE(1.55, "Moderate Active (8k-11k steps)"),
    ACTIVE(1.725, "Very Active (Daily heavy workout)")
}

enum class MealType(val label: String) {
    NASHTA("Nashta"),
    LUNCH("Lunch"),
    SNACK("Snack"),
    DINNER("Dinner")
}

data class UserProfile(
    val age: Int = 42,
    val isFemale: Boolean = false,
    val heightFt: Int = 5,
    val heightIn: Double = 10.5,
    val currentWeightKg: Double = 92.0,
    val targetWeightKg: Double = 85.0,
    val dietType: DietType = DietType.EGGETARIAN,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val weeklyLossKg: Double = 0.5,
    val proteinPerKgTarget: Double = 1.6,
    val stepGoal: Int = 8000,
    val includeWatchCalories: Boolean = false,
    val geminiApiKey: String = ""
) {
    val heightCm: Double
        get() = ((heightFt * 12.0) + heightIn) * 2.54
}

data class CalculatedTargets(
    val bmr: Int,
    val maintenanceCalories: Int,
    val calorieTarget: Int,
    val dailyDeficit: Int,
    val proteinTargetG: Int,
    val carbTargetG: Int,
    val fatTargetG: Int,
    val currentBmi: Double,
    val targetBmi: Double,
    val weeksToGoal: Int,
    val waterGoalMl: Int
)

data class FoodItem(
    val id: String,
    val name: String,
    val unit: String,
    val baseGrams: Int? = null,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val dietTag: DietTag,
    val category: String,
    val aliases: List<String>
)

data class ParsedFood(
    val name: String,
    val portion: String,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val dietTag: DietTag = DietTag.VEG
)

data class MealLog(
    val id: String,
    val date: String,
    val mealType: MealType,
    val name: String,
    val portion: String,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val dietTag: DietTag,
    val source: String // voice, photo, search, manual
)

data class DailyActivity(
    val date: String,
    val steps: Long = 0L,
    val activeCalories: Int = 0,
    val distanceKm: Double = 0.0,
    val waterMl: Int = 0,
    val source: String = "Manual"
)

data class WeightEntry(
    val date: String,
    val kg: Double
)
