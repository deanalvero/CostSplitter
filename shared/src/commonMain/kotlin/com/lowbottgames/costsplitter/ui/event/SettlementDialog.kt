package com.lowbottgames.costsplitter.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.Repayment
import com.lowbottgames.costsplitter.model.canSettle
import com.lowbottgames.costsplitter.model.minimumPayments
import com.lowbottgames.costsplitter.model.personBalances
import com.lowbottgames.costsplitter.ui.components.AmountField
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.SelectionField
import com.lowbottgames.costsplitter.ui.components.WarningText
import com.lowbottgames.costsplitter.ui.components.guardedDismiss
import com.lowbottgames.costsplitter.ui.components.initialFocus
import com.lowbottgames.costsplitter.ui.components.submitOnEnter
import com.lowbottgames.costsplitter.ui.components.tryWrite
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.amount
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.close
import costsplitter.shared.generated.resources.delete
import costsplitter.shared.generated.resources.error_amount
import costsplitter.shared.generated.resources.from_person
import costsplitter.shared.generated.resources.record_repayment
import costsplitter.shared.generated.resources.repayments
import costsplitter.shared.generated.resources.save
import costsplitter.shared.generated.resources.save_failed
import costsplitter.shared.generated.resources.settle
import costsplitter.shared.generated.resources.settled
import costsplitter.shared.generated.resources.settlement_progress
import costsplitter.shared.generated.resources.suggested_payments
import costsplitter.shared.generated.resources.to_person
import costsplitter.shared.generated.resources.transfer
import costsplitter.shared.generated.resources.unbalanced
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettlementDialog(
    details: EventDetails,
    onRecord: suspend (Repayment) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val people = details.people
    val currency = details.event.currencySymbol
    val names = remember(people) { people.associate { it.id to it.name } }
    val complete = remember(details) { details.canSettle() }
    val plan by produceState<List<Repayment>?>(null, details) {
        value = null
        if (complete) {
            value = withContext(Dispatchers.Default) { minimumPayments(details.personBalances()) }
        }
    }
    var recording by rememberSaveable { mutableStateOf(false) }
    var suggestion by rememberSaveable { mutableStateOf(-1) }
    if (recording && people.size >= 2) {
        RepaymentDialog(
            people = people,
            currency = currency,
            initial = plan?.getOrNull(suggestion),
            onRecord = onRecord,
            onDismiss = { recording = false }
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settle)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SectionHeader(Res.string.suggested_payments)
                when {
                    !complete -> WarningText(stringResource(Res.string.unbalanced))
                    plan == null -> Text(stringResource(Res.string.settlement_progress))
                    plan.orEmpty().isEmpty() -> Text(stringResource(Res.string.settled))
                    else -> plan.orEmpty().forEachIndexed { index, payment ->
                        TextButton(onClick = {
                            suggestion = index
                            recording = true
                        }) {
                            Text(payment.label(names, currency))
                        }
                    }
                }
                if (people.size >= 2) {
                    TextButton(onClick = {
                        suggestion = -1
                        recording = true
                    }) { Text(stringResource(Res.string.record_repayment)) }
                }
                if (details.repayments.isNotEmpty()) {
                    SectionHeader(Res.string.repayments)
                    details.repayments.forEach { payment ->
                        Text(payment.label(names, currency))
                        TextButton(onClick = { onDelete(payment.id) }) {
                            Text(stringResource(Res.string.delete))
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun Repayment.label(names: Map<Long, String>, currency: String): String =
    stringResource(Res.string.transfer, names[fromId].orEmpty(), names[toId].orEmpty()) +
        " · " + amount.format(currency)

@Composable
private fun RepaymentDialog(
    people: List<Person>,
    currency: String,
    initial: Repayment?,
    onRecord: suspend (Repayment) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val ids = people.map(Person::id)
    val names = people.associate { it.id to it.name }
    val originalFrom = initial?.fromId ?: ids.first()
    val originalTo = initial?.toId ?: ids.first { it != originalFrom }
    val originalAmount = initial?.amount?.toDecimalString(currency).orEmpty()
    var from by rememberSaveable { mutableLongStateOf(originalFrom) }
    var to by rememberSaveable { mutableLongStateOf(originalTo) }
    val field = rememberTextFieldState(originalAmount)
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val dismiss = guardedDismiss(
        from != originalFrom || to != originalTo || field.text.toString() != originalAmount
    ) { if (!saving) onDismiss() }
    val amount = Money.parse(field.text, currency)?.takeIf { it > Money.Zero }
    val submit: () -> Unit = {
        if (amount == null) {
            showErrors = true
        } else if (!saving && from != to) {
            saving = true
            scope.launch {
                failed = !tryWrite { onRecord(Repayment(from, to, amount)) }
                saving = false
                if (!failed) onDismiss()
            }
        }
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(Res.string.record_repayment)) },
        confirmButton = {
            TextButton(enabled = !saving, onClick = submit) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = dismiss) { Text(stringResource(Res.string.cancel)) }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).submitOnEnter(submit),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AmountField(
                    state = field,
                    label = Res.string.amount,
                    currencySymbol = currency,
                    error = Res.string.error_amount.takeIf { showErrors && amount == null },
                    modifier = Modifier.initialFocus(),
                    onSubmit = submit
                )
                SelectionField(Res.string.from_person, ids, from, names::getValue, { selected ->
                    if (to == selected) to = from
                    from = selected
                })
                SelectionField(Res.string.to_person, ids - from, to, names::getValue, { to = it })
                if (failed) WarningText(stringResource(Res.string.save_failed))
            }
        }
    )
}
