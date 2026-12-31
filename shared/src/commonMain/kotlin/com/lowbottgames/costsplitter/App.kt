package com.lowbottgames.costsplitter

import androidx.compose.runtime.Composable
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.ui.navigation.CostSplitterNavDisplay
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme

@Composable
fun App(
    repository: CostSplitterRepository
) {
    CostSplitterTheme {
        CostSplitterNavDisplay(repository = repository)
    }
}
