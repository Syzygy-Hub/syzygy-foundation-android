package com.syzygyhub.foundation.contracts.analytics

/**
 * A value attached to an [AnalyticsEvent] property or a user trait.
 *
 * There is no null case: leave the entry out instead. Equality is deep, so
 * lists and objects compare by content.
 *
 * Construct values with the [of], [list] and [obj] helpers.
 */
sealed interface AnalyticsValue {
    /** A text value. */
    data class StringValue(val value: String) : AnalyticsValue

    /** A whole number. */
    data class IntegerValue(val value: Long) : AnalyticsValue

    /** A floating-point number. */
    data class DecimalValue(val value: Double) : AnalyticsValue

    /** A true/false value. */
    data class BooleanValue(val value: Boolean) : AnalyticsValue

    /** An ordered list of values. */
    data class ListValue(val values: List<AnalyticsValue>) : AnalyticsValue

    /** A nested set of named values. */
    data class ObjectValue(val values: Map<String, AnalyticsValue>) : AnalyticsValue

    /** Construction helpers. */
    companion object {
        fun of(value: String): AnalyticsValue = StringValue(value)

        fun of(value: Int): AnalyticsValue = IntegerValue(value.toLong())

        fun of(value: Long): AnalyticsValue = IntegerValue(value)

        fun of(value: Double): AnalyticsValue = DecimalValue(value)

        fun of(value: Boolean): AnalyticsValue = BooleanValue(value)

        fun list(vararg values: AnalyticsValue): AnalyticsValue = ListValue(values.toList())

        fun obj(vararg entries: Pair<String, AnalyticsValue>): AnalyticsValue = ObjectValue(entries.toMap())
    }
}
