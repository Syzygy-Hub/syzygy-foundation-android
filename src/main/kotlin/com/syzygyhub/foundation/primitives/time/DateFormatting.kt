package com.syzygyhub.foundation.primitives.time

/** How a [DateFormatting] implementation should write a timestamp. */
enum class SyzygyDateStyle {
    /** A compact date. */
    SHORT,

    /** A date with the month written out. */
    MEDIUM,

    /** The time of day. */
    TIME,

    /** The distance from now, such as "5 minutes ago". */
    RELATIVE,
}

/**
 * Contract for turning timestamps into text.
 *
 * Foundation ships no implementation; higher-level modules supply one built on
 * the platform formatter.
 */
interface DateFormatting {
    /**
     * Formats [timestamp] in [style].
     *
     * [now] is used by [SyzygyDateStyle.RELATIVE] only, so results can be tested.
     */
    fun format(
        timestamp: SyzygyTimestamp,
        style: SyzygyDateStyle,
        now: SyzygyTimestamp,
    ): String
}
