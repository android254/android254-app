package ke.kotlinke.android254.di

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
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.session.FakeSession
import org.koin.dsl.module

// Fakes until each real repository lands. To switch one, replace its line with the class dataModule already binds, e.g.
// single<EventRepository> { get<OfflineFirstEventRepository>() }
// Lambda: a second singleOf on the class would build a second instance, so this forwards to dataModule's binding.
val repositoryModule =
    module {
        single { FakeSession() }
        single<AuthRepository> { FakeAuthRepository(get()) }
        single<ChapterRepository> { FakeChapterRepository(get()) }
        single<CheckInRepository> { FakeCheckInRepository(get()) }
        single<ConnectionRepository> { FakeConnectionRepository(get()) }
        single<EventRepository> { FakeEventRepository() }
        single<JobRepository> { FakeJobRepository(get()) }
        single<MemberRepository> { FakeMemberRepository(get()) }
        single<NotificationRepository> { FakeNotificationRepository(get()) }
        single<RsvpRepository> { FakeRsvpRepository(get()) }
        single<TalkSubmissionRepository> { FakeTalkSubmissionRepository(get()) }
        single<TopicRepository> { FakeTopicRepository(get()) }
    }
