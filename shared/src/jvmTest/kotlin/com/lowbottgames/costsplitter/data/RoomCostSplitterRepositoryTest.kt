package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.PaymentDraft
import com.lowbottgames.costsplitter.model.PersonDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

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
}
