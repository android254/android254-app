package ke.kotlinke.android254.core.data.di

import ke.kotlinke.android254.core.data.account.AccountRepositoryImpl
import ke.kotlinke.android254.core.data.activity.MemberActivityRepositoryImpl
import ke.kotlinke.android254.core.data.attendance.NetworkCheckInRepository
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.auth.AuthRepositoryImpl
import ke.kotlinke.android254.core.data.auth.SecureTokenStore
import ke.kotlinke.android254.core.data.auth.ViewerDataCleaner
import ke.kotlinke.android254.core.data.auth.ViewerDataCleanerImpl
import ke.kotlinke.android254.core.data.auth.pkce.PkceGenerator
import ke.kotlinke.android254.core.data.auth.pkce.PkceGeneratorImpl
import ke.kotlinke.android254.core.data.community.OfflineFirstConnectionRepository
import ke.kotlinke.android254.core.data.community.OfflineFirstJobRepository
import ke.kotlinke.android254.core.data.connectionrequests.ConnectionRequestRepositoryImpl
import ke.kotlinke.android254.core.data.events.EventUpdateRepositoryImpl
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.events.SavedSessionRepositoryImpl
import ke.kotlinke.android254.core.data.notifications.NotificationPromptRepositoryImpl
import ke.kotlinke.android254.core.data.notifications.NotificationSettingsRepositoryImpl
import ke.kotlinke.android254.core.data.notifications.NotificationTargetParserImpl
import ke.kotlinke.android254.core.data.notifications.OfflineFirstNotificationRepository
import ke.kotlinke.android254.core.data.notifications.PushTokenRegistrarImpl
import ke.kotlinke.android254.core.data.onboarding.OnboardingRepositoryImpl
import ke.kotlinke.android254.core.data.organiser.AgendaRepositoryImpl
import ke.kotlinke.android254.core.data.organiser.ManagedEventRepositoryImpl
import ke.kotlinke.android254.core.data.organiser.OrganiserChoicesRepositoryImpl
import ke.kotlinke.android254.core.data.people.OfflineFirstChapterRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstMemberRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstTopicRepository
import ke.kotlinke.android254.core.data.ratings.RatingRepositoryImpl
import ke.kotlinke.android254.core.data.safety.BlockRepositoryImpl
import ke.kotlinke.android254.core.data.safety.ReportRepositoryImpl
import ke.kotlinke.android254.core.data.sync.ResendRunner
import ke.kotlinke.android254.core.data.sync.Resendable
import ke.kotlinke.android254.core.data.talks.OfflineFirstTalkSubmissionRepository
import ke.kotlinke.android254.core.data.theme.ThemeRepositoryImpl
import ke.kotlinke.android254.core.domain.account.AccountRepository
import ke.kotlinke.android254.core.domain.activity.MemberActivityRepository
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.notifications.NotificationPromptRepository
import ke.kotlinke.android254.core.domain.notifications.NotificationSettingsRepository
import ke.kotlinke.android254.core.domain.notifications.NotificationTargetParser
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.OrganiserChoicesRepository
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.domain.safety.ReportRepository
import ke.kotlinke.android254.core.domain.theme.ThemeRepository
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.di.networkModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Koin bindings for the data layer: [SecureTokenStore] as the [TokenStore], the real repositories by their concrete classes,
 * the [ResendRunner] that gathers every [Resendable], and the platform [ConnectivityMonitor][ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor]
 * from [dataPlatformModule].
 *
 * The repositories are: [OfflineFirstEventRepository], [OfflineFirstRsvpRepository], [NetworkCheckInRepository],
 * [OfflineFirstMemberRepository], [OfflineFirstChapterRepository], [OfflineFirstTopicRepository], [OfflineFirstJobRepository],
 * [OfflineFirstConnectionRepository], [OfflineFirstNotificationRepository] and [OfflineFirstTalkSubmissionRepository]
 * (also bound as [Resendable]).
 *
 * The repositories are bound by class, not by their domain interface, so `shared` can switch one line at a time from its
 * fake to the real implementation. This module needs `networkModule` and `localModule` in the graph, and the app binds a
 * `NetworkConfig` and, on Android, a `Context`.
 */
val dataModule: Module =
    module {
        includes(dataPlatformModule, networkModule)

        singleOf(::SecureTokenStore) { bind<TokenStore>() }
        singleOf(::PkceGeneratorImpl) { bind<PkceGenerator>() }
        singleOf(::ViewerDataCleanerImpl) { bind<ViewerDataCleaner>() }
        singleOf(::PushTokenRegistrarImpl) { bind<PushTokenRegistrar>() }
        singleOf(::NotificationSettingsRepositoryImpl) { bind<NotificationSettingsRepository>() }
        singleOf(::NotificationPromptRepositoryImpl) { bind<NotificationPromptRepository>() }
        singleOf(::NotificationTargetParserImpl) { bind<NotificationTargetParser>() }
        singleOf(::AuthRepositoryImpl) { bind<AuthRepository>() }
        singleOf(::AccountRepositoryImpl) { bind<AccountRepository>() }
        singleOf(::OnboardingRepositoryImpl) { bind<OnboardingRepository>() }
        singleOf(::SavedSessionRepositoryImpl) { bind<SavedSessionRepository>() }
        singleOf(::EventUpdateRepositoryImpl) { bind<EventUpdateRepository>() }
        singleOf(::ThemeRepositoryImpl) { bind<ThemeRepository>() }
        singleOf(::MemberActivityRepositoryImpl) { bind<MemberActivityRepository>() }
        singleOf(::ConnectionRequestRepositoryImpl) { bind<ConnectionRequestRepository>() }
        singleOf(::BlockRepositoryImpl) { bind<BlockRepository>() }
        singleOf(::ReportRepositoryImpl) { bind<ReportRepository>() }
        singleOf(::ManagedEventRepositoryImpl) { bind<ManagedEventRepository>() }
        singleOf(::AgendaRepositoryImpl) { bind<AgendaRepository>() }
        singleOf(::OrganiserChoicesRepositoryImpl) { bind<OrganiserChoicesRepository>() }
        singleOf(::RatingRepositoryImpl) { bind<RatingRepository>() }
        singleOf(::OfflineFirstEventRepository)
        singleOf(::OfflineFirstRsvpRepository)
        // Lambda: the defaulted time source has no binding, so the constructor reference can't resolve.
        single { NetworkCheckInRepository(get()) }
        singleOf(::OfflineFirstMemberRepository)
        singleOf(::OfflineFirstChapterRepository)
        singleOf(::OfflineFirstTopicRepository)
        singleOf(::OfflineFirstJobRepository)
        singleOf(::OfflineFirstConnectionRepository)
        singleOf(::OfflineFirstNotificationRepository)
        // Lambda: the defaulted clock parameter has no binding, so the constructor reference can't resolve. Resendable forwards to the same instance.
        single { OfflineFirstTalkSubmissionRepository(get(), get(), get(), get(), get(), get()) }
        single<Resendable> { get<OfflineFirstTalkSubmissionRepository>() }

        // A constructor reference can't collect multibound types, so getAll() gathers every bound Resendable here.
        single { ResendRunner(getAll()) }
    }

/**
 * The platform bindings that [dataModule] includes: the [ConnectivityMonitor][ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor]
 * for the current platform. Android reads `ConnectivityManager` and needs a `Context`; iOS watches `NWPathMonitor`.
 */
expect val dataPlatformModule: Module
