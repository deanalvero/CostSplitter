package com.lowbottgames.costsplitter.ui.event

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.PersonBalance
import com.lowbottgames.costsplitter.model.paid
import com.lowbottgames.costsplitter.ui.components.AddButton
import com.lowbottgames.costsplitter.ui.components.AmountText
import com.lowbottgames.costsplitter.ui.components.AppIconButton
import com.lowbottgames.costsplitter.ui.components.BalanceText
import com.lowbottgames.costsplitter.ui.components.ContentList
import com.lowbottgames.costsplitter.ui.components.ContentListItem
import com.lowbottgames.costsplitter.ui.components.EmptyContent
import com.lowbottgames.costsplitter.ui.components.FabClearance
import com.lowbottgames.costsplitter.ui.components.LoadingContent
import com.lowbottgames.costsplitter.ui.components.OverflowAction
import com.lowbottgames.costsplitter.ui.components.OverflowMenu
import com.lowbottgames.costsplitter.ui.components.SectionHeader
import com.lowbottgames.costsplitter.ui.components.SupportingMessage
import com.lowbottgames.costsplitter.ui.components.WarningText
import com.lowbottgames.costsplitter.ui.navigation.Deletion
import com.lowbottgames.costsplitter.ui.navigation.LocalDelete
import com.lowbottgames.costsplitter.ui.share.ShareDialog
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.add_item
import costsplitter.shared.generated.resources.back
import costsplitter.shared.generated.resources.cost_split
import costsplitter.shared.generated.resources.delete_repayment
import costsplitter.shared.generated.resources.edit_event
import costsplitter.shared.generated.resources.gets_back
import costsplitter.shared.generated.resources.ic_add
import costsplitter.shared.generated.resources.ic_arrow_back
import costsplitter.shared.generated.resources.ic_edit
import costsplitter.shared.generated.resources.ic_settle
import costsplitter.shared.generated.resources.ic_share
import costsplitter.shared.generated.resources.ic_star
import costsplitter.shared.generated.resources.items
import costsplitter.shared.generated.resources.no_items
import costsplitter.shared.generated.resources.owes
import costsplitter.shared.generated.resources.payment_mismatch
import costsplitter.shared.generated.resources.rate
import costsplitter.shared.generated.resources.settle
import costsplitter.shared.generated.resources.settled
import costsplitter.shared.generated.resources.share
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val SideBySideMinWidth = 720.dp

private enum class EventTab(val title: StringResource) {
    Items(Res.string.items),
    CostSplit(Res.string.cost_split)
}

@Composable
internal fun EventRoute(
    eventId: Long,
    repository: CostSplitterRepository,
    selectedItemId: Long?,
    selectedPersonId: Long?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onAddItem: () -> Unit,
    onItemClick: (Long) -> Unit,
    onPersonClick: (Long) -> Unit,
    onRate: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventViewModel = viewModel { EventViewModel(eventId, repository) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val delete = LocalDelete.current
    var settling by rememberSaveable(eventId) { mutableStateOf(false) }
    var sharing by rememberSaveable(eventId) { mutableStateOf(false) }
    val details = (uiState as? EventUiState.Ready)?.details
    if (details != null && settling) {
        SettlementDialog(
            details = details,
            onRecord = { repository.recordRepayment(eventId, it) },
            onDelete = { id ->
                delete(Deletion(Res.string.delete_repayment, after = { settling = false }) {
                    repository.deleteRepayment(eventId, id)
                })
            },
            onDismiss = { settling = false }
        )
    }
    if (details != null && sharing) {
        ShareDialog(details) { sharing = false }
    }
    EventScreen(
        uiState = uiState,
        onSettle = { settling = true },
        onShare = { sharing = true },
        selectedItemId = selectedItemId,
        selectedPersonId = selectedPersonId,
        showBackButton = showBackButton,
        onBack = onBack,
        onEditEvent = onEditEvent,
        onAddItem = onAddItem,
        onItemClick = onItemClick,
        onPersonClick = onPersonClick,
        onRate = onRate,
        modifier = modifier
    )
}

@Composable
internal fun EventScreen(
    uiState: EventUiState,
    selectedItemId: Long?,
    selectedPersonId: Long?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onAddItem: () -> Unit,
    onItemClick: (Long) -> Unit,
    onPersonClick: (Long) -> Unit,
    onSettle: () -> Unit,
    onShare: () -> Unit,
    onRate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState { EventTab.entries.size }

    LaunchedEffect(selectedItemId, selectedPersonId) {
        when {
            selectedItemId != null -> pagerState.requestScrollToPage(EventTab.Items.ordinal)
            selectedPersonId != null -> pagerState.requestScrollToPage(EventTab.CostSplit.ordinal)
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val isSideBySide = maxWidth >= SideBySideMinWidth
        Scaffold(
            topBar = {
                Column {
                    EventTopBar(
                        title = (uiState as? EventUiState.Ready)?.name.orEmpty(),
                        showBackButton = showBackButton,
                        onBack = onBack,
                        onEditEvent = onEditEvent,
                        onAddItem = onAddItem,
                        onSettle = onSettle,
                        onShare = onShare,
                        onRate = onRate
                    )
                    if (!isSideBySide) {
                        EventTabRow(pagerState)
                    }
                }
            },
            floatingActionButton = {
                AddButton(
                    contentDescription = Res.string.add_item,
                    onClick = onAddItem,
                    modifier = Modifier.animateFloatingActionButton(
                        visible = isSideBySide || pagerState.targetPage == EventTab.Items.ordinal,
                        alignment = Alignment.BottomEnd
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) { innerPadding ->
            when (uiState) {
                EventUiState.Loading -> LoadingContent(Modifier.padding(innerPadding))
                is EventUiState.Ready -> if (isSideBySide) {
                    EventColumns(
                        uiState = uiState,
                        selectedItemId = selectedItemId,
                        selectedPersonId = selectedPersonId,
                        onItemClick = onItemClick,
                        onPersonClick = onPersonClick,
                        contentPadding = innerPadding
                    )
                } else {
                    EventPager(
                        uiState = uiState,
                        pagerState = pagerState,
                        selectedItemId = selectedItemId,
                        selectedPersonId = selectedPersonId,
                        onItemClick = onItemClick,
                        onPersonClick = onPersonClick,
                        contentPadding = innerPadding
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventTopBar(
    title: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onAddItem: () -> Unit,
    onSettle: () -> Unit,
    onShare: () -> Unit,
    onRate: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = {
            if (showBackButton) {
                AppIconButton(
                    icon = Res.drawable.ic_arrow_back,
                    contentDescription = Res.string.back,
                    onClick = onBack
                )
            }
        },
        actions = {
            AppIconButton(
                icon = Res.drawable.ic_edit,
                contentDescription = Res.string.edit_event,
                onClick = onEditEvent
            )
            OverflowMenu(
                actions = listOf(
                    OverflowAction(Res.string.add_item, Res.drawable.ic_add, onAddItem),
                    OverflowAction(Res.string.settle, Res.drawable.ic_settle, onSettle),
                    OverflowAction(Res.string.share, Res.drawable.ic_share, onShare),
                    OverflowAction(Res.string.rate, Res.drawable.ic_star, onRate)
                )
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventTabRow(
    pagerState: PagerState,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    PrimaryTabRow(
        selectedTabIndex = pagerState.targetPage,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        EventTab.entries.forEach { tab ->
            Tab(
                selected = pagerState.targetPage == tab.ordinal,
                onClick = {
                    coroutineScope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                },
                text = { Text(stringResource(tab.title)) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EventPager(
    uiState: EventUiState.Ready,
    pagerState: PagerState,
    selectedItemId: Long?,
    selectedPersonId: Long?,
    onItemClick: (Long) -> Unit,
    onPersonClick: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        when (EventTab.entries[page]) {
            EventTab.Items -> if (uiState.items.isEmpty()) {
                EmptyContent(message = Res.string.no_items, modifier = Modifier.padding(contentPadding))
            } else {
                ContentList(contentPadding = contentPadding + FabClearance) {
                    itemRows(uiState.items, uiState.currencySymbol, selectedItemId, onItemClick)
                }
            }
            EventTab.CostSplit -> ContentList(contentPadding = contentPadding) {
                balanceRows(uiState.balances, uiState.currencySymbol, selectedPersonId, onPersonClick)
            }
        }
    }
}

@Composable
private fun EventColumns(
    uiState: EventUiState.Ready,
    selectedItemId: Long?,
    selectedPersonId: Long?,
    onItemClick: (Long) -> Unit,
    onPersonClick: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        ContentList(contentPadding = FabClearance, modifier = Modifier.weight(1f)) {
            item { SectionHeader(title = Res.string.items) }
            if (uiState.items.isEmpty()) {
                item { SupportingMessage(Res.string.no_items) }
            }
            itemRows(uiState.items, uiState.currencySymbol, selectedItemId, onItemClick)
        }
        ContentList(contentPadding = FabClearance, modifier = Modifier.weight(1f)) {
            item { SectionHeader(title = Res.string.cost_split) }
            balanceRows(uiState.balances, uiState.currencySymbol, selectedPersonId, onPersonClick)
        }
    }
}

private fun LazyListScope.itemRows(
    items: List<Item>,
    currencySymbol: String,
    selectedItemId: Long?,
    onItemClick: (Long) -> Unit
) {
    itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
        ContentListItem(
            index = index,
            count = items.size,
            onClick = { onItemClick(item.id) },
            selected = item.id == selectedItemId,
            trailingContent = { AmountText(item.amount, currencySymbol) },
            supportingContent = {
                Column {
                    val subtitle = listOf(item.date, item.category).filter(String::isNotBlank).joinToString(" · ")
                    if (subtitle.isNotEmpty()) Text(subtitle)
                    if (item.paid != item.amount) {
                        WarningText(
                            stringResource(
                                Res.string.payment_mismatch,
                                item.paid.format(currencySymbol),
                                item.amount.format(currencySymbol)
                            )
                        )
                    }
                }
            }
        ) {
            Text(text = item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun LazyListScope.balanceRows(
    balances: List<PersonBalance>,
    currencySymbol: String,
    selectedPersonId: Long?,
    onPersonClick: (Long) -> Unit
) {
    itemsIndexed(balances, key = { _, balance -> balance.person.id }) { index, (person, balance) ->
        ContentListItem(
            index = index,
            count = balances.size,
            onClick = { onPersonClick(person.id) },
            selected = person.id == selectedPersonId,
            trailingContent = { BalanceText(balance, currencySymbol) },
            supportingContent = { Text(stringResource(balance.statusLabel())) }
        ) {
            Text(text = person.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun Money.statusLabel(): StringResource = when {
    this > Money.Zero -> Res.string.gets_back
    this < Money.Zero -> Res.string.owes
    else -> Res.string.settled
}

@Preview
@Composable
private fun EventScreenPreview() {
    CostSplitterTheme {
        EventScreen(
            uiState = EventUiState.Ready(
                details = EventDetails(Event(1, "Beach trip", "$"), emptyList(), emptyList()),
                name = "Beach trip",
                currencySymbol = "$",
                items = listOf(
                    Item(1, "Hotel", Money(30000), listOf(1, 2, 3), emptyList()),
                    Item(2, "Groceries", Money(8450), listOf(1, 2), emptyList())
                ),
                balances = listOf(
                    PersonBalance(Person(1, "Alex"), Money(15775)),
                    PersonBalance(Person(2, "Sam"), Money(-14225))
                )
            ),
            selectedItemId = null,
            selectedPersonId = null,
            showBackButton = true,
            onBack = {},
            onEditEvent = {},
            onAddItem = {},
            onItemClick = {},
            onPersonClick = {},
            onSettle = {},
            onShare = {},
            onRate = {}
        )
    }
}
