package com.syzygyhub.foundation.errors

/** `true` only for `timeout`, `server_error` and `network_unavailable`. */
val SyzygyErrorCode.isRetryable: Boolean
    get() =
        this == SyzygyErrorCode.timeout ||
            this == SyzygyErrorCode.serverError ||
            this == SyzygyErrorCode.networkUnavailable

/** Whether trying again may help, worked out from [SyzygyError.code]. */
val SyzygyError.isRetryable: Boolean get() = code.isRetryable
