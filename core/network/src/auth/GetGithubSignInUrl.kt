package ke.kotlinke.android254.core.network.auth

import io.ktor.http.URLBuilder
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

fun interface GetGithubSignInUrl {
    operator fun invoke(
        redirectTo: String,
        codeChallenge: String,
    ): String
}

internal class GetGithubSignInUrlImpl(
    private val config: SupabaseConfig,
) : GetGithubSignInUrl {
    override fun invoke(
        redirectTo: String,
        codeChallenge: String,
    ): String =
        URLBuilder("${config.url.trimEnd('/')}/auth/v1/authorize")
            .apply {
                parameters.append("provider", "github")
                parameters.append("redirect_to", redirectTo)
                parameters.append("code_challenge", codeChallenge)
                parameters.append("code_challenge_method", "s256")
            }.buildString()
}
