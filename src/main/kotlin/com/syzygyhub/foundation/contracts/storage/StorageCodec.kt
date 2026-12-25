package com.syzygyhub.foundation.contracts.storage

/**
 * Converts values of type [T] to and from the [String] form kept by a
 * [StorageProvider].
 *
 * Implementations signal a value that cannot be converted by throwing;
 * [StorageKey.encode] and [StorageKey.decode] turn that into a
 * [SyzygyStorageError].
 */
interface StorageCodec<T> {
    /** Returns the stored form of [value]. */
    fun encode(value: T): String

    /** Returns the value represented by [encoded]. */
    fun decode(encoded: String): T

    /** Built-in codecs. */
    companion object {
        /** Stores a [String] unchanged. */
        val string: StorageCodec<String> = codec({ it }, { it })

        /** Stores an [Int] as decimal text. */
        val int: StorageCodec<Int> = codec(Int::toString, String::toInt)

        /** Stores a [Long] as decimal text. */
        val long: StorageCodec<Long> = codec(Long::toString, String::toLong)

        /** Stores a [Double] as decimal text. */
        val double: StorageCodec<Double> = codec(Double::toString, String::toDouble)

        /** Stores a [Boolean] as `"true"` or `"false"`; any other text fails to decode. */
        val boolean: StorageCodec<Boolean> = codec(Boolean::toString, String::toBooleanStrict)

        private fun <T> codec(
            encoder: (T) -> String,
            decoder: (String) -> T,
        ): StorageCodec<T> =
            object : StorageCodec<T> {
                override fun encode(value: T): String = encoder(value)

                override fun decode(encoded: String): T = decoder(encoded)
            }
    }
}
