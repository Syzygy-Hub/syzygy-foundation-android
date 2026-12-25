package com.syzygyhub.foundation

import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.storage.StorageCodec
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.SyzygyStorageError
import com.syzygyhub.foundation.contracts.websocket.WebSocketConnectionState
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.contracts.websocket.WebSocketMessage
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity
import com.syzygyhub.foundation.primitives.time.SystemTimeProvider
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.foundation.sharedtypes.SyzygyFoundationError
import com.syzygyhub.foundation.testing.mocks.MockStorageProvider
import com.syzygyhub.foundation.testing.mocks.MockWebSocketProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private inline fun <reified E : Throwable> assertSuspendThrows(crossinline block: suspend () -> Unit): E =
    assertThrows(E::class.java) { runBlocking { block() } }

class StorageTests {
    private val store = MockStorageProvider()

    @Test
    fun `missing key returns default`() =
        runBlocking {
            assertEquals(7, store.get(StorageKey.int("count", defaultValue = 7)))
        }

    @Test
    fun `missing key without default returns null`() =
        runBlocking {
            assertNull(store.get(StorageKey.string("name")))
        }

    @Test
    fun `values round-trip through each built-in codec`() =
        runBlocking {
            store.set("a", StorageKey.string("s"))
            store.set(Int.MIN_VALUE, StorageKey.int("i"))
            store.set(Long.MAX_VALUE, StorageKey.long("l"))
            store.set(1.5, StorageKey.double("d"))
            store.set(false, StorageKey.boolean("b", defaultValue = true))
            assertEquals("a", store.get(StorageKey.string("s")))
            assertEquals(Int.MIN_VALUE, store.get(StorageKey.int("i")))
            assertEquals(Long.MAX_VALUE, store.get(StorageKey.long("l")))
            assertEquals(1.5, store.get(StorageKey.double("d")))
            assertEquals(false, store.get(StorageKey.boolean("b", defaultValue = true)))
            assertEquals("false", store.storage["b"])
        }

    @Test
    fun `corrupt value fails with decoding_failed`() {
        listOf(StorageKey.int("k"), StorageKey.long("k"), StorageKey.double("k"), StorageKey.boolean("k"))
            .forEach { key ->
                store.storage["k"] = "not-a-value"
                val error = assertSuspendThrows<SyzygyStorageError> { store.get(key) }
                assertEquals(SyzygyErrorCode.decodingFailed, error.code)
                assertTrue(error.underlyingError != null)
            }
    }

    @Test
    fun `codec encode failure fails with encoding_failed`() {
        val broken =
            object : StorageCodec<String> {
                override fun encode(value: String): String = error("no")

                override fun decode(encoded: String): String = encoded
            }
        val error = assertSuspendThrows<SyzygyStorageError> { store.set("v", StorageKey("k", broken)) }
        assertEquals(SyzygyErrorCode.encodingFailed, error.code)
        assertTrue(store.storage.isEmpty())
    }

    @Test
    fun `removing a missing key succeeds`() =
        runBlocking {
            store.remove(StorageKey.string("missing"))
        }

    @Test
    fun `remove deletes by identifier`() =
        runBlocking {
            store.set("hello", StorageKey.string("k"))
            store.remove(StorageKey.string("k", defaultValue = "other"))
            assertNull(store.get(StorageKey.string("k")))
        }

    @Test
    fun `clear empties all storage`() =
        runBlocking {
            store.set("a", StorageKey.string("key1"))
            store.set("b", StorageKey.string("key2"))
            store.clear()
            assertTrue(store.storage.isEmpty())
        }

    @Test
    fun `key identity is the identifier`() {
        assertEquals(StorageKey.string("k"), StorageKey.string("k", defaultValue = "x"))
        assertEquals(StorageKey.string("k").hashCode(), StorageKey.string("k", "x").hashCode())
        assertNotEquals(StorageKey.string("k"), StorageKey.string("other"))
    }
}

class AnalyticsEqualityTests {
    private fun event(depth: Int) =
        AnalyticsEvent(
            name = "purchase",
            properties =
                mapOf(
                    "items" to AnalyticsValue.list(AnalyticsValue.obj("qty" to AnalyticsValue.of(depth))),
                    "total" to AnalyticsValue.of(9.5),
                    "gift" to AnalyticsValue.of(true),
                ),
            timestamp = SyzygyTimestamp(0),
        )

    @Test
    fun `events are equal when properties are deeply equal`() {
        assertEquals(event(1), event(1))
        assertEquals(event(1).hashCode(), event(1).hashCode())
    }

    @Test
    fun `events are unequal when a nested value differs`() {
        assertNotEquals(event(1), event(2))
    }

    @Test
    fun `integer and decimal values are distinct`() {
        assertNotEquals(AnalyticsValue.of(1), AnalyticsValue.of(1.0))
        assertEquals(AnalyticsValue.of(1), AnalyticsValue.of(1L))
    }
}

class FoundationErrorMappingTests {
    @Test
    fun `all six cases map to their code and severity`() {
        val cause = RuntimeException("root")
        val expected =
            listOf(
                SyzygyFoundationError.Network(cause) to "network_unavailable",
                SyzygyFoundationError.Authentication(cause) to "unauthenticated",
                SyzygyFoundationError.NotFound to "not_found",
                SyzygyFoundationError.Timeout to "timeout",
                SyzygyFoundationError.Cancelled to "cancelled",
                SyzygyFoundationError.Unknown(cause) to "unknown",
            )
        expected.forEach { (foundationError, code) ->
            val error: SyzygyError = foundationError
            val severity = if (code == "cancelled") SyzygyErrorSeverity.INFO else SyzygyErrorSeverity.ERROR
            assertEquals(code, error.code.rawValue)
            assertEquals(severity, error.severity)
            assertTrue(error.message.isNotEmpty())
        }
        assertSame(cause, SyzygyFoundationError.Network(cause).underlyingError)
        assertNull(SyzygyFoundationError.Timeout.underlyingError)
    }
}

class SystemTimeProviderTests {
    @Test
    fun `now and since follow the system clock`() {
        val provider = SystemTimeProvider()
        val before = System.currentTimeMillis()
        val now = provider.now()
        assertTrue(now.millisecondsSinceEpoch in before..System.currentTimeMillis())
        assertTrue(provider.since(SyzygyTimestamp(now.millisecondsSinceEpoch - 1_000)).milliseconds >= 1_000)
    }
}

class MockWebSocketProviderTests {
    private val socket = MockWebSocketProvider()
    private val disconnected = WebSocketConnectionState.Disconnected()

    @Test
    fun `state goes disconnected, connected, disconnected`() =
        runBlocking {
            assertEquals(disconnected, socket.connectionState.value)
            socket.connect("wss://example.com")
            assertEquals(WebSocketConnectionState.Connected, socket.connectionState.value)
            socket.disconnect()
            assertEquals(disconnected, socket.connectionState.value)
        }

    @Test
    fun `send before connect fails`() {
        listOf(
            assertSuspendThrows<WebSocketError> { socket.sendText("hi") },
            assertSuspendThrows<WebSocketError> { socket.sendBinary(byteArrayOf(1)) },
        ).forEach { assertEquals(SyzygyErrorCode.networkUnavailable, it.code) }
        assertTrue(socket.sentMessages.isEmpty())
    }

    @Test
    fun `connect after dispose fails`() {
        socket.dispose()
        val error: SyzygyError = assertSuspendThrows<WebSocketError> { socket.connect("wss://example.com") }
        assertEquals(SyzygyErrorCode.networkUnavailable, error.code)
        assertEquals(disconnected, socket.connectionState.value)
    }

    @Test
    fun `connect failure leaves the provider disconnected with a cause`() {
        val failure = RuntimeException("refused")
        socket.connectError = failure
        assertSuspendThrows<RuntimeException> { socket.connect("wss://example.com") }
        assertEquals(WebSocketConnectionState.Disconnected(failure), socket.connectionState.value)
    }

    @Test
    fun `text and binary frames share one stream that ends on dispose`() =
        runBlocking {
            socket.connect("wss://example.com")
            socket.sendText("out")
            socket.emit(WebSocketMessage.Text("in"))
            socket.emit(WebSocketMessage.Binary(byteArrayOf(1, 2)))
            socket.dispose()
            assertEquals(
                listOf(WebSocketMessage.Text("in"), WebSocketMessage.Binary(byteArrayOf(1, 2))),
                socket.messages.toList(),
            )
            assertEquals(listOf<WebSocketMessage>(WebSocketMessage.Text("out")), socket.sentMessages)
        }

    @Test
    fun `one collector keeps receiving across disconnect and reconnect`() =
        runBlocking {
            val received = mutableListOf<WebSocketMessage>()
            val collector = launch(Dispatchers.Unconfined) { socket.messages.toList(received) }
            socket.connect("wss://example.com")
            socket.emit(WebSocketMessage.Text("first"))
            socket.disconnect()
            assertTrue(collector.isActive)
            socket.connect("wss://example.com")
            socket.emit(WebSocketMessage.Text("second"))
            socket.dispose()
            collector.join()
            val expected = listOf<WebSocketMessage>(WebSocketMessage.Text("first"), WebSocketMessage.Text("second"))
            assertEquals(expected, received)
        }
}
