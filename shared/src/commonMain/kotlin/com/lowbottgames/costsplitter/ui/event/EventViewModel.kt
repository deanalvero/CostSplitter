package com.lowbottgames.costsplitter.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.PersonBalance
import com.lowbottgames.costsplitter.model.personBalances
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

internal sealed interface EventUiState {
    data object Loading : EventUiState
    data class Ready(
        val name: String,
        val currencySymbol: String,
        val items: List<Item>,
        val balances: List<PersonBalance>,
        val details: EventDetails
    ) : EventUiState
}

internal class EventViewModel(
    eventId: Long,
    repository: CostSplitterRepository
) : ViewModel() {

    val uiState: StateFlow<EventUiState> = repository.observeEvent(eventId)
        .filterNotNull()
        .map(EventDetails::toUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = EventUiState.Loading
        )
}

private fun EventDetails.toUiState() = EventUiState.Ready(
    name = event.name,
    currencySymbol = event.currencySymbol,
    items = items,
    balances = personBalances(),
    details = this
)
