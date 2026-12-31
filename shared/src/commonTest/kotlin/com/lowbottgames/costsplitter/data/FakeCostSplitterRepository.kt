package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeCostSplitterRepository(
    private val details: List<EventDetails> = emptyList()
) : CostSplitterRepository {

    val savedEvents = mutableListOf<EventDraft>()
    val savedItems = mutableListOf<ItemDraft>()

    override fun observeEvents(): Flow<List<Event>> = flowOf(details.map(EventDetails::event))

    override fun observeEvent(eventId: Long): Flow<EventDetails?> =
        flowOf(details.find { it.event.id == eventId })

    override suspend fun saveEvent(draft: EventDraft) {
        savedEvents += draft
    }

    override suspend fun saveItem(draft: ItemDraft) {
        savedItems += draft
    }
}
