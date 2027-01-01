package com.lowbottgames.costsplitter.data.local

import androidx.room3.migration.Migration
import androidx.sqlite.execSQL

internal val LedgerMigration = Migration(startVersion = 2, endVersion = 3) { db ->
    db.execSQL("ALTER TABLE items ADD COLUMN splitMode TEXT NOT NULL DEFAULT 'Equal'")
    for (column in listOf("date", "notes", "category")) {
        db.execSQL("ALTER TABLE items ADD COLUMN $column TEXT NOT NULL DEFAULT ''")
    }
    db.execSQL("ALTER TABLE item_participants ADD COLUMN splitValue INTEGER NOT NULL DEFAULT 0")
    db.execSQL(
        """
        CREATE TABLE repayments (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            eventId INTEGER NOT NULL,
            fromId INTEGER NOT NULL,
            toId INTEGER NOT NULL,
            amountMinor INTEGER NOT NULL,
            FOREIGN KEY(eventId) REFERENCES events(id) ON DELETE CASCADE,
            FOREIGN KEY(fromId) REFERENCES people(id) ON DELETE CASCADE,
            FOREIGN KEY(toId) REFERENCES people(id) ON DELETE CASCADE
        )
        """.trimIndent()
    )
    for (column in listOf("eventId", "fromId", "toId")) {
        db.execSQL("CREATE INDEX index_repayments_$column ON repayments ($column)")
    }
}
