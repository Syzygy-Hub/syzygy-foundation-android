package com.syzygyhub.foundation.contracts.storage

import com.syzygyhub.foundation.errors.SyzygyErrorCode

/**
 * A typed key that identifies a value in a [StorageProvider] and knows how to
 * convert it.
 *
 * Two keys are equal when their [identifier] is equal; the codec and default
 * value do not take part in key identity.
 *
 * @property identifier The string key used to look up the value in the
 *   underlying store.
 * @property codec Converts values to and from their stored [String] form.
 * @property defaultValue Optional value returned when no stored value exists.
 */
class StorageKey<T : Any>(
    val identifier: String,
    val codec: StorageCodec<T>,
    val defaultValue: T? = null,
) {
    /**
     * Encodes [value] with [codec].
     *
     * @throws SyzygyStorageError with code `encoding_failed` if the codec fails.
     */
    fun encode(value: T): String =
        runCatching { codec.encode(value) }.getOrElse {
            throw SyzygyStorageError(SyzygyErrorCode.encodingFailed, "Could not encode value for '$identifier'", it)
        }

    /**
     * Decodes [encoded] with [codec].
     *
     * @throws SyzygyStorageError with code `decoding_failed` if the codec fails.
     */
    fun decode(encoded: String): T =
        runCatching { codec.decode(encoded) }.getOrElse {
            throw SyzygyStorageError(SyzygyErrorCode.decodingFailed, "Could not decode value for '$identifier'", it)
        }

    override fun equals(other: Any?): Boolean =
        this === other || (other is StorageKey<*> && identifier == other.identifier)

    override fun hashCode(): Int = identifier.hashCode()

    override fun toString(): String = "StorageKey($identifier)"

    /** Factories for the built-in codecs. */
    companion object {
        /** A key holding a [String]. */
        fun string(
            identifier: String,
            defaultValue: String? = null,
        ): StorageKey<String> = StorageKey(identifier, StorageCodec.string, defaultValue)

        /** A key holding an [Int]. */
        fun int(
            identifier: String,
            defaultValue: Int? = null,
        ): StorageKey<Int> = StorageKey(identifier, StorageCodec.int, defaultValue)

        /** A key holding a [Long]. */
        fun long(
            identifier: String,
            defaultValue: Long? = null,
        ): StorageKey<Long> = StorageKey(identifier, StorageCodec.long, defaultValue)

        /** A key holding a [Double]. */
        fun double(
            identifier: String,
            defaultValue: Double? = null,
        ): StorageKey<Double> = StorageKey(identifier, StorageCodec.double, defaultValue)

        /** A key holding a [Boolean]. */
        fun boolean(
            identifier: String,
            defaultValue: Boolean? = null,
        ): StorageKey<Boolean> = StorageKey(identifier, StorageCodec.boolean, defaultValue)
    }
}
