package com.syzygyhub.foundation.primitives.pagination

import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.foundation.primitives.state.succeed

/**
 * Joins [next] onto the pages already held by [current].
 *
 * With no current value, or when [next] is page 1, the result holds [next].
 * The page after the current one is appended, taking `pageNumber`, `pageSize`
 * and `totalCount` from [next]. Any other page number (repeated, old or skipping
 * ahead) leaves the value as it was.
 *
 * @return [LoadState.Loaded], or [LoadState.Empty] when the resulting page has no items.
 */
fun <T> appendPage(
    current: LoadState<Page<T>>,
    next: Page<T>,
): LoadState<Page<T>> {
    val held = current.value
    val result =
        when {
            held == null || next.pageNumber == 1 -> next
            next.pageNumber == held.pageNumber + 1 -> next.copy(items = held.items + next.items)
            else -> held
        }
    return current.succeed(result, isEmpty = result.isEmpty)
}
