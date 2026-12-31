package com.lowbottgames.costsplitter.ui.itemeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.lowbottgames.costsplitter.ui.components.AmountField
import com.lowbottgames.costsplitter.ui.components.AmountText
import com.lowbottgames.costsplitter.ui.components.AppIcon
import com.lowbottgames.costsplitter.ui.components.ContentListItem
import com.lowbottgames.costsplitter.ui.components.EditorScaffold
import com.lowbottgames.costsplitter.ui.components.NameField
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.SelectionField
import com.lowbottgames.costsplitter.ui.components.SupportingMessage
import com.lowbottgames.costsplitter.ui.components.readableWidth
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.add
import costsplitter.shared.generated.resources.add_item
import costsplitter.shared.generated.resources.add_payment
import costsplitter.shared.generated.resources.amount
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.edit_item
import costsplitter.shared.generated.resources.edit_payment
import costsplitter.shared.generated.resources.error_amount
import costsplitter.shared.generated.resources.error_item_name
import costsplitter.shared.generated.resources.ic_check
import costsplitter.shared.generated.resources.item_name
import costsplitter.shared.generated.resources.no_payments
import costsplitter.shared.generated.resources.no_person_selected
import costsplitter.shared.generated.resources.paid_by
import costsplitter.shared.generated.resources.paid_for
import costsplitter.shared.generated.resources.save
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
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorScaffold(
        title = if (isEditing) Res.string.edit_item else Res.string.add_item,
        isLoaded = uiState.isLoaded,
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
                error = Res.string.error_amount.takeIf {
                    uiState.showErrors && Money.parse(amountState.text) == null
                },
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
            SectionHeader(title = Res.string.paid_by) {
                TextButton(onClick = onAddPayment) {
                    Text(stringResource(Res.string.add))
                }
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

private fun List<Person>.nameOf(personId: Long): String = first { it.id == personId }.name

@Composable
private fun PaymentDialog(
    state: PaymentDialogState,
    people: List<Person>,
    currencySymbol: String,
    onConfirm: (Long, Money) -> Unit,
    onDismiss: () -> Unit
) {
    var personId by rememberSaveable { mutableLongStateOf(state.personId) }
    val amountState = rememberTextFieldState(initialText = state.amount?.toDecimalString().orEmpty())
    var showErrors by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = Money.parse(amountState.text)
                    if (amount == null) showErrors = true else onConfirm(personId, amount)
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
                    if (state.index == null) Res.string.add_payment else Res.string.edit_payment
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectionField(
                    label = Res.string.paid_by,
                    options = people.map(Person::id),
                    selected = personId,
                    optionText = people::nameOf,
                    onSelect = { personId = it }
                )
                AmountField(
                    state = amountState,
                    label = Res.string.amount,
                    currencySymbol = currencySymbol,
                    error = Res.string.error_amount.takeIf {
                        showErrors && Money.parse(amountState.text) == null
                    }
                )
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
