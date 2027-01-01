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

    @Query("SELECT id FROM people WHERE eventId = :eventId")
    suspend fun peopleIds(eventId: Long): List<Long>

    @Query("DELETE FROM payments WHERE itemId = :itemId")
    suspend fun deletePayments(itemId: Long)

    @Query(
        """
        UPDATE items SET splitMode = 'Equal'
        WHERE eventId = :eventId AND id IN (
            SELECT itemId FROM item_participants WHERE personId = :id
        )
        """
    )
    suspend fun resetAffectedSplits(eventId: Long, id: Long)

    @Query("DELETE FROM people WHERE eventId = :eventId AND id = :id")
    suspend fun deletePerson(eventId: Long, id: Long)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    @Query("DELETE FROM items WHERE eventId = :eventId AND id = :id")
    suspend fun deleteItem(eventId: Long, id: Long)

    @Query("DELETE FROM repayments WHERE eventId = :eventId AND id = :id")
    suspend fun deleteRepayment(eventId: Long, id: Long)

    @Insert
    suspend fun insertRepayment(repayment: RepaymentEntity)

    @Transaction
    suspend fun saveRepayment(repayment: RepaymentEntity) {
        val ids = peopleIds(repayment.eventId)
        require(repayment.fromId in ids && repayment.toId in ids)
        require(repayment.fromId != repayment.toId && repayment.amountMinor > 0)
        insertRepayment(repayment)
    }

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun loadEvent(id: Long): EventWithRelations?

    @Transaction
    suspend fun removeEvent(id: Long): EventWithRelations {
        val original = requireNotNull(loadEvent(id))
        deleteEvent(id)
        return original
    }

    @Transaction
    suspend fun removeItem(eventId: Long, id: Long): ItemWithRelations {
        val original = requireNotNull(loadEvent(eventId)).items.first { it.item.id == id }
        deleteItem(eventId, id)
        return original
    }

    @Transaction
    suspend fun removeRepayment(eventId: Long, id: Long): RepaymentEntity {
        val original = requireNotNull(loadEvent(eventId)).repayments.first { it.id == id }
        deleteRepayment(eventId, id)
        return original
    }

    @Transaction
    suspend fun restoreEvent(original: EventWithRelations) {
        upsertEvent(original.event)
        upsertPeople(original.people)
        original.items.forEach { restoreItem(it) }
        original.repayments.forEach { insertRepayment(it) }
    }

    @Transaction
    suspend fun restoreItem(original: ItemWithRelations) {
        upsertItem(original.item)
        insertParticipants(original.participants)
        upsertPayments(original.payments)
    }

    @Transaction
    suspend fun saveEvent(event: EventEntity, people: List<PersonEntity>, removed: Set<Long>) {
        val insertedId = upsertEvent(event)
        val eventId = if (event.id == UNSAVED_ID) insertedId else event.id
        removed.forEach { id ->
            resetAffectedSplits(eventId, id)
            deletePerson(eventId, id)
        }
        upsertPeople(people.map { it.copy(eventId = eventId) })
    }

    @Transaction
    suspend fun saveItem(
        item: ItemEntity,
        participantIds: Set<Long>,
        splitValues: Map<Long, Long>,
        payments: List<PaymentEntity>
    ) {
        val members = peopleIds(item.eventId).toSet()
        require(members.containsAll(participantIds) && payments.all { it.personId in members })
        val insertedId = upsertItem(item)
        val itemId = if (item.id == UNSAVED_ID) insertedId else item.id
        deleteParticipants(itemId)
        insertParticipants(participantIds.map { ItemParticipantEntity(itemId, it, splitValues[it] ?: 0L) })
        deletePayments(itemId)
        upsertPayments(payments.map { it.copy(itemId = itemId) })
    }
}
