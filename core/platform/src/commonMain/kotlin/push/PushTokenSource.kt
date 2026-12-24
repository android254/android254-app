package ke.kotlinke.android254.core.platform.push

import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Supplies this device's push token, and each new token the platform issues later. */
interface PushTokenSource {
    /**
     * The current push token and each refresh of it. A null means no token is available right now, such as when push isn't
     * set up or the platform couldn't issue one.
     *
     * Emits: the current token on collect, then each new token. Collecting doesn't ask the platform for anything beyond that.
     */
    val tokens: Flow<String?>

    suspend fun deleteToken(): DomainResult<Boolean>
}

/** A [PushTokenSource] for builds with no push setup. It never has a token. */
object NoPushTokenSource : PushTokenSource {
    override val tokens: Flow<String?> = flowOf(null)

    override suspend fun deleteToken(): DomainResult<Boolean> = DomainResult.Success(true)
}
