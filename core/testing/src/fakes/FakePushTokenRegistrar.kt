package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

/**
 * An in-memory [PushTokenRegistrar]. [registered] lists the tokens it accepted, in order. While [failWith] is set, every
 * [register] call returns `Failure(failWith)` and records nothing.
 */
class FakePushTokenRegistrar : PushTokenRegistrar {
    private val accepted = mutableListOf<String>()

    /** The tokens accepted so far, in the order they were registered. */
    val registered: List<String>
        get() = accepted.toList()

    /** The error every [register] call returns while set, or null to accept tokens. */
    var failWith: DomainError? = null

    override suspend fun register(token: String): DomainResult<Boolean> {
        failWith?.let { return DomainResult.Failure(it) }
        accepted += token
        return DomainResult.Success(true)
    }
}
