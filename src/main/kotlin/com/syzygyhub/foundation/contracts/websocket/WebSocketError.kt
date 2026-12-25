package com.syzygyhub.foundation.contracts.websocket

import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity

/**
 * A failed [WebSocketProvider] operation, such as sending without an open
 * connection or connecting after disposal.
 */
class WebSocketError(
    override val message: String,
    override val underlyingError: Throwable? = null,
    override val code: SyzygyErrorCode = SyzygyErrorCode.networkUnavailable,
    override val severity: SyzygyErrorSeverity = SyzygyErrorSeverity.ERROR,
) : Exception(message, underlyingError),
    SyzygyError
