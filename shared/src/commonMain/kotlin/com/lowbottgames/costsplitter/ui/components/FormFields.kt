package com.lowbottgames.costsplitter.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.lowbottgames.costsplitter.model.Money
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private object AmountInputTransformation : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        if (!Money.isPartialAmount(asCharSequence())) {
            revertAllChanges()
        }
    }
}

@Composable
internal fun NameField(
    state: TextFieldState,
    label: StringResource,
    error: StringResource?,
    modifier: Modifier = Modifier,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    onSubmit: (() -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Next
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(stringResource(label)) },
        supportingText = error?.let { { Text(stringResource(it)) } },
        isError = error != null,
        keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = imeAction),
        onKeyboardAction = if (onSubmit != null) { { onSubmit() } } else null,
        lineLimits = TextFieldLineLimits.SingleLine
    )
}

@Composable
internal fun AmountField(
    state: TextFieldState,
    label: StringResource,
    currencySymbol: String,
    error: StringResource?,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(stringResource(label)) },
        prefix = { Text("$currencySymbol ") },
        supportingText = error?.let { { Text(stringResource(it)) } },
        isError = error != null,
        inputTransformation = AmountInputTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        onKeyboardAction = if (onSubmit != null) { { onSubmit() } } else null,
        lineLimits = TextFieldLineLimits.SingleLine
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SelectionField(
    label: StringResource,
    options: List<T>,
    selected: T,
    optionText: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = optionText(selected),
            onValueChange = {},
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            readOnly = true,
            textStyle = MaterialTheme.typography.bodyLarge,
            label = { Text(stringResource(label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionText(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
