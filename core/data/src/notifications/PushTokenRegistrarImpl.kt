package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.secure.SecureStorage
import ke.kotlinke.android254.core.network.notifications.RegisterDevice
import ke.kotlinke.android254.core.network.notifications.RemoveDevice
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult

internal class PushTokenRegistrarImpl(
    private val registerDevice: RegisterDevice,
    private val removeDevice: RemoveDevice,
    private val secureStorage: SecureStorage,
) : PushTokenRegistrar {
    override suspend fun register(token: String): DomainResult<Boolean> =
        registerDevice(token).toDomainResult { device ->
            secureStorage.put(DEVICE_ID_KEY, device.id)
            true
        }

    override suspend fun unregister(): DomainResult<Boolean> {
        val id = secureStorage.get(DEVICE_ID_KEY) ?: return DomainResult.Success(true)
        val result = removeDevice(id)
        secureStorage.remove(DEVICE_ID_KEY)
        return when {
            result is NetworkResult.Failure && result.error != NetworkError.NotFound -> {
                DomainResult.Failure(result.error.toDomainError())
            }

            else -> {
                DomainResult.Success(true)
            }
        }
    }

    private companion object {
        const val DEVICE_ID_KEY = "push.device_id"
    }
}
