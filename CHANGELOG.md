# Changelog

All notable changes to `syzygy-foundation-android` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

## [3.5.7] - 2026-12-29

### Added
- `LoadState<T>` with `startLoading`, `succeed`, `fail` and `map`
- `appendPage` — joins the next `Page` onto a `LoadState<Page<T>>`
- `isRetryable` on `SyzygyErrorCode` and `SyzygyError`: `timeout`, `network_unavailable`, `server_error` and `server_error_500` to `server_error_599`
- `DateFormatting` contract and `SyzygyDateStyle`

### Changed
- Minimum Android raised to API 29 (Android 10), matching the other libraries and apps.
- Two `LoadState.Failed` states are equal when the error `code` and `message` and the previous values are equal
- Built with Kotlin 2.2.10; binary compatibility with 3.5.0 is kept

## [3.5.0] - 2026-12-25

### Added
- `StorageCodec<T>` with built-in `string`, `int`, `long`, `double` and `boolean` codecs, and `StorageKey` factories of the same names
- `SyzygyStorageError` — `SyzygyError` for `decoding_failed` / `encoding_failed`
- `AnalyticsValue` — one value type for event properties and identify traits
- `WebSocketProvider`, `WebSocketConnectionState` and `WebSocketMessage` contracts, and `MockWebSocketProvider`
- `WebSocketError` — `SyzygyError` (`network_unavailable`) for sending while not connected or connecting after `dispose()`
- `SystemTimeProvider`

### Changed
- **Breaking:** `StorageProvider` operations are `suspend` functions and take no converter arguments
- **Breaking:** `StorageKey` requires a `StorageCodec`, requires a non-null type argument, is no longer a `data class`, and is identified by `identifier` alone
- **Breaking:** analytics properties and traits are `Map<String, AnalyticsValue>`
- `SyzygyFoundationError` conforms to `SyzygyError` (`code`, `message`, `severity`, `underlyingError`)
- The `syzygy-foundation-android-testing` POM declares its dependencies (Foundation and `kotlinx-coroutines-core`)
- `AuthProvider.refresh()` documented as the canonical refresh method; `refreshToken()` as its `Boolean` convenience

### Fixed
- `SyzygyVersion.current` reported `2.0.0`; a test now checks it against `syzygy.yml`
- README snippets compile, and the testing-support dependency line names the real artifact

### Migration from 3.0.0

**Storage keys** carry their conversion.

```kotlin
// Before
val key = StorageKey<Int>("launches")
// After
val key = StorageKey.int("launches")            // built-in types
val custom = StorageKey("origin", PointCodec)   // other types: your StorageCodec<Point>
```

**Storage calls** suspend and take no lambdas.

```kotlin
// Before
storage.set(3, key) { it.toString() }
val count = storage.get(key) { it.toInt() }
// After (inside a coroutine)
storage.set(3, key)
val count = storage.get(key)
```

**`StorageProvider` implementations** must change signatures, return `key.defaultValue` for a missing value, and convert with `key.encode` / `key.decode`.

```kotlin
// Before
override fun <T : Any> get(key: StorageKey<T>, deserializer: (String) -> T): T? =
    prefs.getString(key.identifier, null)?.let(deserializer)
// After
override suspend fun <T : Any> get(key: StorageKey<T>): T? =
    prefs.getString(key.identifier, null)?.let(key::decode) ?: key.defaultValue
```

**`StorageKey.copy()` and destructuring** are gone.

```kotlin
// Before
val other = key.copy(identifier = "other")
// After
val other = StorageKey.int("other")
```

**Analytics values** are typed.

```kotlin
// Before
AnalyticsEvent("purchase", mapOf("total" to "9.5"))
analytics.identify("user-123", mapOf("plan" to "pro"))
// After
AnalyticsEvent("purchase", mapOf("total" to AnalyticsValue.of(9.5)))
analytics.identify("user-123", mapOf("plan" to AnalyticsValue.of("pro")))
```

**WebSocket** types move to Foundation; text and binary frames share one stream, which now completes only on `dispose()` (not `disconnect()`), and failures throw `WebSocketError` instead of `IllegalStateException`.

```kotlin
// Before (com.syzygy.services.websocket)
val state: WebSocketConnectionState = socket.connectionState
socket.messages.collect { text -> }
socket.binaryMessages.collect { bytes -> }
// After (com.syzygyhub.foundation.contracts.websocket)
val state: WebSocketConnectionState = socket.connectionState.value
socket.messages.collect { message ->
    when (message) {
        is WebSocketMessage.Text -> message.text
        is WebSocketMessage.Binary -> message.data
    }
}
```

---

## [3.0.0] - 2026-10-01

### Changed
- CI migrated from inline workflow to Syzygy-Hub reusable workflow (`android-ci.yml`)

---

## [2.0.0] - 2026-09-29

### Added
- `dispose()` added to `NetworkClientProtocol` — cancels in-flight requests and releases resources held by the client
- `dispose()` added to `ConnectivityProvider` — releases `ConnectivityManager` callbacks and resources
- `canUseBiometric()` added to `AuthProvider` — returns whether biometric authentication is available and enrolled
- `authenticateWithBiometric(reason:)` added to `AuthProvider` — triggers the system biometric prompt and returns success/failure
- `refreshToken()` added to `AuthProvider` — attempts to refresh the current access token; returns `Boolean` result
- `SyzygyFoundationError` sealed class introduced as the typed error model — cases: `Network`, `Authentication`, `NotFound`, `Timeout`, `Cancelled`, `Unknown`
- `MockNetworkClient` updated with no-op `dispose()` conformance
- `MockConnectivityProvider` updated with no-op `dispose()` conformance
- `MockAuthProvider` updated with `canUseBiometric()` → `false`, `authenticateWithBiometric(reason:)` → `false`, and `refreshToken()` → `refreshTokenResult` (default `false`) conformance
- `ContractV2Tests` test class added — 13 tests covering all new v2.0.0 methods and all 6 `SyzygyFoundationError` cases

### Changed
- Gradle 10 forward-compatibility: replaced `by tasks.registering` / `by configurations.creating` delegates with `tasks.register<>()` / `configurations.create()` in `build.gradle.kts`

### Breaking Changes
- `NetworkClientProtocol` now declares `fun dispose()` — all concrete implementations must add this method
- `ConnectivityProvider` now declares `fun dispose()` — all concrete implementations must add this method
- `AuthProvider` now declares `suspend fun refreshToken(): Boolean` — all concrete implementations must add this method
- `SyzygyFoundationError` replaces ad-hoc error throwing as the canonical typed error contract

---

## [1.2.0] - 2026-09-18

### Fixed
- `SyzygyVersion.current` now correctly reports the declared library version (was hardcoded to 1.0.0 in prior releases)
- Removed stray blank line in `AuthProvider.kt`

### Changed
- CI: aligned Java version to 21 across workflow jobs
- CI: aligned Node version to 20 in release workflow

---

## [1.1.0] — 2026-09-03

### Changed
- Ecosystem repositioned as AI-enabled cross-platform engineering framework for mobile, web and enterprise
- CI workflow refactored — inline release job removed, release now handled by org-level tag-push workflow
- Lint configuration migrated to `Syzygy-Hub/.github/engineering/tooling/`
- Lint step reordered to run before build and test
- `build.gradle.kts` refactored to extract version to a single `syzygyVersion` variable (was hardcoded in 3 places)
- README updated with ecosystem architecture, shared contracts documentation, and release process

### Added
- `syzygy.yml` confirmed as canonical version source of truth
- Shared contracts section documenting `NetworkClientProtocol`, `AuthProvider`, `StorageProvider`, `LoggerProtocol`

---

## [1.0.0] - 2026-08-06

### Added

#### Primitives
- `SyzygyID<T>` — phantom-typed, UUID-backed identifier; `Comparable`; `generate()` factory
- `Page<T>` — paginated result container with `hasNextPage`, `hasPreviousPage`, `isEmpty`, `totalPages`
- `PaginationRequest` — page number, page size, optional cursor; defaults to page 1, size 20
- `SyzygyTimestamp` — millisecond-precision Unix-epoch instant; `Comparable`; `toInstant()`; `now()` factory
- `SyzygyDuration` — millisecond-precision duration; `.seconds(_:)`, `.minutes(_:)`, `.hours(_:)` companion factories; `Comparable`
- `TimeProvider` — interface for injectable clock abstraction
- `ValidationResult` — `Valid` / `Invalid(messages)` sealed class; `isValid`, `errorMessages` helpers
- `ValidationRule<T>` — single-method validation contract

#### Contracts — Network
- `NetworkMethod` — `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `HEAD` enum with `value` string
- `NetworkRequest` — URL + method + headers + `ByteArray` body + timeout; custom `equals`/`hashCode` handle `ByteArray`
- `NetworkResponse` — status code + `ByteArray` data + headers; `isSuccess`, `isClientError`, `isServerError`; custom `equals`/`hashCode`
- `NetworkClientProtocol` — `suspend fun execute(request): NetworkResponse` contract

#### Contracts — Storage
- `StorageKey<T>` — phantom-typed string key with optional `defaultValue`
- `StorageProvider` — `get`/`set`/`remove`/`clear` contract using explicit serializer/deserializer lambdas

#### Contracts — Auth
- `AuthToken` — access token, optional refresh token, optional expiry; `isExpired` computed property
- `AuthState` — `Unauthenticated`, `Authenticated(authToken)`, `Expired(authToken)`, `Refreshing` sealed class; `isAuthenticated`, `token` helpers
- `AuthProvider` — `StateFlow<AuthState>` + `authenticate`, `refresh`, `signOut` contract

#### Contracts — Analytics
- `AnalyticsEvent` — name + `Map<String, String>` properties + `SyzygyTimestamp` timestamp
- `AnalyticsProvider` — `track`, `identify(userId, traits)`, `reset` contract

#### Contracts — Logging
- `LogLevel` — `DEBUG(0)`, `INFO(1)`, `WARNING(2)`, `ERROR(3)`, `CRITICAL(4)` ordered enum; `Comparable`
- `LogEntry` — level + message + timestamp + `Map<String, String>` metadata + optional `Throwable`; `error` excluded from `equals`/`hashCode`
- `LoggerProtocol` — abstract `log(entry)` + `debug`, `info`, `warning`, `error`, `critical` default methods

#### Contracts — Connectivity
- `ConnectivityState` — `CONNECTED`, `DISCONNECTED`, `UNKNOWN` enum with `isConnected`
- `ConnectivityProvider` — `StateFlow<ConnectivityState>` + synchronous `isConnected` snapshot

#### Shared Types
- `SyzygyEnvironment` — `DEBUG`, `STAGING`, `PRODUCTION` enum; `isDebug`, `isProduction`; lowercase `toString()`
- `SyzygyConfiguration` — interface for top-level application configuration
- `SyzygyBuildInfo` — consumer-injected app metadata (name, bundle ID, build number, version string)
- `SyzygyVersion` — semantic version `major.minor.patch[-prerelease]`; `Comparable`; `SyzygyVersion.current` = `1.0.0`

#### Errors
- `SyzygyErrorSeverity` — `INFO(0)`, `WARNING(1)`, `ERROR(2)`, `CRITICAL(3)` ordered enum
- `SyzygyErrorCode` — `@JvmInline` value class wrapping String; predefined: `unknown`, `cancelled`, `timeout`, `unauthenticated`, `forbidden`, `notFound`, `serverError`, `networkUnavailable`, `decodingFailed`, `encodingFailed`
- `SyzygyError` — `Throwable`-extending interface; `code`, `message`, `severity`, `underlyingError`; implementations extend `Exception` by convention

#### Testing Support (`testingSupport` source set — `testImplementation` only)
- `MockLogger` — records `LogEntry` instances; `entries(forLevel:)` filter; `clear()`
- `MockConnectivityProvider` — `MutableStateFlow`-backed; `setState()` for test control
- `MockAuthProvider` — tracks `refreshCallCount`, `signOutCallCount`; configurable `refreshResult`
- `MockStorageProvider` — in-memory string map; `storage` accessible for assertions
- `MockNetworkClient` — FIFO response queue; `requests` list; configurable `error`
- `SpyAnalyticsProvider` — records `trackedEvents`, `identifiedUsers`, `resetCallCount`; `events(named:)` filter
- `FixtureProvider<T>` — marker interface for fixture factories
- `FixedTimeProvider` — deterministic `TimeProvider` with mutable `fixedTime`

#### Repository
- `syzygy.yml` manifest added

### Fixed
- Comprehensive unit test suite added: 72 tests across 17 test classes covering all Foundation types; 0 failures
- Gradle daemon JVM downgraded from 25 to 21 in `gradle/gradle-daemon-jvm.properties` — Kotlin 2.0.21 has a version-parsing bug (`IllegalArgumentException`) with JDK 25; JDK 21 (LTS) is fully compatible
- JUnit 5 (Jupiter) dependencies added to `build.gradle.kts`; `testingSupport` output added to `test` classpath

### Changed
- CI lint config source updated: `ktlint` step now fetches `.editorconfig` from `Syzygy-Hub/.github/main/engineering/tooling/android/`
- CI Java version updated from 17 to 21 to match `gradle-daemon-jvm.properties`
- CI coverage summary step added (test report path written to `GITHUB_STEP_SUMMARY`)
- README rewritten to Syzygy engineering standard

[Unreleased]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/3.5.7...HEAD
[3.5.7]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/3.5.0...3.5.7
[3.5.0]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/3.0.0...3.5.0
[3.0.0]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/2.0.0...3.0.0
[2.0.0]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/1.2.0...2.0.0
[1.2.0]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/1.1.0...1.2.0
[1.1.0]: https://github.com/Syzygy-Hub/syzygy-foundation-android/compare/1.0.0...1.1.0
[1.0.0]: https://github.com/Syzygy-Hub/syzygy-foundation-android/releases/tag/1.0.0
