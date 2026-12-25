package com.syzygyhub.foundation.contracts.websocket

/** The connection state of a [WebSocketProvider]. */
sealed class WebSocketConnectionState {
    /**
     * Not connected.
     *
     * @property cause The error that caused the disconnect, or `null` if the
     *   connection was never opened or was closed normally.
     */
    data class Disconnected(val cause: Throwable? = null) : WebSocketConnectionState()

    /** A connection attempt is in progress. */
    object Connecting : WebSocketConnectionState()

    /** The connection is open. */
    object Connected : WebSocketConnectionState()
}
