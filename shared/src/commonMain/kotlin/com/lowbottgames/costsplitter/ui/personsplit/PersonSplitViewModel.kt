package com.lowbottgames.costsplitter.ui.personsplit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.ItemBalance
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.itemBalances
import com.lowbottgames.costsplitter.model.sum
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.seconds

internal sealed interface PersonSplitUiState {
    data object Loading : PersonSplitUiState
    data class Ready(
        val personName: String,
        val currencySymbol: String,
        val total: Money,
        val itemBalances: List<ItemBalance>
    ) : PersonSplitUiState
}

internal class PersonSplitViewModel(
    eventId: Long,
    personId: Long,
    repository: CostSplitterRepository
) : ViewModel() {

    val uiState: StateFlow<PersonSplitUiState> = repository.observeEvent(eventId)
        .filterNotNull()
        .map { details -> details.toUiState(personId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = PersonSplitUiState.Loading
        )
}

private fun EventDetails.toUiState(personId: Long): PersonSplitUiState.Ready {
    val balances = itemBalances(personId)
    return PersonSplitUiState.Ready(
        personName = people.first { it.id == personId }.name,
        currencySymbol = event.currencySymbol,
        total = balances.map(ItemBalance::balance).sum(),
        itemBalances = balances
    )
}
