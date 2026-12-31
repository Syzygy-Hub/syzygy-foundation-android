package com.syzygyhub.foundation.primitives.state

import com.syzygyhub.foundation.errors.SyzygyError

/**
 * The state of something a screen loads. A refresh keeps the last value.
 *
 * A new state is [Loading] with no previous value; see [LoadState.initial].
 *
 * @param T The type of the loaded value.
 */
sealed class LoadState<out T : Any> {
    /** Loading, with the value from before when this is a refresh. */
    data class Loading<out T : Any>(val previous: T? = null) : LoadState<T>()

    /** Loading succeeded with [value]. */
    data class Loaded<out T : Any>(override val value: T) : LoadState<T>()

    /** Loading succeeded and there is nothing to show. */
    data object Empty : LoadState<Nothing>()

    /**
     * Loading failed with [error], with the value from before if there was one.
     *
     * Two failed states are equal when the error `code` and `message` are equal and the previous values are equal.
     */
    data class Failed<out T : Any>(override val error: SyzygyError, val previous: T? = null) : LoadState<T>() {
        override fun equals(other: Any?): Boolean =
            this === other ||
                (
                    other is Failed<*> &&
                        error.code == other.error.code &&
                        error.message == other.error.message &&
                        previous == other.previous
                )

        override fun hashCode(): Int = listOf(error.code.rawValue, error.message, previous).hashCode()
    }

    /** The loaded value, else the previous value, else `null`. */
    open val value: T?
        get() =
            when (this) {
                is Loading -> previous
                is Loaded -> value
                Empty -> null
                is Failed -> previous
            }

    /** The error, only when [Failed]. */
    open val error: SyzygyError? get() = null

    /** `true` only when [Loading]. */
    val isLoading: Boolean get() = this is Loading

    /** [Loading] that keeps the current [value]. */
    fun startLoading(): LoadState<T> = Loading(value)

    /** [Failed] with [error], keeping the current [value]. */
    fun fail(error: SyzygyError): LoadState<T> = Failed(error, value)

    /** Transforms the value or previous value, keeping the state and error. */
    fun <R : Any> map(transform: (T) -> R): LoadState<R> =
        when (this) {
            is Loading -> Loading(previous?.let(transform))
            is Loaded -> Loaded(transform(value))
            Empty -> Empty
            is Failed -> Failed(error, previous?.let(transform))
        }

    companion object {
        /** The state before anything has happened: [Loading] with no previous value. */
        fun <T : Any> initial(): LoadState<T> = Loading()
    }
}

/** [LoadState.Empty] when [isEmpty], otherwise [LoadState.Loaded] with [newValue]. */
fun <T : Any> LoadState<T>.succeed(
    newValue: T,
    isEmpty: Boolean = false,
): LoadState<T> = if (isEmpty) LoadState.Empty else LoadState.Loaded(newValue)
