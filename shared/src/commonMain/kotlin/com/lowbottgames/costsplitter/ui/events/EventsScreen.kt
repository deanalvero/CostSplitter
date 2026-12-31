package com.lowbottgames.costsplitter.ui.events

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.ui.components.AddButton
import com.lowbottgames.costsplitter.ui.components.ContentList
import com.lowbottgames.costsplitter.ui.components.ContentListItem
import com.lowbottgames.costsplitter.ui.components.EmptyContent
import com.lowbottgames.costsplitter.ui.components.FabClearance
import com.lowbottgames.costsplitter.ui.components.LoadingContent
import com.lowbottgames.costsplitter.ui.components.OverflowAction
import com.lowbottgames.costsplitter.ui.components.OverflowMenu
import com.lowbottgames.costsplitter.ui.theme.CostSplitterTheme
import costsplitter.shared.generated.resources.Res
import costsplitter.shared.generated.resources.add_event
import costsplitter.shared.generated.resources.app_name
import costsplitter.shared.generated.resources.ic_add
import costsplitter.shared.generated.resources.ic_star
import costsplitter.shared.generated.resources.no_event_selected
import costsplitter.shared.generated.resources.no_events
import costsplitter.shared.generated.resources.rate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EventsRoute(
    repository: CostSplitterRepository,
    selectedEventId: Long?,
    onEventClick: (Long) -> Unit,
    onAddEvent: () -> Unit,
    onRate: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventsViewModel = viewModel { EventsViewModel(repository) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    EventsScreen(
        uiState = uiState,
        selectedEventId = selectedEventId,
        onEventClick = onEventClick,
        onAddEvent = onAddEvent,
        onRate = onRate,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventsScreen(
    uiState: EventsUiState,
    selectedEventId: Long?,
    onEventClick: (Long) -> Unit,
    onAddEvent: () -> Unit,
    onRate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(Res.string.app_name)) },
                actions = {
                    OverflowMenu(
                        actions = listOf(
                            OverflowAction(Res.string.add_event, Res.drawable.ic_add, onAddEvent),
                            OverflowAction(Res.string.rate, Res.drawable.ic_star, onRate)
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            AddButton(contentDescription = Res.string.add_event, onClick = onAddEvent)
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { innerPadding ->
        when (uiState) {
            EventsUiState.Loading -> LoadingContent(Modifier.padding(innerPadding))
            is EventsUiState.Ready -> EventList(
                events = uiState.events,
                selectedEventId = selectedEventId,
                onEventClick = onEventClick,
                contentPadding = innerPadding
            )
        }
    }
}

@Composable
private fun EventList(
    events: List<Event>,
    selectedEventId: Long?,
    onEventClick: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) {
        EmptyContent(message = Res.string.no_events, modifier = modifier.padding(contentPadding))
        return
    }
    ContentList(contentPadding = contentPadding + FabClearance, modifier = modifier) {
        itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
            ContentListItem(
                index = index,
                count = events.size,
                onClick = { onEventClick(event.id) },
                selected = event.id == selectedEventId,
                leadingContent = { CurrencyBadge(event.currencySymbol) }
            ) {
                Text(text = event.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CurrencyBadge(
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(40.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = currencySymbol,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun NoEventSelected(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        EmptyContent(message = Res.string.no_event_selected)
    }
}

@Preview
@Composable
private fun EventsScreenPreview() {
    CostSplitterTheme {
        EventsScreen(
            uiState = EventsUiState.Ready(
                listOf(
                    Event(id = 1, name = "Beach trip", currencySymbol = "$"),
                    Event(id = 2, name = "Team dinner", currencySymbol = "₱")
                )
            ),
            selectedEventId = 1,
            onEventClick = {},
            onAddEvent = {},
            onRate = {}
        )
    }
}
