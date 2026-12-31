package com.lowbottgames.costsplitter.data.local

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.lowbottgames.costsplitter.model.CurrencySymbols

internal val LegacyDatabaseMigration = Migration(startVersion = 1, endVersion = 2) { connection ->
    connection.createTables()
    connection.copyLegacyRows()
    connection.dropLegacyTables()
}

private suspend fun SQLiteConnection.createTables() {
    execSQL(
        """
        CREATE TABLE IF NOT EXISTS events (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            name TEXT NOT NULL,
            currencySymbol TEXT NOT NULL
        )
        """.trimIndent()
    )
    execSQL(
        """
        CREATE TABLE IF NOT EXISTS people (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            eventId INTEGER NOT NULL,
            name TEXT NOT NULL,
            FOREIGN KEY(eventId) REFERENCES events(id) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    execSQL("CREATE INDEX IF NOT EXISTS index_people_eventId ON people (eventId)")
    execSQL(
        """
        CREATE TABLE IF NOT EXISTS items (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            eventId INTEGER NOT NULL,
            name TEXT NOT NULL,
            amountMinor INTEGER NOT NULL,
            FOREIGN KEY(eventId) REFERENCES events(id) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    execSQL("CREATE INDEX IF NOT EXISTS index_items_eventId ON items (eventId)")
    execSQL(
        """
        CREATE TABLE IF NOT EXISTS item_participants (
            itemId INTEGER NOT NULL,
            personId INTEGER NOT NULL,
            PRIMARY KEY(itemId, personId),
            FOREIGN KEY(itemId) REFERENCES items(id) ON UPDATE NO ACTION ON DELETE CASCADE,
            FOREIGN KEY(personId) REFERENCES people(id) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    execSQL("CREATE INDEX IF NOT EXISTS index_item_participants_personId ON item_participants (personId)")
    execSQL(
        """
        CREATE TABLE IF NOT EXISTS payments (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            itemId INTEGER NOT NULL,
            personId INTEGER NOT NULL,
            amountMinor INTEGER NOT NULL,
            FOREIGN KEY(itemId) REFERENCES items(id) ON UPDATE NO ACTION ON DELETE CASCADE,
            FOREIGN KEY(personId) REFERENCES people(id) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent()
    )
    execSQL("CREATE INDEX IF NOT EXISTS index_payments_itemId ON payments (itemId)")
    execSQL("CREATE INDEX IF NOT EXISTS index_payments_personId ON payments (personId)")
}

private suspend fun SQLiteConnection.copyLegacyRows() {
    val currencyCases = CurrencySymbols.withIndex().joinToString(" ") { (index, symbol) ->
        "WHEN $index THEN '$symbol'"
    }
    execSQL(
        """
        INSERT INTO events (id, name, currencySymbol)
        SELECT _id, COALESCE(NAME, ''), CASE CURRENCY $currencyCases ELSE '${CurrencySymbols.first()}' END
        FROM EVENT_MODEL
        """.trimIndent()
    )
    execSQL(
        """
        INSERT INTO people (id, eventId, name)
        SELECT _id, EVENT_ID, COALESCE(NAME, '')
        FROM PARTICIPANT_MODEL
        WHERE EVENT_ID IN (SELECT id FROM events)
        """.trimIndent()
    )
    execSQL(
        """
        INSERT INTO items (id, eventId, name, amountMinor)
        SELECT _id, EVENT_ID, COALESCE(NAME, ''), CAST(ROUND(COALESCE(AMOUNT, 0) * 100) AS INTEGER)
        FROM ITEM_MODEL
        WHERE EVENT_ID IN (SELECT id FROM events)
        """.trimIndent()
    )
    execSQL(
        """
        INSERT INTO item_participants (itemId, personId)
        SELECT DISTINCT ITEM_ID, PARTICIPANT_ID
        FROM ITEM_TO_PARTICIPANT_MODEL
        WHERE ITEM_ID IN (SELECT id FROM items) AND PARTICIPANT_ID IN (SELECT id FROM people)
        """.trimIndent()
    )
    execSQL(
        """
        INSERT INTO payments (id, itemId, personId, amountMinor)
        SELECT _id, ITEM_ID, PARTICIPANT_ID, CAST(ROUND(COALESCE(AMOUNT, 0) * 100) AS INTEGER)
        FROM PAYMENT_MODEL
        WHERE ITEM_ID IN (SELECT id FROM items) AND PARTICIPANT_ID IN (SELECT id FROM people)
        """.trimIndent()
    )
}

private suspend fun SQLiteConnection.dropLegacyTables() {
    listOf(
        "PAYMENT_MODEL",
        "ITEM_TO_PARTICIPANT_MODEL",
        "ITEM_MODEL",
        "PARTICIPANT_MODEL",
        "EVENT_MODEL"
    ).forEach { table -> execSQL("DROP TABLE IF EXISTS $table") }
}
