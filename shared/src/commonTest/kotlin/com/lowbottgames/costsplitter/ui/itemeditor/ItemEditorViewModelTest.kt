package com.lowbottgames.costsplitter.ui.itemeditor

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.lowbottgames.costsplitter.data.FakeCostSplitterRepository
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Payment
import com.lowbottgames.costsplitter.model.PaymentDraft
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.SplitMode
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
class ItemEditorViewModelTest {

    private val repository = FakeCostSplitterRepository(
        listOf(
            EventDetails(
                event = Event(1, "Trip", "€"),
                people = listOf(Person(10, "Alex"), Person(11, "Sam")),
                items = listOf(
                    Item(
                        id = 5,
                        name = "Hotel",
                        amount = Money(10000),
                        participantIds = listOf(10, 11),
                        payments = listOf(Payment(id = 7, personId = 10, amount = Money(10000)))
                    )
                )
            )
        )
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun savesNewItem() {
        val viewModel = createViewModel(itemId = null)
        viewModel.nameState.setTextAndPlaceCursorAtEnd("Taxi")
        viewModel.amountState.setTextAndPlaceCursorAtEnd("24.5")
        assertEquals(setOf(10L, 11L), viewModel.uiState.value.participantIds)
        viewModel.toggleParticipant(10)
        viewModel.addPayment()
        viewModel.confirmPayment(personId = 10, amount = Money(2450))
        viewModel.save()

        assertEquals(
            listOf(
                ItemDraft(
                    eventId = 1,
                    name = "Taxi",
                    amount = Money(2450),
                    participantIds = setOf(11),
                    payments = listOf(PaymentDraft(personId = 10, amount = Money(2450)))
                )
            ),
            repository.savedItems
        )
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun requiresNameAndValidAmount() {
        val viewModel = createViewModel(itemId = null)
        viewModel.nameState.setTextAndPlaceCursorAtEnd("Taxi")
        viewModel.save()

        assertTrue(viewModel.uiState.value.showErrors)
        assertTrue(repository.savedItems.isEmpty())
    }

    @Test
    fun editsExistingItemAndKeepsPaymentId() {
        val viewModel = createViewModel(itemId = 5)
        assertEquals("Hotel", viewModel.nameState.text.toString())
        assertEquals("100.00", viewModel.amountState.text.toString())

        viewModel.editPayment(0)
        viewModel.confirmPayment(personId = 11, amount = Money(6000))
        viewModel.save()

        val saved = repository.savedItems.single()
        assertEquals(5, saved.id)
        assertEquals(setOf(10L, 11L), saved.participantIds)
        assertEquals(listOf(PaymentDraft(personId = 11, amount = Money(6000), id = 7)), saved.payments)
    }

    private fun createViewModel(itemId: Long?) =
        ItemEditorViewModel(eventId = 1, itemId, repository, SavedStateHandle())

    @Test
    fun undoAndRetryPreserveTheDraft() {
        val editor = createViewModel(5)
        assertFalse(editor.hasChanges())
        editor.editPayment(0)
        editor.removePayment()
        assertTrue(editor.hasChanges())
        editor.undoPayment()
        assertFalse(editor.hasChanges())
        editor.changeNotes("Weekend stay")
        repository.failWrites = true
        editor.save()
        assertTrue(editor.uiState.value.saveFailed)
        assertFalse(editor.uiState.value.isSaving)
        assertTrue(editor.hasChanges())
        repository.failWrites = false
        editor.save()
        assertTrue(editor.uiState.value.isSaved)
        assertEquals("Weekend stay", repository.savedItems.single().notes)
    }

    @Test
    fun invalidSplitIsRejectedUntilCorrected() {
        val editor = createViewModel(5)
        editor.changeMode(SplitMode.Percent)
        editor.changeSplit(10, "75")
        editor.changeSplit(11, "20")
        editor.save()
        assertTrue(repository.savedItems.isEmpty())
        editor.changeSplit(11, "25")
        editor.save()
        assertEquals(mapOf(10L to 7500L, 11L to 2500L), repository.savedItems.single().split.values)
    }
}
