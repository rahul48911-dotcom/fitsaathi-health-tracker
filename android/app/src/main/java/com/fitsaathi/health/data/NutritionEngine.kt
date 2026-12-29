package com.fitsaathi.health.data

import com.fitsaathi.health.model.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object NutritionEngine {

    val foods: List<FoodItem> = listOf(
        // Eggs & High Protein
        FoodItem("boiled_egg", "Boiled Egg (Ubla Anda)", "egg", null, 78, 6.3, 0.6, 5.3, DietTag.EGG, "Eggs & Protein", listOf("boiled egg", "egg", "eggs", "anda", "ande", "अंडा", "अंडे")),
        FoodItem("egg_white", "Egg White (Safed Anda)", "egg white", null, 17, 3.6, 0.2, 0.1, DietTag.EGG, "Eggs & Protein", listOf("egg white", "safed anda")),
        FoodItem("omelette_2", "Masala Omelette (2 Eggs)", "plate", null, 210, 13.0, 3.0, 16.0, DietTag.EGG, "Eggs & Protein", listOf("omelette", "omlet", "आमलेट")),
        FoodItem("egg_bhurji", "Egg Bhurji (2 Eggs)", "katori", null, 225, 13.5, 5.0, 16.5, DietTag.EGG, "Eggs & Protein", listOf("egg bhurji", "anda bhurji", "bhurji")),
        FoodItem("egg_curry", "Egg Curry (2 Eggs)", "katori", null, 270, 15.0, 9.0, 19.0, DietTag.EGG, "Eggs & Protein", listOf("egg curry", "anda curry")),
        FoodItem("paneer_raw", "Paneer (100g)", "100g", 100, 265, 18.3, 3.4, 20.8, DietTag.VEG, "Eggs & Protein", listOf("paneer", "raw paneer", "पनीर")),
        FoodItem("lowfat_paneer", "Low-Fat Paneer (100g)", "100g", 100, 180, 20.0, 3.5, 9.0, DietTag.VEG, "Eggs & Protein", listOf("low fat paneer", "diet paneer")),
        FoodItem("paneer_bhurji", "Paneer Bhurji", "katori", null, 240, 15.0, 6.0, 17.0, DietTag.VEG, "Eggs & Protein", listOf("paneer bhurji")),
        FoodItem("paneer_tikka", "Paneer Tikka (6 pcs)", "plate", null, 290, 21.0, 8.0, 19.0, DietTag.VEG, "Eggs & Protein", listOf("paneer tikka")),
        FoodItem("soya_chunks", "Soya Chunks (50g dry / 1 bowl)", "bowl", 50, 172, 26.0, 16.0, 0.5, DietTag.VEG, "Eggs & Protein", listOf("soya", "soya chunks", "nutrela", "soybean")),
        FoodItem("tofu", "Tofu (100g)", "100g", 100, 144, 15.5, 3.5, 8.7, DietTag.VEG, "Eggs & Protein", listOf("tofu")),
        FoodItem("whey_protein", "Whey Protein (1 scoop)", "scoop", null, 120, 24.0, 3.0, 1.5, DietTag.VEG, "Eggs & Protein", listOf("whey", "whey protein", "protein shake", "shake")),
        FoodItem("greek_yogurt", "Greek Yogurt / Hung Curd (100g)", "100g", 100, 95, 10.0, 4.0, 4.0, DietTag.VEG, "Eggs & Protein", listOf("greek yogurt", "hung curd", "yogurt")),

        // Dal & Sabzi
        FoodItem("dal_tadka", "Dal Tadka", "katori", null, 180, 9.0, 22.0, 6.0, DietTag.VEG, "Dal & Sabzi", listOf("dal", "daal", "dal tadka", "yellow dal", "दाल")),
        FoodItem("moong_dal", "Moong Dal (Light)", "katori", null, 150, 10.0, 21.0, 3.0, DietTag.VEG, "Dal & Sabzi", listOf("moong dal", "mung dal")),
        FoodItem("rajma", "Rajma Curry", "katori", null, 210, 11.0, 32.0, 4.5, DietTag.VEG, "Dal & Sabzi", listOf("rajma", "राजमा")),
        FoodItem("chole", "Chole / Chana Masala", "katori", null, 240, 11.0, 34.0, 7.0, DietTag.VEG, "Dal & Sabzi", listOf("chole", "chana masala", "छोले")),
        FoodItem("sprouts", "Sprouts / Kala Chana Chaat", "bowl", null, 165, 10.0, 24.0, 3.0, DietTag.VEG, "Dal & Sabzi", listOf("sprouts", "kala chana", "chana chaat")),
        FoodItem("palak_paneer", "Palak Paneer", "katori", null, 255, 13.0, 9.0, 18.5, DietTag.VEG, "Dal & Sabzi", listOf("palak paneer", "saag paneer")),
        FoodItem("mixed_veg", "Mixed Veg Sabzi", "katori", null, 110, 3.0, 12.0, 5.5, DietTag.VEG, "Dal & Sabzi", listOf("sabzi", "sabji", "mix veg")),
        FoodItem("bhindi_lauki", "Bhindi / Lauki Sabzi", "katori", null, 95, 2.5, 10.0, 5.0, DietTag.VEG, "Dal & Sabzi", listOf("bhindi", "lauki", "gobi")),

        // Roti, Rice & Nashta
        FoodItem("roti", "Wheat Roti (Dry)", "roti", null, 104, 3.1, 18.0, 1.8, DietTag.VEG, "Roti & Nashta", listOf("roti", "chapati", "phulka", "रोटी")),
        FoodItem("roti_ghee", "Wheat Roti (with Ghee)", "roti", null, 145, 3.1, 18.0, 6.3, DietTag.VEG, "Roti & Nashta", listOf("ghee roti", "butter roti")),
        FoodItem("millet_roti", "Jowar / Bajra / Ragi Roti", "roti", null, 115, 3.5, 22.0, 1.5, DietTag.VEG, "Roti & Nashta", listOf("jowar roti", "bajra roti", "ragi roti")),
        FoodItem("paratha", "Plain / Aloo Paratha", "paratha", null, 220, 5.0, 28.0, 9.5, DietTag.VEG, "Roti & Nashta", listOf("paratha", "parantha", "aloo paratha")),
        FoodItem("rice", "Steamed White Rice", "katori", null, 195, 4.0, 42.0, 0.5, DietTag.VEG, "Roti & Nashta", listOf("rice", "chawal", "चावल")),
        FoodItem("poha", "Poha (with Peanuts)", "plate", null, 250, 5.5, 40.0, 7.5, DietTag.VEG, "Roti & Nashta", listOf("poha", "पोहा")),
        FoodItem("idli", "Idli (2 pcs + chutney)", "serving", null, 150, 5.0, 28.0, 2.0, DietTag.VEG, "Roti & Nashta", listOf("idli", "idly")),
        FoodItem("dosa", "Plain Dosa", "dosa", null, 170, 4.5, 29.0, 4.0, DietTag.VEG, "Roti & Nashta", listOf("dosa")),
        FoodItem("moong_chilla", "Moong Dal Chilla (1 pc)", "pc", null, 120, 7.0, 14.0, 4.0, DietTag.VEG, "Roti & Nashta", listOf("moong chilla", "moong dal chilla", "chilla", "cheela")),
        FoodItem("besan_chilla", "Besan Chilla (1 pc)", "pc", null, 115, 6.0, 13.0, 4.3, DietTag.VEG, "Roti & Nashta", listOf("besan chilla", "besan cheela")),
        FoodItem("oats_milk", "Oats with Toned Milk", "bowl", null, 310, 13.0, 44.0, 9.0, DietTag.VEG, "Roti & Nashta", listOf("oats", "oatmeal", "daliya")),
        FoodItem("khichdi", "Moong Dal Khichdi", "bowl", null, 235, 8.0, 38.0, 5.5, DietTag.VEG, "Roti & Nashta", listOf("khichdi")),

        // Dairy, Snacks & Fruits
        FoodItem("dahi", "Dahi / Plain Curd", "katori", null, 95, 5.5, 7.0, 5.0, DietTag.VEG, "Dairy & Snacks", listOf("dahi", "curd", "raita", "दही")),
        FoodItem("milk", "Toned Milk (250ml)", "glass", 250, 150, 8.0, 12.0, 7.5, DietTag.VEG, "Dairy & Snacks", listOf("milk", "doodh", "dudh", "दूध")),
        FoodItem("chaas", "Chaas / Buttermilk", "glass", null, 45, 2.5, 4.0, 2.0, DietTag.VEG, "Dairy & Snacks", listOf("chaas", "buttermilk", "lassi")),
        FoodItem("roasted_chana", "Roasted Chana (40g)", "handful", 40, 145, 8.0, 22.0, 2.5, DietTag.VEG, "Dairy & Snacks", listOf("roasted chana", "bhuna chana", "chana")),
        FoodItem("makhana", "Roasted Makhana (30g)", "bowl", 30, 115, 3.0, 21.0, 1.8, DietTag.VEG, "Dairy & Snacks", listOf("makhana")),
        FoodItem("almonds", "Almonds / Badam (10 pcs)", "serving", null, 70, 2.5, 2.5, 6.0, DietTag.VEG, "Dairy & Snacks", listOf("almonds", "badam")),
        FoodItem("banana", "Banana (Kela)", "pc", null, 105, 1.3, 27.0, 0.4, DietTag.VEG, "Dairy & Snacks", listOf("banana", "kela", "केला")),
        FoodItem("apple", "Apple (Seb)", "pc", null, 95, 0.5, 25.0, 0.3, DietTag.VEG, "Dairy & Snacks", listOf("apple", "seb")),
        FoodItem("salad", "Green Salad", "bowl", null, 45, 1.8, 9.0, 0.3, DietTag.VEG, "Dairy & Snacks", listOf("salad", "cucumber", "kheera")),
        FoodItem("chai", "Masala Chai (Less Sugar)", "cup", null, 65, 2.2, 8.0, 2.6, DietTag.VEG, "Dairy & Snacks", listOf("chai", "tea", "चाय")),

        // Occasional Non-Veg
        FoodItem("chicken_breast", "Grilled Chicken Breast (150g)", "150g", 150, 248, 46.5, 0.0, 5.4, DietTag.NON_VEG, "Occasional Non-Veg", listOf("chicken breast", "grilled chicken", "chicken", "चिकन")),
        FoodItem("chicken_tikka", "Chicken Tikka (6 pcs)", "plate", 150, 255, 34.0, 5.0, 11.0, DietTag.NON_VEG, "Occasional Non-Veg", listOf("chicken tikka", "tandoori chicken")),
        FoodItem("grilled_fish", "Grilled Fish / Rohu (150g)", "150g", 150, 210, 32.0, 0.0, 8.5, DietTag.NON_VEG, "Occasional Non-Veg", listOf("fish", "machli"))
    )

    val samplePhotoPresets: List<Pair<String, List<ParsedFood>>> = listOf(
        "Egg Bhurji + 2 Roti + Dahi" to listOf(
            ParsedFood("Egg Bhurji (2 Eggs)", "1 katori", 225, 13.5, 5.0, 16.5, DietTag.EGG),
            ParsedFood("Wheat Roti (Dry)", "2 roti", 208, 6.2, 36.0, 3.6, DietTag.VEG),
            ParsedFood("Dahi / Plain Curd", "1 katori", 95, 5.5, 7.0, 5.0, DietTag.VEG)
        ),
        "Paneer Bhurji + Dal + Salad" to listOf(
            ParsedFood("Paneer Bhurji", "1 katori", 240, 15.0, 6.0, 17.0, DietTag.VEG),
            ParsedFood("Moong Dal (Light)", "1 katori", 150, 10.0, 21.0, 3.0, DietTag.VEG),
            ParsedFood("Green Salad", "1 bowl", 45, 1.8, 9.0, 0.3, DietTag.VEG)
        ),
        "Soya Chunks + Rice + Chaas" to listOf(
            ParsedFood("Soya Chunks (50g dry)", "1 bowl", 172, 26.0, 16.0, 0.5, DietTag.VEG),
            ParsedFood("Steamed White Rice", "1 katori", 195, 4.0, 42.0, 0.5, DietTag.VEG),
            ParsedFood("Chaas / Buttermilk", "1 glass", 45, 2.5, 4.0, 2.0, DietTag.VEG)
        )
    )

    fun calculateTargets(profile: UserProfile): CalculatedTargets {
        val heightCm = profile.heightCm
        val bmr = (10.0 * profile.currentWeightKg + 6.25 * heightCm - 5.0 * profile.age +
            if (profile.isFemale) -161.0 else 5.0).roundToInt()

        val maintenance = (bmr * profile.activityLevel.factor).roundToInt()
        val rawDeficit = (profile.weeklyLossKg * 1100.0).roundToInt()
        val floor = if (profile.isFemale) 1200 else 1500
        val calorieTarget = max(floor, maintenance - rawDeficit)
        val actualDeficit = max(0, maintenance - calorieTarget)

        val refWeight = min(profile.currentWeightKg, profile.targetWeightKg)
        val proteinTarget = (refWeight * profile.proteinPerKgTarget).roundToInt()
        val fatTarget = ((calorieTarget * 0.25) / 9.0).roundToInt()
        val carbCal = max(200, calorieTarget - (proteinTarget * 4) - (fatTarget * 9))
        val carbTarget = (carbCal / 4.0).roundToInt()

        val hm = heightCm / 100.0
        val currentBmi = ((profile.currentWeightKg / (hm * hm)) * 10.0).roundToInt() / 10.0
        val targetBmi = ((profile.targetWeightKg / (hm * hm)) * 10.0).roundToInt() / 10.0
        val kgToLose = max(0.0, profile.currentWeightKg - profile.targetWeightKg)
        val weeks = if (actualDeficit > 0 && kgToLose > 0) {
            ceil((kgToLose * 7700.0) / (actualDeficit * 7.0)).toInt()
        } else 0

        val waterGoal = ((profile.currentWeightKg * 35.0) / 100.0).roundToInt() * 100

        return CalculatedTargets(
            bmr = bmr,
            maintenanceCalories = maintenance,
            calorieTarget = calorieTarget,
            dailyDeficit = actualDeficit,
            proteinTargetG = proteinTarget,
            carbTargetG = carbTarget,
            fatTargetG = fatTarget,
            currentBmi = currentBmi,
            targetBmi = targetBmi,
            weeksToGoal = weeks,
            waterGoalMl = waterGoal
        )
    }

    private val wordNums = mapOf(
        "aadha" to 0.5, "adha" to 0.5, "half" to 0.5, "आधा" to 0.5,
        "ek" to 1.0, "one" to 1.0, "a" to 1.0, "एक" to 1.0,
        "dedh" to 1.5, "डेढ़" to 1.5,
        "do" to 2.0, "two" to 2.0, "दो" to 2.0,
        "dhai" to 2.5, "ढाई" to 2.5,
        "teen" to 3.0, "three" to 3.0, "तीन" to 3.0,
        "char" to 4.0, "chaar" to 4.0, "four" to 4.0, "चार" to 4.0,
        "paanch" to 5.0, "panch" to 5.0, "five" to 5.0, "पांच" to 5.0,
        "chhe" to 6.0, "six" to 6.0
    )

    fun parseVoiceCommand(rawText: String): List<ParsedFood> {
        if (rawText.isBlank()) return emptyList()
        val normalized = rawText.lowercase()
            .replace(Regex("\\b(aur|and|with|plus)\\b|और|[,;&+]"), "|")
            .replace(Regex("\\b(maine|aaj|subah|dopahar|raat|ko|khaya|khai|piya|liya)\\b"), " ")

        val gramsRegex = Regex("(\\d+(?:\\.\\d+)?)\\s*(g|gm|gms|gram|grams|ml|ग्राम)")
        val numberRegex = Regex("\\b(\\d+(?:\\.\\d+)?)\\b")

        val results = mutableListOf<ParsedFood>()
        for (seg in normalized.split("|").map { it.trim() }.filter { it.isNotEmpty() }) {
            val gMatch = gramsRegex.find(seg)
            val grams = gMatch?.groupValues?.get(1)?.toDoubleOrNull()
            val explicitQty = if (grams == null) {
                numberRegex.find(seg)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: seg.split(Regex("\\s+")).firstNotNullOfOrNull { wordNums[it] }
            } else null

            var bestFood: FoodItem? = null
            var bestLen = 0
            for (food in foods) {
                for (alias in food.aliases) {
                    if (seg.contains(alias.lowercase()) && alias.length > bestLen) {
                        bestFood = food
                        bestLen = alias.length
                    }
                }
            }

            if (bestFood != null) {
                val baseG = bestFood.baseGrams
                val qty = when {
                    grams != null && baseG != null -> grams / baseG
                    grams != null -> max(0.5, grams / 150.0)
                    explicitQty != null -> explicitQty
                    else -> 1.0
                }.coerceIn(0.25, 20.0)

                val portion = if (grams != null) "${grams.roundToInt()}g/ml" else "${formatQty(qty)} ${bestFood.unit}"
                results.add(
                    ParsedFood(
                        name = bestFood.name,
                        portion = portion,
                        calories = (bestFood.calories * qty).roundToInt(),
                        protein = ((bestFood.protein * qty) * 10.0).roundToInt() / 10.0,
                        carbs = ((bestFood.carbs * qty) * 10.0).roundToInt() / 10.0,
                        fat = ((bestFood.fat * qty) * 10.0).roundToInt() / 10.0,
                        dietTag = bestFood.dietTag
                    )
                )
            }
        }
        return results
    }

    private fun formatQty(q: Double): String = if (q % 1.0 == 0.0) q.toInt().toString() else q.toString()
}
