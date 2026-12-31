package com.example.model

import androidx.annotation.StringRes
import com.example.R

const val DEFAULT_DAILY_GOAL_MINUTES = 30
const val MIN_MINUTES = 1
const val MAX_MINUTES = 1440
const val WATER_STEP_ML = 250

enum class ActivityType(
    val storageKey: String,
    @param:StringRes val labelRes: Int
) {
    WALKING("walking", R.string.activity_walking),
    CYCLING("cycling", R.string.activity_cycling),
    BADMINTON("badminton", R.string.activity_badminton),
    GYM("gym", R.string.activity_gym),
    OTHER("other", R.string.activity_other);

    companion object {
        fun fromStorageKey(key: String): ActivityType {
            return entries.firstOrNull { it.storageKey == key } ?: OTHER
        }
    }
}

data class ActivityEntry(
    val id: String,
    val dateKey: String,
    val type: ActivityType,
    val minutes: Int,
    val createdAtMillis: Long
)

data class WaterEntry(
    val id: String,
    val dateKey: String,
    val amountMl: Int,
    val createdAtMillis: Long
)

data class CampusFitData(
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val activities: List<ActivityEntry> = emptyList(),
    val waterEntries: List<WaterEntry> = emptyList()
)

data class DaySummary(
    val date: CampusDate,
    val isToday: Boolean,
    val activeMinutes: Int,
    val waterMl: Int,
    val activities: List<ActivityEntry>
)

sealed interface MinutesValidationResult {
    data class Valid(val minutes: Int) : MinutesValidationResult
    data object InvalidEmpty : MinutesValidationResult
    data object InvalidFormat : MinutesValidationResult
    data object OutOfRange : MinutesValidationResult
}

/**
 * Validates whole-minute input strictly in the range [MIN_MINUTES]..[MAX_MINUTES].
 * Rejects blank strings, decimals, signs, letters, and out-of-range integers.
 */
fun validateMinutesInput(raw: String): MinutesValidationResult {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return MinutesValidationResult.InvalidEmpty
    val isWholeNumberPattern = trimmed.all { it.isDigit() }
    if (!isWholeNumberPattern) return MinutesValidationResult.InvalidFormat
    val parsed = trimmed.toIntOrNull() ?: return MinutesValidationResult.OutOfRange
    if (parsed !in MIN_MINUTES..MAX_MINUTES) return MinutesValidationResult.OutOfRange
    return MinutesValidationResult.Valid(parsed)
}
