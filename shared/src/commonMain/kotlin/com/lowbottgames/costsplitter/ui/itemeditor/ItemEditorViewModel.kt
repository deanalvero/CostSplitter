package com.lowbottgames.costsplitter.ui.itemeditor

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.serialization.saved
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.savedstate.serialization.serializers.MutableStateFlowSerializer
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Payment
import com.lowbottgames.costsplitter.model.PaymentDraft
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.UNSAVED_ID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
internal data class ItemEditorUiState(
    val isLoaded: Boolean = false,
    val currencySymbol: String = "",
    val people: List<Person> = emptyList(),
    val participantIds: Set<Long> = emptySet(),
    val payments: List<PaymentDraft> = emptyList(),
    val paymentDialog: PaymentDialogState? = null,
    val showErrors: Boolean = false,
    @Transient val isSaving: Boolean = false,
    val isSaved: Boolean = false
)

@Serializable
internal data class PaymentDialogState(
    val personId: Long,
    val index: Int? = null,
    val amount: Money? = null
)

@OptIn(SavedStateHandleSaveableApi::class)
internal class ItemEditorViewModel(
    private val eventId: Long,
    private val itemId: Long?,
    private val repository: CostSplitterRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val nameState: TextFieldState by savedStateHandle.saveable(saver = TextFieldState.Saver) {
        TextFieldState()
    }
    val amountState: TextFieldState by savedStateHandle.saveable(saver = TextFieldState.Saver) {
        TextFieldState()
    }

    private val mutableUiState by savedStateHandle.saved(
        serializer = MutableStateFlowSerializer(ItemEditorUiState.serializer())
    ) {
        MutableStateFlow(ItemEditorUiState())
    }
    val uiState: StateFlow<ItemEditorUiState> = mutableUiState.asStateFlow()

    init {
        if (!uiState.value.isLoaded) {
            viewModelScope.launch { load() }
        }
    }

    fun toggleParticipant(personId: Long) {
        mutableUiState.update { state ->
            val participantIds = state.participantIds
            state.copy(
                participantIds = if (personId in participantIds) {
                    participantIds - personId
                } else {
                    participantIds + personId
                }
            )
        }
    }

    fun addPayment() {
        mutableUiState.update { state ->
            state.copy(paymentDialog = PaymentDialogState(personId = state.people.first().id))
        }
    }

    fun editPayment(index: Int) {
        mutableUiState.update { state ->
            val payment = state.payments[index]
            state.copy(paymentDialog = PaymentDialogState(payment.personId, index, payment.amount))
        }
    }

    fun confirmPayment(personId: Long, amount: Money) {
        mutableUiState.update { state ->
            val index = state.paymentDialog?.index
            val payments = if (index == null) {
                state.payments + PaymentDraft(personId = personId, amount = amount)
            } else {
                state.payments.mapIndexed { position, payment ->
                    if (position == index) {
                        payment.copy(personId = personId, amount = amount)
                    } else {
                        payment
                    }
                }
            }
            state.copy(payments = payments, paymentDialog = null)
        }
    }

    fun dismissDialog() {
        mutableUiState.update { it.copy(paymentDialog = null) }
    }

    fun save() {
        val state = uiState.value
        val name = nameState.text.trim().toString()
        val amount = Money.parse(amountState.text)
        when {
            state.isSaving -> return
            name.isEmpty() || amount == null -> mutableUiState.update { it.copy(showErrors = true) }
            else -> persist(
                ItemDraft(
                    eventId = eventId,
                    name = name,
                    amount = amount,
                    participantIds = state.participantIds,
                    payments = state.payments,
                    id = itemId ?: UNSAVED_ID
                )
            )
        }
    }

    private fun persist(draft: ItemDraft) {
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.saveItem(draft)
            mutableUiState.update { it.copy(isSaved = true) }
        }
    }

    private suspend fun load() {
        val details = repository.observeEvent(eventId).filterNotNull().first()
        val item = details.items.find { it.id == itemId }
        if (item != null) {
            nameState.setTextAndPlaceCursorAtEnd(item.name)
            amountState.setTextAndPlaceCursorAtEnd(item.amount.toDecimalString())
        }
        mutableUiState.update {
            it.copy(
                isLoaded = true,
                currencySymbol = details.event.currencySymbol,
                people = details.people,
                participantIds = item?.participantIds.orEmpty().toSet(),
                payments = item?.payments.orEmpty().map(Payment::toDraft)
            )
        }
    }
}

private fun Payment.toDraft() = PaymentDraft(personId = personId, amount = amount, id = id)
