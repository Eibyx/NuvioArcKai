package com.nuvio.tv.core.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * Whether the player is open, from the moment a source is chosen. What can wait does: on a TV with 1 GB
 * the work of the screens behind takes from the video the time and the connections it needs to start.
 */
object PlayerOnScreen {
    private val open = MutableStateFlow(0)

    fun opened() = open.update { it + 1 }

    fun closed() = open.update { (it - 1).coerceAtLeast(0) }

    suspend fun awaitClosed() {
        open.first { it == 0 }
    }
}
