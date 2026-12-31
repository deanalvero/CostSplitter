package com.lowbottgames.costsplitter.ui.components

import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.ic_add
import org.jetbrains.compose.resources.StringResource

@Composable
internal fun AddButton(
    contentDescription: StringResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        AppIcon(icon = Res.drawable.ic_add, contentDescription = contentDescription)
    }
}
