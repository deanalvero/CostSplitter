package com.lowbottgames.costsplitter

import androidx.compose.ui.window.ComposeUIViewController
import com.lowbottgames.costsplitter.data.createCostSplitterRepository
import platform.UIKit.UIViewController

private val repository by lazy { createCostSplitterRepository() }

fun MainViewController(): UIViewController = ComposeUIViewController { App(repository) }
