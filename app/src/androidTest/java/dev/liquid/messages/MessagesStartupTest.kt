package dev.liquid.messages

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: catch startup/theme incompatibility through the production activity and both screens.
 * Invocation: connectedDebugAndroidTest on an Android 13+ device. Contract: launch MainActivity
 * with its actual MaterialTheme, dependencies, glass and navigation; never replace the screen with
 * a test-only composition. Compose synchronizes the transitions. Visual: assert the inbox title,
 * type in Search, open Lucky 7, then use the glass Back button. The result matcher excludes
 * editable nodes because Search itself contains the same text. Verification: the initial phone run
 * reached Search and exposed that ambiguity; the original startup exception is preserved in
 * phone-crash-20261129.txt. This test exercises the actual app rather than a replacement layout.
 * Menu regression opens the actual panel, selects the empty Recently Deleted folder, then returns
 * to Messages through the same menu; it remains unexecuted until compilation is authorized.
 */
class MessagesStartupTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun inboxAndConversationLaunchWithCompatibleIndication() {
        compose.onNodeWithText("Messages").assertIsDisplayed()
        compose.onNodeWithContentDescription("Search").performTextInput("Lucky 7")
        compose.onNode(hasText("Lucky 7") and !hasSetTextAction()).performClick()
        compose.onNodeWithContentDescription("Back to messages").assertIsDisplayed().performClick()
        compose.onNodeWithText("Messages").assertIsDisplayed()
    }

    @Test
    fun filterMenuSelectsFolderAndReturnsToMessages() {
        compose.onNodeWithContentDescription("Message filters").performClick()
        compose.onNodeWithText("Unknown Senders (2)").assertIsDisplayed()
        compose.onNodeWithText("Recently Deleted").performClick()
        compose.onNodeWithText("No recently deleted conversations").assertIsDisplayed()
        compose.onNodeWithContentDescription("Message filters").performClick()
        compose.onNodeWithText("Messages").performClick()
        compose.onNodeWithText("Messages").assertIsDisplayed()
    }

    /**
     * Purpose: catch newly sent conversations disappearing from the inbox after Back/recreation.
     * Invocation: production New message, To, message field, Send and Back controls.
     * Contract: use the real activity and existing components; no replacement composition.
     * Verification: authored for Android execution after compilation is authorized.
     * Visual: the new conversation uses the unchanged inbox row and transcript bubble.
     */
    @Test
    fun newConversationCanBeReopenedAfterRecreation() {
        compose.onNodeWithContentDescription("New message").performClick()
        compose.onNodeWithContentDescription("To:").performTextInput("Branch Regression Person")
        compose.onNodeWithContentDescription("").performTextInput("branch regression message")
        compose.onNodeWithContentDescription("Send").performClick()
        compose.onNodeWithContentDescription("Back to messages").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Branch Regression Person").assertIsDisplayed().performClick()
        compose.onNodeWithText("branch regression message").assertIsDisplayed()
    }

    /**
     * Purpose: catch disconnected tuning controls, profile leakage and recreation loss. Invocation:
     * production activity instrumentation. Contract: enter through the real menu, type a value,
     * await Saved, switch profiles, recreate and reset through UI; no replacement composition.
     * Visual: Refraction value field shows 8.00 for Controls and 18.00 for Menu, then reset 14.00.
     * Verification: authored but not executed; process-death persistence and optics need phone
     * checks.
     */
    @Test
    fun glassSettingsApplyIndependentlyAndSurviveRecreation() {
        compose.onNodeWithContentDescription("Message filters").performClick()
        compose.onNodeWithText("Liquid Glass").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Reset controls").performClick()
        compose.onNodeWithContentDescription("Refraction value").performTextReplacement("8")
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Menu").performClick()
        compose.onNodeWithText("Reset menu").performClick()
        compose.onNodeWithContentDescription("Refraction value").assertTextContains("18.00")
        compose.onNodeWithText("Controls").performClick()
        compose.onNodeWithContentDescription("Refraction value").assertTextContains("8.00")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithContentDescription("Refraction value").assertTextContains("8.00")
        compose.onNodeWithText("Reset controls").performClick()
        compose.onNodeWithContentDescription("Refraction value").assertTextContains("14.00")
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithContentDescription("Message filters").assertIsDisplayed()
    }
}
