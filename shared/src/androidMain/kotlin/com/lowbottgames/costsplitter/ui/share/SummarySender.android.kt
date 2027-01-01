package com.lowbottgames.costsplitter.ui.share

import android.content.ClipData
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal actual fun rememberSummarySender(): SummarySender {
    val context = LocalContext.current
    return remember(context) {
        SummarySender { format, bytes ->
            val intent = Intent(Intent.ACTION_SEND).setType(format.mime)
            if (format == SummaryFormat.Text && bytes.size < 128_000) {
                intent.putExtra(Intent.EXTRA_TEXT, bytes.decodeToString())
            } else {
                val uri = withContext(Dispatchers.IO) {
                    val directory = File(context.cacheDir, "summaries").apply { mkdirs() }
                    val file = File.createTempFile("Cost-Splitter-", ".${format.extension}", directory)
                    file.writeBytes(bytes)
                    FileProvider.getUriForFile(context, "${context.packageName}.summaries", file)
                }
                intent.putExtra(Intent.EXTRA_STREAM, uri)
                intent.clipData = ClipData.newRawUri(format.fileName, uri)
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, null))
        }
    }
}
