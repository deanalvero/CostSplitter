package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Repayment
import kotlinx.coroutines.flow.Flow

interface CostSplitterRepository {
    fun observeEvents(): Flow<List<Event>>

    fun observeEvent(eventId: Long): Flow<EventDetails?>

    suspend fun saveEvent(draft: EventDraft)

    suspend fun saveItem(draft: ItemDraft)

    suspend fun deleteEvent(eventId: Long): UndoDeletion

    suspend fun deleteItem(eventId: Long, itemId: Long): UndoDeletion

    suspend fun recordRepayment(eventId: Long, repayment: Repayment)

    suspend fun deleteRepayment(eventId: Long, id: Long): UndoDeletion
}

fun interface UndoDeletion {
    suspend fun restore()
}
