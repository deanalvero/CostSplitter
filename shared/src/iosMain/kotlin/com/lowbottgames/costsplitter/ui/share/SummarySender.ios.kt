package com.lowbottgames.costsplitter.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
@Composable
internal actual fun rememberSummarySender(): SummarySender {
    val controller = LocalUIViewController.current
    return remember(controller) {
        SummarySender { format, bytes ->
            val item: Any = if (format == SummaryFormat.Text) {
                bytes.decodeToString()
            } else {
                val path = NSTemporaryDirectory() + format.fileName
                val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
                check(data.writeToFile(path, atomically = true))
                NSURL.fileURLWithPath(path)
            }
            val activity = UIActivityViewController(listOf(item), null)
            val presenter = generateSequence(controller) { it.presentedViewController }.last()
            activity.popoverPresentationController?.apply {
                sourceView = presenter.view
                sourceRect = presenter.view.bounds
            }
            presenter.presentViewController(activity, animated = true, completion = null)
        }
    }
}
