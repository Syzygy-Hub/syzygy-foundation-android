package com.syzygyhub.foundation.contracts.websocket

/** A frame sent over a WebSocket. */
sealed class WebSocketMessage {
    /** A text frame. */
    data class Text(val text: String) : WebSocketMessage()

    /** A binary frame. Equality compares the bytes. */
    class Binary(
        val data: ByteArray,
    ) : WebSocketMessage() {
        override fun equals(other: Any?): Boolean =
            this === other || (other is Binary && data.contentEquals(other.data))

        override fun hashCode(): Int = data.contentHashCode()

        override fun toString(): String = "Binary(${data.size} bytes)"
    }
}
