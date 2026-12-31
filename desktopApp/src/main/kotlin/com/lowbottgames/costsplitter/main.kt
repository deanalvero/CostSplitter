package com.lowbottgames.costsplitter

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.lowbottgames.costsplitter.data.createCostSplitterRepository

fun main() {
    val repository = createCostSplitterRepository()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1080.dp, 720.dp)),
            title = "Cost Splitter",
            icon = appIconPainter()
        ) {
            App(repository)
        }
    }
}
