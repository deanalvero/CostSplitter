package com.lowbottgames.costsplitter.data.local

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.lowbottgames.costsplitter.data.createCostSplitterRepository
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Payment
import com.lowbottgames.costsplitter.model.Person
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LegacyDatabaseMigrationTest {

    private val directory: File = createTempDirectory("costsplitter").toFile()

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun keepsDataFromGreenDaoDatabase() = runTest {
        createLegacyDatabase()

        val repository = createCostSplitterRepository(directory)

        assertEquals(
            listOf(Event(1, "Beach trip", "₱"), Event(2, "", "₴")),
            repository.observeEvents().first()
        )
        val details = assertNotNull(repository.observeEvent(1).first())
        assertEquals(listOf(Person(1, "Alex"), Person(2, "Sam's")), details.people)
        assertEquals(
            listOf(
                Item(
                    id = 1,
                    name = "Hotel",
                    amount = Money(1999),
                    participantIds = listOf(1, 2),
                    payments = listOf(Payment(id = 1, personId = 2, amount = Money(1999)))
                )
            ),
            details.items
        )
    }

    private suspend fun createLegacyDatabase() {
        val connection = BundledSQLiteDriver().open(File(directory, DATABASE_NAME).absolutePath)
        listOf(
            "CREATE TABLE 'EVENT_MODEL' ('_id' INTEGER PRIMARY KEY ,'NAME' TEXT,'CURRENCY' INTEGER,'DESCRIPTION' TEXT)",
            "CREATE TABLE 'ITEM_MODEL' ('_id' INTEGER PRIMARY KEY ,'NAME' TEXT,'AMOUNT' REAL,'DESCRIPTION' TEXT,'DATE' INTEGER,'EVENT_ID' INTEGER NOT NULL )",
            "CREATE TABLE 'PAYMENT_MODEL' ('_id' INTEGER PRIMARY KEY ,'AMOUNT' REAL,'ITEM_ID' INTEGER NOT NULL ,'PARTICIPANT_ID' INTEGER NOT NULL )",
            "CREATE TABLE 'PARTICIPANT_MODEL' ('_id' INTEGER PRIMARY KEY ,'NAME' TEXT,'EVENT_ID' INTEGER NOT NULL )",
            "CREATE TABLE 'ITEM_TO_PARTICIPANT_MODEL' ('_id' INTEGER PRIMARY KEY ,'ITEM_ID' INTEGER NOT NULL ,'PARTICIPANT_ID' INTEGER NOT NULL )",
            "INSERT INTO EVENT_MODEL VALUES (1, 'Beach trip', 1, NULL), (2, NULL, 20, NULL)",
            "INSERT INTO PARTICIPANT_MODEL VALUES (1, 'Alex', 1), (2, 'Sam''s', 1), (3, 'Orphan', 99)",
            "INSERT INTO ITEM_MODEL VALUES (1, 'Hotel', 19.99, NULL, NULL, 1)",
            "INSERT INTO ITEM_TO_PARTICIPANT_MODEL VALUES (1, 1, 1), (2, 1, 2), (3, 1, 2), (4, 1, 3)",
            "INSERT INTO PAYMENT_MODEL VALUES (1, 19.99, 1, 2), (2, 5.0, 1, 3)",
            "PRAGMA user_version = 1"
        ).forEach { sql -> connection.execSQL(sql) }
        connection.close()
    }
}
