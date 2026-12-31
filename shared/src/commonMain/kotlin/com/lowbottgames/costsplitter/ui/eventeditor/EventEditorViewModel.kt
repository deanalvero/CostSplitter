package com.lowbottgames.costsplitter.ui.eventeditor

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
import com.lowbottgames.costsplitter.model.CurrencySymbols
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.PersonDraft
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
internal data class EventEditorUiState(
    val isLoaded: Boolean = false,
    val currencySymbol: String = CurrencySymbols.first(),
    val people: List<PersonDraft> = emptyList(),
    val personDialog: PersonDialogState? = null,
    val showErrors: Boolean = false,
    val showMissingPerson: Boolean = false,
    @Transient val isSaving: Boolean = false,
    val isSaved: Boolean = false
)

@Serializable
internal data class PersonDialogState(
    val index: Int? = null,
    val name: String = ""
)

@OptIn(SavedStateHandleSaveableApi::class)
internal class EventEditorViewModel(
    private val eventId: Long?,
    private val repository: CostSplitterRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val nameState: TextFieldState by savedStateHandle.saveable(saver = TextFieldState.Saver) {
        TextFieldState()
    }

    private val mutableUiState by savedStateHandle.saved(
        serializer = MutableStateFlowSerializer(EventEditorUiState.serializer())
    ) {
        MutableStateFlow(EventEditorUiState(isLoaded = eventId == null))
    }
    val uiState: StateFlow<EventEditorUiState> = mutableUiState.asStateFlow()

    init {
        if (eventId != null && !uiState.value.isLoaded) {
            viewModelScope.launch { load(eventId) }
        }
    }

    fun selectCurrency(currencySymbol: String) {
        mutableUiState.update { it.copy(currencySymbol = currencySymbol) }
    }

    fun addPerson() {
        mutableUiState.update {
            it.copy(personDialog = PersonDialogState(), showMissingPerson = false)
        }
    }

    fun editPerson(index: Int) {
        mutableUiState.update {
            it.copy(personDialog = PersonDialogState(index, it.people[index].name))
        }
    }

    fun confirmPerson(name: String) {
        mutableUiState.update { state ->
            val index = state.personDialog?.index
            val people = if (index == null) {
                state.people + PersonDraft(name = name)
            } else {
                state.people.mapIndexed { position, person ->
                    if (position == index) person.copy(name = name) else person
                }
            }
            state.copy(people = people, personDialog = null)
        }
    }

    fun dismissDialog() {
        mutableUiState.update { it.copy(personDialog = null, showMissingPerson = false) }
    }

    fun save() {
        val state = uiState.value
        val name = nameState.text.trim().toString()
        when {
            state.isSaving -> return
            name.isEmpty() -> mutableUiState.update { it.copy(showErrors = true) }
            state.people.isEmpty() -> mutableUiState.update { it.copy(showMissingPerson = true) }
            else -> persist(
                EventDraft(
                    name = name,
                    currencySymbol = state.currencySymbol,
                    people = state.people,
                    id = eventId ?: UNSAVED_ID
                )
            )
        }
    }

    private fun persist(draft: EventDraft) {
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.saveEvent(draft)
            mutableUiState.update { it.copy(isSaved = true) }
        }
    }

    private suspend fun load(eventId: Long) {
        val details = repository.observeEvent(eventId).filterNotNull().first()
        nameState.setTextAndPlaceCursorAtEnd(details.event.name)
        mutableUiState.update {
            it.copy(
                isLoaded = true,
                currencySymbol = details.event.currencySymbol,
                people = details.people.map { person -> PersonDraft(person.name, person.id) }
            )
        }
    }
}
