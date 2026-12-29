package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.community.OfflineFirstConnectionRepository
import ke.kotlinke.android254.core.data.community.OfflineFirstJobRepository
import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.data.di.RealConnectionRequestRepository
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.notifications.OfflineFirstNotificationRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstChapterRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstMemberRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstTopicRepository
import ke.kotlinke.android254.core.data.talks.OfflineFirstTalkSubmissionRepository
import ke.kotlinke.android254.core.domain.attendance.CheckInAvailability
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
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
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRequestRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeSentRequests
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.debug.DebugConnectivityMonitor
import ke.kotlinke.android254.demo.DemoCheckInAvailability
import ke.kotlinke.android254.demo.DemoModeSwitch
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// Fakes until each real repository lands. To switch one, replace its line with the class dataModule already binds, e.g.
// single<JobRepository> { get<OfflineFirstJobRepository>() }
// Real now: MemberRepository, ChapterRepository, TopicRepository, EventRepository, RsvpRepository,
// NotificationRepository, JobRepository, ConnectionRepository and TalkSubmissionRepository, served by the Supabase
// Edge Functions in backend/. The talk repository is also bound as Resendable.
// Lambda: a second singleOf on the class would build a second instance, so this forwards to dataModule's binding.
val repositoryModule =
    module {
        single { FakeSession() }
        // Lambda: FakeConditions has a defaulted parameter, so no reference resolves it. Every fake shares it.
        single { FakeConditions() }
        singleOf(::DemoModeSwitch)
        singleOf(::FakeSentRequests)
        singleOf(::DemoCheckInAvailability) { bind<CheckInAvailability>() }
        single<ChapterRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeChapterRepository(get(), conditions = get())
                else -> get<OfflineFirstChapterRepository>()
            }
        }
        single<CheckInRepository> { FakeCheckInRepository(get(), conditions = get(), clock = get()) }
        single<ConnectionRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeConnectionRepository(get(), conditions = get(), sentRequests = get())
                else -> get<OfflineFirstConnectionRepository>()
            }
        }
        single<ConnectionRequestRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeConnectionRequestRepository(get(), conditions = get(), sentRequestIds = get())
                else -> get<ConnectionRequestRepository>(RealConnectionRequestRepository)
            }
        }
        single<EventRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeEventRepository(conditions = get(), clock = get())
                else -> get<OfflineFirstEventRepository>()
            }
        }
        single<JobRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeJobRepository(get(), conditions = get())
                else -> get<OfflineFirstJobRepository>()
            }
        }
        single<MemberRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeMemberRepository(get(), conditions = get())
                else -> get<OfflineFirstMemberRepository>()
            }
        }
        single<NotificationRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeNotificationRepository(get(), conditions = get())
                else -> get<OfflineFirstNotificationRepository>()
            }
        }
        single<RsvpRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeRsvpRepository(get(), conditions = get())
                else -> get<OfflineFirstRsvpRepository>()
            }
        }
        single<TalkSubmissionRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeTalkSubmissionRepository(get(), conditions = get())
                else -> get<OfflineFirstTalkSubmissionRepository>()
            }
        }
        single<TopicRepository> {
            when {
                get<DemoModeSwitch>().enabled -> FakeTopicRepository(get(), conditions = get())
                else -> get<OfflineFirstTopicRepository>()
            }
        }
        factoryOf(::PushTokenRegistration)
        // Lambda: forwards to the class dataPlatformModule binds, which is registered only as ConnectivityMonitor.
        single<ConnectivityMonitor> { DebugConnectivityMonitor(get<PlatformConnectivityMonitor>(), get()) }
    }
