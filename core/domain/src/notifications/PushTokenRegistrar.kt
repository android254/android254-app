package ke.kotlinke.android254.core.domain.notifications

import ke.kotlinke.android254.core.domain.result.DomainResult

/** Registers this device's push token with the backend, so it can receive notifications, and removes it again. */
interface PushTokenRegistrar {
    /**
     * Registers [token] for this device (`POST /v1/devices`).
     *
     * Returns: `Success(true)` once the backend has the token. `Failure` with `Unauthorized`, `Network` or `Unknown` when it
     * doesn't. Registering the same token again is harmless. The caller may try again later with the same token.
     *
     * @param token the push token the platform issued for this device.
     */
    suspend fun register(token: String): DomainResult<Boolean>

    suspend fun unregister(): DomainResult<Boolean>
}
