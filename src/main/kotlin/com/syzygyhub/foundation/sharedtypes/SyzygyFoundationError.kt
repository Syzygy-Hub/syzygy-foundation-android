package com.syzygyhub.foundation.sharedtypes

import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity

/**
 * The errors Foundation contracts report, as [SyzygyError]s.
 *
 * Severity is [SyzygyErrorSeverity.ERROR] for every case except [Cancelled],
 * which is [SyzygyErrorSeverity.INFO].
 */
sealed class SyzygyFoundationError(
    override val message: String,
    final override val code: SyzygyErrorCode,
    cause: Throwable? = null,
) : Exception(message, cause),
    SyzygyError {
    final override val severity: SyzygyErrorSeverity
        get() =
            if (code == SyzygyErrorCode.cancelled) SyzygyErrorSeverity.INFO else SyzygyErrorSeverity.ERROR

    final override val underlyingError: Throwable?
        get() = cause

    /** A transport-level failure (`network_unavailable`). */
    class Network(cause: Throwable? = null) :
        SyzygyFoundationError("Network error", SyzygyErrorCode.networkUnavailable, cause)

    /** An authentication or token failure (`unauthenticated`). */
    class Authentication(cause: Throwable? = null) :
        SyzygyFoundationError("Authentication error", SyzygyErrorCode.unauthenticated, cause)

    /** The resource does not exist (`not_found`). */
    object NotFound : SyzygyFoundationError("Not found", SyzygyErrorCode.notFound)

    /** The operation timed out (`timeout`). */
    object Timeout : SyzygyFoundationError("Timeout", SyzygyErrorCode.timeout)

    /** The operation was cancelled (`cancelled`). */
    object Cancelled : SyzygyFoundationError("Cancelled", SyzygyErrorCode.cancelled)

    /** An unclassified failure (`unknown`). */
    class Unknown(cause: Throwable? = null) :
        SyzygyFoundationError("Unknown error", SyzygyErrorCode.unknown, cause)
}
