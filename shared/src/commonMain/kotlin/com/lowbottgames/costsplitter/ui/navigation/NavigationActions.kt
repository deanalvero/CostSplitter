package com.lowbottgames.costsplitter.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.lowbottgames.costsplitter.data.UndoDeletion
import com.lowbottgames.costsplitter.ui.components.Confirmation
import com.lowbottgames.costsplitter.ui.components.tryWrite
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.deleted
import costsplitter.shared.generated.resources.discard_changes
import costsplitter.shared.generated.resources.save_failed
import costsplitter.shared.generated.resources.undo
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal class Deletion(
    val message: StringResource,
    val after: () -> Unit = {},
    val remove: suspend () -> UndoDeletion
)

internal val LocalDelete = staticCompositionLocalOf<(Deletion) -> Unit> { error("No deletion host") }

@Composable
internal fun NavigationActions(navigator: Navigator, modifier: Modifier, content: @Composable () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var request by remember { mutableStateOf<Deletion?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val undo = stringResource(Res.string.undo)
    val deleted = stringResource(Res.string.deleted)
    val error = stringResource(Res.string.save_failed)
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalNavigator provides navigator,
            LocalDelete provides { request = it },
            content = content
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (navigator.pending != null) {
        Confirmation(
            Res.string.discard_changes,
            navigator::confirmDiscard,
            navigator::keepEditing,
            discard = true
        )
    }
    request?.let { deletion ->
        Confirmation(
            message = deletion.message,
            onDismiss = { if (!deleting) request = null },
            onConfirm = {
                if (!deleting) {
                    deleting = true
                    scope.launch {
                        val success = tryWrite {
                            val restore = deletion.remove()
                            deletion.after()
                            request = null
                            deleting = false
                            if (snackbar.showSnackbar(deleted, undo, duration = SnackbarDuration.Long) ==
                                SnackbarResult.ActionPerformed
                            ) {
                                restore.restore()
                            }
                        }
                        if (!success) {
                            deleting = false
                            request = null
                            snackbar.showSnackbar(error)
                        }
                    }
                }
            }
        )
    }
}
