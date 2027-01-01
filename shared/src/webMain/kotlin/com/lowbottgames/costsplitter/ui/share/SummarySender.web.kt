package com.lowbottgames.costsplitter.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement
import kotlin.io.encoding.Base64

@Composable
internal actual fun rememberSummarySender(): SummarySender = remember {
    SummarySender { format, bytes ->
        val link = document.createElement("a") as HTMLAnchorElement
        link.download = format.fileName
        link.href = "data:${format.mime};base64,${Base64.encode(bytes)}"
        document.body?.appendChild(link)
        link.click()
        link.remove()
    }
}
