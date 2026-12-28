package ke.kotlinke.android254.core.network.auth

import io.ktor.http.URLBuilder
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult

fun interface GetGithubSignInUrl {
    operator fun invoke(
        redirectTo: String,
        codeChallenge: String,
    ): NetworkResult<String>
}

internal class GetGithubSignInUrlImpl(
    private val config: SupabaseConfig,
) : GetGithubSignInUrl {
    override fun invoke(
        redirectTo: String,
        codeChallenge: String,
    ): NetworkResult<String> =
        runCatching {
            URLBuilder("${config.url.trimEnd('/')}/auth/v1/authorize")
                .apply {
                    parameters.append("provider", "github")
                    parameters.append("redirect_to", redirectTo)
                    parameters.append("code_challenge", codeChallenge)
                    parameters.append("code_challenge_method", "s256")
                }.buildString()
        }.fold(
            onSuccess = { NetworkResult.Success(it) },
            onFailure = { NetworkResult.Failure(NetworkError.Unknown(status = null, message = it.message)) },
        )
}
