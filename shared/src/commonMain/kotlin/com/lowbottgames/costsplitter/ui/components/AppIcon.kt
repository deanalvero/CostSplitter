package com.lowbottgames.costsplitter.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppIcon(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    contentDescription: StringResource? = null
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription?.let { stringResource(it) },
        modifier = modifier
    )
}

@Composable
internal fun AppIconButton(
    icon: DrawableResource,
    contentDescription: StringResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        AppIcon(icon = icon, contentDescription = contentDescription)
    }
}
