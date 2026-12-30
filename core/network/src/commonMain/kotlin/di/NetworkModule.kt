package ke.kotlinke.android254.core.network.di

import io.ktor.client.HttpClient
import ke.kotlinke.android254.core.network.activity.GetMyActivity
import ke.kotlinke.android254.core.network.activity.GetMyActivityImpl
import ke.kotlinke.android254.core.network.attendance.CheckInApi
import ke.kotlinke.android254.core.network.attendance.KtorCheckInApi
import ke.kotlinke.android254.core.network.attendance.KtorRsvpApi
import ke.kotlinke.android254.core.network.attendance.RsvpApi
import ke.kotlinke.android254.core.network.auth.di.authNetworkModule
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.client.BackendClientImpl
import ke.kotlinke.android254.core.network.client.HttpClientBuilder
import ke.kotlinke.android254.core.network.client.HttpClientBuilderImpl
import ke.kotlinke.android254.core.network.community.ConnectionsApi
import ke.kotlinke.android254.core.network.community.JobsApi
import ke.kotlinke.android254.core.network.community.KtorConnectionsApi
import ke.kotlinke.android254.core.network.community.KtorJobsApi
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequestImpl
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequests
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequestsImpl
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequestImpl
import ke.kotlinke.android254.core.network.events.ChangeSavedSession
import ke.kotlinke.android254.core.network.events.ChangeSavedSessionImpl
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.events.GetEventUpdates
import ke.kotlinke.android254.core.network.events.GetEventUpdatesImpl
import ke.kotlinke.android254.core.network.events.GetSavedSessions
import ke.kotlinke.android254.core.network.events.GetSavedSessionsImpl
import ke.kotlinke.android254.core.network.events.GetSessionSaveCount
import ke.kotlinke.android254.core.network.events.GetSessionSaveCountImpl
import ke.kotlinke.android254.core.network.events.KtorEventsApi
import ke.kotlinke.android254.core.network.notifications.DecodeNotificationTarget
import ke.kotlinke.android254.core.network.notifications.DecodeNotificationTargetImpl
import ke.kotlinke.android254.core.network.notifications.GetNotificationSettings
import ke.kotlinke.android254.core.network.notifications.GetNotificationSettingsImpl
import ke.kotlinke.android254.core.network.notifications.KtorNotificationsApi
import ke.kotlinke.android254.core.network.notifications.NotificationsApi
import ke.kotlinke.android254.core.network.notifications.RegisterDevice
import ke.kotlinke.android254.core.network.notifications.RegisterDeviceImpl
import ke.kotlinke.android254.core.network.notifications.RemoveDevice
import ke.kotlinke.android254.core.network.notifications.RemoveDeviceImpl
import ke.kotlinke.android254.core.network.notifications.UpdateNotificationSettings
import ke.kotlinke.android254.core.network.notifications.UpdateNotificationSettingsImpl
import ke.kotlinke.android254.core.network.organiser.ChangeAgenda
import ke.kotlinke.android254.core.network.organiser.ChangeAgendaImpl
import ke.kotlinke.android254.core.network.organiser.ChangeBreaks
import ke.kotlinke.android254.core.network.organiser.ChangeBreaksImpl
import ke.kotlinke.android254.core.network.organiser.ChangeEventPoster
import ke.kotlinke.android254.core.network.organiser.ChangeEventPosterImpl
import ke.kotlinke.android254.core.network.organiser.ChangeManagedEventStatus
import ke.kotlinke.android254.core.network.organiser.ChangeManagedEventStatusImpl
import ke.kotlinke.android254.core.network.organiser.ChangeSessionTimes
import ke.kotlinke.android254.core.network.organiser.ChangeSessionTimesImpl
import ke.kotlinke.android254.core.network.organiser.GetManagedEvents
import ke.kotlinke.android254.core.network.organiser.GetManagedEventsImpl
import ke.kotlinke.android254.core.network.organiser.GetOrganiserChoices
import ke.kotlinke.android254.core.network.organiser.GetOrganiserChoicesImpl
import ke.kotlinke.android254.core.network.organiser.PickOnNow
import ke.kotlinke.android254.core.network.organiser.PickOnNowImpl
import ke.kotlinke.android254.core.network.organiser.SaveManagedEvent
import ke.kotlinke.android254.core.network.organiser.SaveManagedEventImpl
import ke.kotlinke.android254.core.network.organiser.SentEventUpdates
import ke.kotlinke.android254.core.network.organiser.SentEventUpdatesImpl
import ke.kotlinke.android254.core.network.people.ChaptersApi
import ke.kotlinke.android254.core.network.people.KtorChaptersApi
import ke.kotlinke.android254.core.network.people.KtorMembersApi
import ke.kotlinke.android254.core.network.people.KtorTopicsApi
import ke.kotlinke.android254.core.network.people.MembersApi
import ke.kotlinke.android254.core.network.people.TopicsApi
import ke.kotlinke.android254.core.network.platformEngine
import ke.kotlinke.android254.core.network.ratings.GetFeedback
import ke.kotlinke.android254.core.network.ratings.GetFeedbackImpl
import ke.kotlinke.android254.core.network.ratings.GetMeetupRatings
import ke.kotlinke.android254.core.network.ratings.GetMeetupRatingsImpl
import ke.kotlinke.android254.core.network.ratings.SaveMeetupRatings
import ke.kotlinke.android254.core.network.ratings.SaveMeetupRatingsImpl
import ke.kotlinke.android254.core.network.ratings.ScreenComment
import ke.kotlinke.android254.core.network.ratings.ScreenCommentImpl
import ke.kotlinke.android254.core.network.safety.BlockMember
import ke.kotlinke.android254.core.network.safety.BlockMemberImpl
import ke.kotlinke.android254.core.network.safety.GetBlockedMembers
import ke.kotlinke.android254.core.network.safety.GetBlockedMembersImpl
import ke.kotlinke.android254.core.network.safety.ReportMember
import ke.kotlinke.android254.core.network.safety.ReportMemberImpl
import ke.kotlinke.android254.core.network.safety.UnblockMember
import ke.kotlinke.android254.core.network.safety.UnblockMemberImpl
import ke.kotlinke.android254.core.network.talks.KtorTalkSubmissionsApi
import ke.kotlinke.android254.core.network.talks.TalkSubmissionsApi
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// The app binds NetworkConfig, SupabaseConfig and TokenStore.
val networkModule: Module =
    module {
        includes(authNetworkModule)

        // Tests replace the engine with a MockEngine; every client picks it up through the builder.
        singleOf(::platformEngine)
        singleOf(::HttpClientBuilderImpl) { bind<HttpClientBuilder>() }
        singleOf(::BackendClientImpl) { bind<BackendClient>() }
        // Lambda: the Ktor*Api classes still take an HttpClient until they move to data sources.
        single<HttpClient> { get<BackendClient>().httpClient }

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
        singleOf(::RegisterDeviceImpl) { bind<RegisterDevice>() }
        singleOf(::RemoveDeviceImpl) { bind<RemoveDevice>() }
        singleOf(::GetNotificationSettingsImpl) { bind<GetNotificationSettings>() }
        singleOf(::UpdateNotificationSettingsImpl) { bind<UpdateNotificationSettings>() }
        singleOf(::GetEventUpdatesImpl) { bind<GetEventUpdates>() }
        singleOf(::SentEventUpdatesImpl) { bind<SentEventUpdates>() }
        singleOf(::ChangeAgendaImpl) { bind<ChangeAgenda>() }
        singleOf(::ChangeBreaksImpl) { bind<ChangeBreaks>() }
        singleOf(::PickOnNowImpl) { bind<PickOnNow>() }
        singleOf(::ChangeSessionTimesImpl) { bind<ChangeSessionTimes>() }
        singleOf(::GetSavedSessionsImpl) { bind<GetSavedSessions>() }
        singleOf(::ChangeSavedSessionImpl) { bind<ChangeSavedSession>() }
        singleOf(::GetSessionSaveCountImpl) { bind<GetSessionSaveCount>() }
        singleOf(::DecodeNotificationTargetImpl) { bind<DecodeNotificationTarget>() }
        singleOf(::GetMyActivityImpl) { bind<GetMyActivity>() }
        singleOf(::GetConnectionRequestsImpl) { bind<GetConnectionRequests>() }
        singleOf(::SendConnectionRequestImpl) { bind<SendConnectionRequest>() }
        singleOf(::AnswerConnectionRequestImpl) { bind<AnswerConnectionRequest>() }
        singleOf(::BlockMemberImpl) { bind<BlockMember>() }
        singleOf(::UnblockMemberImpl) { bind<UnblockMember>() }
        singleOf(::GetBlockedMembersImpl) { bind<GetBlockedMembers>() }
        singleOf(::ReportMemberImpl) { bind<ReportMember>() }
        singleOf(::GetOrganiserChoicesImpl) { bind<GetOrganiserChoices>() }
        singleOf(::GetManagedEventsImpl) { bind<GetManagedEvents>() }
        singleOf(::SaveManagedEventImpl) { bind<SaveManagedEvent>() }
        singleOf(::ChangeManagedEventStatusImpl) { bind<ChangeManagedEventStatus>() }
        singleOf(::ChangeEventPosterImpl) { bind<ChangeEventPoster>() }
        singleOf(::GetMeetupRatingsImpl) { bind<GetMeetupRatings>() }
        singleOf(::SaveMeetupRatingsImpl) { bind<SaveMeetupRatings>() }
        singleOf(::GetFeedbackImpl) { bind<GetFeedback>() }
        singleOf(::ScreenCommentImpl) { bind<ScreenComment>() }
    }
