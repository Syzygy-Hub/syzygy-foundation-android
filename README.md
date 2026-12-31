[![Android](https://img.shields.io/badge/Android-Kotlin-7F77DD?style=flat)](https://developer.android.com/) [![Kotlin](https://img.shields.io/badge/Kotlin-2.2-1D9E75?logo=kotlin&logoColor=white&style=flat)](https://kotlinlang.org) [![CI](https://img.shields.io/github/actions/workflow/status/Syzygy-Hub/syzygy-foundation-android/ci.yml?label=ci&style=flat)](https://github.com/Syzygy-Hub/syzygy-foundation-android/actions/workflows/ci.yml) [![Version](https://img.shields.io/badge/version-3.5.7-D85A30?style=flat)](https://github.com/Syzygy-Hub/syzygy-foundation-android/releases) [![License](https://img.shields.io/badge/License-MIT-green?style=flat)](LICENSE)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-dark-1200.png">
  <img src="https://raw.githubusercontent.com/Syzygy-Hub/.github/main/brand/assets/banners/syzygy-banner-light-1200.png" alt="Syzygy" width="600">
</picture>

# syzygy-foundation-android

The root layer of the Syzygy ecosystem — providing SharedTypes, base protocols, and shared contracts that every peer layer builds on.

## About

syzygy-foundation-android is the base layer every other Syzygy Android library depends on. It defines the interfaces that Services implements, the value types that UI and Core consume, and the error types the whole stack shares. Foundation holds contracts and small value types — no network calls, no persistence, no business logic. Swap any implementation in Services or Core by conforming to these contracts; Foundation never needs to change.

### Role in the Syzygy Ecosystem

`syzygy-foundation-android` is the root layer — the only dependency shared by all peer layers. It depends on nothing. Every peer layer (UI, Core, Services, AI) depends on Foundation and nothing else.

Full ecosystem architecture: [ecosystem-fragment.md](https://github.com/Syzygy-Hub/.github/blob/main/docs/ecosystem-fragment.md)

### Shared Contracts

Foundation defines the shared contracts that all peer layers consume. These contracts are the abstraction layer that allows UI, Core, Services and AI to each depend on Foundation without depending on each other.

- **`NetworkClientProtocol`** — abstracts HTTP networking so any peer layer can make network requests without depending on a concrete implementation. `syzygy-services-android` provides `OkHttpNetworkClient`.
- **`AuthProvider`** — abstracts authentication and token management. `syzygy-services-android` provides `JWTAuthProvider`.
- **`StorageProvider`** — abstracts local persistence. `syzygy-services-android` provides `SecureStorageProvider` and `SharedPreferencesStorageProvider`.
- **`WebSocketProvider`** — abstracts WebSocket connections. `syzygy-services-android` provides `OkHttpWebSocketProvider`.
- **`ConnectivityProvider`** — abstracts the online/offline state. `syzygy-services-android` implements it.
- **`LoggerProtocol`** — abstracts logging so all peer layers can log without depending on a specific logging framework.

## Platforms

| Platform | Min Version | Package Manager | Status |
|---|---|---|---|
| Android | JVM 17 (plain Kotlin library, no minimum API) | JitPack | ✅ Supported |

## Requirements

- Java 17 (a plain Kotlin library, with no minimum Android API of its own)
- Kotlin 2.2+
- Android Studio Ladybug or later
- AGP 8.0+

## Installation

```kotlin
// In settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

```kotlin
// In build.gradle.kts
dependencies {
    api("com.github.Syzygy-Hub:syzygy-foundation-android:3.5.7")
    // Mocks, spies and fixtures (testingSupport), for tests only
    testImplementation(
        "com.github.Syzygy-Hub.syzygy-foundation-android:syzygy-foundation-android-testing:3.5.7:testing-support",
    )
}
```

## Architecture

SyzygyFoundation exposes two source sets:

- **main** — runtime contracts and primitives. Add as `api` (transitive — Foundation types are visible to callers of dependent modules).
- **testingSupport** — test support. Add as `testImplementation` only.

**Depends on:** nothing

**Used by:** syzygy-ui-android, syzygy-core-android, syzygy-services-android, syzygy-ai-android

For the full ecosystem architecture see [syzygy-ecosystem.md](https://github.com/Syzygy-Hub/.github/blob/main/engineering/architecture/syzygy-ecosystem.md).

## API

### Primitives

- `SyzygyID<T>` — phantom-typed UUID-backed identifier preventing accidental ID mixing
- `Page<T>` / `PaginationRequest` — paginated data structures
- `SyzygyTimestamp` / `SyzygyDuration` / `TimeProvider` / `SystemTimeProvider` — cross-platform time primitives
- `ValidationResult` / `ValidationRule` — validation contract and result type
- `LoadState<T>` — screen state: `loading`, `loaded`, `empty` or `failed`; a refresh or failure keeps the last value. Two failed states are equal when the error `code` and `message` and the previous values are equal
- `appendPage` — joins the next `Page<T>` onto a `LoadState<Page<T>>`; a repeated, old or skipped page number leaves it unchanged
- `DateFormatting` / `SyzygyDateStyle` — date formatting contract (`short`, `medium`, `time`, `relative`); Foundation ships no implementation

### Contracts

**NetworkClientProtocol**

```kotlin
interface NetworkClientProtocol {
    suspend fun execute(request: NetworkRequest): NetworkResponse
    fun dispose()  // cancels in-flight requests and releases resources
}
```

**ConnectivityProvider**

```kotlin
interface ConnectivityProvider {
    val state: StateFlow<ConnectivityState>
    val isConnected: Boolean
    fun dispose()  // releases ConnectivityManager callbacks and resources
}
```

**AuthProvider**

```kotlin
interface AuthProvider {
    val state: StateFlow<AuthState>
    fun authenticate(token: AuthToken)
    suspend fun refresh(): AuthToken
    fun signOut()
    fun canUseBiometric(): Boolean
    suspend fun authenticateWithBiometric(reason: String): Boolean
    suspend fun refreshToken(): Boolean
}
```

`refresh()` is the canonical way to renew a token: it returns the new `AuthToken` or throws. `refreshToken()` is a convenience that only reports success as a `Boolean`.

Observe authentication state by collecting `state`; a new collector receives the current value first:

```kotlin
suspend fun observeAuth(auth: AuthProvider) {
    auth.state.collect { state ->
        when (state) {
            is AuthState.Authenticated -> println("Signed in")
            is AuthState.Expired -> println("Session expired")
            AuthState.Refreshing -> println("Refreshing")
            AuthState.Unauthenticated -> println("Signed out")
        }
    }
}
```

**StorageProvider**

```kotlin
interface StorageProvider {
    suspend fun <T : Any> get(key: StorageKey<T>): T?
    suspend fun <T : Any> set(value: T, key: StorageKey<T>)
    suspend fun <T : Any> remove(key: StorageKey<T>)
    suspend fun clear()
}
```

The key carries the conversion. Built-in keys are `StorageKey.string`, `int`, `long`, `double` and `boolean`; for other types supply a `StorageCodec`. `get` returns the stored value, else the key's `defaultValue`, else `null`. A value that cannot be converted throws `SyzygyStorageError` with code `decoding_failed` or `encoding_failed`. Keys with the same identifier are the same key.

```kotlin
data class Point(val x: Int, val y: Int)

object PointCodec : StorageCodec<Point> {
    override fun encode(value: Point): String = "${value.x},${value.y}"

    override fun decode(encoded: String): Point {
        val (x, y) = encoded.split(",")
        return Point(x.toInt(), y.toInt())
    }
}

suspend fun remember(storage: StorageProvider): Point? {
    val launches = StorageKey.int("launches", defaultValue = 0)
    storage.set((storage.get(launches) ?: 0) + 1, launches)

    val origin = StorageKey("origin", PointCodec)
    storage.set(Point(1, 2), origin)
    return storage.get(origin)
}
```

**WebSocketProvider**

```kotlin
interface WebSocketProvider {
    val connectionState: StateFlow<WebSocketConnectionState>  // Disconnected, Connecting, Connected
    val messages: Flow<WebSocketMessage>                      // Text or Binary
    suspend fun connect(url: String)
    suspend fun sendText(message: String)
    suspend fun sendBinary(data: ByteArray)
    fun disconnect()  // must not trigger automatic reconnection
    fun dispose()     // releases everything; later connect fails
}
```

`messages` stays usable across `disconnect()` and reconnects, and completes only on `dispose()`. Sending without an open connection, or connecting after `dispose()`, throws `WebSocketError` (code `network_unavailable`).

**Analytics**

`AnalyticsValue` is the one type for event properties and user traits: text, integer, decimal, boolean, list or object. Events compare their values deeply.

```kotlin
fun recordPurchase(analytics: AnalyticsProvider) {
    analytics.identify("user-123", mapOf("plan" to AnalyticsValue.of("pro")))
    analytics.track(
        AnalyticsEvent(
            name = "purchase.completed",
            properties =
                mapOf(
                    "total" to AnalyticsValue.of(9.5),
                    "items" to AnalyticsValue.list(AnalyticsValue.obj("qty" to AnalyticsValue.of(2))),
                ),
        ),
    )
}
```

**Other contracts**

- `AnalyticsProvider` / `AnalyticsEvent` / `AnalyticsValue` — analytics contract
- `LoggerProtocol` / `LogLevel` / `LogEntry` — logging contract

### Shared Types

- `SyzygyEnvironment` — debug / staging / production
- `SyzygyConfiguration` — app configuration contract
- `SyzygyBuildInfo` — consumer-injected build metadata
- `SyzygyVersion` — semantic version with comparison support

### Errors

- `SyzygyError` — base error interface
- `SyzygyErrorCode` — typed, extensible error codes
- `SyzygyErrorSeverity` — error severity levels
- `isRetryable` — on `SyzygyErrorCode` and `SyzygyError`: true for `timeout`, `network_unavailable`, `server_error` and every `server_error_500` to `server_error_599`
- `SyzygyFoundationError` — typed error sealed class; every case is a `SyzygyError`
- `SyzygyStorageError` — storage conversion failures
- `WebSocketError` — failed WebSocket operations

**SyzygyFoundationError cases**

| Case | `code` | `severity` |
|---|---|---|
| `Network(cause)` | `network_unavailable` | `ERROR` |
| `Authentication(cause)` | `unauthenticated` | `ERROR` |
| `NotFound` | `not_found` | `ERROR` |
| `Timeout` | `timeout` | `ERROR` |
| `Cancelled` | `cancelled` | `INFO` |
| `Unknown(cause)` | `unknown` | `ERROR` |

```kotlin
fun report(
    error: SyzygyError,
    logger: LoggerProtocol,
) {
    if (error.severity >= SyzygyErrorSeverity.ERROR) {
        logger.error("${error.code.rawValue}: ${error.message}", error.underlyingError)
    }
}
```

### Testing Support

Add the `testing-support` artifact as `testImplementation` only (see [Installation](#installation)).

- `MockLogger`, `MockConnectivityProvider`, `MockAuthProvider`, `MockStorageProvider`, `MockNetworkClient`, `MockWebSocketProvider`
- `SpyAnalyticsProvider`
- `FixtureProvider`, `Fixtures`, `FixedTimeProvider`

## Usage

### Implementing a contract

```kotlin
class HttpNetworkClient : NetworkClientProtocol {
    override suspend fun execute(request: NetworkRequest): NetworkResponse =
        withContext(Dispatchers.IO) {
            val connection = URL(request.url).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = request.method.value
                connection.connectTimeout = (request.timeoutSeconds * 1000).toInt()
                connection.readTimeout = (request.timeoutSeconds * 1000).toInt()
                request.headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
                request.body?.let { body ->
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body) }
                }
                val status = connection.responseCode
                val stream = if (status < 400) connection.inputStream else connection.errorStream
                NetworkResponse(
                    statusCode = status,
                    data = stream?.use { it.readBytes() } ?: byteArrayOf(),
                    headers = emptyMap(),
                )
            } catch (e: IOException) {
                throw SyzygyFoundationError.Network(e)
            } finally {
                connection.disconnect()
            }
        }

    override fun dispose() {}
}
```

### Using a primitive

```kotlin
data class User(val id: SyzygyID<User>)
data class Post(val id: SyzygyID<Post>)

val userId = SyzygyID.generate<User>()
val postId = SyzygyID.generate<Post>()
// userId == postId  // does not compile: SyzygyID<User> and SyzygyID<Post> are different types
```

### Using test support

```kotlin
class FetchTests {
    @Test
    fun `fetch returns data`() =
        runBlocking {
            val client = MockNetworkClient()
            client.responses.add(NetworkResponse(statusCode = 200, data = byteArrayOf(), headers = emptyMap()))
            val result = client.execute(NetworkRequest(url = "https://example.com", method = NetworkMethod.GET))
            assertEquals(200, result.statusCode)
        }
}
```

## Platform Notes

- Async pattern: `suspend` functions / Kotlin coroutines
- `SyzygyError` is a Kotlin interface — implementations must extend `Exception`
- `ConnectivityProvider`: a contract only; `syzygy-services-android` detects with `AndroidConnectivityProvider`
- `SyzygyBuildInfo`: inject at app startup from `BuildConfig`

## Contributing

Contributions are welcome. Please follow the [Syzygy engineering standards](https://github.com/Syzygy-Hub/.github/tree/main/engineering/standards) when submitting pull requests.

### Development Setup

**JDK**

Local builds require **JDK 17**. The Gradle daemon JVM is pinned to JDK 17 via `gradle/gradle-daemon-jvm.properties`. Builds with JDK 25 are known to fail; JDK 21 (LTS) is also compatible.

**Known Gradle Warnings**

A pre-existing **Gradle 10 deprecation warning** is emitted during configuration of the `ktlintCli` configuration — it is non-blocking and does not affect build correctness or test results. It will be resolved in a future Gradle 10 migration. This warning is tracked in `build.gradle.kts` with a dated TODO comment.

## Releases

Releases follow the Syzygy tag-push release flow:

1. Create a `release/X.X.X` branch
2. Bump the version in `syzygy.yml`, `build.gradle.kts` (`syzygyVersion` variable), the README badge, and `CHANGELOG.md`
3. Open a PR to `main` and wait for CI to pass
4. Merge the PR
5. Push the tag: `git tag X.X.X` and `git push origin X.X.X`
6. The tag push triggers the org-level release workflow which validates `syzygy.yml` matches the tag, extracts the CHANGELOG entry, and creates the GitHub Release. JitPack auto-builds from the tag.

For the full release standard see the [Syzygy-Hub/.github release standard](https://github.com/Syzygy-Hub/.github/blob/main/engineering/standards/release-standard.md).

### Upgrading from 3.0.0

Storage, analytics values and the WebSocket contract changed. See the migration list in [CHANGELOG.md](CHANGELOG.md).

## License

MIT © [Ayush Kumar Sethi](https://github.com/aks5686). See [LICENSE](LICENSE).
