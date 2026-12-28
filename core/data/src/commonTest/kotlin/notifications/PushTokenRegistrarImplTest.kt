package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.data.support.InMemorySecureStorage
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.notifications.RegisterDevice
import ke.kotlinke.android254.core.network.notifications.RemoveDevice
import ke.kotlinke.android254.core.network.notifications.models.DeviceDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PushTokenRegistrarImplTest {
    private val devices = mutableMapOf<String, String>()
    private var failure: NetworkError? = null

    private val registrar =
        PushTokenRegistrarImpl(
            registerDevice =
                RegisterDevice { token ->
                    failure?.let { NetworkResult.Failure(it) } ?: run {
                        devices["dev-$token"] = token
                        NetworkResult.Success(DeviceDto("dev-$token"))
                    }
                },
            removeDevice =
                RemoveDevice { id ->
                    when {
                        failure != null -> NetworkResult.Failure(failure!!)
                        devices.remove(id) == null -> NetworkResult.Failure(NetworkError.NotFound)
                        else -> NetworkResult.Success(true)
                    }
                },
            secureStorage = InMemorySecureStorage(),
        )

    @Test
    fun `a registered phone is removed again`() =
        runTest {
            assertEquals(DomainResult.Success(true), registrar.register("t1"))
            assertEquals(mapOf("dev-t1" to "t1"), devices)

            assertEquals(DomainResult.Success(true), registrar.unregister())
            assertEquals(emptyMap(), devices)
        }

    @Test
    fun `a failed registration reports the error and leaves nothing to remove`() =
        runTest {
            failure = NetworkError.Unreachable
            assertEquals(DomainResult.Failure(DomainError.Network), registrar.register("t1"))

            assertEquals(DomainResult.Success(true), registrar.unregister())
        }

    @Test
    fun `removing a phone the server no longer has succeeds`() =
        runTest {
            registrar.register("t1")
            devices.clear()

            assertEquals(DomainResult.Success(true), registrar.unregister())
        }

    @Test
    fun `removing a phone offline reports Network`() =
        runTest {
            registrar.register("t1")
            failure = NetworkError.Unreachable

            assertEquals(DomainResult.Failure(DomainError.Network), registrar.unregister())
        }
}
