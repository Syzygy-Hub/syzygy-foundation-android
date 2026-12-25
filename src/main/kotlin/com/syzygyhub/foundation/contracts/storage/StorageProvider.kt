package com.syzygyhub.foundation.contracts.storage

/**
 * Contract for key-value persistent storage.
 *
 * Every operation suspends and may fail by throwing. Values are converted by
 * the [StorageKey]'s codec; implementations should use [StorageKey.encode] and
 * [StorageKey.decode] so that conversion failures surface as
 * [SyzygyStorageError].
 */
interface StorageProvider {
    /**
     * Returns the stored value for [key], or [StorageKey.defaultValue] when
     * nothing is stored, or `null` when there is no default either.
     *
     * @throws SyzygyStorageError with code `decoding_failed` if the stored
     *   value cannot be decoded.
     */
    suspend fun <T : Any> get(key: StorageKey<T>): T?

    /**
     * Stores [value] under [key].
     *
     * @throws SyzygyStorageError with code `encoding_failed` if [value] cannot
     *   be encoded.
     */
    suspend fun <T : Any> set(
        value: T,
        key: StorageKey<T>,
    )

    /** Removes any value stored under [key]. Removing a missing key succeeds. */
    suspend fun <T : Any> remove(key: StorageKey<T>)

    /** Removes all values from the store. */
    suspend fun clear()
}
