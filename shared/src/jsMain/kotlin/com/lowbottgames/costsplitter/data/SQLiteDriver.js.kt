package com.lowbottgames.costsplitter.data

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver

internal actual fun createSQLiteDriver(): SQLiteDriver = WebWorkerSQLiteDriver(createSQLiteWorker())
