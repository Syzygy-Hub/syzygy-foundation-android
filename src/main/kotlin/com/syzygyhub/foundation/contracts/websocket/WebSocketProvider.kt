package com.syzygyhub.foundation.contracts.websocket

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contract for a WebSocket client.
 *
 * Implementations live outside Foundation.
 */
interface WebSocketProvider {
    /** The current connection state; read `value` or collect to observe. */
    val connectionState: StateFlow<WebSocketConnectionState>

    /**
     * Text and binary frames received, in arrival order.
     *
     * The flow stays usable across [disconnect] and later [connect] calls, and
     * completes only after [dispose]. Intended for a single collector.
     */
    val messages: Flow<WebSocketMessage>

    /**
     * Opens a connection to [url], suspending until it is open.
     *
     * Throws if the connection cannot be opened.
     *
     * @throws WebSocketError with code `network_unavailable` if this provider
     *   has been disposed.
     */
    suspend fun connect(url: String)

    /**
     * Sends a text frame.
     *
     * @throws WebSocketError with code `network_unavailable` if there is no
     *   open connection.
     */
    suspend fun sendText(message: String)

    /**
     * Sends a binary frame.
     *
     * @throws WebSocketError with code `network_unavailable` if there is no
     *   open connection.
     */
    suspend fun sendBinary(data: ByteArray)

    /**
     * Closes the connection. Calling it when not connected does nothing.
     *
     * A disconnect requested through this method must not trigger automatic
     * reconnection.
     */
    fun disconnect()

    /**
     * Disconnects and releases every resource held by this provider. Any later
     * [connect] fails with [WebSocketError].
     */
    fun dispose()
}
