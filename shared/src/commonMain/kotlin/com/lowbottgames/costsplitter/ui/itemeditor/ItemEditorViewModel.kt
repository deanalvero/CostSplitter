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
import com.lowbottgames.costsplitter.model.Split
import com.lowbottgames.costsplitter.model.SplitMode
import com.lowbottgames.costsplitter.model.UNSAVED_ID
import com.lowbottgames.costsplitter.model.isValidDate
import com.lowbottgames.costsplitter.ui.components.tryWrite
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
    val removed: List<RemovedPayment> = emptyList(),
    val splitMode: SplitMode = SplitMode.Equal,
    val splitValues: Map<Long, String> = emptyMap(),
    val date: String = "",
    val notes: String = "",
    val category: String = "",
    val paymentDialog: PaymentDialogState? = null,
    val showErrors: Boolean = false,
    @Transient val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val original: ItemDraft? = null,
    val isSaved: Boolean = false
)

@Serializable
internal data class RemovedPayment(val index: Int, val payment: PaymentDraft)

internal fun ItemEditorUiState.validSplit(amount: Money): Split? {
    if (participantIds.isEmpty()) return null
    if (splitMode == SplitMode.Equal) return Split()
    val values = participantIds.associateWith { id ->
        val text = splitValues[id].orEmpty()
        when (splitMode) {
            SplitMode.Shares -> text.toLongOrNull()
            SplitMode.Percent -> Money.parse(text)?.minorUnits
            SplitMode.Exact -> Money.parse(text, currencySymbol)?.minorUnits
            SplitMode.Equal -> null
        } ?: return null
    }
    val split = Split(splitMode, values)
    return split.takeIf { it.allocate(amount, participantIds.sorted(), currencySymbol) != null }
}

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
            val first = state.people.firstOrNull() ?: return@update state
            state.copy(paymentDialog = PaymentDialogState(personId = first.id))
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

    fun changeMode(mode: SplitMode) {
        mutableUiState.update { state ->
            if (mode == state.splitMode) state else state.copy(splitMode = mode, splitValues = emptyMap())
        }
    }

    fun changeSplit(id: Long, value: String) {
        mutableUiState.update { it.copy(splitValues = it.splitValues + (id to value)) }
    }

    fun changeDate(value: String) = mutableUiState.update { it.copy(date = value) }

    fun changeNotes(value: String) = mutableUiState.update { it.copy(notes = value) }

    fun changeCategory(value: String) = mutableUiState.update { it.copy(category = value) }

    fun removePayment() {
        mutableUiState.update { state ->
            val index = state.paymentDialog?.index ?: return@update state
            val payments = state.payments.toMutableList()
            val removed = RemovedPayment(index, payments.removeAt(index))
            state.copy(payments = payments, removed = state.removed + removed, paymentDialog = null)
        }
    }

    fun undoPayment() {
        mutableUiState.update { state ->
            val last = state.removed.lastOrNull() ?: return@update state
            val payments = state.payments.toMutableList().apply { add(last.index, last.payment) }
            state.copy(payments = payments, removed = state.removed.dropLast(1))
        }
    }

    fun hasChanges(): Boolean {
        val state = uiState.value
        if (!state.isLoaded || state.isSaved) return false
        val item = state.original
        val participants = item?.participantIds ?: state.people.map { it.id }.toSet()
        return nameState.text.toString() != item?.name.orEmpty() ||
            amountState.text.toString() != item?.amount?.toDecimalString(state.currencySymbol).orEmpty() ||
            state.participantIds != participants || state.payments != item?.payments.orEmpty() ||
            state.splitMode != (item?.split?.mode ?: SplitMode.Equal) ||
            state.splitValues != item?.split?.inputValues(state.currencySymbol).orEmpty() ||
            state.date != item?.date.orEmpty() || state.notes != item?.notes.orEmpty() ||
            state.category != item?.category.orEmpty()
    }

    fun dismissDialog() {
        mutableUiState.update { it.copy(paymentDialog = null) }
    }

    fun save() {
        val state = uiState.value
        val name = nameState.text.trim().toString()
        val amount = Money.parse(amountState.text, state.currencySymbol)
        val split = amount?.let(state::validSplit)
        when {
            !state.isLoaded || state.isSaving || state.isSaved -> return
            name.isEmpty() || amount == null || split == null || !isValidDate(state.date) ->
                mutableUiState.update { it.copy(showErrors = true) }
            else -> persist(
                ItemDraft(
                    eventId = eventId,
                    name = name,
                    amount = amount,
                    participantIds = state.participantIds,
                    payments = state.payments,
                    id = itemId ?: UNSAVED_ID,
                    split = split,
                    date = state.date,
                    notes = state.notes.trim(),
                    category = state.category.trim()
                )
            )
        }
    }

    private fun persist(draft: ItemDraft) {
        mutableUiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val success = tryWrite { repository.saveItem(draft) }
            mutableUiState.update {
                it.copy(isSaved = success, saveFailed = !success, isSaving = false)
            }
        }
    }

    private suspend fun load() {
        val details = repository.observeEvent(eventId).filterNotNull().first()
        val item = details.items.find { it.id == itemId }
        val currency = details.event.currencySymbol
        val payments = item?.payments.orEmpty().map(Payment::toDraft)
        val participants = item?.participantIds?.toSet() ?: details.people.map { it.id }.toSet()
        if (item != null) {
            nameState.setTextAndPlaceCursorAtEnd(item.name)
            amountState.setTextAndPlaceCursorAtEnd(item.amount.toDecimalString(currency))
        }
        mutableUiState.update {
            it.copy(
                isLoaded = true,
                currencySymbol = details.event.currencySymbol,
                people = details.people,
                participantIds = participants,
                payments = payments,
                splitMode = item?.split?.mode ?: SplitMode.Equal,
                splitValues = item?.split?.inputValues(currency).orEmpty(),
                date = item?.date.orEmpty(),
                notes = item?.notes.orEmpty(),
                category = item?.category.orEmpty(),
                original = item?.let {
                    ItemDraft(
                        eventId = eventId,
                        name = it.name,
                        amount = it.amount,
                        participantIds = participants,
                        payments = payments,
                        id = it.id,
                        split = it.split,
                        date = it.date,
                        notes = it.notes,
                        category = it.category
                    )
                }
            )
        }
    }
}

private fun Payment.toDraft() = PaymentDraft(personId = personId, amount = amount, id = id)

private fun Split.inputValues(currency: String) = values.mapValues { (_, value) ->
    when (mode) {
        SplitMode.Equal, SplitMode.Shares -> value.toString()
        SplitMode.Percent -> Money(value).toDecimalString()
        SplitMode.Exact -> Money(value).toDecimalString(currency)
    }
}
