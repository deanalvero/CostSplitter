package com.lowbottgames.costsplitter

import android.app.Application
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.data.createCostSplitterRepository

class CostSplitterApplication : Application() {
    val repository: CostSplitterRepository by lazy { createCostSplitterRepository(this) }
}
