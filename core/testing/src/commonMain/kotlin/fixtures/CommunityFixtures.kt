package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobResponsibility
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.SalaryRange
import ke.kotlinke.android254.core.domain.community.Seniority
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.money.Money
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.NotificationType
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import ke.kotlinke.android254.core.testing.fixtures.EventFixtures.fullEvent
import ke.kotlinke.android254.core.testing.fixtures.EventFixtures.meetup
import ke.kotlinke.android254.core.testing.fixtures.EventFixtures.onDeviceTalk
import ke.kotlinke.android254.core.testing.fixtures.EventFixtures.pwaniLabs
import ke.kotlinke.android254.core.testing.fixtures.EventFixtures.savannaCloud
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.aiOnDevice
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.amani
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.architecture
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.brian
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.compose
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.faith
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.gradle
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.kevin
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.kotlin
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.kotlinMultiplatform
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.me
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.testing
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.zawadi
import kotlinx.datetime.YearMonth
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Sample community data: job postings, connections, talk submissions and notifications. Tests reach these through
 * [Fixtures].
 */
internal object CommunityFixtures {
    private const val NAIROBI = "Nairobi"
    private const val MOMBASA = "Mombasa"
    private const val TWIGA_CLOUD = "Twiga Cloud Services"
    private const val PWANI_STUDIO = "Pwani Studio"

    /** The fixed "now" the fakes and fixtures are written against. Invitations below are dated from it. */
    val fixedNow: Instant = Instant.parse("2026-11-02T09:00:00Z")

    // Jobs

    /** A featured hybrid Android lead role at Twiga Cloud Services, with a salary range. */
    val savannaJob =
        Job(
            id = JobId("job-savanna-android-lead"),
            title = "Android lead",
            company = TWIGA_CLOUD,
            companyLogoUrl = logoUrl("twiga"),
            location = NAIROBI,
            workMode = WorkMode.Hybrid,
            placement = JobPlacement.Featured(savannaCloud),
            salaryRange = SalaryRange(min = Money(cents = 18_000_000), max = Money(cents = 26_000_000)),
            status = JobStatus.Open,
            postedAt = Instant.parse("2026-10-20T08:00:00Z"),
            closesAt = Instant.parse("2027-02-28T21:00:00Z"),
            applyUrl = "https://jobs.example.com/savanna-cloud/android-lead",
            description = "Lead a small team shipping the Android app for a cloud-billing product.",
            topics = CappedList(items = listOf(compose, architecture), totalCount = 2),
            employmentType = EmploymentType.FullTime,
            seniority = Seniority.Lead,
            responsibilities =
                listOf(
                    JobResponsibility("Lead the Android team", "Set the roadmap and review the team's work."),
                    JobResponsibility("Own the billing screens", null),
                ),
            companyAbout = "Twiga Cloud Services builds billing software for African SaaS companies.",
        )

    /** A featured remote Kotlin Multiplatform role at Pwani Studio, with a salary range. */
    val pwaniJob =
        Job(
            id = JobId("job-pwani-kmp-engineer"),
            title = "Kotlin Multiplatform engineer",
            company = PWANI_STUDIO,
            companyLogoUrl = logoUrl("pwani"),
            location = "Remote, Kenya",
            workMode = WorkMode.Remote,
            placement = JobPlacement.Featured(pwaniLabs),
            salaryRange = SalaryRange(min = Money(cents = 15_000_000), max = Money(cents = 22_000_000)),
            status = JobStatus.Open,
            postedAt = Instant.parse("2026-10-14T09:30:00Z"),
            closesAt = null,
            applyUrl = "https://jobs.example.com/pwani-labs/kmp-engineer",
            description = "Share one codebase between Android and iOS for a logistics app.",
            topics = CappedList(items = listOf(kotlinMultiplatform, testing), totalCount = 2),
            employmentType = EmploymentType.Contract,
            seniority = Seniority.Senior,
            responsibilities =
                listOf(
                    JobResponsibility("Share code across platforms", "Move logic into a Kotlin Multiplatform module."),
                    JobResponsibility("Write tests for shared code", null),
                ),
            companyAbout = "Pwani Studio makes logistics tools for East African freight companies.",
        )

    /** A standard onsite Android role at Kasha Health, with no salary given. */
    val kilimaniJob =
        Job(
            id = JobId("job-kilimani-android-developer"),
            title = "Android developer",
            company = "Kasha Health",
            companyLogoUrl = logoUrl("kasha"),
            location = NAIROBI,
            workMode = WorkMode.Onsite,
            placement = JobPlacement.Standard,
            salaryRange = null,
            status = JobStatus.Open,
            postedAt = Instant.parse("2026-10-22T12:00:00Z"),
            closesAt = Instant.parse("2027-01-31T21:00:00Z"),
            applyUrl = "https://jobs.example.com/kilimani-health/android-developer",
            description = "Build the patient-booking app with a small team of five.",
            topics = CappedList(items = listOf(compose, kotlin), totalCount = 2),
            employmentType = EmploymentType.FullTime,
            seniority = Seniority.Mid,
            responsibilities = emptyList(),
            companyAbout = null,
        )

    /** A standard remote backend role at Tambua Labs, written in Kotlin. */
    val dhowJob =
        Job(
            id = JobId("job-dhow-backend-kotlin"),
            title = "Backend Kotlin developer",
            company = "Tambua Labs",
            companyLogoUrl = logoUrl("tambua"),
            location = "Remote, East Africa",
            workMode = WorkMode.Remote,
            placement = JobPlacement.Standard,
            salaryRange = null,
            status = JobStatus.Open,
            postedAt = Instant.parse("2026-10-25T07:45:00Z"),
            closesAt = null,
            applyUrl = "https://jobs.example.com/dhow-analytics/backend-kotlin",
            description = "Work on the ingestion services that feed the analytics dashboards.",
            topics = CappedList(items = listOf(kotlin, gradle), totalCount = 2),
            employmentType = EmploymentType.PartTime,
            seniority = null,
            responsibilities = emptyList(),
            companyAbout = null,
        )

    /** A standard hybrid build role in Mombasa, with a salary range. */
    val mwanzoJob =
        Job(
            id = JobId("job-mwanzo-build-engineer"),
            title = "Gradle and build engineer",
            company = "Nyati Bank",
            companyLogoUrl = logoUrl("nyati"),
            location = MOMBASA,
            workMode = WorkMode.Hybrid,
            placement = JobPlacement.Standard,
            salaryRange = SalaryRange(min = Money(cents = 9_000_000), max = Money(cents = 12_000_000)),
            status = JobStatus.Open,
            postedAt = Instant.parse("2026-10-18T10:15:00Z"),
            closesAt = Instant.parse("2027-03-15T21:00:00Z"),
            applyUrl = "https://jobs.example.com/mwanzo-fintech/build-engineer",
            description = "Keep the multi-module build fast and the CI pipeline green.",
            topics = CappedList(items = listOf(gradle, testing), totalCount = 2),
            employmentType = EmploymentType.Internship,
            seniority = Seniority.Junior,
            responsibilities = emptyList(),
            companyAbout = null,
        )

    /** A standard Compose role whose closing time passed before 2027, so it is closed. */
    val closedJob =
        Job(
            id = JobId("job-kilimani-compose-engineer"),
            title = "Jetpack Compose engineer",
            company = "Kasha Health",
            companyLogoUrl = logoUrl("kasha"),
            location = NAIROBI,
            workMode = WorkMode.Onsite,
            placement = JobPlacement.Standard,
            salaryRange = null,
            status = JobStatus.Open,
            postedAt = Instant.parse("2026-09-01T08:00:00Z"),
            closesAt = Instant.parse("2026-12-15T21:00:00Z"),
            applyUrl = "https://jobs.example.com/kilimani-health/compose-engineer",
            description = "Build screens in Compose for the patient-booking app.",
            topics = CappedList(items = listOf(compose), totalCount = 1),
            employmentType = EmploymentType.FullTime,
            seniority = Seniority.Senior,
            responsibilities = emptyList(),
            companyAbout = null,
        )

    /** Every job, featured listings first, then standard ones. */
    val jobs: List<Job> = listOf(savannaJob, pwaniJob, kilimaniJob, dhowJob, mwanzoJob, closedJob)

    // Community

    /** The members the signed-in member has connected with. Each one nests a fixture member as a summary. */
    val connections: List<Connection> =
        listOf(
            Connection(member = brian.summary(), connectedAt = Instant.parse("2026-09-14T17:30:00Z")),
            Connection(member = faith.summary(), connectedAt = Instant.parse("2026-10-03T10:12:00Z")),
            Connection(member = amani.summary(), connectedAt = Instant.parse("2026-10-20T08:00:00Z")),
        )

    /**
     * Who knows whom among the members. Brian and Kevin aren't both connections of Njeri, so that link is one the
     * network leaves out until both ends are connected.
     */
    val networkLinks: List<NetworkLink> =
        listOf(
            NetworkLink(brian.id, faith.id),
            NetworkLink(faith.id, amani.id),
            NetworkLink(brian.id, kevin.id),
        )

    // Talks

    /** A talk Njeri is still writing. It has no level and no outline yet, so it can't be submitted. */
    val draftTalk =
        TalkSubmission(
            id = TalkSubmissionId("talk-draft-compose-previews"),
            title = "Previews that earn their place",
            format = TalkFormat.FullSession,
            abstract = "Which Compose previews to write, and which ones to leave out.",
            outline = "",
            level = null,
            topics = listOf(compose),
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = emptyList(),
            panelists = emptyList(),
            status = TalkSubmissionStatus.Draft(lastSavedAt = Instant.parse("2026-10-29T18:20:00Z")),
        )

    /** A panel on testing shared Kotlin code, submitted for review, with one panelist who has accepted. */
    val submittedPanel =
        TalkSubmission(
            id = TalkSubmissionId("talk-panel-testing-shared-code"),
            title = "Testing shared Kotlin code",
            format = TalkFormat.Panel,
            abstract = "Two people who test shared code on Android and iOS, and what breaks along the way.",
            outline = "A short opening on the test setup, then the failures that only show on one platform.",
            level = TalkLevel.Intermediate,
            topics = listOf(testing, kotlinMultiplatform),
            priorSpeaking = "Spoke about KMP testing at a Mombasa meetup.",
            isFirstTimeSpeaker = false,
            materialLinks = listOf("https://slides.example.com/testing-shared-kotlin"),
            ownRole = PanelRole.Moderator,
            panelists =
                listOf(
                    PanelInvite(
                        member = faith.summary(),
                        status = PanelInviteStatus.Accepted,
                        role = PanelRole.Panelist,
                        expiresAt = Instant.parse("2026-10-19T09:00:00Z"),
                    ),
                    PanelInvite(
                        member = brian.summary(),
                        status = PanelInviteStatus.Accepted,
                        role = PanelRole.Panelist,
                        expiresAt = Instant.parse("2026-10-19T09:00:00Z"),
                    ),
                ),
            status = TalkSubmissionStatus.Submitted(at = Instant.parse("2026-10-12T09:00:00Z")),
        )

    /** A talk the organisers have accepted for the January meetup. */
    val acceptedTalk =
        TalkSubmission(
            id = TalkSubmissionId("talk-accepted-phone-models"),
            title = "Running models on the phone",
            format = TalkFormat.FullSession,
            abstract = "What fits on a phone, what does not, and how to tell the difference.",
            outline = "Model sizes, memory limits, and a live demo on a mid-range device.",
            level = TalkLevel.Beginner,
            topics = listOf(aiOnDevice),
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = emptyList(),
            panelists = emptyList(),
            status = TalkSubmissionStatus.Accepted(submittedAt = Instant.parse("2026-11-20T09:00:00Z")),
        )

    val submittedTalk =
        TalkSubmission(
            id = TalkSubmissionId("talk-submitted-compose-state"),
            title = "State that survives rotation",
            format = TalkFormat.FullSession,
            abstract = "How Compose state is saved and restored, and where it gets lost.",
            outline = "Remembered state, saved state, and view models, with a demo of each.",
            level = TalkLevel.Intermediate,
            topics = listOf(testing),
            priorSpeaking = "Spoke at a Nairobi meetup in 2025.",
            isFirstTimeSpeaker = false,
            materialLinks = emptyList(),
            panelists = emptyList(),
            status = TalkSubmissionStatus.Submitted(at = Instant.parse("2026-12-03T09:00:00Z")),
        )

    val declinedTalk =
        TalkSubmission(
            id = TalkSubmissionId("talk-declined-lint-rules"),
            title = "Writing your own lint rules",
            format = TalkFormat.Lightning,
            abstract = "A quick tour of custom lint checks that catch mistakes before review.",
            outline = "One rule, from idea to a failing build, in fifteen minutes.",
            level = TalkLevel.Advanced,
            topics = listOf(testing),
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = listOf("https://slides.example.com/lint-rules"),
            panelists = emptyList(),
            status = TalkSubmissionStatus.Declined(submittedAt = Instant.parse("2026-11-05T09:00:00Z")),
        )

    val scheduledTalk =
        TalkSubmission(
            id = TalkSubmissionId("talk-scheduled-offline-sync"),
            title = "Offline-first sync that holds up",
            format = TalkFormat.FullSession,
            abstract = "Queued writes, retries and conflicts, and how to test them.",
            outline = "The write queue, idempotency keys, and a failure walkthrough.",
            level = TalkLevel.Intermediate,
            topics = listOf(kotlinMultiplatform),
            priorSpeaking = "Gave this talk at a Kisumu study group.",
            isFirstTimeSpeaker = false,
            materialLinks = emptyList(),
            panelists = emptyList(),
            status =
                TalkSubmissionStatus.Accepted(
                    submittedAt = Instant.parse("2026-12-01T09:00:00Z"),
                    slot =
                        TalkSlotDomain(
                            eventId = meetup.id,
                            sessionId = onDeviceTalk.id,
                            eventTitle = meetup.title,
                            startsAt = onDeviceTalk.startsAt,
                            venueName = "Hall A, Westlands Tech Hub",
                        ),
                ),
        )

    /** Every talk submission in the fixtures. */
    val talkSubmissions: List<TalkSubmission> = listOf(draftTalk, submittedPanel, acceptedTalk, submittedTalk, declinedTalk, scheduledTalk)

    val openTalkMonths: List<YearMonth> = (1..10).map { month -> YearMonth(2027, month) }

    /** A panel by Kevin on mobile CI, with [me] invited as a Panelist (Pending) and Brian as the Moderator (Accepted). */
    val panelInvitationForMe =
        PanelInvitation(
            submissionId = TalkSubmissionId("talk-panel-invite-mobile-ci"),
            title = "Mobile CI that survives Monday",
            format = TalkFormat.Panel,
            topics = listOf(gradle, testing),
            invitedBy = kevin.summary(),
            expiresAt = fixedNow + 5.days,
            myStatus = PanelInviteStatus.Pending,
            myRole = PanelRole.Panelist,
            speakers =
                listOf(
                    PanelSpeaker(member = brian.summary(), role = PanelRole.Moderator, status = PanelInviteStatus.Accepted),
                    PanelSpeaker(member = me.summary(), role = PanelRole.Panelist, status = PanelInviteStatus.Pending),
                ),
        )

    /** A panel by Zawadi on data pipelines, whose invitation to [me] ran out before they answered. */
    val expiredInvitationForMe =
        PanelInvitation(
            submissionId = TalkSubmissionId("talk-panel-invite-data-pipelines"),
            title = "Data pipelines in production",
            format = TalkFormat.Panel,
            topics = listOf(kotlin),
            invitedBy = zawadi.summary(),
            expiresAt = fixedNow - 1.days,
            myStatus = PanelInviteStatus.Expired,
            myRole = PanelRole.Panelist,
            speakers =
                listOf(
                    PanelSpeaker(member = faith.summary(), role = PanelRole.Moderator, status = PanelInviteStatus.Accepted),
                    PanelSpeaker(member = me.summary(), role = PanelRole.Panelist, status = PanelInviteStatus.Expired),
                ),
        )

    // Notifications

    /** A reminder for the January meetup, three days before it starts. Unread. */
    val meetupReminder =
        Notification(
            id = NotificationId("notification-meetup-reminder"),
            type = NotificationType.MeetupReminder,
            title = "The January meetup is in three days",
            body = "Doors open at 9:00 at the Westlands Tech Hub. Bring your ticket QR code.",
            createdAt = Instant.parse("2027-01-20T06:00:00Z"),
            isRead = false,
            target = NotificationTarget.Event(meetup.id),
        )

    /** A seat opened at the Mombasa meetup and the member moved off the waiting list. Read. */
    val waitlistPromoted =
        Notification(
            id = NotificationId("notification-waitlist-promoted"),
            type = NotificationType.WaitlistPromoted,
            title = "You have a seat at the Mombasa meetup",
            body = "A seat opened up, so you have moved off the waiting list and onto the guest list.",
            createdAt = Instant.parse("2026-12-18T08:30:00Z"),
            isRead = true,
            target = NotificationTarget.Event(fullEvent.id),
        )

    /** The organisers accepted the phone-models talk. Unread. */
    val talkAcceptedNotice =
        Notification(
            id = NotificationId("notification-talk-accepted"),
            type = NotificationType.TalkAccepted,
            title = "Your talk was accepted",
            body = "The organisers have accepted \"Running models on the phone\" for the January meetup.",
            createdAt = Instant.parse("2026-12-10T14:00:00Z"),
            isRead = false,
            target = NotificationTarget.TalkSubmission(acceptedTalk.id),
        )

    /** A new connection from a Nairobi member. Read. */
    val connectionNotice =
        Notification(
            id = NotificationId("notification-general-connection"),
            type = NotificationType.General,
            title = "Brian Otieno is in your network",
            body = "You connected at a meetup, so you can now see each other's profile.",
            createdAt = Instant.parse("2026-10-20T11:45:00Z"),
            isRead = true,
            target = NotificationTarget.Member(brian.id),
        )

    /** Every notification, newest first. */
    val notifications: List<Notification> =
        listOf(meetupReminder, waitlistPromoted, talkAcceptedNotice, connectionNotice)
}
