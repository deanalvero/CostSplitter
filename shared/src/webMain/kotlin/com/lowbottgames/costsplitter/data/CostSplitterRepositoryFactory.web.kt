package com.lowbottgames.costsplitter.data

import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import com.lowbottgames.costsplitter.data.local.CostSplitterDatabase
import com.lowbottgames.costsplitter.data.local.DATABASE_NAME
import com.lowbottgames.costsplitter.data.local.buildRepository

fun createCostSplitterRepository(): CostSplitterRepository =
    Room.databaseBuilder<CostSplitterDatabase>(DATABASE_NAME)
        .buildRepository(createSQLiteDriver())

internal expect fun createSQLiteDriver(): SQLiteDriver
