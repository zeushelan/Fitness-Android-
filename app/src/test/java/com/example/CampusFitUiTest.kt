package com.example

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.CampusFitRepository
import com.example.model.CampusDate
import com.example.ui.CampusFitApp
import com.example.ui.CampusFitViewModel
import com.example.ui.theme.CampusFitTheme
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CampusFitUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: CampusFitViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        val repository = CampusFitRepository.fromContext(context)
        viewModel = CampusFitViewModel(
            repository = repository,
            todayProvider = { CampusDate(2026, 12, 31) }
        )
    }

    @Test
    fun `ui flow logs 12 walk plus 18 badminton, deletes walk to leave 18, and water undo leaves 250 mL`() {
        composeTestRule.setContent {
            CampusFitTheme {
                CampusFitApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Initial state is 0 min and 0 mL.
        composeTestRule.onNodeWithTag("today_active_minutes_value", useUnmergedTree = true)
            .assertTextEquals("0")
        composeTestRule.onNodeWithTag("today_water_value").assertTextEquals("0 mL")

        // Log 12 minutes walking.
        composeTestRule.onNodeWithTag("log_activity_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_chip_walking").performClick()
        composeTestRule.onNodeWithTag("minutes_input").performTextInput("12")
        composeTestRule.onNodeWithTag("save_activity_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("today_active_minutes_value", useUnmergedTree = true)
            .assertTextEquals("12")

        // Log 18 minutes badminton -> total reaches 30.
        composeTestRule.onNodeWithTag("log_activity_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("activity_chip_badminton").performClick()
        composeTestRule.onNodeWithTag("minutes_input").performTextInput("18")
        composeTestRule.onNodeWithTag("save_activity_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("today_active_minutes_value", useUnmergedTree = true)
            .assertTextEquals("30")
        composeTestRule.onNodeWithTag("active_progress_ring")
            .assertContentDescriptionEquals("Daily activity progress: 30 of 30 minutes")
        composeTestRule.onNodeWithText("Goal reached").assertIsDisplayed()

        // Scroll to and delete the 12-minute walking entry -> leaves 18.
        composeTestRule.onNodeWithTag("today_scroll_list")
            .performScrollToNode(hasTestTag("entry_row_walking"))
        composeTestRule
            .onAllNodesWithContentDescription("Delete Walking entry of 12 minutes")[0]
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("today_scroll_list")
            .performScrollToNode(hasTestTag("active_progress_ring"))
        composeTestRule.onNodeWithTag("today_active_minutes_value", useUnmergedTree = true)
            .assertTextEquals("18")
        composeTestRule.onNodeWithTag("active_progress_ring")
            .assertContentDescriptionEquals("Daily activity progress: 18 of 30 minutes")

        // Tap +250 mL twice -> 500 mL, then Undo -> 250 mL.
        composeTestRule.onNodeWithTag("today_scroll_list")
            .performScrollToNode(hasTestTag("add_water_button"))
        composeTestRule.onNodeWithTag("add_water_button").performClick()
        composeTestRule.onNodeWithTag("add_water_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_water_value").assertTextEquals("500 mL")

        composeTestRule.onNodeWithTag("undo_water_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_water_value").assertTextEquals("250 mL")

        // Switch to Week tab and verify weekly active total is 18 and water total is 250 mL.
        composeTestRule.onNodeWithTag("tab_week").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("week_active_total_value").assertTextEquals("18")
        composeTestRule.onNodeWithTag("week_water_total_value").assertTextEquals("Water: 250 mL")
    }
}
