package ke.kotlinke.android254.demo

import ke.kotlinke.android254.core.domain.account.AccountRepository
import ke.kotlinke.android254.core.domain.activity.MemberActivityRepository
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.notifications.NotificationSettingsRepository
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.OrganiserChoicesRepository
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.domain.safety.ReportRepository
import ke.kotlinke.android254.core.testing.conditions.DebugClock
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.fakes.FakeAccountRepository
import ke.kotlinke.android254.core.testing.fakes.FakeAgendaRepository
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeBlockRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRequestRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventUpdateRepository
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberActivityRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationSettingsRepository
import ke.kotlinke.android254.core.testing.fakes.FakeOnboardingRepository
import ke.kotlinke.android254.core.testing.fakes.FakeOrganiserChoicesRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRatingRepository
import ke.kotlinke.android254.core.testing.fakes.FakeReportRepository
import ke.kotlinke.android254.core.testing.fixtures.ActivityFixtures
import org.koin.core.Koin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools
import kotlin.time.Clock

const val DEMO_MODE_ARGUMENT = "demo"
const val EVENT_DAY_ARGUMENT = "eventDay"
const val AFTER_MEETUP_ARGUMENT = "afterMeetup"

class DemoModeSwitch {
    var enabled: Boolean = false
        private set

    fun enable() {
        enabled = true
    }
}

// Only auth, account, onboarding, activity, notification settings, connection requests, blocks, reports, managed meetups, meetup updates and ratings are overridden here: their real classes are internal to core/data.
// Members, chapters and topics read DemoModeSwitch in repositoryModule, since a second Koin definition of them in shared clashes on iOS.
internal val demoModule =
    module {
        // Lambdas: the fakes have defaulted parameters, so no constructor reference resolves them.
        single<AuthRepository> { FakeAuthRepository(get(), conditions = get()) }
        single<AccountRepository> { FakeAccountRepository(get(), conditions = get()) }
        single<OnboardingRepository> { FakeOnboardingRepository(done = true, conditions = get()) }
        single<NotificationSettingsRepository> { FakeNotificationSettingsRepository(conditions = get()) }
        single<ConnectionRequestRepository> { FakeConnectionRequestRepository(get(), conditions = get()) }
        single<BlockRepository> { FakeBlockRepository(get(), conditions = get()) }
        single<ReportRepository> { FakeReportRepository(get(), conditions = get()) }
        single<ManagedEventRepository> { FakeManagedEventRepository(conditions = get(), clock = get()) }
        single<EventUpdateRepository> { FakeEventUpdateRepository(conditions = get(), clock = get()) }
        single<AgendaRepository> { FakeAgendaRepository(conditions = get(), clock = get()) }
        single<OrganiserChoicesRepository> { FakeOrganiserChoicesRepository(conditions = get()) }
        single<RatingRepository> { FakeRatingRepository(conditions = get()) }
        // Lambda: DebugClock also takes a real clock, which Koin would resolve to this same binding.
        single<Clock> { DebugClock(get()) }
        single<MemberActivityRepository> {
            FakeMemberActivityRepository(
                session = get(),
                conditions = get(),
                seenBadgeIds = setOf(ActivityFixtures.firstMeetupBadge.id, ActivityFixtures.composeChampionBadge.id),
            )
        }
    }

private var demoModeKoin: Koin? = null

fun enableDemoMode(
    eventDay: Boolean = false,
    afterMeetup: Boolean = false,
) {
    val koin = KoinPlatformTools.defaultContext().get()
    if (demoModeKoin !== koin) {
        koin.get<DemoModeSwitch>().enable()
        koin.loadModules(listOf(demoModule), allowOverride = true)
        val scenario =
            when {
                afterMeetup -> EventDayScenario.CheckInClosed
                eventDay -> EventDayScenario.CheckInOpen
                else -> null
            }
        if (scenario != null) {
            val conditions = koin.get<FakeConditions>()
            conditions.set(conditions.state.value.copy(eventDay = scenario))
        }
        demoModeKoin = koin
    }
}
