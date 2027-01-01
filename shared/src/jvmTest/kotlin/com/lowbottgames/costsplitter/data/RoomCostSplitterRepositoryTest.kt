package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.PaymentDraft
import com.lowbottgames.costsplitter.model.PersonDraft
import com.lowbottgames.costsplitter.model.Repayment
import com.lowbottgames.costsplitter.model.Split
import com.lowbottgames.costsplitter.model.SplitMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RoomCostSplitterRepositoryTest {

    private val directory: File = createTempDirectory("costsplitter").toFile()
    private val repository = createCostSplitterRepository(directory)

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun updatesEventWithoutLosingItems() = runTest {
        repository.saveEvent(EventDraft("Trip", "$", listOf(PersonDraft("Alex"), PersonDraft("Sam"))))
        val (event, people) = loadEvent()
        val (alex, sam) = people
        repository.saveItem(
            ItemDraft(
                eventId = event.id,
                name = "Hotel",
                amount = Money(10000),
                participantIds = setOf(alex.id, sam.id),
                payments = listOf(PaymentDraft(alex.id, Money(10000)))
            )
        )

        repository.saveEvent(
            EventDraft(
                name = "Road trip",
                currencySymbol = "€",
                people = listOf(PersonDraft("Alexis", alex.id), PersonDraft("Sam", sam.id), PersonDraft("Kim")),
                id = event.id
            )
        )

        val updated = loadEvent()
        assertEquals("Road trip", updated.event.name)
        assertEquals(listOf("Alexis", "Sam", "Kim"), updated.people.map { it.name })
        assertEquals(listOf(alex.id, sam.id), updated.items.single().participantIds)
        assertEquals(Money(10000), updated.items.single().payments.single().amount)
    }

    @Test
    fun updatesItemParticipantsAndPayments() = runTest {
        repository.saveEvent(EventDraft("Trip", "$", listOf(PersonDraft("Alex"), PersonDraft("Sam"))))
        val (event, people) = loadEvent()
        val (alex, sam) = people
        val draft = ItemDraft(
            eventId = event.id,
            name = "Hotel",
            amount = Money(10000),
            participantIds = setOf(alex.id, sam.id),
            payments = listOf(PaymentDraft(alex.id, Money(10000)))
        )
        repository.saveItem(draft)
        val saved = loadEvent().items.single()

        repository.saveItem(
            draft.copy(
                id = saved.id,
                participantIds = setOf(sam.id),
                payments = listOf(
                    PaymentDraft(sam.id, Money(4000), saved.payments.single().id),
                    PaymentDraft(alex.id, Money(6000))
                )
            )
        )

        val updated = loadEvent().items.single()
        assertEquals(listOf(sam.id), updated.participantIds)
        assertEquals(
            listOf(sam.id to Money(4000), alex.id to Money(6000)),
            updated.payments.map { it.personId to it.amount }
        )
    }

    private suspend fun loadEvent() =
        assertNotNull(repository.observeEvent(repository.observeEvents().first().single().id).first())

    @Test
    fun restoresEventsItemsAndRepaymentsWithTheirOriginalIds() = runTest {
        repository.saveEvent(EventDraft("Trip", "$", listOf(PersonDraft("Alex"), PersonDraft("Sam"))))
        val (event, people) = loadEvent()
        val (alex, sam) = people
        val item = ItemDraft(
            eventId = event.id,
            name = "Hotel",
            amount = Money(9000),
            participantIds = setOf(alex.id, sam.id),
            payments = listOf(PaymentDraft(alex.id, Money(9000))),
            split = Split(SplitMode.Shares, mapOf(alex.id to 2L, sam.id to 1L)),
            date = "2026-12-31",
            notes = "Two beds",
            category = "Stay"
        )
        repository.saveItem(item)
        repository.recordRepayment(event.id, Repayment(sam.id, alex.id, Money(500)))
        val original = loadEvent()
        val stored = original.items.single()
        assertEquals(item.split, stored.split)
        assertEquals(item.date, stored.date)
        assertEquals(item.notes, stored.notes)
        assertEquals(item.category, stored.category)
        val undoPayment = repository.deleteRepayment(event.id, original.repayments.single().id)
        assertTrue(loadEvent().repayments.isEmpty())
        undoPayment.restore()
        assertEquals(original, loadEvent())
        val undoItem = repository.deleteItem(event.id, stored.id)
        assertTrue(loadEvent().items.isEmpty())
        undoItem.restore()
        assertEquals(original, loadEvent())
        val undoEvent = repository.deleteEvent(event.id)
        assertTrue(repository.observeEvents().first().isEmpty())
        undoEvent.restore()
        assertEquals(original, loadEvent())
        repository.saveItem(item.copy(id = stored.id, payments = emptyList()))
        assertTrue(loadEvent().items.single().payments.isEmpty())
        repository.saveEvent(
            EventDraft("Trip", "$", listOf(PersonDraft("Alex", alex.id)), event.id, setOf(sam.id))
        )
        val remaining = loadEvent()
        assertEquals(listOf(alex), remaining.people)
        assertEquals(listOf(alex.id), remaining.items.single().participantIds)
        assertEquals(Split(), remaining.items.single().split)
        assertTrue(remaining.repayments.isEmpty())
    }
}
