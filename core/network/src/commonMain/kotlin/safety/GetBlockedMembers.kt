package ke.kotlinke.android254.core.network.safety

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetBlockedMembers {
    suspend operator fun invoke(): NetworkResult<ItemsDto<MemberSummaryDto>>
}

internal class GetBlockedMembersImpl(
    private val client: BackendClient,
) : GetBlockedMembers {
    override suspend fun invoke(): NetworkResult<ItemsDto<MemberSummaryDto>> =
        safeRequest(
            block = { client.httpClient.get("me/blocks") },
            decode = { response -> response.body<ItemsDto<MemberSummaryDto>>() },
        )
}
