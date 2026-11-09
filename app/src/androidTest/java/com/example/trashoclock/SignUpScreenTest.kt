package com.example.trashoclock

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.trashoclock.ui.signup.Barangay
import com.example.trashoclock.ui.signup.BarangayOptions
import com.example.trashoclock.ui.signup.SignUpContent
import com.example.trashoclock.ui.signup.SignUpForm
import com.example.trashoclock.ui.signup.SignUpUiState
import com.example.trashoclock.ui.theme.TrashOClockTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Feeds the form fixed barangays instead of Firestore, and records what it submits. */
@RunWith(AndroidJUnit4::class)
class SignUpScreenTest {
    @get:Rule val rule = createComposeRule()

    private val barangayA = Barangay("BA", "Barangay A", "Baguio", "Benguet")
    private val barangayB = Barangay("BB", "Barangay B", "Baguio", "Benguet")
    private var submitted: SignUpForm? = null

    @Before
    fun setUp() {
        rule.setContent {
            TrashOClockTheme {
                SignUpContent(
                    state = SignUpUiState(barangays = BarangayOptions.Loaded(listOf(barangayA, barangayB))),
                    onBack = {},
                    onSubmit = { submitted = it },
                )
            }
        }
    }

    // Text fields in screen order: full name, phone, street, password, confirm
    private fun field(index: Int) = rule.onAllNodes(hasSetTextAction())[index]
    private fun signUpButton() = rule.onNode(hasText("SIGN UP") and hasClickAction())

    private fun pickBarangay(name: String) {
        rule.onNodeWithText("Select your barangay").performScrollTo().performClick()
        rule.onNodeWithText(name).performClick()
    }

    private fun fillValidForm() {
        field(0).performTextInput("Juan Dela Cruz")
        field(1).performTextInput("9171234567")
        field(2).performTextInput("45 Rd. Cornelia St.")
        pickBarangay("Barangay B")
        field(3).performTextInput("Trash*123")
        field(4).performTextInput("Trash*123")
    }

    @Test
    fun buttonDisabledUntilFormIsValidThenSubmitsForm() {
        signUpButton().assertIsNotEnabled()
        fillValidForm()
        // The on-screen keyboard covers the bottom of the form, so scroll like a user would
        signUpButton().performScrollTo().assertIsEnabled().performClick()
        assertEquals(SignUpForm("Juan Dela Cruz", "9171234567", "45 Rd. Cornelia St.", barangayB, "Trash*123"), submitted)
    }

    @Test
    fun barangayIsRequired() {
        field(0).performTextInput("Juan Dela Cruz")
        field(1).performTextInput("9171234567")
        field(2).performTextInput("45 Rd. Cornelia St.")
        field(3).performTextInput("Trash*123")
        field(4).performTextInput("Trash*123")
        signUpButton().performScrollTo().assertIsNotEnabled()
        pickBarangay("Barangay A")
        signUpButton().assertIsEnabled()
    }

    @Test
    fun clearedStreetShowsErrorAndDisablesButton() {
        fillValidForm()
        rule.onNodeWithText("House No., Street / Purok").assertDoesNotExist()
        field(2).performTextClearance()
        rule.onNodeWithText("House No., Street / Purok").assertExists()
        rule.onNodeWithText("House No. / Street is required").assertExists()
        signUpButton().assertIsNotEnabled()
    }

    @Test
    fun passwordRulesUpdateLive() {
        rule.onNodeWithText("Use at least 8 characters", substring = true).assertIsDisplayed()
        field(3).performTextInput("trash")
        rule.onNodeWithText("At least 8 characters").assertIsDisplayed()
        rule.onAllNodesWithText("✓").assertCountEquals(1) // lowercase only
        rule.onAllNodesWithText("✗").assertCountEquals(3)
        field(3).performTextReplacement("Trash*123")
        rule.onAllNodesWithText("✓").assertCountEquals(4)
    }

    @Test
    fun mismatchedConfirmShowsErrorAndDisablesButton() {
        fillValidForm()
        field(4).performTextReplacement("Trash*12")
        rule.onNodeWithText("Passwords don't match").performScrollTo().assertIsDisplayed()
        signUpButton().assertIsNotEnabled()
        field(4).performTextReplacement("Trash*123")
        rule.onNodeWithText("Passwords don't match").assertDoesNotExist()
        signUpButton().assertIsEnabled()
    }

    @Test
    fun weakPasswordKeepsButtonDisabled() {
        fillValidForm()
        field(3).performTextReplacement("trash*123") // no uppercase
        field(4).performTextReplacement("trash*123")
        signUpButton().assertIsNotEnabled()
    }

    @Test
    fun phoneAcceptsOnlyTenDigits() {
        field(1).performTextInput("91a7-123456789")
        rule.onNodeWithText("9171234567").assertIsDisplayed()
    }

    @Test
    fun eyeTogglesPasswordVisibility() {
        rule.onAllNodesWithContentDescription("Show password").assertCountEquals(2)
        rule.onAllNodesWithContentDescription("Show password")[0].performClick()
        // Only the password field's toggle changes; confirm stays hidden
        rule.onNodeWithContentDescription("Hide password").assertIsDisplayed()
        rule.onAllNodesWithContentDescription("Show password").assertCountEquals(1)
    }
}
