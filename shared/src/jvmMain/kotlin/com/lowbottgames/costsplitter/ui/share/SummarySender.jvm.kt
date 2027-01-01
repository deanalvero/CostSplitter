package com.lowbottgames.costsplitter.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame

@Composable
internal actual fun rememberSummarySender(): SummarySender = remember {
    SummarySender { format, bytes ->
        val dialog = FileDialog(null as Frame?, "Save summary", FileDialog.SAVE)
        try {
            dialog.file = format.fileName
            dialog.isVisible = true
            dialog.files.firstOrNull()?.let { file ->
                withContext(Dispatchers.IO) { file.writeBytes(bytes) }
            }
        } finally {
            dialog.dispose()
        }
    }
}
