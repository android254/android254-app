package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.events.VenueDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface GetOrganiserChoices {
    suspend fun team(): NetworkResult<ItemsDto<MemberSummaryDto>>

    suspend fun venues(): NetworkResult<ItemsDto<VenueDto>>
}

internal class GetOrganiserChoicesImpl(
    private val client: BackendClient,
) : GetOrganiserChoices {
    override suspend fun team(): NetworkResult<ItemsDto<MemberSummaryDto>> =
        safeRequest(
            block = { client.httpClient.get("organiser/team") },
            decode = { response -> response.body<ItemsDto<MemberSummaryDto>>() },
        )

    override suspend fun venues(): NetworkResult<ItemsDto<VenueDto>> =
        safeRequest(
            block = { client.httpClient.get("organiser/venues") },
            decode = { response -> response.body<ItemsDto<VenueDto>>() },
        )
}
