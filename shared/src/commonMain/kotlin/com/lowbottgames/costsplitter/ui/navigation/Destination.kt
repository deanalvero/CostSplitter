package com.lowbottgames.costsplitter.ui.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable
internal sealed interface Destination : NavKey {

    @Serializable
    data object Events : Destination

    @Serializable
    data class Event(val eventId: Long) : Destination

    @Serializable
    data class PersonSplit(val eventId: Long, val personId: Long) : Destination

    @Serializable
    data class EventEditor(val eventId: Long? = null) : Destination

    @Serializable
    data class ItemEditor(val eventId: Long, val itemId: Long? = null) : Destination
}

internal val DestinationConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Destination.Events::class)
            subclass(Destination.Event::class)
            subclass(Destination.PersonSplit::class)
            subclass(Destination.EventEditor::class)
            subclass(Destination.ItemEditor::class)
        }
    }
}
