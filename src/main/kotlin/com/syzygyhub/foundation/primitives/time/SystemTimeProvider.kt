package com.syzygyhub.foundation.primitives.time

/** A [TimeProvider] backed by the system wall clock. */
class SystemTimeProvider : TimeProvider {
    override fun now(): SyzygyTimestamp = SyzygyTimestamp.now()

    override fun since(timestamp: SyzygyTimestamp): SyzygyDuration =
        SyzygyDuration(now().millisecondsSinceEpoch - timestamp.millisecondsSinceEpoch)
}
