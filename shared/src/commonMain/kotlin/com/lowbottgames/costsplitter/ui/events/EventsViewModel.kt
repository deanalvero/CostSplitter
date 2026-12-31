package com.lowbottgames.costsplitter.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.Event
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

internal sealed interface EventsUiState {
    data object Loading : EventsUiState
    data class Ready(val events: List<Event>) : EventsUiState
}

internal class EventsViewModel(repository: CostSplitterRepository) : ViewModel() {

    val uiState: StateFlow<EventsUiState> = repository.observeEvents()
        .map(EventsUiState::Ready)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = EventsUiState.Loading
        )
}
