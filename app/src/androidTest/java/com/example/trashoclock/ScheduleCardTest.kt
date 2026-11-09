package com.example.trashoclock

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.trashoclock.ui.home.HomeContent
import com.example.trashoclock.ui.home.HomeUiState
import com.example.trashoclock.ui.home.PickUpSchedule
import com.example.trashoclock.ui.home.ScheduleUiState
import com.example.trashoclock.ui.home.UserAddress
import com.example.trashoclock.ui.theme.TrashOClockTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime

/** Feeds Home a fixed user and Barangay A schedule, since live Firestore data changes. */
@RunWith(AndroidJUnit4::class)
class ScheduleCardTest {
    @get:Rule val rule = createComposeRule()

    @Before
    fun setUp() {
        val state = HomeUiState(
            address = UserAddress("45 Rd. Cornelia St.", "Baguio", "Benguet"),
            schedule = ScheduleUiState.Loaded(PickUpSchedule.fromFirestore(listOf("Monday", "Thursday"), "11:30 AM")),
        )
        // A fixed "today" (Wednesday morning) so the test doesn't depend on the real date
        rule.setContent {
            TrashOClockTheme {
                HomeContent(state, PaddingValues(), today = LocalDate.of(2026, 10, 14), now = LocalTime.of(9, 0))
            }
        }
    }

    private fun day(name: String, date: Int) = rule.onNode(
        hasText(name) and hasText(date.toString()) and
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    )

    @Test
    fun headerShowsUsersAddress() {
        rule.onNodeWithText("45 Rd. Cornelia St.").assertExists()
        rule.onNodeWithText("Baguio, Benguet").assertExists()
    }

    @Test
    fun summaryShowsNextPickUpAndDays() {
        rule.onNodeWithText("Next pickup: Tomorrow, 11:30 AM").assertExists()
        rule.onNodeWithText("Every Monday & Thursday").assertExists()
    }

    @Test
    fun todayIsHighlightedByDefault() {
        day("Wed", 14).performScrollTo().assertIsSelected()
        day("Sun", 11).assertIsNotSelected()
        day("Sat", 17).assertIsNotSelected()
        rule.onNodeWithText("Oct 14, 2026").assertExists()
        rule.onNodeWithText("Today").assertExists()
        rule.onNodeWithText("No pick-ups scheduled").assertExists()
    }

    @Test
    fun tappingPickUpDayShowsChipAtItsTime() {
        day("Thu", 15).performScrollTo().performClick()
        day("Thu", 15).assertIsSelected()
        rule.onNodeWithText("Oct 15, 2026").assertExists()
        rule.onNodeWithText("Thursday").assertExists()
        rule.onNodeWithText("11:00 AM").assertExists()
        rule.onNodeWithText("Pick-up at 11:30 AM:  45 Rd. Cornelia St.").assertExists()
        rule.onNodeWithText("No pick-ups scheduled").assertDoesNotExist()

        // And back to today
        day("Wed", 14).performClick()
        rule.onNodeWithText("Today").assertExists()
        rule.onNodeWithText("No pick-ups scheduled").assertExists()
    }

    @Test
    fun tappingDayWithoutPickUpsShowsMessage() {
        day("Fri", 16).performScrollTo().performClick()
        day("Fri", 16).assertIsSelected()
        rule.onNodeWithText("Friday").assertExists()
        rule.onNodeWithText("No pick-ups scheduled").assertExists()
    }
}
