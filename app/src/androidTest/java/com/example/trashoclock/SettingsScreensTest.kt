package com.example.trashoclock

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.trashoclock.ui.settings.HelpScreen
import com.example.trashoclock.ui.settings.LanguageScreen
import com.example.trashoclock.ui.theme.TrashOClockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Settings screens that work without Firebase. */
@RunWith(AndroidJUnit4::class)
class SettingsScreensTest {
    @get:Rule val rule = createComposeRule()

    private fun showHelp() = rule.setContent { TrashOClockTheme { HelpScreen(onBack = {}) } }

    @Test
    fun helpSearchFiltersAsYouType() {
        showHelp()
        rule.onNodeWithText("How can I reset my password?").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("truck")
        rule.onNodeWithText("How can I track the garbage truck's location?").assertExists()
        rule.onNodeWithText("How can I reset my password?").assertDoesNotExist()
        rule.onNode(hasSetTextAction()).performTextReplacement("zzzz")
        rule.onNodeWithText("No questions match your search.").assertExists()
    }

    @Test
    fun helpChipShowsOneCategory() {
        showHelp()
        rule.onNodeWithText("Account").performClick()
        rule.onNodeWithText("Account").assertIsSelected()
        rule.onNodeWithText("How do I update my personal information?").assertExists()
        rule.onNodeWithText("How is my schedule decided?").assertDoesNotExist()
        // Tapping it again shows everything
        rule.onNodeWithText("Account").performClick()
        rule.onNodeWithText("How is my schedule decided?").assertExists()
    }

    @Test
    fun helpQuestionExpandsToShowAnswer() {
        showHelp()
        val answer = hasText("based on the barangay you chose when you signed up", substring = true)
        rule.onNode(answer).assertDoesNotExist()
        rule.onNodeWithText("How is my schedule decided?").performClick()
        rule.onNode(answer).assertExists()
        rule.onNodeWithText("How is my schedule decided?").performClick()
        rule.onNode(answer).assertDoesNotExist()
    }

    @Test
    fun untranslatedLanguagesAreDisabled() {
        rule.setContent { TrashOClockTheme { LanguageScreen(onBack = {}) } }
        rule.onNodeWithText("Tagalog").assertExists()
        rule.onNode(hasText("Cebuano") and hasText("Coming soon")).assertIsNotEnabled()
    }
}
