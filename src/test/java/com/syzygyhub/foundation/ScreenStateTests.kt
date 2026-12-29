package com.syzygyhub.foundation

import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity
import com.syzygyhub.foundation.errors.isRetryable
import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.appendPage
import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.foundation.primitives.state.succeed
import com.syzygyhub.foundation.primitives.time.DateFormatting
import com.syzygyhub.foundation.primitives.time.SyzygyDateStyle
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.foundation.sharedtypes.SyzygyFoundationError
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private val failure: SyzygyError = SyzygyFoundationError.Timeout

class LoadStateTests {
    @Test
    fun `a new state is loading with no previous value`() {
        val state = LoadState.initial<String>()

        assertEquals(LoadState.Loading<String>(previous = null), state)
        assertNull(state.value)
        assertNull(state.error)
        assertTrue(state.isLoading)
    }

    @Test
    fun `value is the loaded value, else previous, else nothing`() {
        assertEquals("a", LoadState.Loaded("a").value)
        assertEquals("a", LoadState.Loading("a").value)
        assertEquals("a", LoadState.Failed(failure, "a").value)
        assertNull(LoadState.Failed<String>(failure).value)
        val empty: LoadState<String> = LoadState.Empty
        assertNull(empty.value)
    }

    @Test
    fun `error and isLoading belong to their own states`() {
        assertSame(failure, LoadState.Failed<String>(failure).error)
        assertNull(LoadState.Loaded("a").error)
        assertNull(LoadState.Loading("a").error)
        assertNull(LoadState.Empty.error)
        assertFalse(LoadState.Loaded("a").isLoading)
        assertFalse(LoadState.Failed<String>(failure).isLoading)
        assertFalse(LoadState.Empty.isLoading)
    }

    @Test
    fun `startLoading keeps the current value`() {
        assertEquals(LoadState.Loading("a"), LoadState.Loaded("a").startLoading())
        assertEquals(LoadState.Loading("a"), LoadState.Failed(failure, "a").startLoading())
        assertEquals(LoadState.Loading("a"), LoadState.Loading("a").startLoading())
        val empty: LoadState<String> = LoadState.Empty
        assertEquals(LoadState.Loading<String>(), empty.startLoading())
    }

    @Test
    fun `succeed gives loaded or empty`() {
        val state = LoadState.initial<String>()

        assertEquals(LoadState.Loaded("b"), state.succeed("b"))
        assertEquals(LoadState.Empty, state.succeed("b", isEmpty = true))
    }

    @Test
    fun `fail keeps the current value`() {
        assertEquals(LoadState.Failed(failure, "a"), LoadState.Loaded("a").fail(failure))
        assertEquals(LoadState.Failed(failure, "a"), LoadState.Loading("a").fail(failure))
        assertEquals(LoadState.Failed<String>(failure), LoadState.initial<String>().fail(failure))
    }

    @Test
    fun `map transforms value and previous and keeps state and error`() {
        val length: (String) -> Int = { it.length }

        assertEquals(LoadState.Loaded(2), LoadState.Loaded("ab").map(length))
        assertEquals(LoadState.Loading(2), LoadState.Loading("ab").map(length))
        assertEquals(LoadState.Loading<Int>(), LoadState.Loading<String>().map(length))
        assertEquals(LoadState.Failed(failure, 2), LoadState.Failed(failure, "ab").map(length))
        assertEquals(LoadState.Failed<Int>(failure), LoadState.Failed<String>(failure).map(length))
        assertEquals(LoadState.Empty, LoadState.Empty.map { 1 })
    }

    @Test
    fun `failed states are equal by error code, message and previous value`() {
        fun error(
            raw: String,
            text: String,
        ) = object : SyzygyError {
            override val code = SyzygyErrorCode(raw)
            override val message = text
            override val severity = SyzygyErrorSeverity.ERROR
            override val underlyingError: Throwable? = null
        }
        val first = LoadState.Failed(error("timeout", "slow"), "a")

        assertEquals(first, LoadState.Failed(error("timeout", "slow"), "a"))
        assertEquals(first.hashCode(), LoadState.Failed(error("timeout", "slow"), "a").hashCode())
        assertFalse(first == LoadState.Failed(error("unknown", "slow"), "a"))
        assertFalse(first == LoadState.Failed(error("timeout", "other"), "a"))
        assertFalse(first == LoadState.Failed(error("timeout", "slow"), "b"))
        assertFalse(first == LoadState.Failed<String>(error("timeout", "slow")))
    }
}

class AppendPageTests {
    private fun page(
        number: Int,
        vararg items: String,
        total: Int = 10,
        size: Int = 2,
    ) = Page(items.toList(), totalCount = total, pageNumber = number, pageSize = size)

    private val first = page(1, "a", "b")

    @Test
    fun `with no current value the result holds next`() {
        val next = page(3, "e")

        assertEquals(LoadState.Loaded(next), appendPage(LoadState.initial(), next))
        assertEquals(LoadState.Loaded(next), appendPage(LoadState.Empty, next))
        assertEquals(LoadState.Loaded(next), appendPage(LoadState.Failed(failure), next))
    }

    @Test
    fun `page one replaces the current value`() {
        val fresh = page(1, "z")

        assertEquals(LoadState.Loaded(fresh), appendPage(LoadState.Loaded(page(2, "c", "d")), fresh))
    }

    @Test
    fun `the following page is appended with the new page details`() {
        val next = page(2, "c", "d", total = 11, size = 3)
        val expected = page(2, "a", "b", "c", "d", total = 11, size = 3)

        assertEquals(LoadState.Loaded(expected), appendPage(LoadState.Loaded(first), next))
        assertEquals(LoadState.Loaded(expected), appendPage(LoadState.Loading(first), next))
        assertEquals(LoadState.Loaded(expected), appendPage(LoadState.Failed(failure, first), next))
    }

    @Test
    fun `repeated, old and skipping pages leave the value as it was`() {
        val held = page(3, "e", "f")

        for (number in listOf(3, 2, 5)) {
            val state = appendPage(LoadState.Loading(held), page(number, "x"))

            assertEquals(LoadState.Loaded(held), state)
        }
    }

    @Test
    fun `a result with no items is empty`() {
        assertEquals(LoadState.Empty, appendPage(LoadState.initial(), page(1, total = 0)))
        assertEquals(LoadState.Empty, appendPage(LoadState.Loaded(first), page(1, total = 0)))
    }

    @Test
    fun `an empty following page keeps the items`() {
        val state = appendPage(LoadState.Loaded(first), page(2, total = 2))

        assertEquals(LoadState.Loaded(page(2, "a", "b", total = 2)), state)
    }
}

class RetryableTests {
    @Test
    fun `only timeout, server error and network unavailable are retryable`() {
        val retryable =
            listOf(
                SyzygyErrorCode.timeout,
                SyzygyErrorCode.serverError,
                SyzygyErrorCode.networkUnavailable,
            )
        val others =
            listOf(
                SyzygyErrorCode.unknown,
                SyzygyErrorCode.cancelled,
                SyzygyErrorCode.unauthenticated,
                SyzygyErrorCode.forbidden,
                SyzygyErrorCode.notFound,
                SyzygyErrorCode.decodingFailed,
                SyzygyErrorCode.encodingFailed,
                SyzygyErrorCode("custom"),
            )

        retryable.forEach { assertTrue(it.isRetryable, it.rawValue) }
        others.forEach { assertFalse(it.isRetryable, it.rawValue) }
    }

    @Test
    fun `an error is retryable through its code`() {
        val custom =
            object : SyzygyError {
                override val code = SyzygyErrorCode("server_error")
                override val message = "Server error"
                override val severity = SyzygyErrorSeverity.ERROR
                override val underlyingError: Throwable? = null
            }

        assertTrue(custom.isRetryable)
        assertTrue(SyzygyFoundationError.Timeout.isRetryable)
        assertFalse(SyzygyFoundationError.NotFound.isRetryable)
    }

    @Test
    fun `server_error_5NN is retryable from 500 to 599 only`() {
        (500..599).forEach { assertTrue(SyzygyErrorCode("server_error_$it").isRetryable, "$it") }
        listOf("server_error_499", "server_error_600", "server_error_5", "server_error_5000", "server_error_").forEach {
            assertFalse(SyzygyErrorCode(it).isRetryable, it)
        }
    }
}

class DateFormattingTests {
    private val formatter =
        object : DateFormatting {
            override fun format(
                timestamp: SyzygyTimestamp,
                style: SyzygyDateStyle,
                now: SyzygyTimestamp,
            ) = "$style ${now.millisecondsSinceEpoch - timestamp.millisecondsSinceEpoch}"
        }

    @Test
    fun `an implementation receives the timestamp, style and now`() {
        val text = formatter.format(SyzygyTimestamp(1_000), SyzygyDateStyle.RELATIVE, SyzygyTimestamp(4_000))

        assertEquals("RELATIVE 3000", text)
    }

    @Test
    fun `the styles are short, medium, time and relative`() {
        assertEquals(listOf("SHORT", "MEDIUM", "TIME", "RELATIVE"), SyzygyDateStyle.entries.map { it.name })
    }
}
