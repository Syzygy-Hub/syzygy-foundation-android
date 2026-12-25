package com.syzygyhub.foundation.testing.mocks

import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider

/**
 * An in-memory [StorageProvider] for use in unit tests.
 *
 * All stored values are kept encoded, as [String]s, in a [MutableMap] and are
 * immediately visible after each write — no threading or batching.
 */
class MockStorageProvider : StorageProvider {
    /** The underlying in-memory string store. Accessible for assertions. */
    val storage: MutableMap<String, String> = mutableMapOf()

    override suspend fun <T : Any> get(key: StorageKey<T>): T? =
        storage[key.identifier]?.let(key::decode) ?: key.defaultValue

    override suspend fun <T : Any> set(
        value: T,
        key: StorageKey<T>,
    ) {
        storage[key.identifier] = key.encode(value)
    }

    override suspend fun <T : Any> remove(key: StorageKey<T>) {
        storage.remove(key.identifier)
    }

    override suspend fun clear() {
        storage.clear()
    }
}
