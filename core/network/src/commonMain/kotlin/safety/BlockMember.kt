package ke.kotlinke.android254.core.network.safety

import io.ktor.client.request.post
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface BlockMember {
    suspend operator fun invoke(memberId: String): NetworkResult<Unit>
}

internal class BlockMemberImpl(
    private val client: BackendClient,
) : BlockMember {
    override suspend fun invoke(memberId: String): NetworkResult<Unit> = safeRequest(block = { client.httpClient.post("me/blocks/$memberId") })
}
