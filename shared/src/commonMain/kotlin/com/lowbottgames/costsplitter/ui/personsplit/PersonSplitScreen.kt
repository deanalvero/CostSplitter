package com.lowbottgames.costsplitter.ui.personsplit

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.ItemBalance
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.ui.components.AppIconButton
import com.lowbottgames.costsplitter.ui.components.BalanceText
import com.lowbottgames.costsplitter.ui.components.ContentList
import com.lowbottgames.costsplitter.ui.components.EmptyContent
import com.lowbottgames.costsplitter.ui.components.LoadingContent
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.readableWidth
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.back
import costsplitter.shared.generated.resources.ic_arrow_back
import costsplitter.shared.generated.resources.items
import costsplitter.shared.generated.resources.no_shares
import costsplitter.shared.generated.resources.repayments

@Composable
internal fun PersonSplitRoute(
    eventId: Long,
    personId: Long,
    repository: CostSplitterRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PersonSplitViewModel = viewModel { PersonSplitViewModel(eventId, personId, repository) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PersonSplitScreen(uiState = uiState, onBack = onBack, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonSplitScreen(
    uiState: PersonSplitUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    if (uiState is PersonSplitUiState.Ready) {
                        Text(text = uiState.personName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                subtitle = {
                    if (uiState is PersonSplitUiState.Ready) {
                        Text(uiState.total.format(uiState.currencySymbol))
                    }
                },
                navigationIcon = {
                    AppIconButton(
                        icon = Res.drawable.ic_arrow_back,
                        contentDescription = Res.string.back,
                        onClick = onBack
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { innerPadding ->
        when {
            uiState !is PersonSplitUiState.Ready -> LoadingContent(Modifier.padding(innerPadding))
            uiState.itemBalances.isEmpty() && uiState.repayments.isEmpty() -> EmptyContent(
                message = Res.string.no_shares,
                modifier = Modifier.padding(innerPadding)
            )
            else -> ContentList(contentPadding = innerPadding) {
                if (uiState.repayments.isNotEmpty()) {
                    item { SectionHeader(Res.string.repayments) }
                    items(uiState.repayments) { (person, amount) ->
                        ListItem(
                            content = { Text(person) },
                            trailingContent = { BalanceText(amount, uiState.currencySymbol) }
                        )
                    }
                    item { SectionHeader(Res.string.items) }
                }
                itemsIndexed(
                    items = uiState.itemBalances,
                    key = { _, itemBalance -> itemBalance.item.id }
                ) { index, (item, balance) ->
                    SegmentedListItem(
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = uiState.itemBalances.size
                        ),
                        modifier = Modifier.readableWidth(),
                        trailingContent = { BalanceText(balance, uiState.currencySymbol) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PersonSplitScreenPreview() {
    CostSplitterTheme {
        PersonSplitScreen(
            uiState = PersonSplitUiState.Ready(
                personName = "Alex",
                currencySymbol = "$",
                total = Money(15775),
                itemBalances = listOf(
                    ItemBalance(Item(1, "Hotel", Money(30000), emptyList(), emptyList()), Money(20000)),
                    ItemBalance(Item(2, "Groceries", Money(8450), emptyList(), emptyList()), Money(-4225))
                )
            ),
            onBack = {}
        )
    }
}
