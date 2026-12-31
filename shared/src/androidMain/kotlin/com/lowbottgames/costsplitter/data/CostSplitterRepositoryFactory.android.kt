package com.lowbottgames.costsplitter.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.lowbottgames.costsplitter.data.local.CostSplitterDatabase
import com.lowbottgames.costsplitter.data.local.DATABASE_NAME
import com.lowbottgames.costsplitter.data.local.buildRepository

fun createCostSplitterRepository(context: Context): CostSplitterRepository =
    Room.databaseBuilder<CostSplitterDatabase>(context.applicationContext, DATABASE_NAME)
        .buildRepository(BundledSQLiteDriver())
