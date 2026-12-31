package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import kotlinx.coroutines.flow.Flow

interface CostSplitterRepository {
    fun observeEvents(): Flow<List<Event>>

    fun observeEvent(eventId: Long): Flow<EventDetails?>

    suspend fun saveEvent(draft: EventDraft)

    suspend fun saveItem(draft: ItemDraft)
}
