package com.fitsaathi.health.data

import android.graphics.Bitmap
import android.util.Base64
import com.fitsaathi.health.model.DietTag
import com.fitsaathi.health.model.ParsedFood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Optional Gemini Vision client using the user's own API key (entered in Profile tab).
 * Converts meal photos into estimated Hinglish calories, protein, carbs, and fats.
 */
object GeminiVisionService {

    suspend fun analyzeMealPhoto(bitmap: Bitmap, apiKey: String): Result<List<ParsedFood>> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            val b64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val prompt = """
                Aap ek Indian nutrition expert hain. Is food photo ko analyze karo aur sirf valid JSON array return karo (bina markdown ke):
                [{"name":"Food name in Hinglish","portion":"2 roti / 1 katori","calories":180,"protein":9.0,"carbs":22.0,"fat":6.0,"diet":"veg"}]
                diet values: "veg", "egg", or "nonveg".
            """.trimIndent()

            val body = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray()
                        .put(JSONObject().put("text", prompt))
                        .put(JSONObject().put("inline_data", JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", b64))))
                }))
            }

            val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$encodedKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 15000
                readTimeout = 25000
            }

            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                .bufferedReader().use { it.readText() }
            if (code !in 200..299) throw IllegalStateException("Gemini API error $code")

            val root = JSONObject(text)
            val rawOut = root.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val arr = JSONArray(rawOut)
            val items = mutableListOf<ParsedFood>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tag = when (o.optString("diet", "veg").lowercase()) {
                    "egg" -> DietTag.EGG
                    "nonveg" -> DietTag.NON_VEG
                    else -> DietTag.VEG
                }
                items.add(
                    ParsedFood(
                        name = o.optString("name", "Meal Item"),
                        portion = o.optString("portion", "1 serving"),
                        calories = o.optInt("calories", 0),
                        protein = o.optDouble("protein", 0.0),
                        carbs = o.optDouble("carbs", 0.0),
                        fat = o.optDouble("fat", 0.0),
                        dietTag = tag
                    )
                )
            }
            items
        }
    }
}
