package com.lowbottgames.costsplitter.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

@Entity(tableName = "events")
internal data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val currencySymbol: String
)

@Entity(
    tableName = "people",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("eventId")]
)
internal data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val eventId: Long,
    val name: String
)

@Entity(
    tableName = "items",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("eventId")]
)
internal data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val eventId: Long,
    val name: String,
    val amountMinor: Long,
    @ColumnInfo(defaultValue = "'Equal'") val splitMode: String = "Equal",
    @ColumnInfo(defaultValue = "''") val date: String = "",
    @ColumnInfo(defaultValue = "''") val notes: String = "",
    @ColumnInfo(defaultValue = "''") val category: String = ""
)

@Entity(
    tableName = "item_participants",
    primaryKeys = ["itemId", "personId"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("personId")]
)
internal data class ItemParticipantEntity(
    val itemId: Long,
    val personId: Long,
    @ColumnInfo(defaultValue = "0") val splitValue: Long = 0
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId"), Index("personId")]
)
internal data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val itemId: Long,
    val personId: Long,
    val amountMinor: Long
)

internal data class ItemWithRelations(
    @Embedded val item: ItemEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["itemId"])
    val participants: List<ItemParticipantEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["itemId"])
    val payments: List<PaymentEntity>
)

internal data class EventWithRelations(
    @Embedded val event: EventEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["eventId"])
    val people: List<PersonEntity>,
    @Relation(entity = ItemEntity::class, parentColumns = ["id"], entityColumns = ["eventId"])
    val items: List<ItemWithRelations>,
    @Relation(parentColumns = ["id"], entityColumns = ["eventId"])
    val repayments: List<RepaymentEntity>
)

@Entity(
    tableName = "repayments",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["fromId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["toId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("eventId"), Index("fromId"), Index("toId")]
)
internal data class RepaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val eventId: Long,
    val fromId: Long,
    val toId: Long,
    val amountMinor: Long
)
