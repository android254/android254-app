package ke.kotlinke.android254.core.network.auth

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import ke.kotlinke.android254.core.network.auth.models.GithubLinkDto
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

internal const val GITHUB_LINK_PATH = "/auth/v1/user/identities/authorize"

fun interface GetGithubLinkUrl {
    suspend operator fun invoke(
        redirectTo: String,
        codeChallenge: String,
    ): NetworkResult<String>
}

internal class GetGithubLinkUrlImpl(
    private val config: SupabaseConfig,
    private val client: BackendClient,
) : GetGithubLinkUrl {
    override suspend fun invoke(
        redirectTo: String,
        codeChallenge: String,
    ): NetworkResult<String> =
        safeRequest(
            block = {
                client.httpClient.get("${config.url.trimEnd('/')}$GITHUB_LINK_PATH") {
                    header("apikey", config.publishableKey)
                    parameter("provider", "github")
                    parameter("redirect_to", redirectTo)
                    parameter("code_challenge", codeChallenge)
                    parameter("code_challenge_method", "s256")
                    parameter("skip_http_redirect", "true")
                }
            },
            decode = { response -> response.body<GithubLinkDto>().url },
        )
}
