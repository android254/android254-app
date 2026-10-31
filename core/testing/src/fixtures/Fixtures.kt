package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.SalaryRange
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TicketId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.money.Money
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.NotificationType
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * Hand-written sample data for the fake repositories and for previews. Every value is a valid domain model, and every
 * instant is fixed, so tests get the same data on every run. Lists are the full set; the named values are the
 * ones tests refer to by name.
 */
object Fixtures {

    // Chapters

    /** The Nairobi chapter, the largest in-person chapter and the default home chapter. */
    val nairobi = Chapter(
        id = ChapterId("chapter-nairobi"),
        name = "Nairobi",
        city = "Nairobi",
        kind = ChapterKind.City,
        memberCount = 412,
    )

    /** The Mombasa chapter, which meets on the coast. */
    val mombasa = Chapter(
        id = ChapterId("chapter-mombasa"),
        name = "Mombasa",
        city = "Mombasa",
        kind = ChapterKind.City,
        memberCount = 96,
    )

    /** The Kisumu chapter, which meets by the lake. */
    val kisumu = Chapter(
        id = ChapterId("chapter-kisumu"),
        name = "Kisumu",
        city = "Kisumu",
        kind = ChapterKind.City,
        memberCount = 58,
    )

    /** The online chapter. It has no city, so its [Chapter.city] is null. */
    val online = Chapter(
        id = ChapterId("chapter-online"),
        name = "Online",
        city = null,
        kind = ChapterKind.Online,
        memberCount = 230,
    )

    /** Every chapter, in the order the app lists them. */
    val chapters: List<Chapter> = listOf(nairobi, mombasa, kisumu, online)

    // Topics

    /** The Jetpack Compose topic. */
    val compose = Topic(TopicId("topic-compose"), "Jetpack Compose")

    /** The Kotlin Multiplatform topic. */
    val kotlinMultiplatform = Topic(TopicId("topic-kmp"), "Kotlin Multiplatform")

    /** The Kotlin language topic. */
    val kotlin = Topic(TopicId("topic-kotlin"), "Kotlin")

    /** The testing topic. */
    val testing = Topic(TopicId("topic-testing"), "Testing")

    /** The app architecture topic. */
    val architecture = Topic(TopicId("topic-architecture"), "Architecture")

    /** The Android TV topic. */
    val androidTv = Topic(TopicId("topic-android-tv"), "Android TV")

    /** The Gradle build topic. */
    val gradle = Topic(TopicId("topic-gradle"), "Gradle")

    /** The on-device AI topic. */
    val aiOnDevice = Topic(TopicId("topic-ai-on-device"), "AI on device")

    /** Every topic, in the order the app lists them. */
    val topics: List<Topic> = listOf(
        compose,
        kotlinMultiplatform,
        kotlin,
        testing,
        architecture,
        androidTv,
        gradle,
        aiOnDevice,
    )

    /** Topics trending in the Nairobi chapter, most talked about first. */
    val trendingTopics: List<TrendingTopic> = listOf(
        TrendingTopic(compose, 38),
        TrendingTopic(kotlinMultiplatform, 27),
        TrendingTopic(aiOnDevice, 19),
        TrendingTopic(gradle, 12),
    )

    // Members

    /** The signed-in member. Home chapter Nairobi, two followed chapters and three topics. */
    val me = Member(
        id = MemberId("member-njeri"),
        displayName = "Njeri Mwangi",
        githubHandle = "njeri-mwangi",
        avatarUrl = null,
        headline = "Android engineer",
        bio = "Builds Android apps in Nairobi and helps organise the monthly meetup.",
        homeChapter = nairobi,
        followedChapters = CappedList(items = listOf(nairobi, online), totalCount = 2),
        topics = CappedList(items = listOf(compose, kotlinMultiplatform, testing), totalCount = 3),
        links = listOf(ProfileLink(ProfileLinkType.GitHub, "https://github.com/njeri-mwangi")),
        openToWork = false,
        joinedOn = LocalDate(2024, 3, 9),
    )

    /** A Nairobi member who is looking for work. */
    val brian = Member(
        id = MemberId("member-brian"),
        displayName = "Brian Otieno",
        githubHandle = "brian-otieno",
        avatarUrl = null,
        headline = "Kotlin developer",
        bio = "Backend-minded, and happiest when a Gradle build finally goes green.",
        homeChapter = nairobi,
        followedChapters = CappedList(items = listOf(nairobi), totalCount = 1),
        topics = CappedList(items = listOf(kotlin, gradle), totalCount = 2),
        links = emptyList(),
        openToWork = true,
        joinedOn = LocalDate(2024, 7, 21),
    )

    /** A Mombasa member who works on shared Kotlin code. */
    val faith = Member(
        id = MemberId("member-faith"),
        displayName = "Faith Achieng",
        githubHandle = "faith-achieng",
        avatarUrl = null,
        headline = "Mobile lead, KMP",
        bio = "Shares one codebase between Android and iOS, and writes about what breaks.",
        homeChapter = mombasa,
        followedChapters = CappedList(items = listOf(mombasa, online), totalCount = 2),
        topics = CappedList(items = listOf(kotlinMultiplatform, architecture), totalCount = 2),
        links = listOf(
            ProfileLink(ProfileLinkType.GitHub, "https://github.com/faith-achieng"),
            ProfileLink(ProfileLinkType.LinkedIn, "https://www.linkedin.com/in/faith-achieng"),
        ),
        openToWork = false,
        joinedOn = LocalDate(2023, 11, 2),
    )

    /** A Kisumu member who tests on TV and on-device models. */
    val kevin = Member(
        id = MemberId("member-kevin"),
        displayName = "Kevin Kipkemboi",
        githubHandle = "kevin-kipkemboi",
        avatarUrl = null,
        headline = null,
        bio = null,
        homeChapter = kisumu,
        followedChapters = CappedList(items = listOf(kisumu), totalCount = 1),
        topics = CappedList(items = listOf(androidTv, testing, aiOnDevice), totalCount = 3),
        links = listOf(ProfileLink(ProfileLinkType.Website, "https://kevin.example.com")),
        openToWork = true,
        joinedOn = LocalDate(2025, 1, 14),
    )

    /** An online member who designs in Figma and writes Compose. */
    val zawadi = Member(
        id = MemberId("member-zawadi"),
        displayName = "Zawadi Hassan",
        githubHandle = "zawadi-hassan",
        avatarUrl = null,
        headline = "Designer who codes Compose",
        bio = "Joins the online sessions from Mombasa and reviews a lot of talk drafts.",
        homeChapter = online,
        followedChapters = CappedList(items = listOf(online), totalCount = 1),
        topics = CappedList(items = listOf(compose, aiOnDevice), totalCount = 2),
        links = emptyList(),
        openToWork = false,
        joinedOn = LocalDate(2025, 5, 30),
    )

    /** Every member, with [me] first. */
    val members: List<Member> = listOf(me, brian, faith, kevin, zawadi)

    // Venues

    /** A Nairobi tech hub with guest Wi-Fi, used for the January meetup. */
    val techHub = Venue(
        id = VenueId("venue-westlands-tech-hub"),
        name = "Westlands Tech Hub",
        address = "Westlands, Nairobi",
        directions = "Take the lift to the third floor and follow the signs to the main hall.",
        wifi = WifiInfo(network = "Hub-Guest", password = "welcome-254"),
        mapUrl = "https://maps.example.com/westlands-tech-hub",
    )

    /** A community hall in Nyali, used for the Mombasa meetup. */
    val mombasaHall = Venue(
        id = VenueId("venue-nyali-community-hall"),
        name = "Nyali Community Hall",
        address = "Nyali, Mombasa",
        directions = null,
        wifi = null,
        mapUrl = null,
    )

    /** A lakeside room in Kisumu, used for the open study nights. */
    val lakesideRoom = Venue(
        id = VenueId("venue-kisumu-lakeside-room"),
        name = "Lakeside Room",
        address = "Kisumu waterfront",
        directions = "Use the side entrance facing the lake.",
        wifi = null,
        mapUrl = null,
    )

    /** Every venue. */
    val venues: List<Venue> = listOf(techHub, mombasaHall, lakesideRoom)

    // Speakers

    /** A speaker who is not a member of the community. */
    val amina = Speaker(
        id = SpeakerId("speaker-amina"),
        name = "Amina Yusuf",
        headline = "Staff engineer",
        company = "Savanna Cloud",
        avatarUrl = null,
        bio = "Works on Compose tooling for large apps.",
        memberId = null,
    )

    /** A speaker linked to the fixture member [faith]. */
    val faithSpeaker = Speaker(
        id = SpeakerId("speaker-faith"),
        name = faith.displayName,
        headline = faith.headline,
        company = "Pwani Labs",
        avatarUrl = null,
        bio = faith.bio,
        memberId = faith.id,
    )

    /** A speaker who is not a member of the community and has no company listed. */
    val joseph = Speaker(
        id = SpeakerId("speaker-joseph"),
        name = "Joseph Mutua",
        headline = null,
        company = null,
        avatarUrl = null,
        bio = null,
        memberId = null,
    )

    /** Every speaker. */
    val speakers: List<Speaker> = listOf(amina, faithSpeaker, joseph)

    // Sponsors

    /** A sponsor that hosts the January meetup. */
    val savannaCloud = Sponsor(
        id = SponsorId("sponsor-savanna-cloud"),
        name = "Savanna Cloud",
        logoUrl = "https://logos.example.com/savanna-cloud.png",
        websiteUrl = "https://savanna.example.com",
        description = "Hosts the meetup venue and streams the talks.",
    )

    /** A sponsor that supports events without hosting them. */
    val pwaniLabs = Sponsor(
        id = SponsorId("sponsor-pwani-labs"),
        name = "Pwani Labs",
        logoUrl = "https://logos.example.com/pwani-labs.png",
        websiteUrl = null,
        description = null,
    )

    /** Every sponsor. */
    val sponsors: List<Sponsor> = listOf(savannaCloud, pwaniLabs)

    // Events

    private fun Member.summary() = MemberSummary(
        id = id,
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
    )

    /**
     * The 23 January 2027 Nairobi meetup. It is in person, with 90 of 100 seats taken, so only a few seats are left.
     */
    val meetup = Event(
        id = EventId("event-nairobi-2027-01"),
        chapterId = nairobi.id,
        title = "Nairobi meetup: January 2027",
        description = "The monthly Nairobi meetup. Talks, a panel on shared Kotlin code, and time to talk over tea.",
        startsAt = Instant.parse("2027-01-23T06:00:00Z"),
        endsAt = Instant.parse("2027-01-23T09:00:00Z"),
        doorsOpenAt = Instant.parse("2027-01-23T05:30:00Z"),
        location = EventLocation.InPerson(techHub),
        capacity = 100,
        attendees = CappedList(items = listOf(me.summary(), brian.summary(), faith.summary()), totalCount = 90),
        sessionCount = 4,
        status = EventStatus.Scheduled,
        sponsors = listOf(
            EventSponsor(sponsor = savannaCloud, role = SponsorRole.Host),
            EventSponsor(sponsor = pwaniLabs, role = SponsorRole.Support),
        ),
        coverImageUrl = null,
    )

    /** The March 2027 Mombasa meetup. Every seat is taken, so it is full. */
    val fullEvent = Event(
        id = EventId("event-mombasa-2027-03"),
        chapterId = mombasa.id,
        title = "Mombasa meetup: March 2027",
        description = "A coast meetup on testing shared code, with a short talk and questions.",
        startsAt = Instant.parse("2027-03-13T15:00:00Z"),
        endsAt = Instant.parse("2027-03-13T18:00:00Z"),
        doorsOpenAt = Instant.parse("2027-03-13T14:30:00Z"),
        location = EventLocation.InPerson(mombasaHall),
        capacity = 40,
        attendees = CappedList(items = listOf(faith.summary()), totalCount = 40),
        sessionCount = 0,
        status = EventStatus.Scheduled,
        sponsors = listOf(EventSponsor(sponsor = pwaniLabs, role = SponsorRole.Support)),
        coverImageUrl = null,
    )

    /** A Kisumu study night with no capacity limit. */
    val openEvent = Event(
        id = EventId("event-kisumu-2027-02-study"),
        chapterId = kisumu.id,
        title = "Kisumu open study night",
        description = "Bring a laptop and a project. Come when you can and leave when you like.",
        startsAt = Instant.parse("2027-02-10T16:00:00Z"),
        endsAt = Instant.parse("2027-02-10T18:00:00Z"),
        doorsOpenAt = Instant.parse("2027-02-10T15:30:00Z"),
        location = EventLocation.InPerson(lakesideRoom),
        capacity = null,
        attendees = CappedList(items = listOf(kevin.summary()), totalCount = 5),
        sessionCount = 0,
        status = EventStatus.Scheduled,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

    /** An online clinic for the online chapter. It has a join link and no capacity. */
    val onlineEvent = Event(
        id = EventId("event-online-2027-02-clinic"),
        chapterId = online.id,
        title = "Online: Compose testing clinic",
        description = "An hour of bringing your Compose screens under test, with questions taken live.",
        startsAt = Instant.parse("2027-02-03T17:00:00Z"),
        endsAt = Instant.parse("2027-02-03T18:30:00Z"),
        doorsOpenAt = Instant.parse("2027-02-03T16:45:00Z"),
        location = EventLocation.Online(joinUrl = "https://meet.example.com/compose-testing-clinic"),
        capacity = null,
        attendees = CappedList(items = listOf(zawadi.summary()), totalCount = 12),
        sessionCount = 0,
        status = EventStatus.Scheduled,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

    /** The November 2026 Nairobi meetup, which ended before 2027. */
    val pastEvent = Event(
        id = EventId("event-nairobi-2026-11"),
        chapterId = nairobi.id,
        title = "Nairobi meetup: November 2026",
        description = "The November meetup, with a talk on Gradle build times.",
        startsAt = Instant.parse("2026-11-21T06:00:00Z"),
        endsAt = Instant.parse("2026-11-21T09:00:00Z"),
        doorsOpenAt = Instant.parse("2026-11-21T05:30:00Z"),
        location = EventLocation.InPerson(techHub),
        capacity = 100,
        attendees = CappedList(items = listOf(brian.summary()), totalCount = 80),
        sessionCount = 0,
        status = EventStatus.Scheduled,
        sponsors = listOf(EventSponsor(sponsor = savannaCloud, role = SponsorRole.Host)),
        coverImageUrl = null,
    )

    /** The February 2027 Nairobi meetup, which was cancelled. */
    val cancelledEvent = Event(
        id = EventId("event-nairobi-2027-02-cancelled"),
        chapterId = nairobi.id,
        title = "Nairobi meetup: February 2027",
        description = "This meetup has been cancelled. Watch the chapter feed for the next date.",
        startsAt = Instant.parse("2027-02-27T06:00:00Z"),
        endsAt = Instant.parse("2027-02-27T09:00:00Z"),
        doorsOpenAt = Instant.parse("2027-02-27T05:30:00Z"),
        location = EventLocation.InPerson(techHub),
        capacity = 100,
        attendees = CappedList(items = emptyList(), totalCount = 0),
        sessionCount = 0,
        status = EventStatus.Cancelled,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

    /** Every event. */
    val events: List<Event> = listOf(meetup, fullEvent, openEvent, onlineEvent, pastEvent, cancelledEvent)

    // Sessions

    /** The opening talk at the January meetup. */
    val openingTalk = Session(
        id = SessionId("session-meetup-opening-talk"),
        eventId = meetup.id,
        title = "Compose previews that earn their place",
        description = "Which previews to write, and which ones to leave out.",
        format = SessionFormat.Talk,
        startsAt = Instant.parse("2027-01-23T06:15:00Z"),
        endsAt = Instant.parse("2027-01-23T06:45:00Z"),
        speakers = listOf(amina),
        room = "Hall A",
        poll = null,
    )

    /** The tea break between the first talk and the panel. */
    val teaBreak = Session(
        id = SessionId("session-meetup-tea-break"),
        eventId = meetup.id,
        title = "Tea and networking",
        description = "Tea, samosas and time to meet people.",
        format = SessionFormat.Break,
        startsAt = Instant.parse("2027-01-23T06:45:00Z"),
        endsAt = Instant.parse("2027-01-23T07:00:00Z"),
        speakers = emptyList(),
        room = null,
        poll = null,
    )

    /** The panel on testing shared Kotlin code, with two panelists. */
    val testingPanel = Session(
        id = SessionId("session-meetup-testing-panel"),
        eventId = meetup.id,
        title = "Testing shared Kotlin code",
        description = "Two people who test shared code on Android and iOS, and what breaks.",
        format = SessionFormat.Panel,
        startsAt = Instant.parse("2027-01-23T07:00:00Z"),
        endsAt = Instant.parse("2027-01-23T07:45:00Z"),
        speakers = listOf(faithSpeaker, joseph),
        room = "Hall A",
        poll = null,
    )

    /** The closing talk on running models on the phone. */
    val onDeviceTalk = Session(
        id = SessionId("session-meetup-on-device-talk"),
        eventId = meetup.id,
        title = "Running models on the phone",
        description = "What fits on a phone, what does not, and how to tell the difference.",
        format = SessionFormat.Talk,
        startsAt = Instant.parse("2027-01-23T07:45:00Z"),
        endsAt = Instant.parse("2027-01-23T08:15:00Z"),
        speakers = listOf(joseph),
        room = "Hall A",
        poll = null,
    )

    /** The schedule of the January meetup, in start order. */
    val meetupSessions: List<Session> = listOf(openingTalk, teaBreak, testingPanel, onDeviceTalk)

    // Tickets

    /** The signed-in member's ticket for the January meetup. */
    val meTicket = Ticket(
        id = TicketId("ticket-njeri-meetup"),
        eventId = meetup.id,
        attendeeName = me.displayName,
        entryType = EntryType.General,
        hall = "Main hall",
        floor = "Ground floor",
        qrPayload = "kke254:ticket:njeri-meetup-M4XK7Q",
        shortCode = "M4XK7Q",
    )

    /** Brian's ticket for the January meetup, so the fixtures include another member's ticket. */
    val brianTicket = Ticket(
        id = TicketId("ticket-brian-meetup"),
        eventId = meetup.id,
        attendeeName = brian.displayName,
        entryType = EntryType.General,
        hall = "Main hall",
        floor = "Ground floor",
        qrPayload = "kke254:ticket:brian-meetup-B7R2KD",
        shortCode = "B7R2KD",
    )

    /** Every ticket in the fixtures. */
    val tickets: List<Ticket> = listOf(meTicket, brianTicket)

    // Jobs

    /** A featured hybrid Android lead role at Savanna Cloud, with a salary range. */
    val savannaJob = Job(
        id = JobId("job-savanna-android-lead"),
        title = "Android lead",
        company = "Savanna Cloud",
        companyLogoUrl = "https://logos.example.com/savanna-cloud.png",
        location = "Nairobi",
        workMode = WorkMode.Hybrid,
        placement = JobPlacement.Featured(savannaCloud),
        salaryRange = SalaryRange(min = Money(cents = 18_000_000), max = Money(cents = 26_000_000)),
        status = JobStatus.Open,
        postedAt = Instant.parse("2026-10-20T08:00:00Z"),
        closesAt = Instant.parse("2027-02-28T21:00:00Z"),
        applyUrl = "https://jobs.example.com/savanna-cloud/android-lead",
        description = "Lead a small team shipping the Android app for a cloud-billing product.",
        topics = CappedList(items = listOf(compose, architecture), totalCount = 2),
    )

    /** A featured remote Kotlin Multiplatform role at Pwani Labs, with a salary range. */
    val pwaniJob = Job(
        id = JobId("job-pwani-kmp-engineer"),
        title = "Kotlin Multiplatform engineer",
        company = "Pwani Labs",
        companyLogoUrl = "https://logos.example.com/pwani-labs.png",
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
    )

    /** A standard onsite Android role at Kilimani Health, with no salary given. */
    val kilimaniJob = Job(
        id = JobId("job-kilimani-android-developer"),
        title = "Android developer",
        company = "Kilimani Health",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = WorkMode.Onsite,
        placement = JobPlacement.Standard,
        salaryRange = null,
        status = JobStatus.Open,
        postedAt = Instant.parse("2026-10-22T12:00:00Z"),
        closesAt = Instant.parse("2027-01-31T21:00:00Z"),
        applyUrl = "https://jobs.example.com/kilimani-health/android-developer",
        description = "Build the patient-booking app with a small team of five.",
        topics = CappedList(items = listOf(compose, kotlin), totalCount = 2),
    )

    /** A standard remote backend role at Dhow Analytics, written in Kotlin. */
    val dhowJob = Job(
        id = JobId("job-dhow-backend-kotlin"),
        title = "Backend Kotlin developer",
        company = "Dhow Analytics",
        companyLogoUrl = null,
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
    )

    /** A standard hybrid build role in Mombasa, with a salary range. */
    val mwanzoJob = Job(
        id = JobId("job-mwanzo-build-engineer"),
        title = "Gradle and build engineer",
        company = "Mwanzo Fintech",
        companyLogoUrl = null,
        location = "Mombasa",
        workMode = WorkMode.Hybrid,
        placement = JobPlacement.Standard,
        salaryRange = SalaryRange(min = Money(cents = 9_000_000), max = Money(cents = 12_000_000)),
        status = JobStatus.Open,
        postedAt = Instant.parse("2026-10-18T10:15:00Z"),
        closesAt = Instant.parse("2027-03-15T21:00:00Z"),
        applyUrl = "https://jobs.example.com/mwanzo-fintech/build-engineer",
        description = "Keep the multi-module build fast and the CI pipeline green.",
        topics = CappedList(items = listOf(gradle, testing), totalCount = 2),
    )

    /** A standard Compose role whose closing time passed before 2027, so it is closed. */
    val closedJob = Job(
        id = JobId("job-kilimani-compose-engineer"),
        title = "Jetpack Compose engineer",
        company = "Kilimani Health",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = WorkMode.Onsite,
        placement = JobPlacement.Standard,
        salaryRange = null,
        status = JobStatus.Open,
        postedAt = Instant.parse("2026-09-01T08:00:00Z"),
        closesAt = Instant.parse("2026-12-15T21:00:00Z"),
        applyUrl = "https://jobs.example.com/kilimani-health/compose-engineer",
        description = "Build screens in Compose for the patient-booking app.",
        topics = CappedList(items = listOf(compose), totalCount = 1),
    )

    /** Every job, featured listings first, then standard ones. */
    val jobs: List<Job> = listOf(savannaJob, pwaniJob, kilimaniJob, dhowJob, mwanzoJob, closedJob)

    // Community

    /** The members the signed-in member has connected with. Each one nests a fixture member as a summary. */
    val connections: List<Connection> = listOf(
        Connection(member = brian.summary(), connectedAt = Instant.parse("2026-09-14T17:30:00Z")),
        Connection(member = faith.summary(), connectedAt = Instant.parse("2026-10-03T10:12:00Z")),
    )

    private fun memberCode(member: Member): String = "kke254:member:${member.githubHandle}"

    /** The QR payload that identifies the signed-in member. */
    val meCode: String = memberCode(me)

    /** The QR payload for each member, keyed by member ID. */
    val memberCodes: Map<MemberId, String> = members.associate { it.id to memberCode(it) }

    // Talks

    /** A talk Njeri is still writing. It has no level and no outline yet, so it can't be submitted. */
    val draftTalk = TalkSubmission(
        id = TalkSubmissionId("talk-draft-compose-previews"),
        title = "Previews that earn their place",
        format = TalkFormat.Talk,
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
    val submittedPanel = TalkSubmission(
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
        panelists = listOf(PanelInvite(member = faith.summary(), status = PanelInviteStatus.Accepted)),
        status = TalkSubmissionStatus.Submitted(at = Instant.parse("2026-10-12T09:00:00Z")),
    )

    /** A talk the organisers have accepted for the January meetup. */
    val acceptedTalk = TalkSubmission(
        id = TalkSubmissionId("talk-accepted-phone-models"),
        title = "Running models on the phone",
        format = TalkFormat.Talk,
        abstract = "What fits on a phone, what does not, and how to tell the difference.",
        outline = "Model sizes, memory limits, and a live demo on a mid-range device.",
        level = TalkLevel.Beginner,
        topics = listOf(aiOnDevice),
        priorSpeaking = "",
        isFirstTimeSpeaker = true,
        materialLinks = emptyList(),
        panelists = emptyList(),
        status = TalkSubmissionStatus.Accepted,
    )

    /** Every talk submission in the fixtures. */
    val talkSubmissions: List<TalkSubmission> = listOf(draftTalk, submittedPanel, acceptedTalk)

    // Notifications

    /** A reminder for the January meetup, three days before it starts. Unread. */
    val meetupReminder = Notification(
        id = NotificationId("notification-meetup-reminder"),
        type = NotificationType.MeetupReminder,
        title = "The January meetup is in three days",
        body = "Doors open at 9:00 at the Westlands Tech Hub. Bring your ticket QR code.",
        createdAt = Instant.parse("2027-01-20T06:00:00Z"),
        isRead = false,
        target = NotificationTarget.Event(meetup.id),
    )

    /** A seat opened at the Mombasa meetup and the member moved off the waiting list. Read. */
    val waitlistPromoted = Notification(
        id = NotificationId("notification-waitlist-promoted"),
        type = NotificationType.WaitlistPromoted,
        title = "You have a seat at the Mombasa meetup",
        body = "A seat opened up, so you have moved off the waiting list and onto the guest list.",
        createdAt = Instant.parse("2026-12-18T08:30:00Z"),
        isRead = true,
        target = NotificationTarget.Event(fullEvent.id),
    )

    /** The organisers accepted the phone-models talk. Unread. */
    val talkAcceptedNotice = Notification(
        id = NotificationId("notification-talk-accepted"),
        type = NotificationType.TalkAccepted,
        title = "Your talk was accepted",
        body = "The organisers have accepted \"Running models on the phone\" for the January meetup.",
        createdAt = Instant.parse("2026-12-10T14:00:00Z"),
        isRead = false,
        target = NotificationTarget.TalkSubmission(acceptedTalk.id),
    )

    /** A new connection from a Nairobi member. Read. */
    val connectionNotice = Notification(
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
