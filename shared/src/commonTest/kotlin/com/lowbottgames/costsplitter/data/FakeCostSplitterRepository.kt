package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Repayment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeCostSplitterRepository(
    private val details: List<EventDetails> = emptyList()
) : CostSplitterRepository {

    var failWrites = false
    val savedEvents = mutableListOf<EventDraft>()
    val savedItems = mutableListOf<ItemDraft>()

    override fun observeEvents(): Flow<List<Event>> = flowOf(details.map(EventDetails::event))

    override fun observeEvent(eventId: Long): Flow<EventDetails?> =
        flowOf(details.find { it.event.id == eventId })

    override suspend fun saveEvent(draft: EventDraft) {
        check(!failWrites)
        savedEvents += draft
    }

    override suspend fun saveItem(draft: ItemDraft) {
        check(!failWrites)
        savedItems += draft
    }

    override suspend fun deleteEvent(eventId: Long): UndoDeletion = error("Unexpected deletion")

    override suspend fun deleteItem(eventId: Long, itemId: Long): UndoDeletion = error("Unexpected deletion")

    override suspend fun recordRepayment(eventId: Long, repayment: Repayment) = error("Unexpected repayment")

    override suspend fun deleteRepayment(eventId: Long, id: Long): UndoDeletion = error("Unexpected deletion")
}
