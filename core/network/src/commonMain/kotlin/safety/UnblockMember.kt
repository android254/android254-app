package ke.kotlinke.android254.core.network.safety

import io.ktor.client.request.delete
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface UnblockMember {
    suspend operator fun invoke(memberId: String): NetworkResult<Unit>
}

internal class UnblockMemberImpl(
    private val client: BackendClient,
) : UnblockMember {
    override suspend fun invoke(memberId: String): NetworkResult<Unit> = safeRequest(block = { client.httpClient.delete("me/blocks/$memberId") })
}
