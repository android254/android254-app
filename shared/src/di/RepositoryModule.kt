package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.repository.AuthRepository
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.platform.push.PushTokenRegistration
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fakes.FakePushTokenRegistrar
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.debug.DebugConnectivityMonitor
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// Fakes until each real repository lands. To switch one, replace its line with the class dataModule already binds, e.g.
// single<EventRepository> { get<OfflineFirstEventRepository>() }
// Real classes now bound in dataModule, ready to switch to: OfflineFirstMemberRepository, OfflineFirstChapterRepository,
// OfflineFirstTopicRepository, OfflineFirstJobRepository, OfflineFirstConnectionRepository, OfflineFirstNotificationRepository,
// and OfflineFirstTalkSubmissionRepository (also bound as Resendable).
// Lambda: a second singleOf on the class would build a second instance, so this forwards to dataModule's binding.
val repositoryModule =
    module {
        single { FakeSession() }
        // Lambda: FakeConditions has a defaulted parameter, so no reference resolves it. Every fake shares it.
        single { FakeConditions() }
        single<AuthRepository> { FakeAuthRepository(get(), conditions = get()) }
        single<ChapterRepository> { FakeChapterRepository(get(), conditions = get()) }
        single<CheckInRepository> { FakeCheckInRepository(get(), conditions = get()) }
        single<ConnectionRepository> { FakeConnectionRepository(get(), conditions = get()) }
        single<EventRepository> { FakeEventRepository(conditions = get()) }
        single<JobRepository> { FakeJobRepository(get(), conditions = get()) }
        single<MemberRepository> { FakeMemberRepository(get(), conditions = get()) }
        single<NotificationRepository> { FakeNotificationRepository(get(), conditions = get()) }
        single<RsvpRepository> { FakeRsvpRepository(get(), conditions = get()) }
        single<TalkSubmissionRepository> { FakeTalkSubmissionRepository(get(), conditions = get()) }
        single<TopicRepository> { FakeTopicRepository(get(), conditions = get()) }
        singleOf(::FakePushTokenRegistrar) { bind<PushTokenRegistrar>() }
        factoryOf(::PushTokenRegistration)
        // Lambda: forwards to the class dataPlatformModule binds, which is registered only as ConnectivityMonitor.
        single<ConnectivityMonitor> { DebugConnectivityMonitor(get<PlatformConnectivityMonitor>(), get()) }
    }
