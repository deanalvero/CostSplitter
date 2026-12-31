package com.lowbottgames.costsplitter.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.lowbottgames.costsplitter.model.UNSAVED_ID
import kotlinx.coroutines.flow.Flow

@Dao
internal interface CostSplitterDao {

    @Query("SELECT * FROM events ORDER BY id")
    fun observeEvents(): Flow<List<EventEntity>>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :eventId")
    fun observeEvent(eventId: Long): Flow<EventWithRelations?>

    @Upsert
    suspend fun upsertEvent(event: EventEntity): Long

    @Upsert
    suspend fun upsertPeople(people: List<PersonEntity>)

    @Upsert
    suspend fun upsertItem(item: ItemEntity): Long

    @Upsert
    suspend fun upsertPayments(payments: List<PaymentEntity>)

    @Insert
    suspend fun insertParticipants(participants: List<ItemParticipantEntity>)

    @Query("DELETE FROM item_participants WHERE itemId = :itemId")
    suspend fun deleteParticipants(itemId: Long)

    @Transaction
    suspend fun saveEvent(event: EventEntity, people: List<PersonEntity>) {
        val insertedId = upsertEvent(event)
        val eventId = if (event.id == UNSAVED_ID) insertedId else event.id
        upsertPeople(people.map { it.copy(eventId = eventId) })
    }

    @Transaction
    suspend fun saveItem(
        item: ItemEntity,
        participantIds: Set<Long>,
        payments: List<PaymentEntity>
    ) {
        val insertedId = upsertItem(item)
        val itemId = if (item.id == UNSAVED_ID) insertedId else item.id
        deleteParticipants(itemId)
        insertParticipants(participantIds.map { ItemParticipantEntity(itemId, it) })
        upsertPayments(payments.map { it.copy(itemId = itemId) })
    }
}
