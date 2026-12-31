package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.CampusFitRepository
import com.example.model.ActivityEntry
import com.example.model.ActivityType
import com.example.model.CampusDate
import com.example.model.CampusFitData
import com.example.model.DaySummary
import com.example.model.DEFAULT_DAILY_GOAL_MINUTES
import com.example.model.MinutesValidationResult
import com.example.model.WATER_STEP_ML
import com.example.model.WaterEntry
import com.example.model.validateMinutesInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

sealed interface CampusFitSnackbar {
    data class ActivityDeleted(val id: Long, val entry: ActivityEntry) : CampusFitSnackbar
    data class WaterLogged(val id: Long) : CampusFitSnackbar
    data class WaterUndone(val id: Long) : CampusFitSnackbar
    data class GoalUpdated(val id: Long, val goalMinutes: Int) : CampusFitSnackbar
    data class DataCleared(val id: Long) : CampusFitSnackbar
}

data class CampusFitUiState(
    val today: CampusDate,
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val todayActiveMinutes: Int = 0,
    val todayProgressFraction: Float = 0f,
    val todayWaterMl: Int = 0,
    val canUndoWaterToday: Boolean = false,
    val todayActivities: List<ActivityEntry> = emptyList(),
    val weekDays: List<DaySummary> = emptyList(),
    val weeklyActiveMinutes: Int = 0,
    val weeklyWaterMl: Int = 0,
    val selectedWeekDateKey: String = today.toKey(),
    val snackbar: CampusFitSnackbar? = null
) {
    val selectedDaySummary: DaySummary?
        get() = weekDays.firstOrNull { it.date.toKey() == selectedWeekDateKey } ?: weekDays.lastOrNull()
}

class CampusFitViewModel(
    private val repository: CampusFitRepository,
    private val todayProvider: () -> CampusDate = { CampusDate.today() },
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private var data: CampusFitData = repository.load()
    private var currentToday: CampusDate = todayProvider()
    private var selectedDateKey: String = currentToday.toKey()
    private var lastDeletedActivity: ActivityEntry? = null
    private var nextEventId: Long = 1L

    private val _uiState = MutableStateFlow(buildUiState(snackbar = null))
    val uiState: StateFlow<CampusFitUiState> = _uiState.asStateFlow()

    fun refreshDate() {
        val latestToday = todayProvider()
        if (latestToday != currentToday) {
            val wasViewingPreviousToday = selectedDateKey == currentToday.toKey()
            currentToday = latestToday
            val weekKeys = currentToday.lastSevenDaysEndingHere().map { it.toKey() }.toSet()
            if (wasViewingPreviousToday || selectedDateKey !in weekKeys) {
                selectedDateKey = currentToday.toKey()
            }
            _uiState.value = buildUiState(snackbar = _uiState.value.snackbar)
        }
    }

    fun addActivity(type: ActivityType, rawMinutes: String): MinutesValidationResult {
        val validation = validateMinutesInput(rawMinutes)
        if (validation !is MinutesValidationResult.Valid) return validation

        refreshDate()
        val entry = ActivityEntry(
            id = UUID.randomUUID().toString(),
            dateKey = currentToday.toKey(),
            type = type,
            minutes = validation.minutes,
            createdAtMillis = nowMillisProvider()
        )
        data = data.copy(activities = data.activities + entry)
        repository.save(data)
        _uiState.value = buildUiState(snackbar = null)
        return validation
    }

    fun deleteActivity(entryId: String) {
        val target = data.activities.firstOrNull { it.id == entryId } ?: return
        lastDeletedActivity = target
        data = data.copy(activities = data.activities.filterNot { it.id == entryId })
        repository.save(data)
        _uiState.value = buildUiState(
            snackbar = CampusFitSnackbar.ActivityDeleted(id = nextEventId++, entry = target)
        )
    }

    fun undoLastDeletedActivity() {
        val toRestore = lastDeletedActivity ?: return
        lastDeletedActivity = null
        if (data.activities.any { it.id == toRestore.id }) return
        data = data.copy(activities = data.activities + toRestore)
        repository.save(data)
        _uiState.value = buildUiState(snackbar = null)
    }

    fun addWater250Ml() {
        refreshDate()
        val entry = WaterEntry(
            id = UUID.randomUUID().toString(),
            dateKey = currentToday.toKey(),
            amountMl = WATER_STEP_ML,
            createdAtMillis = nowMillisProvider()
        )
        data = data.copy(waterEntries = data.waterEntries + entry)
        repository.save(data)
        _uiState.value = buildUiState(snackbar = null)
    }

    fun undoLastWaterToday() {
        refreshDate()
        val todayKey = currentToday.toKey()
        val lastTodayIndex = data.waterEntries.indexOfLast { it.dateKey == todayKey }
        if (lastTodayIndex == -1) return
        val updated = data.waterEntries.toMutableList().apply { removeAt(lastTodayIndex) }
        data = data.copy(waterEntries = updated)
        repository.save(data)
        _uiState.value = buildUiState(
            snackbar = CampusFitSnackbar.WaterUndone(id = nextEventId++)
        )
    }

    fun updateDailyGoal(rawMinutes: String): MinutesValidationResult {
        val validation = validateMinutesInput(rawMinutes)
        if (validation !is MinutesValidationResult.Valid) return validation

        data = data.copy(dailyGoalMinutes = validation.minutes)
        repository.save(data)
        _uiState.value = buildUiState(
            snackbar = CampusFitSnackbar.GoalUpdated(
                id = nextEventId++,
                goalMinutes = validation.minutes
            )
        )
        return validation
    }

    fun selectWeekDay(dateKey: String) {
        if (selectedDateKey == dateKey) return
        selectedDateKey = dateKey
        _uiState.value = buildUiState(snackbar = _uiState.value.snackbar)
    }

    fun clearAllData() {
        lastDeletedActivity = null
        currentToday = todayProvider()
        selectedDateKey = currentToday.toKey()
        data = repository.clearAll()
        _uiState.value = buildUiState(
            snackbar = CampusFitSnackbar.DataCleared(id = nextEventId++)
        )
    }

    fun dismissSnackbar() {
        if (_uiState.value.snackbar != null) {
            _uiState.value = _uiState.value.copy(snackbar = null)
        }
    }

    private fun buildUiState(snackbar: CampusFitSnackbar?): CampusFitUiState {
        val todayKey = currentToday.toKey()
        val goal = data.dailyGoalMinutes.coerceAtLeast(1)

        val activitiesByDate = data.activities.groupBy { it.dateKey }
        val waterByDate = data.waterEntries.groupBy { it.dateKey }

        val todayActivities = activitiesByDate[todayKey]
            .orEmpty()
            .sortedByDescending { it.createdAtMillis }
        val todayActiveMinutes = todayActivities.sumOf { it.minutes }
        val todayProgressFraction = (todayActiveMinutes.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

        val todayWaterEntries = waterByDate[todayKey].orEmpty()
        val todayWaterMl = todayWaterEntries.sumOf { it.amountMl }

        val weekDates = currentToday.lastSevenDaysEndingHere()
        val weekDays = weekDates.map { date ->
            val key = date.toKey()
            val dayActivities = activitiesByDate[key]
                .orEmpty()
                .sortedByDescending { it.createdAtMillis }
            val dayWater = waterByDate[key].orEmpty().sumOf { it.amountMl }
            DaySummary(
                date = date,
                isToday = key == todayKey,
                activeMinutes = dayActivities.sumOf { it.minutes },
                waterMl = dayWater,
                activities = dayActivities
            )
        }

        val weeklyActiveMinutes = weekDays.sumOf { it.activeMinutes }
        val weeklyWaterMl = weekDays.sumOf { it.waterMl }

        return CampusFitUiState(
            today = currentToday,
            dailyGoalMinutes = goal,
            todayActiveMinutes = todayActiveMinutes,
            todayProgressFraction = todayProgressFraction,
            todayWaterMl = todayWaterMl,
            canUndoWaterToday = todayWaterEntries.isNotEmpty(),
            todayActivities = todayActivities,
            weekDays = weekDays,
            weeklyActiveMinutes = weeklyActiveMinutes,
            weeklyWaterMl = weeklyWaterMl,
            selectedWeekDateKey = selectedDateKey,
            snackbar = snackbar
        )
    }

    class Factory(
        private val repository: CampusFitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CampusFitViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return CampusFitViewModel(repository = repository) as T
        }
    }
}
