package com.syzygyhub.foundation.contracts.storage

import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity

/**
 * A failed storage operation.
 *
 * [code] is `decoding_failed` when a stored value cannot be read and
 * `encoding_failed` when a value cannot be converted for writing.
 * Implementations may use other codes for failures of the underlying store.
 */
class SyzygyStorageError(
    override val code: SyzygyErrorCode,
    override val message: String,
    override val underlyingError: Throwable? = null,
    override val severity: SyzygyErrorSeverity = SyzygyErrorSeverity.ERROR,
) : Exception(message, underlyingError),
    SyzygyError
