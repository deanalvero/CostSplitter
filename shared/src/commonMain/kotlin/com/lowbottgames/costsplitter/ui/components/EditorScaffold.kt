package com.lowbottgames.costsplitter.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.close
import costsplitter.shared.generated.resources.delete
import costsplitter.shared.generated.resources.ic_close
import costsplitter.shared.generated.resources.save
import costsplitter.shared.generated.resources.save_failed
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorScaffold(
    title: StringResource,
    isLoaded: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean,
    saveFailed: Boolean,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(title)) },
                    navigationIcon = {
                        AppIconButton(
                            icon = Res.drawable.ic_close,
                            contentDescription = Res.string.close,
                            onClick = onClose
                        )
                    },
                    actions = {
                        if (onDelete != null) {
                            TextButton(onClick = onDelete, enabled = isLoaded && !isSaving) {
                                Text(stringResource(Res.string.delete))
                            }
                        }
                        Button(onClick = onSave, enabled = isLoaded && !isSaving) {
                            Text(stringResource(Res.string.save))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    contentPadding = PaddingValues(start = 4.dp, end = 16.dp)
                )
                if (saveFailed) {
                    WarningText(stringResource(Res.string.save_failed), Modifier.padding(16.dp))
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { innerPadding ->
        if (isLoaded) {
            ContentList(contentPadding = innerPadding, content = content)
        } else {
            LoadingContent(Modifier.padding(innerPadding))
        }
    }
}
