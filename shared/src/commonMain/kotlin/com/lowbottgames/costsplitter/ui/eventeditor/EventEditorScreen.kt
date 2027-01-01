package com.lowbottgames.costsplitter.ui.eventeditor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.CurrencySymbols
import com.lowbottgames.costsplitter.model.PersonDraft
import com.lowbottgames.costsplitter.ui.components.Confirmation
import com.lowbottgames.costsplitter.ui.components.ContentListItem
import com.lowbottgames.costsplitter.ui.components.EditorScaffold
import com.lowbottgames.costsplitter.ui.components.NameField
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.SelectionField
import com.lowbottgames.costsplitter.ui.components.WarningText
import com.lowbottgames.costsplitter.ui.components.guardedDismiss
import com.lowbottgames.costsplitter.ui.components.initialFocus
import com.lowbottgames.costsplitter.ui.components.readableWidth
import com.lowbottgames.costsplitter.ui.components.submitOnEnter
import com.lowbottgames.costsplitter.ui.navigation.Deletion
import com.lowbottgames.costsplitter.ui.navigation.GuardEditor
import com.lowbottgames.costsplitter.ui.navigation.LocalDelete
import com.lowbottgames.costsplitter.ui.navigation.LocalNavigator
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.add
import costsplitter.shared.generated.resources.add_event
import costsplitter.shared.generated.resources.add_person
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.currency
import costsplitter.shared.generated.resources.delete
import costsplitter.shared.generated.resources.delete_event
import costsplitter.shared.generated.resources.delete_person
import costsplitter.shared.generated.resources.duplicate_person
import costsplitter.shared.generated.resources.edit_event
import costsplitter.shared.generated.resources.edit_person
import costsplitter.shared.generated.resources.error_event_name
import costsplitter.shared.generated.resources.error_name
import costsplitter.shared.generated.resources.error_no_persons
import costsplitter.shared.generated.resources.event_name
import costsplitter.shared.generated.resources.missing_person
import costsplitter.shared.generated.resources.name
import costsplitter.shared.generated.resources.persons
import costsplitter.shared.generated.resources.save
import costsplitter.shared.generated.resources.undo_person
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EventEditorRoute(
    eventId: Long?,
    repository: CostSplitterRepository,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventEditorViewModel = viewModel {
        EventEditorViewModel(eventId, repository, createSavedStateHandle())
    }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val delete = LocalDelete.current
    GuardEditor(uiState.isSaving, viewModel::hasChanges)
    val currentOnClose by rememberUpdatedState(onClose)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) currentOnClose()
    }

    EventEditorScreen(
        uiState = uiState,
        nameState = viewModel.nameState,
        isEditing = eventId != null,
        onCurrencySelect = viewModel::selectCurrency,
        onAddPerson = viewModel::addPerson,
        onUndo = viewModel::undoPerson,
        onDelete = eventId?.let { id ->
            {
                delete(Deletion(Res.string.delete_event, navigator::returnToEvents) { repository.deleteEvent(id) })
            }
        },
        onPersonClick = viewModel::editPerson,
        onClose = onClose,
        onSave = viewModel::save,
        modifier = modifier
    )
    uiState.personDialog?.let { dialog ->
        PersonDialog(
            state = dialog,
            people = uiState.people,
            onDelete = viewModel::removePerson,
            onConfirm = viewModel::confirmPerson,
            onDismiss = viewModel::dismissDialog
        )
    }
    if (uiState.showMissingPerson) {
        MissingPersonDialog(
            onAddPerson = viewModel::addPerson,
            onDismiss = viewModel::dismissDialog
        )
    }
}

@Composable
internal fun EventEditorScreen(
    uiState: EventEditorUiState,
    nameState: TextFieldState,
    isEditing: Boolean,
    onCurrencySelect: (String) -> Unit,
    onAddPerson: () -> Unit,
    onPersonClick: (Int) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit = {},
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    EditorScaffold(
        title = if (isEditing) Res.string.edit_event else Res.string.add_event,
        isLoaded = uiState.isLoaded,
        isSaving = uiState.isSaving,
        saveFailed = uiState.saveFailed,
        onDelete = onDelete,
        onClose = onClose,
        onSave = onSave,
        modifier = modifier
    ) {
        item {
            NameField(
                state = nameState,
                label = Res.string.event_name,
                error = Res.string.error_event_name.takeIf { uiState.showErrors && nameState.text.isBlank() },
                modifier = Modifier.readableWidth(),
                imeAction = ImeAction.Done
            )
        }
        item {
            SelectionField(
                label = Res.string.currency,
                options = CurrencySymbols,
                selected = uiState.currencySymbol,
                optionText = { it },
                onSelect = onCurrencySelect,
                modifier = Modifier.readableWidth()
            )
        }
        item {
            SectionHeader(title = Res.string.persons) {
                TextButton(onClick = onAddPerson) {
                    Text(stringResource(Res.string.add))
                }
            }
        }
        uiState.removed.lastOrNull()?.let { removed ->
            item {
                TextButton(onClick = onUndo) {
                    Text(stringResource(Res.string.undo_person, removed.person.name))
                }
            }
        }
        if (uiState.people.groupBy { it.name.trim().lowercase() }.any { it.value.size > 1 }) {
            item { WarningText(stringResource(Res.string.duplicate_person)) }
        }
        personRows(people = uiState.people, onPersonClick = onPersonClick)
    }
}

private fun LazyListScope.personRows(
    people: List<PersonDraft>,
    onPersonClick: (Int) -> Unit
) {
    itemsIndexed(people) { index, person ->
        ContentListItem(
            index = index,
            count = people.size,
            onClick = { onPersonClick(index) }
        ) {
            Text(text = person.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PersonDialog(
    state: PersonDialogState,
    people: List<PersonDraft>,
    onDelete: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val nameState = rememberTextFieldState(initialText = state.name)
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val name = nameState.text.trim().toString()
    val duplicate = people.withIndex().any { (index, person) ->
        index != state.index && person.name.trim().equals(name, ignoreCase = true)
    }
    val dismiss = guardedDismiss(nameState.text.toString() != state.name, onDismiss)
    val submit = { if (name.isEmpty()) showErrors = true else onConfirm(name) }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            TextButton(onClick = submit) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(Res.string.cancel)) }
        },
        title = {
            Text(stringResource(if (state.index == null) Res.string.add_person else Res.string.edit_person))
        },
        text = {
            Column(Modifier.submitOnEnter(submit)) {
                NameField(
                    state = nameState,
                    label = Res.string.name,
                    modifier = Modifier.initialFocus(),
                    error = Res.string.error_name.takeIf { showErrors && name.isEmpty() },
                    capitalization = KeyboardCapitalization.Words,
                    onSubmit = submit,
                    imeAction = ImeAction.Done
                )
                if (duplicate) WarningText(stringResource(Res.string.duplicate_person))
                if (state.index != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text(stringResource(Res.string.delete)) }
                }
            }
        }
    )
    if (confirmDelete) {
        Confirmation(Res.string.delete_person, onDelete, { confirmDelete = false })
    }
}

@Composable
private fun MissingPersonDialog(
    onAddPerson: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onAddPerson) {
                Text(stringResource(Res.string.add_person))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
        title = { Text(stringResource(Res.string.missing_person)) },
        text = { Text(stringResource(Res.string.error_no_persons)) }
    )
}

@Preview
@Composable
private fun EventEditorScreenPreview() {
    CostSplitterTheme {
        EventEditorScreen(
            uiState = EventEditorUiState(
                isLoaded = true,
                people = listOf(PersonDraft("Alex"), PersonDraft("Sam"))
            ),
            nameState = TextFieldState("Beach trip"),
            isEditing = true,
            onCurrencySelect = {},
            onAddPerson = {},
            onPersonClick = {},
            onClose = {},
            onSave = {}
        )
    }
}
