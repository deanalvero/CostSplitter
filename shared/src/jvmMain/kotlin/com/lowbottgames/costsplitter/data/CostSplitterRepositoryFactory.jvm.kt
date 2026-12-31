package com.lowbottgames.costsplitter.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.lowbottgames.costsplitter.data.local.CostSplitterDatabase
import com.lowbottgames.costsplitter.data.local.DATABASE_NAME
import com.lowbottgames.costsplitter.data.local.buildRepository
import java.io.File

private const val APP_DIRECTORY = "Cost Splitter"

fun createCostSplitterRepository(
    directory: File = applicationDataDirectory()
): CostSplitterRepository {
    directory.mkdirs()
    return Room.databaseBuilder<CostSplitterDatabase>(File(directory, DATABASE_NAME).absolutePath)
        .buildRepository(BundledSQLiteDriver())
}

private fun applicationDataDirectory(): File {
    val osName = System.getProperty("os.name").lowercase()
    val home = File(System.getProperty("user.home"))
    val parent = when {
        osName.startsWith("mac") -> home.resolve("Library/Application Support")
        osName.startsWith("windows") -> System.getenv("APPDATA")?.let(::File) ?: home.resolve("AppData/Roaming")
        else -> System.getenv("XDG_DATA_HOME")?.let(::File) ?: home.resolve(".local/share")
    }
    return parent.resolve(APP_DIRECTORY)
}
