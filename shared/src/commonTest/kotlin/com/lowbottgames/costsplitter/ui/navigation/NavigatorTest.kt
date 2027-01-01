package com.lowbottgames.costsplitter.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigatorTest {

    private val backStack = mutableListOf<NavKey>(Destination.Events)
    private val navigator = Navigator(backStack)

    @Test
    fun openingAnotherEventReplacesCurrentOne() {
        navigator.openEvent(1)
        navigator.openPersonSplit(eventId = 1, personId = 5)
        navigator.openEvent(2)

        assertEquals(listOf<NavKey>(Destination.Events, Destination.Event(2)), backStack)
        assertEquals(2, navigator.selectedEventId)
    }

    @Test
    fun openingItemReplacesPersonSplit() {
        navigator.openEvent(1)
        navigator.openPersonSplit(eventId = 1, personId = 5)
        navigator.editItem(eventId = 1, itemId = 7)

        assertEquals(
            listOf<NavKey>(Destination.Events, Destination.Event(1), Destination.ItemEditor(1, 7)),
            backStack
        )
        assertEquals(7, navigator.selectedItemId)
        assertEquals(null, navigator.selectedPersonId)
    }

    @Test
    fun goBackKeepsStartDestination() {
        navigator.addEvent()
        repeat(3) { navigator.goBack() }

        assertEquals(listOf<NavKey>(Destination.Events), backStack)
    }

    @Test
    fun guardedNavigationWaitsForDiscard() {
        navigator.openEvent(1)
        navigator.addItem(1)
        navigator.guard = { action -> navigator.checkChanges(true, action) }
        navigator.goBack()
        navigator.keepEditing()
        assertEquals(Destination.ItemEditor(1), backStack.last())
        navigator.openEvent(2)
        assertEquals(Destination.ItemEditor(1), backStack.last())
        navigator.confirmDiscard()
        assertEquals(Destination.Event(2), backStack.last())
    }
}
