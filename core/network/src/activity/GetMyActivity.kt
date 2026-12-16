package ke.kotlinke.android254.core.network.activity

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.activity.models.MemberActivityDto
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetMyActivity {
    suspend operator fun invoke(): NetworkResult<MemberActivityDto>
}

internal class GetMyActivityImpl(
    private val client: BackendClient,
) : GetMyActivity {
    override suspend fun invoke(): NetworkResult<MemberActivityDto> =
        safeRequest(
            block = { client.httpClient.get("me/activity") },
            decode = { response -> response.body<MemberActivityDto>() },
        )
}
