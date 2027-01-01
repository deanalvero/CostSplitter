package com.lowbottgames.costsplitter.ui.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.lowbottgames.costsplitter.data.CostSplitterRepository
import com.lowbottgames.costsplitter.ui.event.EventRoute
import com.lowbottgames.costsplitter.ui.eventeditor.EventEditorRoute
import com.lowbottgames.costsplitter.ui.events.EventsRoute
import com.lowbottgames.costsplitter.ui.events.NoEventSelected
import com.lowbottgames.costsplitter.ui.itemeditor.ItemEditorRoute
import com.lowbottgames.costsplitter.ui.personsplit.PersonSplitRoute

private const val STORE_URL = "https://play.google.com/store/apps/details?id=com.lowbottgames.costsplitter"

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun CostSplitterNavDisplay(
    repository: CostSplitterRepository,
    modifier: Modifier = Modifier
) {
    val navigator = rememberNavigator()
    val uriHandler = LocalUriHandler.current
    val onRate = { uriHandler.openUri(STORE_URL) }
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
        .copy(horizontalPartitionSpacerSize = 0.dp)

    NavigationActions(navigator, modifier) {
        NavDisplay(
            backStack = navigator.backStack,
            onBack = navigator::goBack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            sceneStrategies = listOf(rememberListDetailSceneStrategy<NavKey>(directive = directive)),
            entryProvider = entryProvider {
                entry<Destination.Events>(
                    metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { NoEventSelected() })
                ) {
                    EventsRoute(
                        repository = repository,
                        selectedEventId = navigator.selectedEventId,
                        onEventClick = navigator::openEvent,
                        onAddEvent = navigator::addEvent,
                        onRate = onRate
                    )
                }
                entry<Destination.Event>(metadata = ListDetailSceneStrategy.detailPane()) { destination ->
                    EventRoute(
                        eventId = destination.eventId,
                        repository = repository,
                        selectedItemId = navigator.selectedItemId,
                        selectedPersonId = navigator.selectedPersonId,
                        showBackButton = LocalListDetailSceneScope.current == null,
                        onBack = navigator::goBack,
                        onEditEvent = { navigator.editEvent(destination.eventId) },
                        onAddItem = { navigator.addItem(destination.eventId) },
                        onItemClick = { itemId -> navigator.editItem(destination.eventId, itemId) },
                        onPersonClick = { personId -> navigator.openPersonSplit(destination.eventId, personId) },
                        onRate = onRate
                    )
                }
                entry<Destination.PersonSplit>(metadata = ListDetailSceneStrategy.extraPane()) { destination ->
                    PersonSplitRoute(
                        eventId = destination.eventId,
                        personId = destination.personId,
                        repository = repository,
                        onBack = navigator::goBack
                    )
                }
                entry<Destination.EventEditor>(metadata = ListDetailSceneStrategy.detailPane()) { destination ->
                    EventEditorRoute(
                        eventId = destination.eventId,
                        repository = repository,
                        onClose = navigator::goBack
                    )
                }
                entry<Destination.ItemEditor>(metadata = ListDetailSceneStrategy.extraPane()) { destination ->
                    ItemEditorRoute(
                        eventId = destination.eventId,
                        itemId = destination.itemId,
                        repository = repository,
                        onClose = navigator::goBack
                    )
                }
            }
        )
    }
}
