package com.lowbottgames.costsplitter.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.ic_more_vert
import costsplitter.shared.generated.resources.more_options
import costsplitter.shared.generated.resources.privacy
import costsplitter.shared.generated.resources.support
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal data class OverflowAction(
    val label: StringResource,
    val icon: DrawableResource,
    val onClick: () -> Unit
)

@Composable
internal fun OverflowMenu(
    actions: List<OverflowAction>,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        AppIconButton(
            icon = Res.drawable.ic_more_vert,
            contentDescription = Res.string.more_options,
            onClick = { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.label)) },
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                    leadingIcon = { AppIcon(action.icon) }
                )
            }
            listOf(
                Res.string.privacy to "https://deanalvero.github.io/CostSplitter/privacy.html",
                Res.string.support to "https://deanalvero.github.io/CostSplitter/support.html"
            ).forEach { (label, url) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        expanded = false
                        uriHandler.openUri(url)
                    }
                )
            }
        }
    }
}
