package ke.kotlinke.android254.core.network.auth.di

import ke.kotlinke.android254.core.network.auth.AuthApi
import ke.kotlinke.android254.core.network.auth.AuthApiImpl
import ke.kotlinke.android254.core.network.auth.ExchangeCode
import ke.kotlinke.android254.core.network.auth.ExchangeCodeImpl
import ke.kotlinke.android254.core.network.auth.GetGithubLinkUrl
import ke.kotlinke.android254.core.network.auth.GetGithubLinkUrlImpl
import ke.kotlinke.android254.core.network.auth.GetGithubSignInUrl
import ke.kotlinke.android254.core.network.auth.GetGithubSignInUrlImpl
import ke.kotlinke.android254.core.network.auth.RefreshSession
import ke.kotlinke.android254.core.network.auth.RefreshSessionImpl
import ke.kotlinke.android254.core.network.auth.SignInAnonymously
import ke.kotlinke.android254.core.network.auth.SignInAnonymouslyImpl
import ke.kotlinke.android254.core.network.auth.SignOut
import ke.kotlinke.android254.core.network.auth.SignOutImpl
import ke.kotlinke.android254.core.network.client.AuthClient
import ke.kotlinke.android254.core.network.client.AuthClientImpl
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val authNetworkModule: Module =
    module {
        singleOf(::AuthClientImpl) { bind<AuthClient>() }
        singleOf(::GetGithubSignInUrlImpl) { bind<GetGithubSignInUrl>() }
        singleOf(::GetGithubLinkUrlImpl) { bind<GetGithubLinkUrl>() }
        singleOf(::ExchangeCodeImpl) { bind<ExchangeCode>() }
        singleOf(::SignInAnonymouslyImpl) { bind<SignInAnonymously>() }
        singleOf(::SignOutImpl) { bind<SignOut>() }
        singleOf(::AuthApiImpl) { bind<AuthApi>() }
        singleOf(::RefreshSessionImpl) { bind<RefreshSession>() }
    }
