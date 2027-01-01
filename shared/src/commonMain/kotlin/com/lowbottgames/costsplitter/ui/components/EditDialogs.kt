package com.lowbottgames.costsplitter.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.cancel
import costsplitter.shared.generated.resources.delete
import costsplitter.shared.generated.resources.discard
import costsplitter.shared.generated.resources.discard_changes
import costsplitter.shared.generated.resources.keep_editing
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal suspend fun tryWrite(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    false
}

@Composable
internal fun Confirmation(
    message: StringResource,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    discard: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(if (discard) Res.string.discard else Res.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(if (discard) Res.string.keep_editing else Res.string.cancel))
            }
        }
    )
}

@Composable
internal fun guardedDismiss(changed: Boolean, dismiss: () -> Unit): () -> Unit {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        Confirmation(
            message = Res.string.discard_changes,
            onConfirm = dismiss,
            onDismiss = { confirm = false },
            discard = true
        )
    }
    return { if (changed) confirm = true else dismiss() }
}

@Composable
internal fun Modifier.initialFocus(): Modifier {
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) { requester.requestFocus() }
    return focusRequester(requester)
}

@Composable
internal fun Modifier.submitOnEnter(onSubmit: () -> Unit): Modifier {
    val submit by rememberUpdatedState(onSubmit)
    return onPreviewKeyEvent {
        if (it.key == Key.Enter || it.key == Key.NumPadEnter) {
            if (it.type == KeyEventType.KeyDown) submit()
            true
        } else false
    }
}

@Composable
internal fun WarningText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
