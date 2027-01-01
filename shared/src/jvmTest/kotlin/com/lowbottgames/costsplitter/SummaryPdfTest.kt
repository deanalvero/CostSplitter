package com.lowbottgames.costsplitter

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import com.lowbottgames.costsplitter.ui.share.summaryPdf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SummaryPdfTest {
    @Test
    fun createsMultiplePagesForLongSummaries() = runDesktopComposeUiTest {
        lateinit var measurer: TextMeasurer
        setContent { measurer = rememberTextMeasurer() }
        waitForIdle()
        val text = (1..120).joinToString("\n") { "Expense $it · María · €12.00" }
        val bytes = runBlocking { summaryPdf(text, measurer) }
        val pdf = bytes.decodeToString()
        assertTrue(pdf.startsWith("%PDF-1.4"))
        assertTrue(pdf.endsWith("%%EOF\n"))
        assertTrue(pdf.split("/Type /Page ").size > 2)
        val offset = pdf.substringAfterLast("startxref\n").substringBefore('\n').toInt()
        assertTrue(bytes.decodeToString(offset, offset + 4) == "xref")
    }
}
