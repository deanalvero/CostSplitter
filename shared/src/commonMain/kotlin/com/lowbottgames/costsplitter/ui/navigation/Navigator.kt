package com.lowbottgames.costsplitter.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

internal class Navigator(val backStack: MutableList<NavKey>) {

    val selectedEventId: Long?
        get() = backStack.filterIsInstance<Destination.Event>().lastOrNull()?.eventId

    val selectedPersonId: Long?
        get() = (backStack.lastOrNull() as? Destination.PersonSplit)?.personId

    val selectedItemId: Long?
        get() = (backStack.lastOrNull() as? Destination.ItemEditor)?.itemId

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun openEvent(eventId: Long) {
        openAbove<Destination.Events>(Destination.Event(eventId))
    }

    fun addEvent() {
        openAbove<Destination.Events>(Destination.EventEditor())
    }

    fun editEvent(eventId: Long) {
        openAbove<Destination.Event>(Destination.EventEditor(eventId))
    }

    fun openPersonSplit(eventId: Long, personId: Long) {
        openAbove<Destination.Event>(Destination.PersonSplit(eventId, personId))
    }

    fun addItem(eventId: Long) {
        openAbove<Destination.Event>(Destination.ItemEditor(eventId))
    }

    fun editItem(eventId: Long, itemId: Long) {
        openAbove<Destination.Event>(Destination.ItemEditor(eventId, itemId))
    }

    private inline fun <reified Parent : Destination> openAbove(destination: Destination) {
        val parentIndex = backStack.indexOfLast { it is Parent }
        while (backStack.lastIndex > parentIndex) {
            backStack.removeAt(backStack.lastIndex)
        }
        backStack.add(destination)
    }
}

@Composable
internal fun rememberNavigator(): Navigator {
    val backStack = rememberNavBackStack(DestinationConfiguration, Destination.Events)
    return remember(backStack) { Navigator(backStack) }
}
