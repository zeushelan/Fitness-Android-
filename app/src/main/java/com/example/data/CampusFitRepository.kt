package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.ActivityEntry
import com.example.model.ActivityType
import com.example.model.CampusDate
import com.example.model.CampusFitData
import com.example.model.DEFAULT_DAILY_GOAL_MINUTES
import com.example.model.MAX_MINUTES
import com.example.model.MIN_MINUTES
import com.example.model.WaterEntry
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Stores dated activity entries, dated water entries, and the daily active-minute goal
 * locally in SharedPreferences as JSON. Totals are always derived from entries at runtime.
 */
class CampusFitRepository(
    private val preferences: SharedPreferences
) {

    fun load(): CampusFitData {
        val rawGoal = preferences.getInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_DAILY_GOAL_MINUTES)
        val safeGoal = if (rawGoal in MIN_MINUTES..MAX_MINUTES) rawGoal else DEFAULT_DAILY_GOAL_MINUTES
        val activities = parseActivities(preferences.getString(KEY_ACTIVITIES_JSON, null))
        val waterEntries = parseWaterEntries(preferences.getString(KEY_WATER_JSON, null))
        return CampusFitData(
            dailyGoalMinutes = safeGoal,
            activities = activities,
            waterEntries = waterEntries
        )
    }

    fun save(data: CampusFitData) {
        val safeGoal = if (data.dailyGoalMinutes in MIN_MINUTES..MAX_MINUTES) {
            data.dailyGoalMinutes
        } else {
            DEFAULT_DAILY_GOAL_MINUTES
        }
        preferences.edit()
            .putInt(KEY_DAILY_GOAL_MINUTES, safeGoal)
            .putString(KEY_ACTIVITIES_JSON, encodeActivities(data.activities))
            .putString(KEY_WATER_JSON, encodeWaterEntries(data.waterEntries))
            .apply()
    }

    fun clearAll(): CampusFitData {
        val empty = CampusFitData(
            dailyGoalMinutes = DEFAULT_DAILY_GOAL_MINUTES,
            activities = emptyList(),
            waterEntries = emptyList()
        )
        preferences.edit()
            .remove(KEY_ACTIVITIES_JSON)
            .remove(KEY_WATER_JSON)
            .putInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_DAILY_GOAL_MINUTES)
            .apply()
        return empty
    }

    private fun encodeActivities(entries: List<ActivityEntry>): String {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
                .put(FIELD_ID, entry.id)
                .put(FIELD_DATE_KEY, entry.dateKey)
                .put(FIELD_TYPE, entry.type.storageKey)
                .put(FIELD_MINUTES, entry.minutes)
                .put(FIELD_CREATED_AT, entry.createdAtMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseActivities(rawJson: String?): List<ActivityEntry> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID).takeIf { it.isNotBlank() } ?: continue
                    val dateKey = obj.optString(FIELD_DATE_KEY)
                    if (CampusDate.fromKey(dateKey) == null) continue
                    val minutes = obj.optInt(FIELD_MINUTES, -1)
                    if (minutes !in MIN_MINUTES..MAX_MINUTES) continue
                    val type = ActivityType.fromStorageKey(obj.optString(FIELD_TYPE))
                    val createdAt = obj.optLong(FIELD_CREATED_AT, 0L)
                    add(
                        ActivityEntry(
                            id = id,
                            dateKey = dateKey,
                            type = type,
                            minutes = minutes,
                            createdAtMillis = createdAt
                        )
                    )
                }
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    private fun encodeWaterEntries(entries: List<WaterEntry>): String {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
                .put(FIELD_ID, entry.id)
                .put(FIELD_DATE_KEY, entry.dateKey)
                .put(FIELD_AMOUNT_ML, entry.amountMl)
                .put(FIELD_CREATED_AT, entry.createdAtMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseWaterEntries(rawJson: String?): List<WaterEntry> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID).takeIf { it.isNotBlank() } ?: continue
                    val dateKey = obj.optString(FIELD_DATE_KEY)
                    if (CampusDate.fromKey(dateKey) == null) continue
                    val amountMl = obj.optInt(FIELD_AMOUNT_ML, -1)
                    if (amountMl <= 0) continue
                    val createdAt = obj.optLong(FIELD_CREATED_AT, 0L)
                    add(
                        WaterEntry(
                            id = id,
                            dateKey = dateKey,
                            amountMl = amountMl,
                            createdAtMillis = createdAt
                        )
                    )
                }
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    companion object {
        const val PREFS_NAME = "campus_fit_prefs"
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val KEY_ACTIVITIES_JSON = "activities_json"
        private const val KEY_WATER_JSON = "water_json"

        private const val FIELD_ID = "id"
        private const val FIELD_DATE_KEY = "dateKey"
        private const val FIELD_TYPE = "type"
        private const val FIELD_MINUTES = "minutes"
        private const val FIELD_AMOUNT_ML = "amountMl"
        private const val FIELD_CREATED_AT = "createdAtMillis"

        fun fromContext(context: Context): CampusFitRepository {
            val prefs = context.applicationContext.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            )
            return CampusFitRepository(prefs)
        }
    }
}
