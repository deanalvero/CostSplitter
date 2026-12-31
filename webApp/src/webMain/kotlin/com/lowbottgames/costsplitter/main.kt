package com.lowbottgames.costsplitter

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.lowbottgames.costsplitter.data.createCostSplitterRepository

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val repository = createCostSplitterRepository()
    ComposeViewport {
        App(repository)
    }
}
