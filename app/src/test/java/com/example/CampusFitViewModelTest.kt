package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CampusFitRepository
import com.example.model.ActivityType
import com.example.model.CampusDate
import com.example.model.DEFAULT_DAILY_GOAL_MINUTES
import com.example.model.MinutesValidationResult
import com.example.model.validateMinutesInput
import com.example.ui.CampusFitViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampusFitViewModelTest {

    private lateinit var context: Context
    private lateinit var repository: CampusFitRepository
    private var fakeToday = CampusDate(2026, 12, 31)
    private var fakeNow = 1_798_700_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        repository = CampusFitRepository.fromContext(context)
        fakeToday = CampusDate(2026, 12, 31)
        fakeNow = 1_798_700_000_000L
    }

    private fun createViewModel(): CampusFitViewModel {
        return CampusFitViewModel(
            repository = repository,
            todayProvider = { fakeToday },
            nowMillisProvider = { fakeNow++ }
        )
    }

    @Test
    fun `starts empty with 30 minute demo goal`() {
        val vm = createViewModel()
        val state = vm.uiState.value
        assertEquals(DEFAULT_DAILY_GOAL_MINUTES, state.dailyGoalMinutes)
        assertEquals(0, state.todayActiveMinutes)
        assertEquals(0f, state.todayProgressFraction, 0.0001f)
        assertEquals(0, state.todayWaterMl)
        assertFalse(state.canUndoWaterToday)
        assertTrue(state.todayActivities.isEmpty())
        assertEquals(7, state.weekDays.size)
        assertEquals(0, state.weeklyActiveMinutes)
    }

    @Test
    fun `walking 12 plus badminton 18 reaches 30 and deleting walk leaves 18`() {
        val vm = createViewModel()

        val walkResult = vm.addActivity(ActivityType.WALKING, "12")
        val badmintonResult = vm.addActivity(ActivityType.BADMINTON, "18")

        assertTrue(walkResult is MinutesValidationResult.Valid)
        assertTrue(badmintonResult is MinutesValidationResult.Valid)
        assertEquals(30, vm.uiState.value.todayActiveMinutes)
        assertEquals(1f, vm.uiState.value.todayProgressFraction, 0.0001f)
        assertEquals(2, vm.uiState.value.todayActivities.size)

        val walkEntry = vm.uiState.value.todayActivities.first { it.type == ActivityType.WALKING }
        vm.deleteActivity(walkEntry.id)

        assertEquals(18, vm.uiState.value.todayActiveMinutes)
        assertEquals(0.6f, vm.uiState.value.todayProgressFraction, 0.0001f)
        assertEquals(1, vm.uiState.value.todayActivities.size)

        // Undo restores the deleted walking entry.
        vm.undoLastDeletedActivity()
        assertEquals(30, vm.uiState.value.todayActiveMinutes)
        assertEquals(2, vm.uiState.value.todayActivities.size)
    }

    @Test
    fun `two water taps then undo leaves 250 mL`() {
        val vm = createViewModel()

        vm.addWater250Ml()
        vm.addWater250Ml()
        assertEquals(500, vm.uiState.value.todayWaterMl)
        assertTrue(vm.uiState.value.canUndoWaterToday)

        vm.undoLastWaterToday()
        assertEquals(250, vm.uiState.value.todayWaterMl)
        assertTrue(vm.uiState.value.canUndoWaterToday)

        vm.undoLastWaterToday()
        assertEquals(0, vm.uiState.value.todayWaterMl)
        assertFalse(vm.uiState.value.canUndoWaterToday)
    }

    @Test
    fun `ring progress caps at 100 percent while keeping actual total above goal`() {
        val vm = createViewModel()
        vm.addActivity(ActivityType.GYM, "45")
        val state = vm.uiState.value
        assertEquals(45, state.todayActiveMinutes)
        assertEquals(1f, state.todayProgressFraction, 0.0001f)
    }

    @Test
    fun `minutes validator rejects invalid inputs and accepts boundary values`() {
        assertEquals(MinutesValidationResult.InvalidEmpty, validateMinutesInput(""))
        assertEquals(MinutesValidationResult.InvalidEmpty, validateMinutesInput("   "))
        assertEquals(MinutesValidationResult.InvalidFormat, validateMinutesInput("12.5"))
        assertEquals(MinutesValidationResult.InvalidFormat, validateMinutesInput("-5"))
        assertEquals(MinutesValidationResult.InvalidFormat, validateMinutesInput("abc"))
        assertEquals(MinutesValidationResult.OutOfRange, validateMinutesInput("0"))
        assertEquals(MinutesValidationResult.OutOfRange, validateMinutesInput("1441"))
        assertEquals(MinutesValidationResult.Valid(1), validateMinutesInput("1"))
        assertEquals(MinutesValidationResult.Valid(1440), validateMinutesInput(" 1440 "))
    }

    @Test
    fun `data persists across repository relaunch and derives weekly totals`() {
        val firstVm = createViewModel()
        // Log on yesterday
        fakeToday = CampusDate(2026, 12, 30)
        firstVm.refreshDate()
        firstVm.addActivity(ActivityType.CYCLING, "20")
        firstVm.addWater250Ml()

        // Log on today
        fakeToday = CampusDate(2026, 12, 31)
        firstVm.refreshDate()
        firstVm.addActivity(ActivityType.WALKING, "12")
        firstVm.updateDailyGoal("40")

        // Simulate app relaunch with new repository & ViewModel instance
        val relaunchedRepo = CampusFitRepository.fromContext(context)
        val relaunchedVm = CampusFitViewModel(
            repository = relaunchedRepo,
            todayProvider = { fakeToday },
            nowMillisProvider = { fakeNow++ }
        )

        val state = relaunchedVm.uiState.value
        assertEquals(40, state.dailyGoalMinutes)
        assertEquals(12, state.todayActiveMinutes)
        assertEquals(32, state.weeklyActiveMinutes)
        assertEquals(250, state.weeklyWaterMl)
        assertEquals(7, state.weekDays.size)
        assertEquals(0, state.weekDays.first().activeMinutes)

        // Select yesterday and confirm its entries and water total
        val yesterdayKey = CampusDate(2026, 12, 30).toKey()
        relaunchedVm.selectWeekDay(yesterdayKey)
        val selected = relaunchedVm.uiState.value.selectedDaySummary!!
        assertEquals(20, selected.activeMinutes)
        assertEquals(250, selected.waterMl)
        assertEquals(1, selected.activities.size)
    }

    @Test
    fun `refreshDate rolls today forward at midnight`() {
        val vm = createViewModel()
        vm.addActivity(ActivityType.WALKING, "15")
        assertEquals(15, vm.uiState.value.todayActiveMinutes)

        fakeToday = CampusDate(2027, 1, 1)
        vm.refreshDate()

        val state = vm.uiState.value
        assertEquals(CampusDate(2027, 1, 1), state.today)
        assertEquals(0, state.todayActiveMinutes)
        assertEquals(15, state.weeklyActiveMinutes)
        assertEquals(CampusDate(2027, 1, 1), state.weekDays.last().date)
    }

    @Test
    fun `clearAllData removes all entries and resets daily goal to 30`() {
        val vm = createViewModel()
        vm.addActivity(ActivityType.BADMINTON, "25")
        vm.addWater250Ml()
        vm.updateDailyGoal("60")

        vm.clearAllData()

        val state = vm.uiState.value
        assertEquals(30, state.dailyGoalMinutes)
        assertEquals(0, state.todayActiveMinutes)
        assertEquals(0, state.todayWaterMl)
        assertEquals(0, state.weeklyActiveMinutes)
        assertTrue(state.todayActivities.isEmpty())
    }
}
