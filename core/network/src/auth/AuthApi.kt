package ke.kotlinke.android254.core.network.auth

interface AuthApi {
    val getGithubSignInUrl: GetGithubSignInUrl
    val getGithubLinkUrl: GetGithubLinkUrl
    val exchangeCode: ExchangeCode
    val signInAnonymously: SignInAnonymously
    val signOut: SignOut
}

internal class AuthApiImpl(
    override val getGithubSignInUrl: GetGithubSignInUrl,
    override val getGithubLinkUrl: GetGithubLinkUrl,
    override val exchangeCode: ExchangeCode,
    override val signInAnonymously: SignInAnonymously,
    override val signOut: SignOut,
) : AuthApi
