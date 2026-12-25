package com.syzygyhub.foundation.testing.mocks

import com.syzygyhub.foundation.contracts.websocket.WebSocketConnectionState
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.contracts.websocket.WebSocketMessage
import com.syzygyhub.foundation.contracts.websocket.WebSocketProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * An in-memory [WebSocketProvider] for use in unit tests.
 *
 * Nothing touches the network. Use [emit] to simulate frames from the server.
 */
class MockWebSocketProvider : WebSocketProvider {
    private val _connectionState =
        MutableStateFlow<WebSocketConnectionState>(WebSocketConnectionState.Disconnected())
    private val channel = Channel<WebSocketMessage>(Channel.UNLIMITED)
    private var disposed = false

    override val connectionState: StateFlow<WebSocketConnectionState> = _connectionState

    override val messages: Flow<WebSocketMessage> = channel.receiveAsFlow()

    /** Every URL passed to [connect], in order. */
    val connectedUrls: MutableList<String> = mutableListOf()

    /** Every frame sent, in order. */
    val sentMessages: MutableList<WebSocketMessage> = mutableListOf()

    /** When non-null, [connect] fails with this error. */
    var connectError: Throwable? = null

    override suspend fun connect(url: String) {
        if (disposed) throw WebSocketError("MockWebSocketProvider has been disposed")
        connectedUrls.add(url)
        _connectionState.value = WebSocketConnectionState.Connecting
        connectError?.let {
            _connectionState.value = WebSocketConnectionState.Disconnected(it)
            throw it
        }
        _connectionState.value = WebSocketConnectionState.Connected
    }

    override suspend fun sendText(message: String) = send(WebSocketMessage.Text(message))

    override suspend fun sendBinary(data: ByteArray) = send(WebSocketMessage.Binary(data))

    /** Delivers [message] on [messages] as if the server had sent it. */
    fun emit(message: WebSocketMessage) {
        checkConnected()
        channel.trySend(message)
    }

    override fun disconnect() {
        _connectionState.value = WebSocketConnectionState.Disconnected()
    }

    override fun dispose() {
        disconnect()
        disposed = true
        channel.close()
    }

    private fun send(message: WebSocketMessage) {
        checkConnected()
        sentMessages.add(message)
    }

    private fun checkConnected() {
        if (_connectionState.value != WebSocketConnectionState.Connected) {
            throw WebSocketError("WebSocket is not connected")
        }
    }
}
