package com.lowbottgames.costsplitter.ui.itemeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.PaymentDraft
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.SplitMode
import com.lowbottgames.costsplitter.model.isValidDate
import com.lowbottgames.costsplitter.model.isWholeCurrency
import com.lowbottgames.costsplitter.model.sum
import com.lowbottgames.costsplitter.ui.components.AmountField
import com.lowbottgames.costsplitter.ui.components.AmountText
import com.lowbottgames.costsplitter.ui.components.AppIcon
import com.lowbottgames.costsplitter.ui.components.ContentListItem
import com.lowbottgames.costsplitter.ui.components.EditorScaffold
import com.lowbottgames.costsplitter.ui.components.NameField
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.SelectionField
import com.lowbottgames.costsplitter.ui.components.SupportingMessage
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
import costsplitter.shared.generated.resources.add_item
import costsplitter.shared.generated.resources.add_payment
import costsplitter.shared.generated.resources.amount
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.category
import costsplitter.shared.generated.resources.date
import costsplitter.shared.generated.resources.delete
import costsplitter.shared.generated.resources.delete_item
import costsplitter.shared.generated.resources.edit_item
import costsplitter.shared.generated.resources.edit_payment
import costsplitter.shared.generated.resources.equal
import costsplitter.shared.generated.resources.error_amount
import costsplitter.shared.generated.resources.error_item_name
import costsplitter.shared.generated.resources.exact
import costsplitter.shared.generated.resources.ic_check
import costsplitter.shared.generated.resources.invalid_date
import costsplitter.shared.generated.resources.invalid_exact
import costsplitter.shared.generated.resources.invalid_percent
import costsplitter.shared.generated.resources.invalid_shares
import costsplitter.shared.generated.resources.item_name
import costsplitter.shared.generated.resources.no_payments
import costsplitter.shared.generated.resources.no_person_selected
import costsplitter.shared.generated.resources.notes
import costsplitter.shared.generated.resources.paid_by
import costsplitter.shared.generated.resources.paid_for
import costsplitter.shared.generated.resources.payment_mismatch
import costsplitter.shared.generated.resources.percent
import costsplitter.shared.generated.resources.save
import costsplitter.shared.generated.resources.shares
import costsplitter.shared.generated.resources.split_mode
import costsplitter.shared.generated.resources.undo_payment
import costsplitter.shared.generated.resources.whole_only
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ItemEditorRoute(
    eventId: Long,
    itemId: Long?,
    repository: CostSplitterRepository,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ItemEditorViewModel = viewModel {
        ItemEditorViewModel(eventId, itemId, repository, createSavedStateHandle())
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

    ItemEditorScreen(
        uiState = uiState,
        nameState = viewModel.nameState,
        amountState = viewModel.amountState,
        isEditing = itemId != null,
        onParticipantToggle = viewModel::toggleParticipant,
        onAddPayment = viewModel::addPayment,
        onDelete = itemId?.let { id ->
            {
                delete(Deletion(Res.string.delete_item, navigator::pop) { repository.deleteItem(eventId, id) })
            }
        },
        onUndo = viewModel::undoPayment,
        onMode = viewModel::changeMode,
        onSplit = viewModel::changeSplit,
        onDate = viewModel::changeDate,
        onCategory = viewModel::changeCategory,
        onNotes = viewModel::changeNotes,
        onPaymentClick = viewModel::editPayment,
        onClose = onClose,
        onSave = viewModel::save,
        modifier = modifier
    )
    uiState.paymentDialog?.let { dialog ->
        PaymentDialog(
            state = dialog,
            people = uiState.people,
            currencySymbol = uiState.currencySymbol,
            onDelete = viewModel::removePayment,
            onConfirm = viewModel::confirmPayment,
            onDismiss = viewModel::dismissDialog
        )
    }
}

@Composable
internal fun ItemEditorScreen(
    uiState: ItemEditorUiState,
    nameState: TextFieldState,
    amountState: TextFieldState,
    isEditing: Boolean,
    onParticipantToggle: (Long) -> Unit,
    onAddPayment: () -> Unit,
    onPaymentClick: (Int) -> Unit,
    onMode: (SplitMode) -> Unit = {},
    onSplit: (Long, String) -> Unit = { _, _ -> },
    onDate: (String) -> Unit = {},
    onCategory: (String) -> Unit = {},
    onNotes: (String) -> Unit = {},
    onClose: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit = {},
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currencySymbol
    val amount = Money.parse(amountState.text, currency)
    val total = uiState.payments.map { it.amount }.sum()
    EditorScaffold(
        title = if (isEditing) Res.string.edit_item else Res.string.add_item,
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
                label = Res.string.item_name,
                error = Res.string.error_item_name.takeIf { uiState.showErrors && nameState.text.isBlank() },
                modifier = Modifier.readableWidth()
            )
        }
        item {
            AmountField(
                state = amountState,
                label = Res.string.amount,
                currencySymbol = uiState.currencySymbol,
                error = amountError(amountState, currency, uiState.showErrors),
                modifier = Modifier.readableWidth()
            )
        }
        item {
            ParticipantSelector(
                people = uiState.people,
                selectedIds = uiState.participantIds,
                onToggle = onParticipantToggle
            )
        }
        item {
            SelectionField(
                label = Res.string.split_mode,
                options = SplitMode.entries,
                selected = uiState.splitMode,
                optionText = splitLabels()::getValue,
                onSelect = onMode,
                modifier = Modifier.readableWidth()
            )
        }
        if (uiState.splitMode != SplitMode.Equal) {
            val selected = uiState.people.filter { it.id in uiState.participantIds }
            itemsIndexed(selected, key = { _, person -> person.id }) { _, person ->
                OutlinedTextField(
                    value = uiState.splitValues[person.id].orEmpty(),
                    onValueChange = { onSplit(person.id, it) },
                    label = { Text(person.name) },
                    modifier = Modifier.readableWidth(),
                    suffix = {
                        when (uiState.splitMode) {
                            SplitMode.Percent -> Text("%")
                            SplitMode.Exact -> Text(currency)
                            else -> Unit
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        }
        if (amount != null && uiState.validSplit(amount) == null && uiState.showErrors) {
            item { WarningText(stringResource(uiState.splitError())) }
        }
        item {
            SectionHeader(title = Res.string.paid_by) {
                TextButton(onClick = onAddPayment) {
                    Text(stringResource(Res.string.add))
                }
            }
        }
        if (amount != null && amount != total) {
            item {
                WarningText(
                    stringResource(Res.string.payment_mismatch, total.format(currency), amount.format(currency)),
                    Modifier.readableWidth()
                )
            }
        }
        if (uiState.removed.isNotEmpty()) {
            item {
                TextButton(onClick = onUndo) { Text(stringResource(Res.string.undo_payment)) }
            }
        }
        if (uiState.payments.isEmpty()) {
            item { SupportingMessage(Res.string.no_payments) }
        }
        paymentRows(
            payments = uiState.payments,
            people = uiState.people,
            currencySymbol = uiState.currencySymbol,
            onPaymentClick = onPaymentClick
        )
        item {
            val invalid = uiState.showErrors && !isValidDate(uiState.date)
            OutlinedTextField(
                value = uiState.date,
                onValueChange = onDate,
                label = { Text(stringResource(Res.string.date)) },
                modifier = Modifier.readableWidth(),
                isError = invalid,
                singleLine = true
            )
            if (invalid) WarningText(stringResource(Res.string.invalid_date))
        }
        item {
            OutlinedTextField(
                value = uiState.category,
                onValueChange = onCategory,
                label = { Text(stringResource(Res.string.category)) },
                modifier = Modifier.readableWidth(),
                singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = uiState.notes,
                onValueChange = onNotes,
                label = { Text(stringResource(Res.string.notes)) },
                modifier = Modifier.readableWidth(),
                minLines = 2
            )
        }
    }
}

@Composable
private fun ParticipantSelector(
    people: List<Person>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.readableWidth()) {
        SectionHeader(title = Res.string.paid_for)
        if (selectedIds.isEmpty()) {
            SupportingMessage(Res.string.no_person_selected)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            people.forEach { person ->
                val selected = person.id in selectedIds
                FilterChip(
                    selected = selected,
                    onClick = { onToggle(person.id) },
                    label = { Text(person.name) },
                    leadingIcon = if (selected) {
                        { AppIcon(Res.drawable.ic_check, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

private fun LazyListScope.paymentRows(
    payments: List<PaymentDraft>,
    people: List<Person>,
    currencySymbol: String,
    onPaymentClick: (Int) -> Unit
) {
    itemsIndexed(payments) { index, payment ->
        ContentListItem(
            index = index,
            count = payments.size,
            onClick = { onPaymentClick(index) },
            trailingContent = { AmountText(payment.amount, currencySymbol) }
        ) {
            Text(
                text = people.nameOf(payment.personId),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun List<Person>.nameOf(personId: Long): String = firstOrNull { it.id == personId }?.name.orEmpty()

@Composable
private fun PaymentDialog(
    state: PaymentDialogState,
    people: List<Person>,
    currencySymbol: String,
    onDelete: () -> Unit,
    onConfirm: (Long, Money) -> Unit,
    onDismiss: () -> Unit
) {
    var personId by rememberSaveable { mutableLongStateOf(state.personId) }
    val amountState = rememberTextFieldState(initialText = state.amount?.toDecimalString(currencySymbol).orEmpty())
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val dismiss = guardedDismiss(
        personId != state.personId ||
            amountState.text.toString() != state.amount?.toDecimalString(currencySymbol).orEmpty(),
        onDismiss
    )
    val submit = {
        val amount = Money.parse(amountState.text, currencySymbol)
        if (amount == null) showErrors = true else onConfirm(personId, amount)
    }
    AlertDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            TextButton(onClick = submit) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(Res.string.cancel)) }
        },
        title = {
            Text(
                stringResource(
                    if (state.index == null) Res.string.add_payment else Res.string.edit_payment
                )
            )
        },
        text = {
            Column(Modifier.submitOnEnter(submit), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountField(
                    state = amountState,
                    label = Res.string.amount,
                    currencySymbol = currencySymbol,
                    modifier = Modifier.initialFocus(),
                    onSubmit = submit,
                    error = amountError(amountState, currencySymbol, showErrors)
                )
                SelectionField(
                    label = Res.string.paid_by,
                    options = people.map(Person::id),
                    selected = personId,
                    optionText = people::nameOf,
                    onSelect = { personId = it }
                )
                if (state.index != null) {
                    TextButton(onClick = onDelete) { Text(stringResource(Res.string.delete)) }
                }
            }
        }
    )
}

@Preview
@Composable
private fun ItemEditorScreenPreview() {
    CostSplitterTheme {
        ItemEditorScreen(
            uiState = ItemEditorUiState(
                isLoaded = true,
                currencySymbol = "$",
                people = listOf(Person(1, "Alex"), Person(2, "Sam"), Person(3, "Kim")),
                participantIds = setOf(1, 2),
                payments = listOf(PaymentDraft(personId = 1, amount = Money(30000)))
            ),
            nameState = TextFieldState("Hotel"),
            amountState = TextFieldState("300.00"),
            isEditing = true,
            onParticipantToggle = {},
            onAddPayment = {},
            onPaymentClick = {},
            onClose = {},
            onSave = {}
        )
    }
}

private fun amountError(state: TextFieldState, currency: String, show: Boolean): StringResource? =
    when {
        !show || Money.parse(state.text, currency) != null -> null
        currency.isWholeCurrency() && Money.parse(state.text) != null -> Res.string.whole_only
        else -> Res.string.error_amount
    }

@Composable
private fun splitLabels() = mapOf(
    SplitMode.Equal to stringResource(Res.string.equal),
    SplitMode.Shares to stringResource(Res.string.shares),
    SplitMode.Percent to stringResource(Res.string.percent),
    SplitMode.Exact to stringResource(Res.string.exact)
)

private fun ItemEditorUiState.splitError(): StringResource = when {
    participantIds.isEmpty() -> Res.string.no_person_selected
    splitMode == SplitMode.Shares -> Res.string.invalid_shares
    splitMode == SplitMode.Percent -> Res.string.invalid_percent
    else -> Res.string.invalid_exact
}
