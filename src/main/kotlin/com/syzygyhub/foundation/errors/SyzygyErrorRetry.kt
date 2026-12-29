package com.syzygyhub.foundation.errors

private val serverStatusCode = Regex("server_error_5[0-9]{2}")

/** `true` only for `timeout`, `network_unavailable`, `server_error` and `server_error_500` to `server_error_599`. */
val SyzygyErrorCode.isRetryable: Boolean
    get() =
        this == SyzygyErrorCode.timeout ||
            this == SyzygyErrorCode.serverError ||
            this == SyzygyErrorCode.networkUnavailable ||
            serverStatusCode.matches(rawValue)

/** Whether trying again may help, worked out from [SyzygyError.code]. */
val SyzygyError.isRetryable: Boolean get() = code.isRetryable
