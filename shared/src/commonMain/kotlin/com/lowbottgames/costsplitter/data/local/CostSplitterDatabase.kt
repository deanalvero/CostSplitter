package com.lowbottgames.costsplitter.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.SQLiteDriver
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.data.RoomCostSplitterRepository

internal const val DATABASE_NAME = "costsplitter-db"

@Database(
    entities = [
        EventEntity::class,
        PersonEntity::class,
        ItemEntity::class,
        ItemParticipantEntity::class,
        PaymentEntity::class,
        RepaymentEntity::class
    ],
    version = 3
)
@ConstructedBy(CostSplitterDatabaseConstructor::class)
internal abstract class CostSplitterDatabase : RoomDatabase() {
    abstract fun costSplitterDao(): CostSplitterDao
}

@Suppress("KotlinNoActualForExpect")
internal expect object CostSplitterDatabaseConstructor : RoomDatabaseConstructor<CostSplitterDatabase> {
    override fun initialize(): CostSplitterDatabase
}

internal fun RoomDatabase.Builder<CostSplitterDatabase>.buildRepository(
    driver: SQLiteDriver
): CostSplitterRepository {
    val database = setDriver(driver)
        .addMigrations(LegacyDatabaseMigration, LedgerMigration)
        .build()
    return RoomCostSplitterRepository(database.costSplitterDao())
}
