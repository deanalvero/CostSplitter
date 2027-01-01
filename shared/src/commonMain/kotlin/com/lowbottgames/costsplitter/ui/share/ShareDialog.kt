package com.lowbottgames.costsplitter.ui.share

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.rememberTextMeasurer
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.summaryCsv
import com.lowbottgames.costsplitter.model.summaryText
import com.lowbottgames.costsplitter.ui.components.WarningText
import com.lowbottgames.costsplitter.ui.components.tryWrite
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.csv
import costsplitter.shared.generated.resources.pdf
import costsplitter.shared.generated.resources.plain_text
import costsplitter.shared.generated.resources.share
import costsplitter.shared.generated.resources.share_failed
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class SummaryFormat(val label: StringResource, val mime: String, val extension: String) {
    Text(Res.string.plain_text, "text/plain", "txt"),
    Pdf(Res.string.pdf, "application/pdf", "pdf"),
    Csv(Res.string.csv, "text/csv", "csv");

    val fileName: String get() = "Cost-Splitter.$extension"
}

internal fun interface SummarySender {
    suspend fun send(format: SummaryFormat, bytes: ByteArray)
}

@Composable
internal expect fun rememberSummarySender(): SummarySender

@Composable
internal fun ShareDialog(details: EventDetails, onDismiss: () -> Unit) {
    val sender = rememberSummarySender()
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.share)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
        text = {
            Column {
                SummaryFormat.entries.forEach { format ->
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                failed = !tryWrite {
                                    val bytes = when (format) {
                                        SummaryFormat.Text -> details.summaryText().encodeToByteArray()
                                        SummaryFormat.Csv -> details.summaryCsv().encodeToByteArray()
                                        SummaryFormat.Pdf -> summaryPdf(details.summaryText(), measurer)
                                    }
                                    sender.send(format, bytes)
                                }
                                busy = false
                                if (!failed) onDismiss()
                            }
                        }
                    ) { Text(stringResource(format.label)) }
                }
                if (failed) WarningText(stringResource(Res.string.share_failed))
            }
        }
    )
}
