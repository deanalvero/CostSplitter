@file:JsModule("costsplitter-sqlite-worker")

package com.lowbottgames.costsplitter.data

import org.w3c.dom.Worker

internal external fun createSQLiteWorker(): Worker
