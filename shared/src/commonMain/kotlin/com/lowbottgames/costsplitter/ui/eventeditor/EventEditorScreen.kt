package com.lowbottgames.costsplitter.ui.eventeditor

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
import com.lowbottgames.costsplitter.ui.components.ContentListItem
import com.lowbottgames.costsplitter.ui.components.EditorScaffold
import com.lowbottgames.costsplitter.ui.components.NameField
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.SelectionField
import com.lowbottgames.costsplitter.ui.components.readableWidth
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.add
import costsplitter.shared.generated.resources.add_event
import costsplitter.shared.generated.resources.add_person
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.currency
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
        onPersonClick = viewModel::editPerson,
        onClose = onClose,
        onSave = viewModel::save,
        modifier = modifier
    )
    uiState.personDialog?.let { dialog ->
        PersonDialog(
            state = dialog,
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
    modifier: Modifier = Modifier
) {
    EditorScaffold(
        title = if (isEditing) Res.string.edit_event else Res.string.add_event,
        isLoaded = uiState.isLoaded,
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
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val nameState = rememberTextFieldState(initialText = state.name)
    var showErrors by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val name = nameState.text.trim().toString()
                    if (name.isEmpty()) showErrors = true else onConfirm(name)
                }
            ) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
        title = {
            Text(
                stringResource(
                    if (state.index == null) Res.string.add_person else Res.string.edit_person
                )
            )
        },
        text = {
            NameField(
                state = nameState,
                label = Res.string.name,
                error = Res.string.error_name.takeIf { showErrors && nameState.text.isBlank() },
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            )
        }
    )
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
