package ke.kotlinke.android254.core.network.di

import io.ktor.client.HttpClient
import ke.kotlinke.android254.core.network.attendance.CheckInApi
import ke.kotlinke.android254.core.network.attendance.KtorCheckInApi
import ke.kotlinke.android254.core.network.attendance.KtorRsvpApi
import ke.kotlinke.android254.core.network.attendance.RsvpApi
import ke.kotlinke.android254.core.network.auth.AuthApi
import ke.kotlinke.android254.core.network.auth.KtorAuthApi
import ke.kotlinke.android254.core.network.community.ConnectionsApi
import ke.kotlinke.android254.core.network.community.JobsApi
import ke.kotlinke.android254.core.network.community.KtorConnectionsApi
import ke.kotlinke.android254.core.network.community.KtorJobsApi
import ke.kotlinke.android254.core.network.createHttpClient
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.events.KtorEventsApi
import ke.kotlinke.android254.core.network.notifications.KtorNotificationsApi
import ke.kotlinke.android254.core.network.notifications.NotificationsApi
import ke.kotlinke.android254.core.network.people.ChaptersApi
import ke.kotlinke.android254.core.network.people.KtorChaptersApi
import ke.kotlinke.android254.core.network.people.KtorMembersApi
import ke.kotlinke.android254.core.network.people.KtorTopicsApi
import ke.kotlinke.android254.core.network.people.MembersApi
import ke.kotlinke.android254.core.network.people.TopicsApi
import ke.kotlinke.android254.core.network.talks.KtorTalkSubmissionsApi
import ke.kotlinke.android254.core.network.talks.TalkSubmissionsApi
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Koin bindings for the network layer: one [HttpClient] and one API per interface in this module.
 *
 * The app must supply a `NetworkConfig` (the backend origin) and a `TokenStore` (the signed-in tokens) before these
 * bindings resolve. This module binds neither, so the app decides where they come from.
 */
val networkModule: Module =
    module {
        // Lambda, not singleOf: Koin would resolve createHttpClient's defaulted `engine` parameter from the graph and fail.
        single<HttpClient> { createHttpClient(get(), get()) }
        singleOf(::KtorAuthApi) { bind<AuthApi>() }
        singleOf(::KtorMembersApi) { bind<MembersApi>() }
        singleOf(::KtorChaptersApi) { bind<ChaptersApi>() }
        singleOf(::KtorTopicsApi) { bind<TopicsApi>() }
        singleOf(::KtorEventsApi) { bind<EventsApi>() }
        singleOf(::KtorRsvpApi) { bind<RsvpApi>() }
        singleOf(::KtorCheckInApi) { bind<CheckInApi>() }
        singleOf(::KtorJobsApi) { bind<JobsApi>() }
        singleOf(::KtorConnectionsApi) { bind<ConnectionsApi>() }
        singleOf(::KtorTalkSubmissionsApi) { bind<TalkSubmissionsApi>() }
        singleOf(::KtorNotificationsApi) { bind<NotificationsApi>() }
    }
