package ke.kotlinke.android254.core.network.safety

import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest
import ke.kotlinke.android254.core.network.safety.models.ReportBodyDto

fun interface ReportMember {
    suspend operator fun invoke(
        memberId: String,
        reason: String,
    ): NetworkResult<Unit>
}

internal class ReportMemberImpl(
    private val client: BackendClient,
) : ReportMember {
    override suspend fun invoke(
        memberId: String,
        reason: String,
    ): NetworkResult<Unit> =
        safeRequest(
            block = {
                client.httpClient.post("members/$memberId/reports") {
                    setBody(ReportBodyDto(reason))
                }
            },
        )
}
