package com.lowbottgames.costsplitter.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.lowbottgames.costsplitter.data.local.CostSplitterDatabase
import com.lowbottgames.costsplitter.data.local.DATABASE_NAME
import com.lowbottgames.costsplitter.data.local.buildRepository
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

fun createCostSplitterRepository(): CostSplitterRepository =
    Room.databaseBuilder<CostSplitterDatabase>("${applicationSupportPath()}/$DATABASE_NAME")
        .buildRepository(BundledSQLiteDriver())

@OptIn(ExperimentalForeignApi::class)
private fun applicationSupportPath(): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    return requireNotNull(directory?.path)
}
