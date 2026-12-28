package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

/**
 * An in-memory [PushTokenRegistrar]. [registered] lists the tokens it accepted, in order. While [failWith] is set, every
 * call returns `Failure(failWith)` and changes nothing.
 */
class FakePushTokenRegistrar : PushTokenRegistrar {
    private val accepted = mutableListOf<String>()

    /** The tokens accepted so far, in the order they were registered. */
    val registered: List<String>
        get() = accepted.toList()

    var isRegistered: Boolean = false
        private set

    /** The error every call returns while set, or null to succeed. */
    var failWith: DomainError? = null

    override suspend fun register(token: String): DomainResult<Boolean> {
        failWith?.let { return DomainResult.Failure(it) }
        accepted += token
        isRegistered = true
        return DomainResult.Success(true)
    }

    override suspend fun unregister(): DomainResult<Boolean> {
        failWith?.let { return DomainResult.Failure(it) }
        isRegistered = false
        return DomainResult.Success(true)
    }
}
