package com.fitsaathi.health.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.fitsaathi.health.model.*
import java.time.LocalDate
import java.util.UUID

class LocalDatabase(context: Context) : SQLiteOpenHelper(context, "fitsaathi.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE profile (
                id INTEGER PRIMARY KEY,
                age INTEGER,
                is_female INTEGER,
                height_ft INTEGER,
                height_in REAL,
                current_weight REAL,
                target_weight REAL,
                diet_type TEXT,
                activity_level TEXT,
                weekly_loss REAL,
                protein_per_kg REAL,
                step_goal INTEGER,
                include_watch_cal INTEGER,
                gemini_api_key TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE meals (
                id TEXT PRIMARY KEY,
                date TEXT,
                meal_type TEXT,
                name TEXT,
                portion TEXT,
                calories INTEGER,
                protein REAL,
                carbs REAL,
                fat REAL,
                diet_tag TEXT,
                source TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE activity (
                date TEXT PRIMARY KEY,
                steps INTEGER,
                active_calories INTEGER,
                distance_km REAL,
                water_ml INTEGER,
                source TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE weights (
                date TEXT PRIMARY KEY,
                kg REAL
            )
            """.trimIndent()
        )
        seedDefaults(db)
    }

    private fun seedDefaults(db: SQLiteDatabase) {
        val today = LocalDate.now().toString()
        val p = UserProfile()
        db.insert("profile", null, profileToValues(p))

        // Sample starter meals for today
        val starterMeals = listOf(
            MealLog(UUID.randomUUID().toString(), today, MealType.NASHTA, "Boiled Egg (Ubla Anda)", "2 eggs", 156, 12.6, 1.2, 10.6, DietTag.EGG, "voice"),
            MealLog(UUID.randomUUID().toString(), today, MealType.NASHTA, "Moong Dal Chilla (2 pcs)", "2 pcs", 240, 14.0, 28.0, 8.0, DietTag.VEG, "photo"),
            MealLog(UUID.randomUUID().toString(), today, MealType.LUNCH, "Paneer Bhurji", "1 katori", 240, 15.0, 6.0, 17.0, DietTag.VEG, "search"),
            MealLog(UUID.randomUUID().toString(), today, MealType.LUNCH, "Wheat Roti (Dry)", "2 roti", 208, 6.2, 36.0, 3.6, DietTag.VEG, "search")
        )
        starterMeals.forEach { db.insert("meals", null, mealToValues(it)) }

        // Initial weight trajectory
        val seedWeights = listOf(
            WeightEntry(LocalDate.now().minusDays(21).toString(), 93.4),
            WeightEntry(LocalDate.now().minusDays(14).toString(), 92.9),
            WeightEntry(LocalDate.now().minusDays(7).toString(), 92.4),
            WeightEntry(today, 92.0)
        )
        seedWeights.forEach {
            val cv = ContentValues().apply {
                put("date", it.date)
                put("kg", it.kg)
            }
            db.insert("weights", null, cv)
        }

        // Seed today activity placeholder until Health Connect sync runs
        val actCv = ContentValues().apply {
            put("date", today)
            put("steps", 5480L)
            put("active_calories", 246)
            put("distance_km", 4.2)
            put("water_ml", 1500)
            put("source", "Demo — Sync Watch")
        }
        db.insert("activity", null, actCv)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    private fun profileToValues(p: UserProfile) = ContentValues().apply {
        put("id", 1)
        put("age", p.age)
        put("is_female", if (p.isFemale) 1 else 0)
        put("height_ft", p.heightFt)
        put("height_in", p.heightIn)
        put("current_weight", p.currentWeightKg)
        put("target_weight", p.targetWeightKg)
        put("diet_type", p.dietType.name)
        put("activity_level", p.activityLevel.name)
        put("weekly_loss", p.weeklyLossKg)
        put("protein_per_kg", p.proteinPerKgTarget)
        put("step_goal", p.stepGoal)
        put("include_watch_cal", if (p.includeWatchCalories) 1 else 0)
        put("gemini_api_key", p.geminiApiKey)
    }

    private fun mealToValues(m: MealLog) = ContentValues().apply {
        put("id", m.id)
        put("date", m.date)
        put("meal_type", m.mealType.name)
        put("name", m.name)
        put("portion", m.portion)
        put("calories", m.calories)
        put("protein", m.protein)
        put("carbs", m.carbs)
        put("fat", m.fat)
        put("diet_tag", m.dietTag.name)
        put("source", m.source)
    }

    fun getProfile(): UserProfile {
        readableDatabase.rawQuery("SELECT * FROM profile WHERE id = 1", null).use { c ->
            if (!c.moveToFirst()) return UserProfile()
            return UserProfile(
                age = c.getInt(c.getColumnIndexOrThrow("age")),
                isFemale = c.getInt(c.getColumnIndexOrThrow("is_female")) == 1,
                heightFt = c.getInt(c.getColumnIndexOrThrow("height_ft")),
                heightIn = c.getDouble(c.getColumnIndexOrThrow("height_in")),
                currentWeightKg = c.getDouble(c.getColumnIndexOrThrow("current_weight")),
                targetWeightKg = c.getDouble(c.getColumnIndexOrThrow("target_weight")),
                dietType = runCatching { DietType.valueOf(c.getString(c.getColumnIndexOrThrow("diet_type"))) }.getOrDefault(DietType.EGGETARIAN),
                activityLevel = runCatching { ActivityLevel.valueOf(c.getString(c.getColumnIndexOrThrow("activity_level"))) }.getOrDefault(ActivityLevel.LIGHT),
                weeklyLossKg = c.getDouble(c.getColumnIndexOrThrow("weekly_loss")),
                proteinPerKgTarget = c.getDouble(c.getColumnIndexOrThrow("protein_per_kg")),
                stepGoal = c.getInt(c.getColumnIndexOrThrow("step_goal")),
                includeWatchCalories = c.getInt(c.getColumnIndexOrThrow("include_watch_cal")) == 1,
                geminiApiKey = c.getString(c.getColumnIndexOrThrow("gemini_api_key")) ?: ""
            )
        }
    }

    fun saveProfile(profile: UserProfile) {
        writableDatabase.insertWithOnConflict("profile", null, profileToValues(profile), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getMealsForDate(date: String): List<MealLog> {
        val list = mutableListOf<MealLog>()
        readableDatabase.rawQuery("SELECT * FROM meals WHERE date = ? ORDER BY rowid DESC", arrayOf(date)).use { c ->
            while (c.moveToNext()) {
                list.add(
                    MealLog(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        mealType = runCatching { MealType.valueOf(c.getString(c.getColumnIndexOrThrow("meal_type"))) }.getOrDefault(MealType.NASHTA),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        portion = c.getString(c.getColumnIndexOrThrow("portion")),
                        calories = c.getInt(c.getColumnIndexOrThrow("calories")),
                        protein = c.getDouble(c.getColumnIndexOrThrow("protein")),
                        carbs = c.getDouble(c.getColumnIndexOrThrow("carbs")),
                        fat = c.getDouble(c.getColumnIndexOrThrow("fat")),
                        dietTag = runCatching { DietTag.valueOf(c.getString(c.getColumnIndexOrThrow("diet_tag"))) }.getOrDefault(DietTag.VEG),
                        source = c.getString(c.getColumnIndexOrThrow("source"))
                    )
                )
            }
        }
        return list
    }

    fun insertMeal(meal: MealLog) {
        writableDatabase.insertWithOnConflict("meals", null, mealToValues(meal), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteMeal(id: String) {
        writableDatabase.delete("meals", "id = ?", arrayOf(id))
    }

    fun getActivity(date: String): DailyActivity {
        readableDatabase.rawQuery("SELECT * FROM activity WHERE date = ?", arrayOf(date)).use { c ->
            if (!c.moveToFirst()) return DailyActivity(date = date)
            return DailyActivity(
                date = c.getString(c.getColumnIndexOrThrow("date")),
                steps = c.getLong(c.getColumnIndexOrThrow("steps")),
                activeCalories = c.getInt(c.getColumnIndexOrThrow("active_calories")),
                distanceKm = c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                waterMl = c.getInt(c.getColumnIndexOrThrow("water_ml")),
                source = c.getString(c.getColumnIndexOrThrow("source"))
            )
        }
    }

    fun saveActivity(act: DailyActivity) {
        val cv = ContentValues().apply {
            put("date", act.date)
            put("steps", act.steps)
            put("active_calories", act.activeCalories)
            put("distance_km", act.distanceKm)
            put("water_ml", act.waterMl)
            put("source", act.source)
        }
        writableDatabase.insertWithOnConflict("activity", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getWeights(): List<WeightEntry> {
        val list = mutableListOf<WeightEntry>()
        readableDatabase.rawQuery("SELECT * FROM weights ORDER BY date ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(WeightEntry(c.getString(0), c.getDouble(1)))
            }
        }
        return list
    }

    fun saveWeight(entry: WeightEntry) {
        val cv = ContentValues().apply {
            put("date", entry.date)
            put("kg", entry.kg)
        }
        writableDatabase.insertWithOnConflict("weights", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }
}
