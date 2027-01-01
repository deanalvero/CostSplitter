package com.lowbottgames.costsplitter

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.lowbottgames.costsplitter.data.createCostSplitterRepository
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppFlowTest {

    private val directory: File = createTempDirectory("costsplitter").toFile()
    private val repository = createCostSplitterRepository(directory)

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun splitsCostOnCompactWindow() = runDesktopComposeUiTest(width = 400, height = 800) {
        setContent { App(repository) }

        createEvent()
        onNodeWithText("Beach trip").performClick()
        awaitText("Items")
        onNodeWithText("Cost Splitter").assertDoesNotExist()
        createItem()

        onNodeWithText("Cost Split").performClick()
        awaitText("$ 50.00")
        onNodeWithText("-$ 50.00").assertIsDisplayed()

        onNodeWithText("Sam").performClick()
        awaitText("Hotel")
        onNodeWithContentDescription("Back").performClick()
        awaitText("Gets back")
    }

    @Test
    fun showsPanesSideBySideOnExpandedWindow() = runDesktopComposeUiTest(width = 1280, height = 800) {
        setContent { App(repository) }

        onNodeWithText("Select an event to see its items and cost split.").assertIsDisplayed()
        createEvent()
        onNodeWithText("Beach trip").performClick()
        awaitText("Items")
        onNodeWithText("Cost Splitter").assertIsDisplayed()
        createItem()

        onAllNodesWithText("$ 100.00")[0].assertIsDisplayed()
        onNodeWithText("Cost Splitter").assertIsDisplayed()
    }

    @Test
    fun reportsMissingFields() = runDesktopComposeUiTest(width = 400, height = 800) {
        setContent { App(repository) }

        onNodeWithContentDescription("Add Event").performClick()
        awaitText("Save")
        onNodeWithText("Save").performClick()
        awaitText("Input an event name")

        onNode(hasSetTextAction() and hasText("Event Name")).performTextInput("Dinner")
        onNodeWithText("Input an event name").assertDoesNotExist()
        onNodeWithText("Save").performClick()
        awaitText("There must be at least 1 person in an event. Add a person?")
        onNodeWithText("Add Person").performClick()
        awaitText("Name")
    }

    @Test
    fun guardsChangesAndChecksNames() = runDesktopComposeUiTest(width = 420, height = 830) {
        setContent { App(repository) }
        onNodeWithContentDescription("Add Event").performClick()
        awaitText("Event Name")
        onNodeWithText("Add").performClick()
        awaitText("Add Person")
        val dialogField = hasSetTextAction() and hasAnyAncestor(isDialog())
        onNode(dialogField).assertIsFocused().performTextInput("Alex")
        onNode(dialogField).performKeyInput { pressKey(Key.Enter) }
        awaitText("Alex")
        onNodeWithText("Add").performClick()
        awaitText("Add Person")
        onNode(dialogField).performTextInput("alex")
        awaitText("This name is already used in this event.")
        onNodeWithText("Cancel").performClick()
        awaitText("Discard unsaved changes?")
        onNodeWithText("Discard").performClick()
        waitUntil { onAllNodesWithText("Add Person").fetchSemanticsNodes().isEmpty() }
        onNodeWithContentDescription("Close").performClick()
        awaitText("Discard unsaved changes?")
        onNodeWithText("Keep editing").performClick()
        onNodeWithText("Alex").assertIsDisplayed()
    }

    @Test
    fun eventDeletionCanBeUndone() = runDesktopComposeUiTest(width = 420, height = 830) {
        setContent { App(repository) }
        createEvent()
        onNodeWithText("Beach trip").performClick()
        awaitText("Items")
        onNodeWithContentDescription("Edit Event").performClick()
        awaitText("Delete")
        onNodeWithText("Delete").performClick()
        onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        awaitText("Undo")
        onNodeWithText("Undo").performClick()
        awaitText("Beach trip")
    }

    private fun ComposeUiTest.createEvent() {
        onNodeWithContentDescription("Add Event").performClick()
        awaitText("Event Name")
        onNode(hasSetTextAction() and hasText("Event Name")).performTextInput("Beach trip")
        listOf("Alex", "Sam").forEach { person ->
            onNodeWithText("Add").performClick()
            awaitText("Add Person")
            onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput(person)
            onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()
            awaitText(person)
        }
        onNodeWithText("Save").performClick()
        awaitText("Beach trip")
        waitUntil { onAllNodesWithText("Save").fetchSemanticsNodes().isEmpty() }
    }

    private fun ComposeUiTest.createItem() {
        onNodeWithContentDescription("Add Item").performClick()
        awaitText("Item Name")
        onNode(hasSetTextAction() and hasText("Item Name")).performTextInput("Hotel")
        onNode(hasSetTextAction() and hasText("Amount")).performTextInput("100")
        onNodeWithText("Add").performClick()
        awaitText("Add Payment")
        onNode(hasSetTextAction() and hasText("Amount") and hasAnyAncestor(isDialog())).performTextInput("100")
        onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()
        waitUntil { onAllNodesWithText("Add Payment").fetchSemanticsNodes().isEmpty() }
        onNodeWithText("Save").performClick()
        waitUntil { onAllNodesWithText("Save").fetchSemanticsNodes().isEmpty() }
    }

    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
