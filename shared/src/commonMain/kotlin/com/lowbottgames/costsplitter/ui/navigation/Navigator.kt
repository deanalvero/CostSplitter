package com.lowbottgames.costsplitter.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

internal class Navigator(val backStack: MutableList<NavKey>) {

    val selectedEventId: Long?
        get() = backStack.filterIsInstance<Destination.Event>().lastOrNull()?.eventId

    val selectedPersonId: Long?
        get() = (backStack.lastOrNull() as? Destination.PersonSplit)?.personId

    val selectedItemId: Long?
        get() = (backStack.lastOrNull() as? Destination.ItemEditor)?.itemId

    internal var guard: ((() -> Unit) -> Unit)? = null
    var pending by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun confirmDiscard() {
        val action = pending
        pending = null
        action?.invoke()
    }

    fun keepEditing() {
        pending = null
    }

    fun request(action: () -> Unit) {
        guard?.invoke(action) ?: action()
    }

    fun checkChanges(changed: Boolean, action: () -> Unit) {
        if (changed) pending = action else action()
    }

    fun goBack() = request { pop() }

    fun pop() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun returnToEvents() {
        while (backStack.size > 1) pop()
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
        request {
            while (backStack.lastIndex > parentIndex) {
                backStack.removeAt(backStack.lastIndex)
            }
            backStack.add(destination)
        }
    }
}

@Composable
internal fun rememberNavigator(): Navigator {
    val backStack = rememberNavBackStack(DestinationConfiguration, Destination.Events)
    return remember(backStack) { Navigator(backStack) }
}

internal val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator") }

@Composable
internal fun GuardEditor(isSaving: Boolean, hasChanges: () -> Boolean) {
    val navigator = LocalNavigator.current
    val saving by rememberUpdatedState(isSaving)
    val changed by rememberUpdatedState(hasChanges)
    DisposableEffect(navigator) {
        val guard: (() -> Unit) -> Unit = { action ->
            if (!saving) navigator.checkChanges(changed(), action)
        }
        navigator.guard = guard
        onDispose { if (navigator.guard === guard) navigator.guard = null }
    }
}
