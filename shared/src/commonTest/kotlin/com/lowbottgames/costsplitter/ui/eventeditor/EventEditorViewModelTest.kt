package com.lowbottgames.costsplitter.ui.eventeditor

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.lowbottgames.costsplitter.data.FakeCostSplitterRepository
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.PersonDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EventEditorViewModelTest {

    private val repository = FakeCostSplitterRepository(
        listOf(
            EventDetails(
                event = Event(1, "Trip", "€"),
                people = listOf(Person(10, "Alex")),
                items = emptyList()
            )
        )
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun savesNewEvent() {
        val viewModel = createViewModel(eventId = null)
        viewModel.nameState.setTextAndPlaceCursorAtEnd("  Dinner ")
        viewModel.selectCurrency("₱")
        viewModel.addPerson()
        viewModel.confirmPerson("Sam")
        viewModel.save()

        assertEquals(
            listOf(EventDraft(name = "Dinner", currencySymbol = "₱", people = listOf(PersonDraft("Sam")))),
            repository.savedEvents
        )
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun requiresName() {
        val viewModel = createViewModel(eventId = null)
        viewModel.save()

        assertTrue(viewModel.uiState.value.showErrors)
        assertTrue(repository.savedEvents.isEmpty())
    }

    @Test
    fun requiresAtLeastOnePerson() {
        val viewModel = createViewModel(eventId = null)
        viewModel.nameState.setTextAndPlaceCursorAtEnd("Dinner")
        viewModel.save()

        assertTrue(viewModel.uiState.value.showMissingPerson)
        assertTrue(repository.savedEvents.isEmpty())

        viewModel.addPerson()
        assertFalse(viewModel.uiState.value.showMissingPerson)
    }

    @Test
    fun editsExistingEventAndKeepsPersonId() {
        val viewModel = createViewModel(eventId = 1)
        assertEquals("Trip", viewModel.nameState.text.toString())

        viewModel.editPerson(0)
        viewModel.confirmPerson("Alexis")
        viewModel.save()

        assertEquals(
            listOf(
                EventDraft(
                    name = "Trip",
                    currencySymbol = "€",
                    people = listOf(PersonDraft("Alexis", id = 10)),
                    id = 1
                )
            ),
            repository.savedEvents
        )
    }

    private fun createViewModel(eventId: Long?) =
        EventEditorViewModel(eventId, repository, SavedStateHandle())

    @Test
    fun removedPeopleAreRestoredAndFailuresCanBeRetried() {
        val editor = createViewModel(1)
        editor.editPerson(0)
        editor.removePerson()
        assertTrue(editor.hasChanges())
        editor.undoPerson()
        assertFalse(editor.hasChanges())
        editor.selectCurrency("$")
        repository.failWrites = true
        editor.save()
        assertTrue(editor.uiState.value.saveFailed)
        assertFalse(editor.uiState.value.isSaving)
        repository.failWrites = false
        editor.save()
        assertEquals(10L, repository.savedEvents.single().people.single().id)
    }
}
